package cc.asylum.iridium.demo.tasks;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import cc.asylum.iridium.actuator.health.Health;
import cc.asylum.iridium.actuator.health.HealthStatus;
import cc.asylum.iridium.core.bean.BeanPool;
import cc.asylum.iridium.demo.tasks.config.TaskConfig;
import cc.asylum.iridium.demo.tasks.health.TaskStoreHealthIndicator;
import cc.asylum.iridium.demo.tasks.model.AuditListResponse;
import cc.asylum.iridium.demo.tasks.model.CreateTaskRequest;
import cc.asylum.iridium.demo.tasks.model.Task;
import cc.asylum.iridium.demo.tasks.model.TaskListResponse;
import cc.asylum.iridium.demo.tasks.model.ValidationErrorResponse;
import cc.asylum.iridium.demo.tasks.service.TaskService;
import cc.asylum.iridium.serialization.Serializers;
import cc.asylum.iridium.validation.ConstraintViolation;
import cc.asylum.iridium.validation.Validation;
import cc.asylum.iridium.web.response.Response;
import cc.asylum.iridium.web.response.ResponseType;
import cc.asylum.iridium.web.router.Request;
import cc.asylum.iridium.web.router.Router;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

final class TaskApiTest {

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
    final Health fullHealth = new TaskStoreHealthIndicator(service).health();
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
    assertEquals(HealthStatus.UP, new TaskStoreHealthIndicator(service).health().status());
  }

  @Test
  void validationEscapesHtmlAndRejectsInvalidRequests() {
    final CreateTaskRequest raw = new CreateTaskRequest("<b>Hello</b>", "A & B", "MEDIUM");
    final CreateTaskRequest escaped = Validation.escape(raw);
    assertEquals("&lt;b&gt;Hello&lt;/b&gt;", escaped.title());
    assertEquals("A &amp; B", escaped.description());
    assertTrue(Validation.validate(escaped).isOk());

    final CreateTaskRequest invalid = new CreateTaskRequest("x", "", "URGENT");
    final var result = Validation.validate(invalid);
    assertTrue(result.isErr());
    final List<ConstraintViolation> violations = result.unwrapErr();
    assertEquals(2, violations.size());
  }

  @Test
  void fullRouterLifecycleEventsActuatorAndOpenApi() throws Exception {
    BeanPool.initialize();
    final Router router = Router.load();

    // 1. List seeded tasks + verify middleware headers
    final Response<?> listResp = router.dispatch(
        req("GET", "/api/tasks", Map.of("X-Request-Id", List.of("test-req-1")), null));
    assertEquals(200, listResp.status());
    assertEquals("test-req-1", listResp.headers().get("X-Request-Id"));
    assertNotNull(listResp.headers().get("X-Response-Time-Ms"));
    final TaskListResponse initial = assertInstanceOf(TaskListResponse.class, listResp.body());
    assertEquals(3, initial.total());

    // 2. XML endpoint produces ResponseType.XML
    final Response<?> xmlResp = router.dispatch(req("GET", "/api/tasks/xml", null));
    assertEquals(200, xmlResp.status());
    assertEquals(ResponseType.XML, xmlResp.responseType());

    // 3. Create task with HTML characters -> escaped and 201 Created
    final byte[] createBody = """
        {"title":"Review <PR>","description":"Check middleware & events","priority":"HIGH"}
        """.getBytes(StandardCharsets.UTF_8);
    final Response<?> createResp = router.dispatch(req("POST", "/api/tasks", createBody));
    assertEquals(201, createResp.status());
    final Task created = assertInstanceOf(Task.class, createResp.body());
    assertEquals("Review &lt;PR&gt;", created.title());
    assertEquals("/api/tasks/" + created.id(), createResp.headers().get("Location"));

    // 4. Invalid request body -> 400 Bad Request with structured ValidationErrorResponse
    final byte[] invalidBody = """
        {"title":"","description":"","priority":"INVALID"}
        """.getBytes(StandardCharsets.UTF_8);
    final Response<?> badResp = router.dispatch(req("POST", "/api/tasks", invalidBody));
    assertEquals(400, badResp.status());
    final ValidationErrorResponse errBody =
        assertInstanceOf(ValidationErrorResponse.class, badResp.body());
    assertFalse(errBody.violations().isEmpty());
    assertTrue(Serializers.json().serialize(errBody).isOk());

    // 5. Update task via PUT /api/tasks
    final byte[] updateBody = ("""
        {"id":%d,"title":"Reviewed PR","description":"All checks passed","priority":"MEDIUM","completed":false}
        """.formatted(created.id())).getBytes(StandardCharsets.UTF_8);
    final Response<?> updateResp = router.dispatch(req("PUT", "/api/tasks", updateBody));
    assertEquals(200, updateResp.status());
    final Task updated = assertInstanceOf(Task.class, updateResp.body());
    assertEquals("Reviewed PR", updated.title());

    // 6. Complete task via PATCH /api/tasks/{id}/complete
    final Response<?> completeResp = router.dispatch(
        req("PATCH", "/api/tasks/" + created.id() + "/complete", null));
    assertEquals(200, completeResp.status());
    assertTrue(assertInstanceOf(Task.class, completeResp.body()).completed());

    // 7. Delete task via DELETE /api/tasks/{id}
    final Response<?> deleteResp = router.dispatch(
        req("DELETE", "/api/tasks/" + created.id(), null));
    assertEquals(204, deleteResp.status());

    // 8. Verify EventBus delivered audit events asynchronously
    AuditListResponse audit = null;
    for (int i = 0; i < 40; i++) {
      final Response<?> auditResp = router.dispatch(req("GET", "/api/audit", null));
      audit = assertInstanceOf(AuditListResponse.class, auditResp.body());
      if (audit.total() >= 4) {
        break;
      }
      Thread.sleep(25);
    }
    assertNotNull(audit);
    assertTrue(audit.total() >= 4, "Expected at least 4 audit events (CREATED, UPDATED, COMPLETED, DELETED)");

    // 9. Actuator health endpoint includes taskStore indicator
    final Response<?> healthResp = router.dispatch(req("GET", "/actuator/health", null));
    assertEquals(200, healthResp.status());

    // 10. OpenAPI JSON spec includes /api/tasks
    final Response<?> openApiResp = router.dispatch(req("GET", "/api-docs/openapi.json", null));
    assertEquals(200, openApiResp.status());
    final String spec = assertInstanceOf(String.class, openApiResp.body());
    assertTrue(spec.contains("/api/tasks"));
    assertTrue(spec.contains("Task Manager API"));
  }

  private static Request req(final String method, final String path, final byte[] body) {
    return req(method, path, Map.of(), body);
  }

  private static Request req(
      final String method,
      final String path,
      final Map<String, List<String>> headers,
      final byte[] body) {
    return new Request(method, path, headers, Map.of(), Map.of(), body);
  }
}
