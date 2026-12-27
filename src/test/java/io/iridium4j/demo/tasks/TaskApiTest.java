package io.iridium4j.demo.tasks;

import io.iridium4j.demo.tasks.event.TaskChangedEvent;
import io.iridium4j.demo.tasks.model.AuditListResponse;
import io.iridium4j.demo.tasks.model.CreateTaskRequest;
import io.iridium4j.demo.tasks.model.Task;
import io.iridium4j.demo.tasks.model.TaskListResponse;
import io.iridium4j.demo.tasks.model.UpdateTaskRequest;
import io.iridium4j.demo.tasks.model.ValidationErrorResponse;
import io.iridium4j.event.test.EventRecorder;
import io.iridium4j.test.ApplicationTest;
import io.iridium4j.web.config.WebServerConfig;
import io.iridium4j.web.test.HttpTestClient;
import io.iridium4j.web.test.WebEnvironment;
import io.iridium4j.web.test.WebTest;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@ApplicationTest
@WebTest(WebEnvironment.RANDOM_PORT)
final class TaskApiTest {

  @Test
  void fullLiveHttpLifecycleEventsActuatorAndOpenApi(
      final WebServerConfig serverConfig,
      final HttpTestClient http,
      final EventRecorder events
  ) {
    assertTrue(serverConfig.port() > 0);
    assertTrue(serverConfig.baseUrl().startsWith("http://127.0.0.1:"));

    // 1. List seeded tasks + verify middleware headers
    final TaskListResponse initial = http.get("/api/tasks")
        .header("X-Request-Id", "test-req-1")
        .send()
        .expectOk()
        .expectHeader("X-Request-Id", "test-req-1")
        .expectHeaderPresent("X-Response-Time-Ms")
        .expectContentType("application/json")
        .bodyAs(TaskListResponse.class);
    assertEquals(3, initial.total());

    // 2. XML endpoint produces XML content type
    http.get("/api/tasks/xml")
        .send()
        .expectOk()
        .expectContentType("xml");

    // 3. Create task with HTML characters -> escaped and 201 Created
    final Task created = http.post("/api/tasks")
        .json(new CreateTaskRequest("Review <PR>", "Check middleware & events", "HIGH"))
        .send()
        .expectCreated()
        .expectHeader("Location", value -> value.startsWith("/api/tasks/"))
        .bodyAs(Task.class);
    assertEquals("Review &lt;PR&gt;", created.title());

    // 4. Invalid request body -> 400 Bad Request with structured ValidationErrorResponse
    final ValidationErrorResponse errBody = http.post("/api/tasks")
        .json(new CreateTaskRequest("", "", "INVALID"))
        .send()
        .expectBadRequest()
        .expectContentType("application/json")
        .bodyAs(ValidationErrorResponse.class);
    assertFalse(errBody.violations().isEmpty());

    // 5. Update task via PUT /api/tasks
    final Task updated = http.put("/api/tasks")
        .json(new UpdateTaskRequest(created.id(), "Reviewed PR", "All checks passed", "MEDIUM", false))
        .send()
        .expectOk()
        .bodyAs(Task.class);
    assertEquals("Reviewed PR", updated.title());

    // 6. Complete task via PATCH /api/tasks/{id}/complete
    final Task completed = http.patch("/api/tasks/" + created.id() + "/complete")
        .send()
        .expectOk()
        .bodyAs(Task.class);
    assertTrue(completed.completed());

    // 7. Delete task via DELETE /api/tasks/{id}
    http.delete("/api/tasks/" + created.id())
        .send()
        .expectNoContent()
        .expectBodyEmpty();

    // 8. Verify EventBus delivered all 4 audit events deterministically (no Thread.sleep!)
    final var recorded = events.await(TaskChangedEvent.class, 4, Duration.ofSeconds(5));
    assertEquals(4, recorded.size());

    final AuditListResponse audit = http.get("/api/audit")
        .send()
        .expectOk()
        .bodyAs(AuditListResponse.class);
    assertTrue(audit.total() >= 4, "Expected at least 4 audit events (CREATED, UPDATED, COMPLETED, DELETED)");

    // 9. Actuator health endpoint includes taskStore indicator
    http.get("/actuator/health")
        .send()
        .expectOk()
        .expectContentType("application/json")
        .expectBodyContains("UP");

    // 10. OpenAPI JSON spec includes /api/tasks
    http.get("/api-docs/openapi.json")
        .send()
        .expectOk()
        .expectContentType("application/json")
        .expectBodyContains("/api/tasks")
        .expectBodyContains("Task Manager API");
  }
}
