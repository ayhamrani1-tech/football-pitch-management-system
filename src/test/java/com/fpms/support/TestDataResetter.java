package com.fpms.support;

import com.fpms.config.DemoDataSeeder;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ScriptUtils;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

/** Restores the H2 test database to the seeded baseline (reference data + demo accounts and pitches). */
@Component
public class TestDataResetter {

    private static final List<String> TABLES = List.of(
            "audit_logs", "notifications", "payments", "bookings", "blocked_times", "pricing_rules",
            "pitch_images", "pitch_facilities", "pitches", "user_permissions", "customer_profiles", "users",
            "working_hours", "system_settings");

    private final JdbcTemplate jdbc;
    private final DataSource dataSource;
    private final DemoDataSeeder seeder;

    public TestDataResetter(JdbcTemplate jdbc, DataSource dataSource, DemoDataSeeder seeder) {
        this.jdbc = jdbc;
        this.dataSource = dataSource;
        this.seeder = seeder;
    }

    public synchronized void reset() {
        jdbc.execute("SET REFERENTIAL_INTEGRITY FALSE");
        try {
            TABLES.forEach(t -> jdbc.execute("TRUNCATE TABLE " + t + " RESTART IDENTITY"));
        } finally {
            jdbc.execute("SET REFERENTIAL_INTEGRITY TRUE");
        }
        try (Connection c = dataSource.getConnection()) {
            ScriptUtils.executeSqlScript(c, new ClassPathResource("db/migration/common/V2__reference_data.sql"));
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
        seeder.seed();
    }
}
