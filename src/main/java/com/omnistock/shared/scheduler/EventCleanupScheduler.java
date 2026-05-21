package com.omnistock.shared.scheduler;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.modulith.events.EventPublicationRegistry;
import org.springframework.modulith.events.Threshold;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Component
public class EventCleanupScheduler {

    private static final Logger log = LoggerFactory.getLogger(EventCleanupScheduler.class);

    private final EventPublicationRegistry eventPublicationRegistry;

    public EventCleanupScheduler(EventPublicationRegistry eventPublicationRegistry) {
        this.eventPublicationRegistry = eventPublicationRegistry;
    }

    @Scheduled(cron = "${event-cleanup.cron:0 0 2 * * *}")
    public void cleanupCompletedEvents() {
        log.info("Starting event publication cleanup");
        var threshold = Threshold.before(() -> Instant.now().minus(7, ChronoUnit.DAYS));
        int deleted = eventPublicationRegistry.deleteCompletedPublications(threshold);
        log.info("Event publication cleanup complete: {} events removed", deleted);
    }
}
