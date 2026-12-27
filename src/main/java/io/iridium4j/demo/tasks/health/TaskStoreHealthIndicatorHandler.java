package io.iridium4j.demo.tasks.health;

import io.iridium4j.actuator.health.Health;
import io.iridium4j.actuator.health.HealthIndicator;
import io.iridium4j.actuator.health.HealthIndicatorHandler;
import io.iridium4j.core.component.Inject;
import io.iridium4j.demo.tasks.service.TaskService;

/**
 * Actuator health indicator reporting in-memory task store capacity and utilization.
 */
@HealthIndicator
public final class TaskStoreHealthIndicatorHandler implements HealthIndicatorHandler {

  private final TaskService tasks;

  /**
   * Creates the health indicator.
   *
   * @param tasks the task service to inspect
   */
  @Inject
  public TaskStoreHealthIndicatorHandler(final TaskService tasks) {
    this.tasks = tasks;
  }

  @Override
  public Health health() {
    final int count = this.tasks.count();
    final int max = this.tasks.maxTasks();
    final int utilization = max > 0 ? (int) Math.round((count * 100.0) / max) : 100;

    final Health base = count >= max ? Health.outOfService() : Health.up();
    return base
        .withDetail("taskCount", count)
        .withDetail("maxTasks", max)
        .withDetail("utilizationPercent", utilization);
  }
}
