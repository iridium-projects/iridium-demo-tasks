package io.iridium4j.demo.tasks;

import io.iridium4j.core.context.ApplicationContext;
import io.iridium4j.demo.tasks.config.TaskConfig;
import io.iridium4j.demo.tasks.model.CreateTaskRequest;
import io.iridium4j.demo.tasks.model.TaskListResponse;
import io.iridium4j.event.test.EventTest;
import io.iridium4j.test.ApplicationTest;
import io.iridium4j.web.test.HttpTestClient;
import io.iridium4j.web.test.WebEnvironment;
import io.iridium4j.web.test.WebTest;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

@ApplicationTest(properties = {
    "tasks.maxTasks=2",
    "tasks.seedSampleData=false"
})
@WebTest(WebEnvironment.MOCK)
@EventTest(sync = true)
final class TaskCapacityOverrideTest {

  @Test
  void respectsOverriddenCapacityInMockMode(
      final ApplicationContext context,
      final HttpTestClient http
  ) {
    assertEquals(2, context.get(TaskConfig.class).maxTasks());

    final TaskListResponse initial = http.get("/api/tasks")
        .send()
        .expectOk()
        .bodyAs(TaskListResponse.class);
    assertEquals(0, initial.total());

    http.post("/api/tasks")
        .json(new CreateTaskRequest("Task one", "First", "LOW"))
        .send()
        .expectCreated();

    http.post("/api/tasks")
        .json(new CreateTaskRequest("Task two", "Second", "MEDIUM"))
        .send()
        .expectCreated();

    http.post("/api/tasks")
        .json(new CreateTaskRequest("Task three", "Overflow", "HIGH"))
        .send()
        .expect4xx();
  }
}
