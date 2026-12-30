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

/** Restores an isolated test database to the seeded baseline. */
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
        try (Connection c = dataSource.getConnection()) {
            String url = c.getMetaData().getURL();
            if (url.equals("jdbc:h2:mem:fpms_test") || url.startsWith("jdbc:h2:mem:fpms_test;")) {
                jdbc.execute("SET REFERENTIAL_INTEGRITY FALSE");
                try {
                    TABLES.forEach(t -> jdbc.execute("TRUNCATE TABLE " + t + " RESTART IDENTITY"));
                } finally {
                    jdbc.execute("SET REFERENTIAL_INTEGRITY TRUE");
                }
            } else if (Boolean.getBoolean("fpms.test.postgresql") && isIsolatedPostgres(c, url)) {
                String schema = c.getSchema();
                List<String> qualified = TABLES.stream().map(table -> schema + "." + table).toList();
                jdbc.execute("TRUNCATE TABLE " + String.join(", ", qualified) + " RESTART IDENTITY");
            } else {
                throw new IllegalStateException("Fixture reset requires the in-memory test database or an isolated PostgreSQL test schema");
            }
            ScriptUtils.executeSqlScript(c, new ClassPathResource("db/migration/common/V2__reference_data.sql"));
        } catch (SQLException e) {
            throw new IllegalStateException("Could not reset the test fixtures", e);
        }
        seeder.seed();
    }

    private static boolean isIsolatedPostgres(Connection connection, String url) throws SQLException {
        String schema = connection.getSchema();
        return "fpms_verification".equals(connection.getCatalog())
                && url.startsWith("jdbc:postgresql://127.0.0.1:55432/fpms_verification?")
                && schema != null && schema.matches("fpms_test_[a-f0-9]{12}");
    }
}
