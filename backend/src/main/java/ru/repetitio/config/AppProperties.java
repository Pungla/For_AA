package ru.repetitio.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;
import java.util.List;

@ConfigurationProperties(prefix = "app")
public record AppProperties(Jwt jwt, Cors cors, Push push, Study study, Reminders reminders,
                            List<String> adminEmails) {

    public record Jwt(String secret, Duration lifetime) {
    }

    public record Cors(List<String> allowedOrigins) {
    }

    public record Push(String publicKey, String privateKey, String subject) {
    }

    public record Study(Duration learnAhead) {
    }

    public record Reminders(boolean enabled, String cron, Duration minGap, Duration dailyWindow) {
    }
}
