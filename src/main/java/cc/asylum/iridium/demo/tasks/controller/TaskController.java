package cc.asylum.iridium.demo.tasks.controller;

import cc.asylum.iridium.core.component.Component;
import cc.asylum.iridium.demo.tasks.api.TasksApi;
import cc.asylum.iridium.demo.tasks.model.ApiError;
import cc.asylum.iridium.demo.tasks.model.CreateTaskRequest;
import cc.asylum.iridium.demo.tasks.model.Task;
import cc.asylum.iridium.demo.tasks.model.TaskListResponse;
import cc.asylum.iridium.demo.tasks.model.UpdateTaskRequest;
import cc.asylum.iridium.demo.tasks.service.TaskService;
import cc.asylum.iridium.web.response.Response;
import java.util.List;
import java.util.Optional;

/**
 * Implementation of the generated {@link TasksApi} controller interface.
 */
@Component
public final class TaskController implements TasksApi {

  private final TaskService tasks;

  /**
   * Creates the controller.
   *
   * @param tasks the task service
   */
  public TaskController(final TaskService tasks) {
    this.tasks = tasks;
  }

  @Override
  public Response<TaskListResponse> listTasks(
      final Optional<Boolean> completed,
      final Optional<String> priority) {
    final List<Task> items = tasks.list(completed, priority);
    return Response.ok(new TaskListResponse(items, items.size()));
  }

  @Override
  public Response<TaskListResponse> listTasksXml() {
    final List<Task> items = tasks.list(Optional.empty(), Optional.empty());
    return Response.ok(new TaskListResponse(items, items.size()));
  }

  @Override
  public Response<?> getTask(final long id) {
    return tasks.findById(id)
        .<Response<?>>map(Response::ok)
        .orElseGet(() -> Response.notFound().body(new ApiError(404, "Task " + id + " not found")));
  }

  @Override
  public Response<?> createTask(final CreateTaskRequest body) {
    return tasks.create(body)
        .<Response<?>>map(created -> Response.created("/api/tasks/" + created.id()).body(created))
        .orElseGet(() -> Response.status(409)
            .body(new ApiError(409, "Task store capacity reached (" + tasks.maxTasks() + ")")));
  }

  @Override
  public Response<?> updateTask(final UpdateTaskRequest body) {
    return tasks.update(body)
        .<Response<?>>map(Response::ok)
        .orElseGet(() -> Response.notFound()
            .body(new ApiError(404, "Task " + body.id() + " not found")));
  }

  @Override
  public Response<?> completeTask(final long id) {
    return tasks.complete(id)
        .<Response<?>>map(Response::ok)
        .orElseGet(() -> Response.notFound().body(new ApiError(404, "Task " + id + " not found")));
  }

  @Override
  public Response<?> deleteTask(final long id) {
    return tasks.delete(id)
        ? Response.noContent().build()
        : Response.notFound().body(new ApiError(404, "Task " + id + " not found"));
  }
}
