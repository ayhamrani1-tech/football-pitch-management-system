package com.fpms.service;

import com.fpms.config.AppProperties;
import com.fpms.domain.Facility;
import com.fpms.domain.Pitch;
import com.fpms.domain.PitchImage;
import com.fpms.domain.PitchSize;
import com.fpms.domain.Role;
import com.fpms.domain.SurfaceType;
import com.fpms.dto.PitchDtos.PitchDetailDto;
import com.fpms.dto.PitchDtos.PitchRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalTime;
import java.util.Optional;
import java.util.Set;

import static com.fpms.support.Evidence.Kind.BRANCH;
import static com.fpms.support.Evidence.Kind.STATEMENT;
import static com.fpms.support.WhiteBox.NOW;
import static com.fpms.support.WhiteBox.check;
import static com.fpms.support.WhiteBox.pitch;
import static com.fpms.support.WhiteBox.principal;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** FR-15 Manage pitches - white-box tests of PitchService administration and ImageStorageService. */
class Fr15ManagePitchesWhiteBoxTest {

    private static final String FR = "FR-15";
    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 13, 10, 26, 10, 0, 0, 0, 13};
    private static final byte[] JPG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 0, 0, 0, 0, 0, 0, 0};
    private static final byte[] WEBP = {'R', 'I', 'F', 'F', 0, 0, 0, 0, 'W', 'E', 'B', 'P'};

    @TempDir
    Path uploads;

    private ServiceFixture f;
    private Pitch falcon;
    private ImageStorageService storage;

    @BeforeEach
    void setUp() {
        f = new ServiceFixture();
        falcon = pitch(1, "25.00", "08:00", "23:00");
        when(f.pitches.findById(1L)).thenReturn(Optional.of(falcon));
        when(f.pitches.findByIdForUpdate(1L)).thenReturn(Optional.of(falcon));
        Pitch[] created = new Pitch[1];
        when(f.pitches.save(any(Pitch.class))).thenAnswer(i -> {
            created[0] = i.getArgument(0);
            created[0].setId(10L);
            return created[0];
        });
        when(f.pitches.findById(10L)).thenAnswer(i -> Optional.ofNullable(created[0]));
        storage = new ImageStorageService(new AppProperties(null, null, new AppProperties.Uploads(uploads.toString()), null, null));
    }

    private static PitchRequest req(String name, PitchSize size, Integer capacity, String price, String open, String close) {
        return new PitchRequest(name, "A floodlit test pitch with turf", "South Garden", size, SurfaceType.ARTIFICIAL_TURF,
                capacity, price == null ? null : new BigDecimal(price), open == null ? null : LocalTime.parse(open),
                close == null ? null : LocalTime.parse(close), Set.of(Facility.PARKING), null);
    }

    private static PitchRequest valid() {
        return req("Cedar Court", PitchSize.FIVE_A_SIDE, 12, "35.00", "08:00", "22:00");
    }

    private String store(String type, byte[] content) {
        return storage.store(new MockMultipartFile("file", "a", type, content));
    }

    // ------------------------------------------------------------------ statement coverage

    @Test
    void sc01_validForm() {
        check(FR, STATEMENT, "SC-15-01", "validate: all checks pass, empty error map", "Cedar Court, 5-a-side, 12, 35.00, 08:00-22:00",
                "returns no errors", () -> PitchService.validate(valid()));
    }

    @Test
    void sc02_nullForm() {
        check(FR, STATEMENT, "SC-15-02", "validate: req == null statement", "null", "returns errors [request]",
                () -> PitchService.validate(null));
    }

    @Test
    void sc03_createPitch() {
        check(FR, STATEMENT, "SC-15-03", "create: success statements (apply, save, audit, details)", "valid form",
                "returns 10 Cedar Court 35.00 active=true [PARKING]", () -> {
                    PitchDetailDto d = f.pitchService.create(valid(), principal(Role.ADMIN));
                    return d.id() + " " + d.name() + " " + d.hourlyPrice() + " active=" + d.active() + " " + d.facilities();
                });
    }

    @Test
    void sc04_updatePitch() {
        check(FR, STATEMENT, "SC-15-04", "update: success statements", "pitch 1 -> 'Falcon Arena II', 30.00",
                "returns Falcon Arena II 30.00", () -> {
                    PitchDetailDto d = f.pitchService.update(1L, req("Falcon Arena II", PitchSize.FIVE_A_SIDE, 12, "30", "08:00",
                            "23:00"), principal(Role.ADMIN));
                    return d.name() + " " + d.hourlyPrice();
                });
    }

    @Test
    void sc05_setActive() {
        check(FR, STATEMENT, "SC-15-05", "setActive: deactivate statements", "pitch 1, active=false", "returns active=false",
                () -> "active=" + f.pitchService.setActive(1L, false, principal(Role.ADMIN)).active());
    }

    @Test
    void sc06_deletePitch() {
        falcon.getImages().add(new PitchImage(falcon, "/uploads/pitch-x.png", null, 0, NOW));
        check(FR, STATEMENT, "SC-15-06", "delete: no bookings -> local images removed and pitch deleted", "pitch 1 with 1 uploaded image",
                "returns deleted", () -> {
                    f.pitchService.delete(1L, principal(Role.ADMIN));
                    verify(f.images).deleteIfLocal("/uploads/pitch-x.png");
                    verify(f.pitches).delete(falcon);
                    return "deleted";
                });
    }

    @Test
    void sc07_addImage() {
        when(f.images.store(any())).thenReturn("/uploads/pitch-new.png");
        check(FR, STATEMENT, "SC-15-07", "addImage: stored, appended, saved", "PNG upload, caption ' Goal end '",
                "returns /uploads/pitch-new.png Goal end", () -> {
                    var d = f.pitchService.addImage(1L, new MockMultipartFile("file", "a.png", "image/png", PNG), " Goal end ",
                            principal(Role.ADMIN));
                    return d.url() + " " + d.caption();
                });
    }

    @Test
    void sc08_deleteImage() {
        PitchImage img = new PitchImage(falcon, "/uploads/pitch-y.png", null, 0, NOW);
        img.setId(5L);
        falcon.getImages().add(img);
        check(FR, STATEMENT, "SC-15-08", "deleteImage: removed from pitch and storage", "pitch 1, image 5",
                "returns images=0", () -> {
                    f.pitchService.deleteImage(1L, 5L, principal(Role.ADMIN));
                    verify(f.images).deleteIfLocal("/uploads/pitch-y.png");
                    return "images=" + falcon.getImages().size();
                });
    }

    @Test
    void sc09_storePng() throws Exception {
        check(FR, STATEMENT, "SC-15-09", "ImageStorageService.store: all statements for a valid PNG", "image/png, PNG signature",
                "returns /uploads/pitch-<uuid>.png exists=true", () -> {
                    String url = store("image/png", PNG);
                    boolean exists = Files.exists(uploads.resolve(url.substring("/uploads/".length())));
                    return url.replaceAll("pitch-[0-9a-f-]{36}", "pitch-<uuid>") + " exists=" + exists;
                });
    }

    // ------------------------------------------------------------------ branch coverage

    @Test
    void bc01_textLengths() {
        check(FR, BRANCH, "BC-15-01", "checkLength: value null / too short / too long", "name null, description 'short', location 201 chars",
                "returns errors [description, location, name]", () -> PitchService.validate(new PitchRequest(null, "short",
                        "l".repeat(201), PitchSize.FIVE_A_SIDE, SurfaceType.ARTIFICIAL_TURF, 12, new BigDecimal("35"),
                        LocalTime.of(8, 0), LocalTime.of(22, 0), null, null)));
    }

    @Test
    void bc02_sizeSurfaceCapacityNull() {
        check(FR, BRANCH, "BC-15-02", "validate: size null, surface null, capacity null", "size/surface/capacity null",
                "returns errors [capacity, size, surface]", () -> PitchService.validate(new PitchRequest("Cedar Court",
                        "A floodlit test pitch", "South Garden", null, null, null, new BigDecimal("35"), LocalTime.of(8, 0),
                        LocalTime.of(22, 0), null, null)));
    }

    @Test
    void bc03_capacityBelowSizeMinimum() {
        check(FR, BRANCH, "BC-15-03", "validate: capacity < size minimum -> TRUE", "7-a-side, capacity 13 (min 14)",
                "returns errors [capacity]", () -> PitchService.validate(req("Cedar Court", PitchSize.SEVEN_A_SIDE, 13, "35", "08:00", "22:00")));
    }

    @Test
    void bc04_capacityAboveMaximum() {
        check(FR, BRANCH, "BC-15-04", "validate: capacity > 30 -> TRUE", "capacity 31",
                "returns errors [capacity]", () -> PitchService.validate(req("Cedar Court", PitchSize.FIVE_A_SIDE, 31, "35", "08:00", "22:00")));
    }

    @Test
    void bc05_capacityWithoutSize() {
        check(FR, BRANCH, "BC-15-05", "validate: capacity set but size null -> range check skipped", "size null, capacity 99",
                "returns errors [size]", () -> PitchService.validate(req("Cedar Court", null, 99, "35", "08:00", "22:00")));
    }

    @Test
    void bc06_priceMissing() {
        check(FR, BRANCH, "BC-15-06", "validate: hourlyPrice == null -> TRUE", "price null",
                "returns errors [hourlyPrice]", () -> PitchService.validate(req("Cedar Court", PitchSize.FIVE_A_SIDE, 12, null, "08:00", "22:00")));
    }

    @Test
    void bc07_priceBelowMin() {
        check(FR, BRANCH, "BC-15-07", "validate: price < 10.00 -> TRUE", "9.99", "returns errors [hourlyPrice]",
                () -> PitchService.validate(req("Cedar Court", PitchSize.FIVE_A_SIDE, 12, "9.99", "08:00", "22:00")));
    }

    @Test
    void bc08_priceAboveMax() {
        check(FR, BRANCH, "BC-15-08", "validate: price > 1000.00 -> TRUE", "1000.01", "returns errors [hourlyPrice]",
                () -> PitchService.validate(req("Cedar Court", PitchSize.FIVE_A_SIDE, 12, "1000.01", "08:00", "22:00")));
    }

    @Test
    void bc09_priceTooPrecise() {
        check(FR, BRANCH, "BC-15-09", "validate: more than 2 decimals -> TRUE", "35.125", "returns errors [hourlyPrice]",
                () -> PitchService.validate(req("Cedar Court", PitchSize.FIVE_A_SIDE, 12, "35.125", "08:00", "22:00")));
    }

    @Test
    void bc10_timesMissing() {
        check(FR, BRANCH, "BC-15-10", "validate: openTime/closeTime null -> TRUE", "open null", "returns errors [openTime]",
                () -> PitchService.validate(req("Cedar Court", PitchSize.FIVE_A_SIDE, 12, "35", null, "22:00")));
    }

    @Test
    void bc11_timesNotAligned() {
        check(FR, BRANCH, "BC-15-11", "validate: time not on the hour/half hour -> TRUE", "open 08:15", "returns errors [openTime]",
                () -> PitchService.validate(req("Cedar Court", PitchSize.FIVE_A_SIDE, 12, "35", "08:15", "22:00")));
    }

    @Test
    void bc12_closeBeforeOpen() {
        check(FR, BRANCH, "BC-15-12", "validate: close not after open -> TRUE", "22:00-08:00", "returns errors [closeTime]",
                () -> PitchService.validate(req("Cedar Court", PitchSize.FIVE_A_SIDE, 12, "35", "22:00", "08:00")));
    }

    @Test
    void bc13_openLessThanHour() {
        check(FR, BRANCH, "BC-15-13", "validate: open < 60 minutes -> TRUE", "08:00-08:30", "returns errors [closeTime]",
                () -> PitchService.validate(req("Cedar Court", PitchSize.FIVE_A_SIDE, 12, "35", "08:00", "08:30")));
    }

    @Test
    void bc14_duplicateNameOnCreate() {
        when(f.pitches.existsByNameIgnoreCase("Cedar Court")).thenReturn(true);
        check(FR, BRANCH, "BC-15-14", "create: existsByNameIgnoreCase -> TRUE", "name of an existing pitch",
                "throws 400 VALIDATION_FAILED [name]", () -> f.pitchService.create(valid(), principal(Role.ADMIN)));
    }

    @Test
    void bc15_duplicateNameOnUpdate() {
        when(f.pitches.existsByNameIgnoreCaseAndIdNot(eq("Cedar Court"), eq(1L))).thenReturn(true);
        check(FR, BRANCH, "BC-15-15", "update: existsByNameIgnoreCaseAndIdNot -> TRUE", "pitch 1 renamed to another pitch's name",
                "throws 400 VALIDATION_FAILED [name]", () -> f.pitchService.update(1L, valid(), principal(Role.ADMIN)));
    }

    @Test
    void bc16_updateUnknownPitch() {
        check(FR, BRANCH, "BC-15-16", "update: pitch not found", "pitch 99", "throws 404 NOT_FOUND",
                () -> f.pitchService.update(99L, valid(), principal(Role.ADMIN)));
    }

    @Test
    void bc17_explicitActiveAndNoFacilities() {
        PitchRequest r = new PitchRequest("Cedar Court", "A floodlit test pitch", "South Garden", PitchSize.FIVE_A_SIDE,
                SurfaceType.ARTIFICIAL_TURF, 12, new BigDecimal("35"), LocalTime.of(8, 0), LocalTime.of(22, 0), null, false);
        check(FR, BRANCH, "BC-15-17", "apply: facilities == null -> empty; active != null -> applied", "facilities null, active false",
                "returns active=false facilities=[]", () -> {
                    PitchDetailDto d = f.pitchService.create(r, principal(Role.ADMIN));
                    return "active=" + d.active() + " facilities=" + d.facilities();
                });
    }

    @Test
    void bc18_deleteWithUpcomingBookings() {
        when(f.bookings.existsByPitchIdAndStatusInAndEndTimeAfter(eq(1L), any(), any())).thenReturn(true);
        check(FR, BRANCH, "BC-15-18", "delete: upcoming bookings exist -> TRUE", "pitch 1 with an upcoming booking",
                "throws 409 PITCH_HAS_UPCOMING_BOOKINGS", () -> {
                    f.pitchService.delete(1L, principal(Role.ADMIN));
                    return "deleted";
                });
    }

    @Test
    void bc19_deleteWithHistory() {
        when(f.bookings.existsByPitchId(1L)).thenReturn(true);
        check(FR, BRANCH, "BC-15-19", "delete: booking history exists -> TRUE", "pitch 1 with past bookings only",
                "throws 409 PITCH_HAS_HISTORY", () -> {
                    f.pitchService.delete(1L, principal(Role.ADMIN));
                    return "deleted";
                });
    }

    @Test
    void bc20_tooManyImages() {
        for (int i = 0; i < PitchService.MAX_IMAGES; i++) {
            falcon.getImages().add(new PitchImage(falcon, "/images/" + i + ".svg", null, i, NOW));
        }
        check(FR, BRANCH, "BC-15-20", "addImage: images >= 8 -> TRUE", "pitch with 8 images",
                "throws 422 TOO_MANY_IMAGES", () -> f.pitchService.addImage(1L, null, null, principal(Role.ADMIN)));
    }

    @Test
    void bc21_captionTooLong() {
        check(FR, BRANCH, "BC-15-21", "addImage: caption > 150 -> TRUE", "caption 151 chars",
                "throws 400 VALIDATION_FAILED [caption]", () -> f.pitchService.addImage(1L, null, "c".repeat(151), principal(Role.ADMIN)));
    }

    @Test
    void bc22_blankCaptionStoredAsNull() {
        when(f.images.store(any())).thenReturn("/uploads/pitch-z.png");
        check(FR, BRANCH, "BC-15-22", "addImage: caption blank -> null", "caption '  '", "returns caption=null",
                () -> "caption=" + f.pitchService.addImage(1L, null, "  ", principal(Role.ADMIN)).caption());
    }

    @Test
    void bc23_deleteUnknownImage() {
        check(FR, BRANCH, "BC-15-23", "deleteImage: image id not on pitch -> NOT_FOUND", "pitch 1, image 77",
                "throws 404 NOT_FOUND", () -> {
                    f.pitchService.deleteImage(1L, 77L, principal(Role.ADMIN));
                    return "deleted";
                });
    }

    @Test
    void bc24_storeMissingFile() {
        check(FR, BRANCH, "BC-15-24", "store: file null / empty -> FILE_REQUIRED", "null and 0-byte file",
                "returns FILE_REQUIRED|FILE_REQUIRED", () -> code(() -> storage.store(null)) + "|" + code(() -> store("image/png", new byte[0])));
    }

    @Test
    void bc25_storeTooLarge() {
        check(FR, BRANCH, "BC-15-25", "store: size > 5 MB -> FILE_TOO_LARGE", "5 MB + 1 byte",
                "throws 400 FILE_TOO_LARGE", () -> store("image/png", new byte[(int) ImageStorageService.MAX_BYTES + 1]));
    }

    @Test
    void bc26_storeUnsupportedType() {
        check(FR, BRANCH, "BC-15-26", "store: content type not allowed / null -> UNSUPPORTED_FILE_TYPE", "image/gif and null type",
                "returns UNSUPPORTED_FILE_TYPE|UNSUPPORTED_FILE_TYPE",
                () -> code(() -> store("image/gif", PNG)) + "|" + code(() -> store(null, PNG)));
    }

    @Test
    void bc27_storeSignatureMismatch() {
        check(FR, BRANCH, "BC-15-27", "store: signature does not match declared type", "image/png with JPEG bytes",
                "throws 400 UNSUPPORTED_FILE_TYPE", () -> store("image/png", JPG));
    }

    @Test
    void bc28_storeJpegAndWebp() {
        check(FR, BRANCH, "BC-15-28", "store / matchesSignature: .jpg and .webp branches TRUE", "image/jpeg JPEG bytes, image/webp RIFF/WEBP",
                "returns .jpg|.webp", () -> extension(store("IMAGE/JPEG", JPG)) + "|" + extension(store("image/webp", WEBP)));
    }

    @Test
    void bc29_signatureEdgeCases() {
        check(FR, BRANCH, "BC-15-29", "matchesSignature: header < 4 bytes / short webp / unknown extension -> false",
                "2-byte header, 8-byte RIFF, '.gif'", "returns false|false|false",
                () -> ImageStorageService.matchesSignature(new byte[]{1, 2}, ".png") + "|"
                        + ImageStorageService.matchesSignature(new byte[]{'R', 'I', 'F', 'F', 0, 0, 0, 0}, ".webp") + "|"
                        + ImageStorageService.matchesSignature(PNG, ".gif"));
    }

    @Test
    void bc30_deleteIfLocal() throws Exception {
        Path file = Files.writeString(uploads.resolve("pitch-old.png"), "x");
        check(FR, BRANCH, "BC-15-30", "deleteIfLocal: null / external URL / path traversal ignored; local file deleted",
                "null, '/images/a.svg', '/uploads/../secret.txt', '/uploads/pitch-old.png'", "returns exists=false", () -> {
                    storage.deleteIfLocal(null);
                    storage.deleteIfLocal("/images/a.svg");
                    storage.deleteIfLocal("/uploads/../secret.txt");
                    storage.deleteIfLocal("/uploads/pitch-old.png");
                    return "exists=" + Files.exists(file);
                });
    }

    @Test
    void bc31_defaultUploadDirectory() {
        check(FR, BRANCH, "BC-15-31", "ImageStorageService constructor: uploads config absent -> ./data/uploads", "uploads = null",
                "returns true", () -> new ImageStorageService(new AppProperties(null, null, null, null, null)).getRoot()
                        .endsWith(Path.of("data", "uploads")));
    }

    private static String code(com.fpms.support.WhiteBox.Action a) {
        return com.fpms.support.WhiteBox.outcome(a).replaceAll("^throws \\d+ ", "");
    }

    private static String extension(String url) {
        return url.substring(url.lastIndexOf('.'));
    }
}
