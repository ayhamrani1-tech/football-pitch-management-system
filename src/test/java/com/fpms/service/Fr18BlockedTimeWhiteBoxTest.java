package com.fpms.service;

import com.fpms.domain.BlockType;
import com.fpms.domain.BlockedTime;
import com.fpms.domain.Booking;
import com.fpms.domain.BookingStatus;
import com.fpms.domain.Permission;
import com.fpms.domain.Pitch;
import com.fpms.domain.Role;
import com.fpms.dto.AdminDtos.BlockRequest;
import com.fpms.dto.AdminDtos.BlockResultDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static com.fpms.support.Evidence.Kind.BRANCH;
import static com.fpms.support.Evidence.Kind.STATEMENT;
import static com.fpms.support.WhiteBox.NOW;
import static com.fpms.support.WhiteBox.block;
import static com.fpms.support.WhiteBox.booking;
import static com.fpms.support.WhiteBox.check;
import static com.fpms.support.WhiteBox.pitch;
import static com.fpms.support.WhiteBox.principal;
import static com.fpms.support.WhiteBox.user;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** FR-18 Maintenance and blocked time - white-box tests of ScheduleService.validateBlock / createBlock / deleteBlock. */
class Fr18BlockedTimeWhiteBoxTest {

    private static final String FR = "FR-18";
    private static final LocalDate DAY = NOW.toLocalDate().plusDays(2);
    private static final LocalDateTime S = DAY.atTime(9, 0);
    private static final LocalDateTime E = DAY.atTime(13, 0);

    private ServiceFixture f;
    private Pitch eagle;
    private Booking clash;

    @BeforeEach
    void setUp() {
        f = new ServiceFixture();
        eagle = pitch(3, "45.00", "09:00", "22:00");
        eagle.setName("Eagle Park");
        when(f.pitches.findByIdForUpdate(3L)).thenReturn(Optional.of(eagle));
        clash = booking(21, user(4, Role.CUSTOMER), eagle, DAY.atTime(10, 0), 60, BookingStatus.CONFIRMED);
    }

    private static BlockRequest req(Long pitchId, BlockType type, LocalDateTime start, LocalDateTime end, String reason,
                                    boolean cancel) {
        return new BlockRequest(pitchId, type, start, end, reason, cancel);
    }

    private static Object validate(BlockRequest r) {
        return ScheduleService.validateBlock(r, NOW);
    }

    private BlockResultDto create(BlockRequest r) {
        return f.schedule.createBlock(r, principal(Role.ADMIN));
    }

    private void conflicting() {
        when(f.bookings.findOverlapping(eq(3L), eq(S), eq(E), eq(BookingStatus.OPEN))).thenReturn(List.of(clash));
    }

    // ------------------------------------------------------------------ statement coverage

    @Test
    void sc01_createWithoutConflicts() {
        check(FR, STATEMENT, "SC-18-01", "createBlock: block saved, audit written, no cancellations",
                "Eagle Park maintenance 09:00-13:00, 'Turf grooming'", "returns Eagle Park MAINTENANCE Turf grooming cancelled=0", () -> {
                    BlockResultDto r = create(req(3L, BlockType.MAINTENANCE, S, E, " Turf grooming ", false));
                    verify(f.blocks).save(any(BlockedTime.class));
                    return r.block().pitchName() + " " + r.block().type() + " " + r.block().reason() + " cancelled="
                            + r.cancelledBookings().size();
                });
    }

    @Test
    void sc02_conflictsRejected() {
        conflicting();
        check(FR, STATEMENT, "SC-18-02", "createBlock: conflicts && !cancelConflicting statement", "booking 10:00-11:00 inside block",
                "throws 409 BLOCK_CONFLICTS_WITH_BOOKINGS", () -> {
                    try {
                        return create(req(3L, BlockType.MAINTENANCE, S, E, "Turf grooming", false));
                    } finally {
                        verify(f.blocks, never()).save(any());
                    }
                });
    }

