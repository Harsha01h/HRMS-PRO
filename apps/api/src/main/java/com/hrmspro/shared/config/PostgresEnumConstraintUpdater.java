package com.hrmspro.shared.config;

import com.hrmspro.modules.dashboard.domain.ActivityEventType;
import com.hrmspro.modules.notification.domain.NotificationType;
import java.sql.Connection;
import java.util.Arrays;
import java.util.stream.Collectors;
import javax.sql.DataSource;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Keeps PostgreSQL enum CHECK constraints aligned with backend enum definitions when upgrading
 * existing databases with Hibernate ddl-auto=update.
 */
@Component
@Profile("!test")
@Order(0)
public class PostgresEnumConstraintUpdater implements ApplicationRunner {

    private final DataSource dataSource;
    private final JdbcTemplate jdbcTemplate;

    public PostgresEnumConstraintUpdater(DataSource dataSource, JdbcTemplate jdbcTemplate) {
        this.dataSource = dataSource;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        try (Connection conn = dataSource.getConnection()) {
            String productName = conn.getMetaData().getDatabaseProductName();
            if (productName == null || !productName.toLowerCase().contains("postgres")) {
                return;
            }
        }

        String activityValues = Arrays.stream(ActivityEventType.values())
            .map(e -> "'" + e.name() + "'")
            .collect(Collectors.joining(", "));
        jdbcTemplate.execute("ALTER TABLE activity_events DROP CONSTRAINT IF EXISTS activity_events_event_type_check");
        jdbcTemplate.execute(
            "ALTER TABLE activity_events ADD CONSTRAINT activity_events_event_type_check CHECK (event_type IN ("
                + activityValues
                + "))"
        );

        String notificationValues = Arrays.stream(NotificationType.values())
            .map(e -> "'" + e.name() + "'")
            .collect(Collectors.joining(", "));
        jdbcTemplate.execute("ALTER TABLE notifications DROP CONSTRAINT IF EXISTS notifications_notification_type_check");
        jdbcTemplate.execute(
            "ALTER TABLE notifications ADD CONSTRAINT notifications_notification_type_check CHECK (notification_type IN ("
                + notificationValues
                + "))"
        );
    }
}
