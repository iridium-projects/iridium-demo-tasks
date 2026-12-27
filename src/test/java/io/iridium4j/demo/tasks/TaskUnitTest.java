package io.iridium4j.demo.tasks;

import io.iridium4j.actuator.health.Health;
import io.iridium4j.actuator.health.HealthStatus;
import io.iridium4j.demo.tasks.config.TaskConfig;
import io.iridium4j.demo.tasks.health.TaskStoreHealthIndicatorHandler;
import io.iridium4j.demo.tasks.middleware.RequestLoggingMiddlewareHandler;
import io.iridium4j.demo.tasks.model.CreateTaskRequest;
import io.iridium4j.demo.tasks.model.Task;
import io.iridium4j.demo.tasks.model.ValidationErrorResponse;
import io.iridium4j.demo.tasks.service.TaskService;
import io.iridium4j.validation.ConstraintViolation;
import io.iridium4j.validation.Validation;
import io.iridium4j.web.response.Response;
import io.iridium4j.web.router.Request;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static io.iridium4j.validation.test.ValidationAssertions.assertInvalid;
import static io.iridium4j.validation.test.ValidationAssertions.assertValid;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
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
    assertEquals(1, service.list(Optional.of(Boolean.TRUE), Optional.empty()).size());
    assertEquals(1, service.list(Optional.of(Boolean.FALSE), Optional.empty()).size());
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

  @Test
  void requestLoggingMiddlewarePreservesMultiValueHeaders() throws Exception {
    final RequestLoggingMiddlewareHandler middleware = new RequestLoggingMiddlewareHandler();
    final Request request = new Request(
      "GET",
      "/api/tasks",
      Map.of("X-Request-Id", List.of("req-multi-1")),
      Map.of(),
      Map.of(),
      null
    );

    final Response<?> unchanged = middleware.handle(
      request,
      () -> Response.ok()
        .cookie("a=1; Path=/")
        .cookie("b=2; Path=/")
        .addHeader("X-Multi", "first")
        .addHeader("X-Multi", "second")
        .body("ok")
    );

    assertEquals(List.of("a=1; Path=/", "b=2; Path=/"), unchanged.headers("Set-Cookie"));
    assertEquals(List.of("first", "second"), unchanged.headers("X-Multi"));
    assertEquals("req-multi-1", unchanged.header("X-Request-Id"));
    assertNotNull(unchanged.header("X-Response-Time-Ms"));
    assertEquals("ok", unchanged.body());

    final Response<?> formatted = middleware.handle(
      request,
      () -> Response.badRequest()
        .cookie("c=3; Path=/")
        .cookie("d=4; Path=/")
        .addHeader("X-Multi", "v1")
        .addHeader("X-Multi", "v2")
        .body(List.of(new ConstraintViolation("title", "must not be blank", "")))
    );

    assertEquals(400, formatted.status());
    assertEquals(List.of("c=3; Path=/", "d=4; Path=/"), formatted.headers("Set-Cookie"));
    assertEquals(List.of("v1", "v2"), formatted.headers("X-Multi"));
    assertEquals("req-multi-1", formatted.header("X-Request-Id"));
    assertNotNull(formatted.header("X-Response-Time-Ms"));
    final ValidationErrorResponse errorBody = assertInstanceOf(ValidationErrorResponse.class, formatted.body());
    assertEquals(1, errorBody.violations().size());
  }
}
