package com.fpms.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app")
public record AppProperties(Jwt jwt, Security security, Uploads uploads, Seed seed, ClockProps clock) {

    public record Jwt(String secret, long expirationMinutes) {
    }

    public record Security(int bcryptStrength, int maxFailedLogins, int lockoutMinutes) {
    }

    public record Uploads(String dir) {
    }

    public record Seed(boolean demoData, Boolean demoBookings) {
        public boolean bookingsEnabled() {
            return demoBookings == null || demoBookings;
        }
    }

    /** Optional fixed instant (ISO local date-time) used to pin "now" for deterministic tests and demos. */
    public record ClockProps(String fixed) {
    }
}
