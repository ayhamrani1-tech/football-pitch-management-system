package com.fpms.service;

import com.fpms.domain.Pitch;
import com.fpms.domain.PricingRule;
import com.fpms.domain.PricingRuleType;
import com.fpms.dto.AdminDtos.PricingRuleDto;
import com.fpms.dto.AdminDtos.PricingRuleRequest;
import com.fpms.exception.ApiException;
import com.fpms.repository.PitchRepository;
import com.fpms.repository.PricingRuleRepository;
import com.fpms.security.AppUserPrincipal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Calculates booking prices. The booking is split into 30-minute segments; each segment is
 * charged at the pitch hourly rate adjusted by the sum of the percentage changes of every
 * active pricing rule that applies to that segment (weekend, peak hour, promotion).
 */
@Service
public class PricingService {

    public static final int SEGMENT_MINUTES = 30;
    public static final BigDecimal MIN_PERCENT = new BigDecimal("-90");
    public static final BigDecimal MAX_PERCENT = new BigDecimal("200");
    private static final BigDecimal HUNDRED = new BigDecimal("100");
    private static final BigDecimal SIXTY = new BigDecimal("60");

    private final PricingRuleRepository ruleRepository;
    private final PitchRepository pitchRepository;
    private final AuditService auditService;
    private final Clock clock;

    public PricingService(PricingRuleRepository ruleRepository, PitchRepository pitchRepository,
                          AuditService auditService, Clock clock) {
        this.ruleRepository = ruleRepository;
        this.pitchRepository = pitchRepository;
        this.auditService = auditService;
        this.clock = clock;
    }

    public record PriceBreakdown(BigDecimal baseHourlyPrice, BigDecimal baseAmount, BigDecimal adjustmentAmount,
                                 BigDecimal totalPrice, List<String> appliedRules) {
    }

    @Transactional(readOnly = true)
    public PriceBreakdown calculate(Pitch pitch, LocalDateTime start, int durationMinutes) {
        return calculate(pitch, start, durationMinutes, ruleRepository.findActiveRules());
    }

    public PriceBreakdown calculate(Pitch pitch, LocalDateTime start, int durationMinutes, List<PricingRule> rules) {
        if (durationMinutes <= 0) {
            throw ApiException.badRequest("INVALID_DURATION", "Duration must be greater than zero");
        }
        BigDecimal hourly = pitch.getHourlyPrice();
        LocalDateTime end = start.plusMinutes(durationMinutes);
        BigDecimal baseTotal = BigDecimal.ZERO;
        BigDecimal total = BigDecimal.ZERO;
        Set<String> applied = new LinkedHashSet<>();
        LocalDateTime cursor = start;
        while (cursor.isBefore(end)) {
            long minutes = Math.min(SEGMENT_MINUTES, Duration.between(cursor, end).toMinutes());
            BigDecimal segmentBase = hourly.multiply(BigDecimal.valueOf(minutes)).divide(SIXTY, 6, RoundingMode.HALF_UP);
            List<PricingRule> applicable = applicableRules(pitch, cursor, rules);
            applicable.forEach(rule -> applied.add(rule.getName()));
            baseTotal = baseTotal.add(segmentBase);
            total = total.add(segmentBase.multiply(rateFactor(applicable)));
            cursor = cursor.plusMinutes(minutes);
        }
        BigDecimal roundedBase = baseTotal.setScale(2, RoundingMode.HALF_UP);
        BigDecimal roundedTotal = total.setScale(2, RoundingMode.HALF_UP);
        return new PriceBreakdown(hourly, roundedBase, roundedTotal.subtract(roundedBase), roundedTotal,
                new ArrayList<>(applied));
    }

    /** Effective hourly rate at a given instant (used to display slot prices). */
    public BigDecimal hourlyRateAt(Pitch pitch, LocalDateTime at, List<PricingRule> rules) {
        return pitch.getHourlyPrice().multiply(rateFactor(applicableRules(pitch, at, rules)))
                .setScale(2, RoundingMode.HALF_UP);
    }

    private static List<PricingRule> applicableRules(Pitch pitch, LocalDateTime at, List<PricingRule> rules) {
        return rules.stream().filter(rule -> ruleApplies(rule, pitch.getId(), at)).toList();
    }

    private static BigDecimal rateFactor(List<PricingRule> applicable) {
        BigDecimal percent = applicable.stream().map(PricingRule::getPercentChange)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return BigDecimal.ONE.add(percent.divide(HUNDRED, 6, RoundingMode.HALF_UP)).max(BigDecimal.ZERO);
    }

