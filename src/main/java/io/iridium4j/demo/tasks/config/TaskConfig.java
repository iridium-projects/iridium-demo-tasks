package io.iridium4j.demo.tasks.config;

import io.iridium4j.config.ConfigurationProperties;
import io.iridium4j.config.Default;

/**
 * Application-level task manager settings bound from the {@code tasks} prefix.
 *
 * @param maxTasks maximum number of tasks allowed in the in-memory store
 * @param defaultPriority priority applied when a request omits one
 * @param seedSampleData whether initial sample tasks are populated at startup
 */
@ConfigurationProperties("tasks")
public record TaskConfig(
    @Default("100") int maxTasks,
    @Default("MEDIUM") String defaultPriority,
    @Default("true") boolean seedSampleData) {
}
