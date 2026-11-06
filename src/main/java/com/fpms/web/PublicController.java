package com.fpms.web;

import com.fpms.domain.Facility;
import com.fpms.domain.PitchSize;
import com.fpms.domain.SurfaceType;
import com.fpms.dto.BookingDtos.PriceQuoteDto;
import com.fpms.dto.PitchDtos.AvailabilityDto;
import com.fpms.dto.PitchDtos.PitchDetailDto;
import com.fpms.dto.PitchDtos.PitchFilter;
import com.fpms.dto.PitchDtos.PitchSummaryDto;
import com.fpms.service.BookingService;
import com.fpms.service.PitchService;
import com.fpms.service.ScheduleService;
import com.fpms.service.SettingsService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Endpoints available without logging in: browsing, availability and price quotes. */
@RestController
public class PublicController {

    private final PitchService pitchService;
    private final BookingService bookingService;
    private final SettingsService settingsService;
    private final ScheduleService scheduleService;

    public PublicController(PitchService pitchService, BookingService bookingService, SettingsService settingsService,
                            ScheduleService scheduleService) {
        this.pitchService = pitchService;
        this.bookingService = bookingService;
        this.settingsService = settingsService;
        this.scheduleService = scheduleService;
    }

    @GetMapping("/api/pitches")
    public List<PitchSummaryDto> browse(@RequestParam(required = false) String q,
                                        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                                        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime startTime,
                                        @RequestParam(required = false) Integer duration,
                                        @RequestParam(required = false) BigDecimal minPrice,
                                        @RequestParam(required = false) BigDecimal maxPrice,
                                        @RequestParam(required = false) PitchSize size,
                                        @RequestParam(required = false) SurfaceType surface,
                                        @RequestParam(defaultValue = "false") boolean onlyAvailable) {
        return pitchService.browse(new PitchFilter(q, date, startTime, duration, minPrice, maxPrice, size, surface, onlyAvailable));
    }

    @GetMapping("/api/pitches/{id}")
    public PitchDetailDto details(@PathVariable Long id) {
        return pitchService.details(id, false);
    }

    @GetMapping("/api/pitches/{id}/availability")
    public AvailabilityDto availability(@PathVariable Long id,
                                        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return pitchService.availability(id, date);
    }

    @GetMapping("/api/pitches/{id}/quote")
    public PriceQuoteDto quote(@PathVariable Long id,
                               @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                               @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime startTime,
                               @RequestParam Integer duration) {
        return bookingService.quote(id, date, startTime, duration);
    }

    @GetMapping("/api/public/info")
    public Map<String, Object> info() {
        Map<String, String> s = settingsService.asMap();
        Map<String, Object> info = new LinkedHashMap<>();
        info.put("facilityName", s.getOrDefault("facility.name", "Football Pitch Management System"));
        info.put("phone", s.getOrDefault("facility.phone", ""));
        info.put("address", s.getOrDefault("facility.address", ""));
        info.put("policy", settingsService.getPolicy().toDto());
        info.put("workingHours", scheduleService.workingHours());
        info.put("sizes", Arrays.stream(PitchSize.values())
                .map(p -> Map.of("value", p.name(), "label", p.getLabel(), "minPlayers", p.getMinPlayers())).toList());
        info.put("surfaces", SurfaceType.values());
        info.put("facilities", Facility.values());
        return info;
    }
}
