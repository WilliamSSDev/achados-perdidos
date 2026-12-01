package com.academic.lostandfound;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.Map;

import org.hibernate.SessionFactory;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.env.Environment;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.academic.lostandfound.config.SampleDataSeeder;
import com.academic.lostandfound.domain.repository.*;
import com.academic.lostandfound.presentation.controller.ItemController;
import jakarta.persistence.EntityManagerFactory;
import tools.jackson.databind.json.JsonMapper;

@ActiveProfiles("test")
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:auditperformance;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.properties.hibernate.generate_statistics=true",
        "logging.level.org.hibernate=ERROR",
        "logging.level.org.springframework=ERROR"
})
class AuditPerformanceProbeTest {
    @Autowired private UserRepository users;
    @Autowired private ItemRepository items;
    @Autowired private LocalRepository locals;
    @Autowired private PasswordEncoder encoder;
    @Autowired private Environment environment;
    @Autowired private PlatformTransactionManager transactionManager;
    @Autowired private EntityManagerFactory entityManagerFactory;

    @Test
    void measureFullFeedInIsolatedDatabase() throws Exception {
        assertTrue(environment.getProperty("spring.datasource.url").startsWith("jdbc:h2:mem:auditperformance"));
        new SampleDataSeeder(users, items, locals, encoder).run();
        var statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        statistics.clear();
        var controller = new ItemController(items, locals, users);
        var feed = new TransactionTemplate(transactionManager).execute(status -> controller.list());
        assertEquals(20, feed.size());
        String encoded = JsonMapper.builder().build().writeValueAsString(feed);
        var metrics = Map.of("items", feed.size(), "jsonBytes", encoded.getBytes(StandardCharsets.UTF_8).length,
                "sqlStatements", statistics.getPrepareStatementCount(), "users", 3, "locations", 6);
        Files.writeString(Path.of("target/audit/feed-metrics.json"),
                JsonMapper.builder().build().writerWithDefaultPrettyPrinter().writeValueAsString(metrics));
        System.out.println("AUDIT FEED METRICS: " + metrics);
    }
}
