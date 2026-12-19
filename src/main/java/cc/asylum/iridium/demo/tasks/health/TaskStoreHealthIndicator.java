package cc.asylum.iridium.demo.tasks.health;

import cc.asylum.iridium.actuator.health.Health;
import cc.asylum.iridium.actuator.health.HealthIndicator;
import cc.asylum.iridium.core.component.Component;
import cc.asylum.iridium.demo.tasks.service.TaskService;

/**
 * Actuator health indicator reporting in-memory task store capacity and utilization.
 */
@Component
public final class TaskStoreHealthIndicator implements HealthIndicator {

  private final TaskService tasks;

  /**
   * Creates the health indicator.
   *
   * @param tasks the task service to inspect
   */
  public TaskStoreHealthIndicator(final TaskService tasks) {
    this.tasks = tasks;
  }

  @Override
  public Health health() {
    final int count = tasks.count();
    final int max = tasks.maxTasks();
    final int utilization = max > 0 ? (int) Math.round((count * 100.0) / max) : 100;

    final Health base = count >= max ? Health.outOfService() : Health.up();
    return base
        .withDetail("taskCount", count)
        .withDetail("maxTasks", max)
        .withDetail("utilizationPercent", utilization);
  }
}