    @Test
    void sc03_conflictsCancelled() {
        conflicting();
        check(FR, STATEMENT, "SC-18-03", "createBlock: cancellation loop statements (status, reason, notification)",
                "same clash, cancelConflicting = true",
                "returns [FP-261110-T0021] CANCELLED Cancelled due to maintenance: Turf grooming notified=true", () -> {
                    BlockResultDto r = create(req(3L, BlockType.MAINTENANCE, S, E, "Turf grooming", true));
                    ArgumentCaptor<String> msg = ArgumentCaptor.forClass(String.class);
                    verify(f.notifier).notify(eq(4L), any(), anyString(), msg.capture(), eq(clash.getReference()));
                    return r.cancelledBookings() + " " + clash.getStatus() + " " + clash.getStatusReason() + " notified="
                            + msg.getValue().contains("pitch is unavailable");
                });
    }

    @Test
    void sc04_invalidRequest() {
        check(FR, STATEMENT, "SC-18-04", "createBlock: validation error statement", "reason 'ab'",
                "throws 400 VALIDATION_FAILED [reason]", () -> create(req(3L, BlockType.MAINTENANCE, S, E, "ab", false)));
    }

    @Test
    void sc05_deleteBlock() {
        BlockedTime stored = block(eagle, S, E);
        when(f.blocks.findById(5L)).thenReturn(Optional.of(stored));
        check(FR, STATEMENT, "SC-18-05", "deleteBlock: found, deleted and audited", "block 5", "returns deleted", () -> {
            f.schedule.deleteBlock(5L, principal(Role.ADMIN));
            verify(f.blocks).delete(stored);
            return "deleted";
        });
    }

    @Test
    void sc06_listBlocks() {
        when(f.blocks.findInRange(any(), any())).thenReturn(List.of(block(eagle, S, E), block(null, S, E)));
        check(FR, STATEMENT, "SC-18-06", "blocks: mapping statements incl. facility-wide name", "2 blocks (Eagle Park, facility-wide)",
                "returns Eagle Park|All pitches", () -> {
                    var list = f.schedule.blocks(DAY, DAY);
                    return list.get(0).pitchName() + "|" + list.get(1).pitchName();
                });
    }

    // ------------------------------------------------------------------ branch coverage

    @Test
    void bc01_nullRequest() {
        check(FR, BRANCH, "BC-18-01", "validateBlock: req == null -> TRUE", "null", "returns errors [request]", () -> validate(null));
    }

    @Test
    void bc02_typeAndReasonMissing() {
        check(FR, BRANCH, "BC-18-02", "validateBlock: type null; reason null -> '' (length 0)", "type null, reason null",
                "returns errors [reason, type]", () -> validate(req(3L, null, S, E, null, false)));
    }

    @Test
    void bc03_reasonTooLong() {
        check(FR, BRANCH, "BC-18-03", "validateBlock: reason > 300 -> TRUE", "reason 301 chars",
                "returns errors [reason]", () -> validate(req(3L, BlockType.MAINTENANCE, S, E, "r".repeat(301), false)));
    }

    @Test
    void bc04_reasonBounds() {
        check(FR, BRANCH, "BC-18-04", "validateBlock: reason 3 and 300 chars -> FALSE", "'abc' and 300 chars",
                "returns no errors|no errors", () -> com.fpms.support.WhiteBox.render(validate(req(3L, BlockType.MAINTENANCE, S, E, "abc", false)))
                        + "|" + com.fpms.support.WhiteBox.render(validate(req(3L, BlockType.MAINTENANCE, S, E, "r".repeat(300), false))));
    }

    @Test
    void bc05_datesMissing() {
        check(FR, BRANCH, "BC-18-05", "validateBlock: start or end null -> TRUE (early return)", "end null",
                "returns errors [start]", () -> validate(req(3L, BlockType.MAINTENANCE, S, null, "Turf grooming", false)));
    }

    @Test
    void bc06_endNotAfterStart() {
        check(FR, BRANCH, "BC-18-06", "validateBlock: end not after start -> TRUE", "13:00-09:00",
                "returns errors [end]", () -> validate(req(3L, BlockType.MAINTENANCE, E, S, "Turf grooming", false)));
    }

