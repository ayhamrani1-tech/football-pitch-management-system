package com.fpms.service;

import com.fpms.domain.Notification;
import com.fpms.domain.NotificationType;
import com.fpms.domain.Role;
import com.fpms.domain.User;
import com.fpms.dto.AdminDtos.NotificationDto;
import com.fpms.exception.ApiException;
import com.fpms.repository.NotificationRepository;
import com.fpms.repository.UserRepository;
import com.fpms.security.AppUserPrincipal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class NotificationService {

    public static final int TITLE_MIN = 3;
    public static final int TITLE_MAX = 150;
    public static final int MESSAGE_MIN = 5;
    public static final int MESSAGE_MAX = 1000;

    private final NotificationRepository repository;
    private final UserRepository userRepository;
    private final AuditService auditService;
    private final Clock clock;

    public NotificationService(NotificationRepository repository, UserRepository userRepository,
                               AuditService auditService, Clock clock) {
        this.repository = repository;
        this.userRepository = userRepository;
        this.auditService = auditService;
        this.clock = clock;
    }

    @Transactional
    public Notification notify(Long userId, NotificationType type, String title, String message, String bookingReference) {
        Notification n = new Notification();
        n.setUserId(userId);
        n.setType(type);
        n.setTitle(title);
        n.setMessage(message);
        n.setBookingReference(bookingReference);
        n.setRead(false);
        n.setCreatedAt(LocalDateTime.now(clock));
        return repository.save(n);
    }

    @Transactional(readOnly = true)
    public List<NotificationDto> list(Long userId) {
        return repository.findTop100ByUserIdOrderByCreatedAtDescIdDesc(userId).stream().map(NotificationService::toDto).toList();
    }

    @Transactional(readOnly = true)
    public long unreadCount(Long userId) {
        return repository.countByUserIdAndReadFalse(userId);
    }

    @Transactional
    public NotificationDto markRead(Long userId, Long notificationId) {
        Notification n = repository.findByIdAndUserId(notificationId, userId)
                .orElseThrow(() -> ApiException.notFound("Notification not found"));
        n.setRead(true);
        return toDto(n);
    }

    @Transactional
    public int markAllRead(Long userId) {
        List<Notification> unread = repository.findByUserIdAndReadFalse(userId);
        unread.forEach(n -> n.setRead(true));
        return unread.size();
    }

    /** Sends an administrative announcement to every active customer. Returns the number of recipients. */
    @Transactional
    public int announce(AppUserPrincipal actor, String title, String message) {
        Map<String, String> errors = new LinkedHashMap<>();
        String t = title == null ? "" : title.trim();
        String m = message == null ? "" : message.trim();
        if (t.length() < TITLE_MIN || t.length() > TITLE_MAX) {
            errors.put("title", "Title must be between " + TITLE_MIN + " and " + TITLE_MAX + " characters");
        }
        if (m.length() < MESSAGE_MIN || m.length() > MESSAGE_MAX) {
            errors.put("message", "Message must be between " + MESSAGE_MIN + " and " + MESSAGE_MAX + " characters");
        }
        if (!errors.isEmpty()) {
            throw ApiException.validation(errors);
        }
        List<User> customers = userRepository.findByRoleAndEnabledTrue(Role.CUSTOMER);
        customers.forEach(c -> notify(c.getId(), NotificationType.ANNOUNCEMENT, t, m, null));
        auditService.log(actor, "ANNOUNCEMENT_SENT", "Notification", null, t + " -> " + customers.size() + " customers");
        return customers.size();
    }

    static NotificationDto toDto(Notification n) {
        return new NotificationDto(n.getId(), n.getType(), n.getTitle(), n.getMessage(), n.isRead(),
                n.getBookingReference(), n.getCreatedAt());
    }
}
