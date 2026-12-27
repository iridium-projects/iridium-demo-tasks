package io.iridium4j.demo.tasks;

import io.iridium4j.actuator.health.Health;
import io.iridium4j.actuator.health.HealthStatus;
import io.iridium4j.demo.tasks.config.TaskConfig;
import io.iridium4j.demo.tasks.health.TaskStoreHealthIndicatorHandler;
import io.iridium4j.demo.tasks.model.CreateTaskRequest;
import io.iridium4j.demo.tasks.model.Task;
import io.iridium4j.demo.tasks.service.TaskService;
import io.iridium4j.validation.Validation;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static io.iridium4j.validation.test.ValidationAssertions.assertInvalid;
import static io.iridium4j.validation.test.ValidationAssertions.assertValid;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class TaskUnitTest {

  @Test
  void taskServiceCrudAndCapacity() {
    final TaskConfig config = new TaskConfig(2, "LOW", false);
    final TaskService service = new TaskService(config, null);

    final Task first = service.create(new CreateTaskRequest("Write docs", "Add examples", null))
        .orElseThrow();
    assertEquals("LOW", first.priority());
    assertFalse(first.completed());

    final Task second = service.create(new CreateTaskRequest("Ship release", "Tag v0.1", "HIGH"))
        .orElseThrow();
    assertEquals("HIGH", second.priority());

    // Capacity reached (maxTasks = 2)
    assertTrue(service.create(new CreateTaskRequest("Overflow", "", "LOW")).isEmpty());

    // Health indicator reports OUT_OF_SERVICE at capacity
    final Health fullHealth = new TaskStoreHealthIndicatorHandler(service).health();
    assertEquals(HealthStatus.OUT_OF_SERVICE, fullHealth.status());
    assertEquals(2, fullHealth.details().get("taskCount"));

    // Complete and filter
    final Task completed = service.complete(first.id()).orElseThrow();
    assertTrue(completed.completed());
    assertEquals(1, service.list(Optional.of(true), Optional.empty()).size());
    assertEquals(1, service.list(Optional.empty(), Optional.of("HIGH")).size());

    // Delete restores capacity
    assertTrue(service.delete(second.id()));
    assertFalse(service.delete(second.id()));
    assertEquals(HealthStatus.UP, new TaskStoreHealthIndicatorHandler(service).health().status());
  }

  @Test
  void validationEscapesHtmlAndRejectsInvalidRequests() {
    final CreateTaskRequest raw = new CreateTaskRequest("<b>Hello</b>", "A & B", "MEDIUM");
    final CreateTaskRequest escaped = Validation.escape(raw);
    assertEquals("&lt;b&gt;Hello&lt;/b&gt;", escaped.title());
    assertEquals("A &amp; B", escaped.description());
    assertValid(escaped);

    final CreateTaskRequest invalid = new CreateTaskRequest("x", "", "URGENT");
    assertInvalid(invalid).hasViolationCount(2);
  }
}
