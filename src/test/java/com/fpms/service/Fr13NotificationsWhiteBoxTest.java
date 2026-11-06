package com.fpms.service;

import com.fpms.domain.Notification;
import com.fpms.domain.NotificationType;
import com.fpms.domain.Role;
import com.fpms.dto.AdminDtos.NotificationDto;
import com.fpms.repository.NotificationRepository;
import com.fpms.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static com.fpms.support.Evidence.Kind.BRANCH;
import static com.fpms.support.Evidence.Kind.STATEMENT;
import static com.fpms.support.WhiteBox.CLOCK;
import static com.fpms.support.WhiteBox.NOW;
import static com.fpms.support.WhiteBox.check;
import static com.fpms.support.WhiteBox.principal;
import static com.fpms.support.WhiteBox.user;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** FR-13 Notifications - white-box tests of NotificationService. */
class Fr13NotificationsWhiteBoxTest {

    private static final String FR = "FR-13";

    private NotificationRepository repo;
    private UserRepository users;
    private NotificationService service;

    @BeforeEach
    void setUp() {
        repo = mock(NotificationRepository.class);
        users = mock(UserRepository.class);
        service = new NotificationService(repo, users, mock(AuditService.class), CLOCK);
        when(repo.save(any(Notification.class))).thenAnswer(i -> i.getArgument(0));
        when(users.findByRoleAndEnabledTrue(Role.CUSTOMER)).thenReturn(List.of(user(4, Role.CUSTOMER), user(5, Role.CUSTOMER)));
    }

    private static Notification stored(long id, boolean read) {
        Notification n = new Notification();
        n.setId(id);
        n.setUserId(4L);
        n.setType(NotificationType.BOOKING_CREATED);
        n.setTitle("Booking request received");
        n.setMessage("Your reservation is awaiting confirmation.");
        n.setRead(read);
        n.setCreatedAt(NOW.minusHours(id));
        return n;
    }

    private int announce(String title, String message) {
        return service.announce(principal(Role.ADMIN), title, message);
    }

    // ------------------------------------------------------------------ statement coverage

    @Test
    void sc01_notifyCreatesUnread() {
        check(FR, STATEMENT, "SC-13-01", "notify: every field set and saved", "user 4, BOOKING_CREATED, ref FP-261110-T0001",
                "returns user=4 BOOKING_CREATED read=false ref=FP-261110-T0001 at=2026-11-09T08:00", () -> {
                    Notification n = service.notify(4L, NotificationType.BOOKING_CREATED, "Booking request received",
                            "Awaiting confirmation", "FP-261110-T0001");
                    return "user=" + n.getUserId() + " " + n.getType() + " read=" + n.isRead() + " ref=" + n.getBookingReference()
                            + " at=" + n.getCreatedAt();
                });
    }

    @Test
    void sc02_listAndCount() {
        when(repo.findTop100ByUserIdOrderByCreatedAtDescIdDesc(4L)).thenReturn(List.of(stored(1, false), stored(2, true)));
        when(repo.countByUserIdAndReadFalse(4L)).thenReturn(1L);
        check(FR, STATEMENT, "SC-13-02", "list + unreadCount statements", "user 4 with 2 notifications (1 unread)",
                "returns list=2 unread=1 first=Booking request received", () -> {
                    List<NotificationDto> list = service.list(4L);
                    return "list=" + list.size() + " unread=" + service.unreadCount(4L) + " first=" + list.get(0).title();
                });
    }

    @Test
    void sc03_markRead() {
        Notification n = stored(1, false);
        when(repo.findByIdAndUserId(1L, 4L)).thenReturn(Optional.of(n));
        check(FR, STATEMENT, "SC-13-03", "markRead: found -> read flag set", "notification 1 of user 4",
                "returns read=true", () -> "read=" + service.markRead(4L, 1L).read());
    }

    @Test
    void sc04_markReadNotFound() {
        check(FR, STATEMENT, "SC-13-04", "markRead: orElseThrow NOT_FOUND statement", "notification 9 of another user",
                "throws 404 NOT_FOUND", () -> service.markRead(4L, 9L));
    }