    public static boolean ruleApplies(PricingRule rule, Long pitchId, LocalDateTime at) {
        if (!rule.isActive()) {
            return false;
        }
        if (rule.getPitch() != null && !rule.getPitch().getId().equals(pitchId)) {
            return false;
        }
        Set<java.time.DayOfWeek> days = rule.getDays();
        if (!days.isEmpty() && !days.contains(at.getDayOfWeek())) {
            return false;
        }
        LocalDate date = at.toLocalDate();
        if (rule.getValidFrom() != null && date.isBefore(rule.getValidFrom())) {
            return false;
        }
        if (rule.getValidTo() != null && date.isAfter(rule.getValidTo())) {
            return false;
        }
        if (rule.getStartTime() != null && rule.getEndTime() != null) {
            LocalTime t = at.toLocalTime();
            return !t.isBefore(rule.getStartTime()) && t.isBefore(rule.getEndTime());
        }
        return true;
    }

    // ---------------------------------------------------------------- rule management

    @Transactional(readOnly = true)
    public List<PricingRuleDto> listRules() {
        return ruleRepository.findAllWithPitch().stream().map(DtoMapper::pricingRule).toList();
    }

    @Transactional(readOnly = true)
    public List<PricingRuleDto> rulesForPitch(Long pitchId) {
        return ruleRepository.findActiveRules().stream()
                .filter(r -> r.getPitch() == null || r.getPitch().getId().equals(pitchId))
                .filter(r -> r.getValidTo() == null || !r.getValidTo().isBefore(LocalDate.now(clock)))
                .map(DtoMapper::pricingRule)
                .toList();
    }

    @Transactional
    public PricingRuleDto createRule(PricingRuleRequest req, AppUserPrincipal actor) {
        PricingRule rule = new PricingRule();
        rule.setCreatedAt(LocalDateTime.now(clock));
        apply(rule, req);
        ruleRepository.save(rule);
        auditService.log(actor, "PRICING_RULE_CREATED", "PricingRule", rule.getId(), rule.getName());
        return DtoMapper.pricingRule(rule);
    }

    @Transactional
    public PricingRuleDto updateRule(Long id, PricingRuleRequest req, AppUserPrincipal actor) {
        PricingRule rule = ruleRepository.findById(id).orElseThrow(() -> ApiException.notFound("Pricing rule not found"));
        apply(rule, req);
        auditService.log(actor, "PRICING_RULE_UPDATED", "PricingRule", id, rule.getName());
        return DtoMapper.pricingRule(rule);
    }

    @Transactional
    public void deleteRule(Long id, AppUserPrincipal actor) {
        PricingRule rule = ruleRepository.findById(id).orElseThrow(() -> ApiException.notFound("Pricing rule not found"));
        ruleRepository.delete(rule);
        auditService.log(actor, "PRICING_RULE_DELETED", "PricingRule", id, rule.getName());
    }

    private void apply(PricingRule rule, PricingRuleRequest req) {
        Map<String, String> errors = validateRule(req);
        if (!errors.isEmpty()) {
            throw ApiException.validation(errors);
        }
        rule.setName(req.name().trim());
        rule.setRuleType(req.type());
        rule.setPitch(req.pitchId() == null ? null : pitchRepository.findById(req.pitchId())
                .orElseThrow(() -> ApiException.notFound("Pitch not found")));
        rule.setDays(req.days());
        rule.setStartTime(req.startTime());
        rule.setEndTime(req.endTime());
        rule.setValidFrom(req.validFrom());
        rule.setValidTo(req.validTo());
        rule.setPercentChange(req.percentChange().setScale(2, RoundingMode.HALF_UP));
        rule.setActive(req.active() == null || req.active());
    }

    static Map<String, String> validateRule(PricingRuleRequest req) {
        Map<String, String> errors = new LinkedHashMap<>();
        if (req == null) {
            errors.put("request", "Request body is required");
            return errors;
        }
        if (req.name() == null || req.name().trim().length() < 3 || req.name().trim().length() > 100) {
            errors.put("name", "Name must be between 3 and 100 characters");
        }
        if (req.type() == null) {
            errors.put("type", "Rule type is required");
        }
        if (req.percentChange() == null) {
            errors.put("percentChange", "Percentage change is required");
        } else if (req.percentChange().compareTo(MIN_PERCENT) < 0 || req.percentChange().compareTo(MAX_PERCENT) > 0) {
            errors.put("percentChange", "Percentage change must be between -90 and 200");
        }
        if ((req.startTime() == null) != (req.endTime() == null)) {
            errors.put("startTime", "Provide both start and end time, or neither");
        } else if (req.startTime() != null && !req.endTime().isAfter(req.startTime())) {
            errors.put("endTime", "End time must be after start time");
        }
        if (req.validFrom() != null && req.validTo() != null && req.validTo().isBefore(req.validFrom())) {
            errors.put("validTo", "Valid-to date must not be before valid-from date");
        }
        if (req.type() == PricingRuleType.PEAK_HOUR && req.startTime() == null) {
            errors.put("startTime", "Peak-hour rules require a time window");
        }
        if (req.type() == PricingRuleType.WEEKEND && (req.days() == null || req.days().isEmpty())) {
            errors.put("days", "Weekend rules require at least one day");
        }
        return errors;
    }
}
