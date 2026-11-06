package com.fpms.service;

import com.fpms.domain.Facility;
import com.fpms.domain.Pitch;
import com.fpms.domain.PitchImage;
import com.fpms.dto.PitchDtos.PitchFilter;
import com.fpms.dto.PitchDtos.PitchSummaryDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import static com.fpms.support.Evidence.Kind.BRANCH;
import static com.fpms.support.Evidence.Kind.STATEMENT;
import static com.fpms.support.WhiteBox.NOW;
import static com.fpms.support.WhiteBox.check;
import static com.fpms.support.WhiteBox.hours;
import static com.fpms.support.WhiteBox.pitch;
import static org.mockito.Mockito.when;

/** FR-04 Browse pitches - white-box tests of PitchService.browse and DtoMapper.pitchSummary. */
class Fr04BrowseWhiteBoxTest {

    private static final String FR = "FR-04";
    private static final LocalDate TOMORROW = NOW.toLocalDate().plusDays(1);

    private ServiceFixture f;
    private Pitch falcon;
    private Pitch royal;

    @BeforeEach
    void setUp() {
        f = new ServiceFixture();
        falcon = pitch(1, "25.00", "08:00", "23:00");
        falcon.setName("Falcon Arena");
        royal = pitch(2, "120.00", "08:00", "23:00");
        royal.setName("Royal Stadium");
        when(f.pitches.findByActiveTrueOrderByNameAsc()).thenReturn(List.of(falcon, royal));
    }

    private static PitchFilter filter(LocalDate date, String q, boolean onlyAvailable) {
        return new PitchFilter(q, date, null, null, null, null, null, null, onlyAvailable);
    }

    private static String names(List<PitchSummaryDto> list) {
        return list.stream().map(p -> p.name() + "(" + p.availableSlots() + ")").collect(Collectors.joining(", "));
    }

    // ------------------------------------------------------------------ statement coverage

    @Test
    void sc01_browseWithoutFilter() {
        check(FR, STATEMENT, "SC-04-01", "browse: default filter statements, every active pitch summarised", "filter = null",
                "returns Falcon Arena(null), Royal Stadium(null)", () -> names(f.pitchService.browse(null)));
    }

    @Test
    void sc02_browseWithDate() {
        check(FR, STATEMENT, "SC-04-02", "browse: date given -> availability + slot count statements", "date = 2026-11-10",
                "returns Falcon Arena(30), Royal Stadium(30)", () -> names(f.pitchService.browse(filter(TOMORROW, null, false))));
    }

    @Test
    void sc03_browseOnlyAvailableSkipsFullPitch() {
        when(f.hours.findByDayOfWeek(DayOfWeek.TUESDAY)).thenReturn(Optional.of(hours(DayOfWeek.TUESDAY, false, "08:00", "23:00")));
        check(FR, STATEMENT, "SC-04-03", "browse: onlyAvailable && !available -> 'continue' statement",
                "date = 2026-11-10 (facility closed), onlyAvailable = true", "returns 0 item(s)",
                () -> f.pitchService.browse(filter(TOMORROW, null, true)));
    }

    @Test
    void sc04_summaryWithImagesAndLongDescription() {
        falcon.getImages().add(new PitchImage(falcon, "/images/a.svg", "A", 0, NOW));
        falcon.setDescription("d".repeat(150));
        falcon.setFacilities(EnumSet.of(Facility.PARKING));
        check(FR, STATEMENT, "SC-04-04", "pitchSummary: cover image, truncated description and facilities statements",
                "1 image, description 150 chars, facilities {PARKING}", "returns /images/a.svg 140 [PARKING]", () -> {
                    PitchSummaryDto d = DtoMapper.pitchSummary(falcon, null, null);
                    return d.coverImage() + " " + d.shortDescription().length() + " " + d.facilities();
                });
    }

    // ------------------------------------------------------------------ branch coverage

    @Test
    void bc01_filterNull() {
        check(FR, BRANCH, "BC-04-01", "browse: filter == null -> TRUE (default filter)", "filter = null",
                "returns 2 item(s)", () -> f.pitchService.browse(null));
    }

    @Test
    void bc02_filterExcludesPitch() {
        check(FR, BRANCH, "BC-04-02", "browse: matchesFilter -> FALSE ('continue')", "q = 'royal'",
                "returns Royal Stadium(null)", () -> names(f.pitchService.browse(filter(null, "royal", false))));
    }

    @Test
    void bc03_noDateNoSlotCount() {
        check(FR, BRANCH, "BC-04-03", "browse: date == null -> slots null, available = TRUE", "date = null, onlyAvailable = true",
                "returns 2 item(s)", () -> f.pitchService.browse(filter(null, null, true)));
    }

    @Test
    void bc04_dateWithFreeSlots() {
        check(FR, BRANCH, "BC-04-04", "browse: date set, startTime == null, slots > 0 -> available, onlyAvailable keeps pitch",
                "date = 2026-11-10, onlyAvailable = true", "returns Falcon Arena(30), Royal Stadium(30)",
                () -> names(f.pitchService.browse(filter(TOMORROW, null, true))));
    }

    @Test
    void bc05_dateWithoutFreeSlotsKeptWhenNotFiltering() {
        when(f.hours.findByDayOfWeek(DayOfWeek.TUESDAY)).thenReturn(Optional.of(hours(DayOfWeek.TUESDAY, false, "08:00", "23:00")));
        check(FR, BRANCH, "BC-04-05", "browse: available FALSE but onlyAvailable FALSE -> pitch still listed",
                "date = 2026-11-10 (closed), onlyAvailable = false", "returns Falcon Arena(0), Royal Stadium(0)",
                () -> names(f.pitchService.browse(filter(TOMORROW, null, false))));
    }

    @Test
    void bc06_summaryPlaceholderAndShortText() {
        check(FR, BRANCH, "BC-04-06", "pitchSummary: images empty -> placeholder; description <= 140; facilities empty",
                "no images, short description, no facilities",
                "returns /images/pitch-placeholder.svg|Test pitch number 1 with floodlights|[]", () -> {
                    PitchSummaryDto d = DtoMapper.pitchSummary(falcon, null, null);
                    return d.coverImage() + "|" + d.shortDescription() + "|" + d.facilities();
                });
    }

    @Test
    void bc07_descriptionExactly140() {
        falcon.setDescription("d".repeat(140));
        check(FR, BRANCH, "BC-04-07", "pitchSummary: description length > 140 -> FALSE at the boundary", "description 140 chars",
                "returns 140 truncated=false", () -> {
                    String s = DtoMapper.pitchSummary(falcon, null, null).shortDescription();
                    return s.length() + " truncated=" + s.endsWith("...");
                });
    }
}
