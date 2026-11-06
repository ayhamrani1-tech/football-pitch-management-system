package com.fpms.blackbox;

import com.fpms.support.ApiTestSupport;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static com.fpms.support.Evidence.Kind.BVA;
import static com.fpms.support.Evidence.Kind.EP;

@DisplayName("FR-01 User registration - black-box (EP & 2-BVA)")
class Fr01RegistrationBlackBoxTest extends ApiTestSupport {

    private static final String FR = "FR-01";

    private Map<String, Object> form(String name, String email, String phone, String password, String confirm) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("fullName", name);
        m.put("email", email);
        m.put("phone", phone);
        m.put("password", password);
        m.put("confirmPassword", confirm);
        return m;
    }

    private Res register(String name, String email, String phone, String password) {
        return post("/api/auth/register", null, form(name, email, phone, password, password));
    }

    // ---------------------------------------------------------------- equivalence partitions

    @Test
    void ep01_validRegistration() {
        bb(FR, EP, "EP-01-01", "Valid class: every field valid, email not registered",
                "name=Sami Odeh, email=sami@example.com, phone=0791234567, password=Passw0rd",
                "HTTP 201 - account created, token issued, role CUSTOMER",
                register("Sami Odeh", "sami@example.com", "0791234567", "Passw0rd"), 201, null);
    }

    @Test
    void ep02_duplicateEmail() {
        bb(FR, EP, "EP-01-02", "Invalid class: email already registered",
                "email=ahmad@example.com (existing account)", "HTTP 409 - EMAIL_IN_USE",
                register("Ahmad Two", "ahmad@example.com", "0791234567", "Passw0rd"), 409, "EMAIL_IN_USE");
    }

    @Test
    void ep03_invalidEmailFormat() {
        bb(FR, EP, "EP-01-03", "Invalid class: malformed email address",
                "email=sami.example.com", "HTTP 400 - VALIDATION_FAILED (email format)",
                register("Sami Odeh", "sami.example.com", "0791234567", "Passw0rd"), 400, "VALIDATION_FAILED");
    }

    @Test
    void ep04_passwordWithoutDigit() {
        bb(FR, EP, "EP-01-04", "Invalid class: password has no digit",
                "password=Password", "HTTP 400 - VALIDATION_FAILED (letter and digit required)",
                register("Sami Odeh", "sami@example.com", "0791234567", "Password"), 400, "VALIDATION_FAILED");
    }

    @Test
    void ep05_confirmationMismatch() {
        bb(FR, EP, "EP-01-05", "Invalid class: confirmation differs from password",
                "password=Passw0rd, confirmPassword=Passw0rd!", "HTTP 400 - VALIDATION_FAILED (confirmation)",
                post("/api/auth/register", null, form("Sami Odeh", "sami@example.com", "0791234567", "Passw0rd", "Passw0rd!")),
                400, "VALIDATION_FAILED");
    }

    @Test
    void ep06_nameWithDigits() {
        bb(FR, EP, "EP-01-06", "Invalid class: name contains digits",
                "name=Sami 99", "HTTP 400 - VALIDATION_FAILED (name characters)",
                register("Sami 99", "sami@example.com", "0791234567", "Passw0rd"), 400, "VALIDATION_FAILED");
    }

    @Test
    void ep07_phoneWithLetters() {
        bb(FR, EP, "EP-01-07", "Invalid class: phone contains letters",
                "phone=07ABC12345", "HTTP 400 - VALIDATION_FAILED (phone characters)",
                register("Sami Odeh", "sami@example.com", "07ABC12345", "Passw0rd"), 400, "VALIDATION_FAILED");
    }

    @Test
    void ep08_allFieldsEmpty() {
        bb(FR, EP, "EP-01-08", "Invalid class: all required fields empty",
                "name='', email='', phone='', password=''", "HTTP 400 - VALIDATION_FAILED (all fields)",
                register("", "", "", ""), 400, "VALIDATION_FAILED");
    }

    // ---------------------------------------------------------------- 2-value boundary analysis

    @Test
    void bva01_nameLength1() {
        bb(FR, BVA, "BVA-01-01", "Name length = 1 (min - 1)", "name=S",
                "HTTP 400 - VALIDATION_FAILED", register("S", "b1@example.com", "0791234567", "Passw0rd"), 400, "VALIDATION_FAILED");
    }

    @Test
    void bva02_nameLength2() {
        bb(FR, BVA, "BVA-01-02", "Name length = 2 (min)", "name=Sa",
                "HTTP 201 - account created", register("Sa", "b2@example.com", "0791234567", "Passw0rd"), 201, null);
    }

    @Test
    void bva03_nameLength100() {
        bb(FR, BVA, "BVA-01-03", "Name length = 100 (max)", "name='A'+99x'a' (100 chars)",
                "HTTP 201 - account created",
                register("A" + repeat('a', 99), "b3@example.com", "0791234567", "Passw0rd"), 201, null);
    }

    @Test
    void bva04_nameLength101() {
        bb(FR, BVA, "BVA-01-04", "Name length = 101 (max + 1)", "name='A'+100x'a' (101 chars)",
                "HTTP 400 - VALIDATION_FAILED",
                register("A" + repeat('a', 100), "b4@example.com", "0791234567", "Passw0rd"), 400, "VALIDATION_FAILED");
    }

    @Test
    void bva05_password7() {
        bb(FR, BVA, "BVA-01-05", "Password length = 7 (min - 1)", "password=Pass123",
                "HTTP 400 - VALIDATION_FAILED", register("Sami Odeh", "b5@example.com", "0791234567", "Pass123"), 400, "VALIDATION_FAILED");
    }

    @Test
    void bva06_password8() {
        bb(FR, BVA, "BVA-01-06", "Password length = 8 (min)", "password=Pass1234",
                "HTTP 201 - account created", register("Sami Odeh", "b6@example.com", "0791234567", "Pass1234"), 201, null);
    }

    @Test
    void bva07_password64() {
        bb(FR, BVA, "BVA-01-07", "Password length = 64 (max)", "password='P1'+62x'a' (64 chars)",
                "HTTP 201 - account created",
                register("Sami Odeh", "b7@example.com", "0791234567", "P1" + repeat('a', 62)), 201, null);
    }

    @Test
    void bva08_password65() {
        bb(FR, BVA, "BVA-01-08", "Password length = 65 (max + 1)", "password='P1'+63x'a' (65 chars)",
                "HTTP 400 - VALIDATION_FAILED",
                register("Sami Odeh", "b8@example.com", "0791234567", "P1" + repeat('a', 63)), 400, "VALIDATION_FAILED");
    }

    @Test
    void bva09_phone6Digits() {
        bb(FR, BVA, "BVA-01-09", "Phone digits = 6 (min - 1)", "phone=123456",
                "HTTP 400 - VALIDATION_FAILED", register("Sami Odeh", "b9@example.com", "123456", "Passw0rd"), 400, "VALIDATION_FAILED");
    }

    @Test
    void bva10_phone7Digits() {
        bb(FR, BVA, "BVA-01-10", "Phone digits = 7 (min)", "phone=1234567",
                "HTTP 201 - account created", register("Sami Odeh", "b10@example.com", "1234567", "Passw0rd"), 201, null);
    }

    @Test
    void bva11_phone15Digits() {
        bb(FR, BVA, "BVA-01-11", "Phone digits = 15 (max)", "phone=+962791234567890",
                "HTTP 201 - account created", register("Sami Odeh", "b11@example.com", "+962791234567890", "Passw0rd"), 201, null);
    }

    @Test
    void bva12_phone16Digits() {
        bb(FR, BVA, "BVA-01-12", "Phone digits = 16 (max + 1)", "phone=+9627912345678901",
                "HTTP 400 - VALIDATION_FAILED", register("Sami Odeh", "b12@example.com", "+9627912345678901", "Passw0rd"), 400, "VALIDATION_FAILED");
    }
}