    @Test
    void sc05_markAllRead() {
        Notification a = stored(1, false);
        Notification b = stored(2, false);
        when(repo.findByUserIdAndReadFalse(4L)).thenReturn(List.of(a, b));
        check(FR, STATEMENT, "SC-13-05", "markAllRead: loop sets read on each unread notification", "2 unread",
                "returns 2 both=true", () -> service.markAllRead(4L) + " both=" + (a.isRead() && b.isRead()));
    }

    @Test
    void sc06_announce() {
        check(FR, STATEMENT, "SC-13-06", "announce: validation passes, one notification per active customer, audit",
                "title 'Pitch closed', message 'Closed on Friday'", "returns 2 saved=2", () -> {
                    int n = announce("Pitch closed", "Closed on Friday");
                    verify(repo, times(2)).save(any(Notification.class));
                    return n + " saved=2";
                });
    }

    // ------------------------------------------------------------------ branch coverage

    @Test
    void bc01_titleNull() {
        check(FR, BRANCH, "BC-13-01", "announce: title == null -> '' -> length < 3", "title null, valid message",
                "throws 400 VALIDATION_FAILED [title]", () -> announce(null, "Closed on Friday"));
    }

    @Test
    void bc02_titleTooShort() {
        check(FR, BRANCH, "BC-13-02", "announce: title length < 3 -> TRUE", "title 'ab'",
                "throws 400 VALIDATION_FAILED [title]", () -> announce("ab", "Closed on Friday"));
    }

    @Test
    void bc03_titleTooLong() {
        check(FR, BRANCH, "BC-13-03", "announce: title length > 150 -> TRUE", "title 151 chars",
                "throws 400 VALIDATION_FAILED [title]", () -> announce("t".repeat(151), "Closed on Friday"));
    }

    @Test
    void bc04_messageNull() {
        check(FR, BRANCH, "BC-13-04", "announce: message == null -> '' -> length < 5", "message null",
                "throws 400 VALIDATION_FAILED [message]", () -> announce("Pitch closed", null));
    }

    @Test
    void bc05_messageTooLong() {
        check(FR, BRANCH, "BC-13-05", "announce: message length > 1000 -> TRUE", "message 1001 chars",
                "throws 400 VALIDATION_FAILED [message]", () -> announce("Pitch closed", "m".repeat(1001)));
    }

    @Test
    void bc06_bothInvalidNothingSent() {
        check(FR, BRANCH, "BC-13-06", "announce: both checks TRUE, errors non-empty -> nothing sent", "title 'ab', message 'abcd'",
                "throws 400 VALIDATION_FAILED [message, title]", () -> {
                    try {
                        return announce("ab", "abcd");
                    } finally {
                        verify(repo, never()).save(any());
                    }
                });
    }

    @Test
    void bc07_minimumLengthsAccepted() {
        check(FR, BRANCH, "BC-13-07", "announce: title 3 and message 5 -> both checks FALSE", "title 'abc', message 'abcde'",
                "returns 2", () -> announce("abc", "abcde"));
    }

    @Test
    void bc08_maximumLengthsAccepted() {
        check(FR, BRANCH, "BC-13-08", "announce: title 150 and message 1000 -> both checks FALSE", "title 150, message 1000 chars",
                "returns 2", () -> announce("t".repeat(150), "m".repeat(1000)));
    }

    @Test
    void bc09_noActiveCustomers() {
        when(users.findByRoleAndEnabledTrue(Role.CUSTOMER)).thenReturn(List.of());
        check(FR, BRANCH, "BC-13-09", "announce: zero recipients -> loop body not executed", "no active customers",
                "returns 0", () -> announce("Pitch closed", "Closed on Friday"));
    }

    @Test
    void bc10_markAllReadNothingUnread() {
        check(FR, BRANCH, "BC-13-10", "markAllRead: empty unread list", "no unread notifications", "returns 0",
                () -> service.markAllRead(4L));
    }
}
