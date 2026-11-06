package com.fpms.service;

import com.fpms.domain.AuditLog;
import com.fpms.dto.AdminDtos.AuditLogDto;
import com.fpms.repository.AuditLogRepository;
import com.fpms.security.AppUserPrincipal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class AuditService {

    private final AuditLogRepository repository;
    private final Clock clock;

    public AuditService(AuditLogRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    @Transactional
    public void log(AppUserPrincipal actor, String action, String entityType, Object entityId, String details) {
        AuditLog log = new AuditLog();
        if (actor != null) {
            log.setActorId(actor.id());
            log.setActorEmail(actor.email());
        }
        log.setAction(action);
        log.setEntityType(entityType);
        log.setEntityId(entityId == null ? null : String.valueOf(entityId));
        log.setDetails(details == null ? null : truncate(details, 1000));
        log.setCreatedAt(LocalDateTime.now(clock));
        repository.save(log);
    }

    @Transactional(readOnly = true)
    public List<AuditLogDto> recent() {
        return repository.findTop200ByOrderByCreatedAtDescIdDesc().stream()
                .map(a -> new AuditLogDto(a.getId(), a.getActorEmail(), a.getAction(), a.getEntityType(),
                        a.getEntityId(), a.getDetails(), a.getCreatedAt()))
                .toList();
    }

    private static String truncate(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max);
    }
}
