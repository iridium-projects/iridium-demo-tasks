package cc.asylum.iridium.demo.tasks.config;

import cc.asylum.iridium.config.ConfigurationProperties;
import cc.asylum.iridium.config.Default;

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