    @Test
    void bc07_endsInPast() {
        check(FR, BRANCH, "BC-18-07", "validateBlock: end not after now -> TRUE", "yesterday 09:00 - today 08:00 (now)",
                "returns errors [end]", () -> validate(req(3L, BlockType.MAINTENANCE, NOW.minusDays(1), NOW, "Turf grooming", false)));
    }

    @Test
    void bc08_longerThan31Days() {
        check(FR, BRANCH, "BC-18-08", "validateBlock: duration > 31 days -> TRUE", "31 days + 30 min",
                "returns errors [end]", () -> validate(req(3L, BlockType.MAINTENANCE, S, S.plusDays(31).plusMinutes(30), "Resurfacing", false)));
    }

    @Test
    void bc09_exactly31Days() {
        check(FR, BRANCH, "BC-18-09", "validateBlock: duration == 31 days -> FALSE", "31 days",
                "returns no errors", () -> validate(req(3L, BlockType.MAINTENANCE, S, S.plusDays(31), "Resurfacing", false)));
    }

    @Test
    void bc10_holidayWithPitch() {
        check(FR, BRANCH, "BC-18-10", "validateBlock: HOLIDAY && pitchId != null -> TRUE", "HOLIDAY for pitch 3",
                "returns errors [pitchId]", () -> validate(req(3L, BlockType.HOLIDAY, S, E, "National day", false)));
    }

    @Test
    void bc11_facilityWideHoliday() {
        Pitch falcon = pitch(1, "25.00", "08:00", "23:00");
        when(f.pitches.lockAllInIdOrder()).thenReturn(List.of(falcon, eagle));
        check(FR, BRANCH, "BC-18-11", "createBlock: pitchId == null -> every pitch locked and checked",
                "HOLIDAY whole facility", "returns All pitches HOLIDAY checked=2", () -> {
                    BlockResultDto r = create(req(null, BlockType.HOLIDAY, S, E, "National day", false));
                    verify(f.pitches).lockAllInIdOrder();
                    verify(f.bookings).findOverlapping(eq(3L), any(), any(), any());
                    verify(f.bookings).findOverlapping(eq(1L), any(), any(), any());
                    return r.block().pitchName() + " " + r.block().type() + " checked=2";
                });
    }

    @Test
    void bc12_unknownPitch() {
        check(FR, BRANCH, "BC-18-12", "createBlock: pitch not found -> NOT_FOUND", "pitch 99",
                "throws 404 NOT_FOUND", () -> create(req(99L, BlockType.MAINTENANCE, S, E, "Turf grooming", false)));
    }

    @Test
    void bc13_needsPermission() {
        check(FR, BRANCH, "BC-18-13", "createBlock: employee without MANAGE_SCHEDULE", "EMPLOYEE {VIEW_SCHEDULE}",
                "throws 403 FORBIDDEN", () -> f.schedule.createBlock(req(3L, BlockType.MAINTENANCE, S, E, "Turf grooming", false),
                        principal(Role.EMPLOYEE, Permission.VIEW_SCHEDULE)));
    }

    @Test
    void bc14_deleteUnknown() {
        check(FR, BRANCH, "BC-18-14", "deleteBlock: block not found", "block 99", "throws 404 NOT_FOUND", () -> {
            f.schedule.deleteBlock(99L, principal(Role.ADMIN));
            return "deleted";
        });
    }

    @Test
    void bc15_defaultListRange() {
        check(FR, BRANCH, "BC-18-15", "blocks: from/to null -> today-7 .. from+60", "from null, to null",
                "returns 2026-11-02T00:00 2027-01-02T00:00", () -> {
                    f.schedule.blocks(null, null);
                    ArgumentCaptor<LocalDateTime> from = ArgumentCaptor.forClass(LocalDateTime.class);
                    ArgumentCaptor<LocalDateTime> to = ArgumentCaptor.forClass(LocalDateTime.class);
                    verify(f.blocks).findInRange(from.capture(), to.capture());
                    return from.getValue() + " " + to.getValue();
                });
    }
}
