package cc.asylum.iridium.demo.tasks.controller;

import cc.asylum.iridium.demo.tasks.model.ApiError;
import cc.asylum.iridium.demo.tasks.model.CreateTaskRequest;
import cc.asylum.iridium.demo.tasks.model.Task;
import cc.asylum.iridium.demo.tasks.model.TaskListResponse;
import cc.asylum.iridium.demo.tasks.model.UpdateTaskRequest;
import cc.asylum.iridium.demo.tasks.service.TaskService;
import cc.asylum.iridium.validation.Valid;
import cc.asylum.iridium.web.controller.Blocking;
import cc.asylum.iridium.web.controller.Produces;
import cc.asylum.iridium.web.controller.RestController;
import cc.asylum.iridium.web.controller.mapping.DELETE;
import cc.asylum.iridium.web.controller.mapping.GET;
import cc.asylum.iridium.web.controller.mapping.PATCH;
import cc.asylum.iridium.web.controller.mapping.POST;
import cc.asylum.iridium.web.controller.mapping.PUT;
import cc.asylum.iridium.web.controller.parameter.PathVariable;
import cc.asylum.iridium.web.controller.parameter.RequestBody;
import cc.asylum.iridium.web.controller.parameter.RequestParam;
import cc.asylum.iridium.web.openapi.annotation.OpenApi;
import cc.asylum.iridium.web.openapi.annotation.OpenApiOperation;
import cc.asylum.iridium.web.openapi.annotation.OpenApiParameter;
import cc.asylum.iridium.web.openapi.annotation.OpenApiRequestBody;
import cc.asylum.iridium.web.openapi.annotation.OpenApiResponse;
import cc.asylum.iridium.web.openapi.annotation.OpenApiTag;
import cc.asylum.iridium.web.response.Response;
import cc.asylum.iridium.web.response.ResponseType;
import java.util.List;
import java.util.Optional;

/**
 * REST API for managing tasks.
 */
@OpenApiTag(name = "Tasks", description = "Create, query, update, complete, and delete tasks.")
@RestController("/api/tasks")
public final class TaskController {

  private final TaskService tasks;

  /**
   * Creates the controller.
   *
   * @param tasks the task service
   */
  public TaskController(final TaskService tasks) {
    this.tasks = tasks;
  }

  /**
   * Lists tasks with optional completion and priority filters.
   *
   * @param completed optional completion status filter
   * @param priority optional priority filter ({@code LOW}, {@code MEDIUM}, {@code HIGH})
   * @return JSON task list
   */
  @OpenApi({
      @OpenApiOperation(
          operationId = "listTasks",
          summary = "List tasks",
          description = "Returns all tasks, optionally filtered by completion state and priority.",
          tags = {"Tasks"},
          parameters = {
              @OpenApiParameter(
                  name = "completed",
                  in = "query",
                  description = "Filter by completion status (true/false)",
                  required = false,
                  example = "false"),
              @OpenApiParameter(
                  name = "priority",
                  in = "query",
                  description = "Filter by priority (LOW, MEDIUM, HIGH)",
                  required = false,
                  example = "HIGH")
          },
          responses = @OpenApiResponse(
              code = "200",
              description = "List of matching tasks."))
  })
  @GET
  public Response<TaskListResponse> list(
      final @RequestParam(required = false) Optional<Boolean> completed,
      final @RequestParam(required = false) Optional<String> priority) {
    final List<Task> items = tasks.list(completed, priority);
    return Response.ok(new TaskListResponse(items, items.size()));
  }

  /**
   * Lists all tasks serialized as XML to demonstrate {@link Produces}.
   *
   * @return XML task list
   */
  @OpenApi({
      @OpenApiOperation(
          operationId = "listTasksXml",
          summary = "List tasks as XML",
          description = "Returns all tasks serialized as application/xml.",
          tags = {"Tasks"},
          responses = @OpenApiResponse(
              code = "200",
              description = "XML representation of all tasks.",
              mediaType = "application/xml"))
  })
  @GET("/xml")
  @Produces(ResponseType.XML)
  public Response<TaskListResponse> listXml() {
    final List<Task> items = tasks.list(Optional.empty(), Optional.empty());
    return Response.ok(new TaskListResponse(items, items.size()));
  }

  /**
   * Retrieves a single task by ID.
   *
   * @param id task identifier
   * @return the task or {@code 404 Not Found}
   */
  @OpenApi({
      @OpenApiOperation(
          operationId = "getTask",
          summary = "Get a task by ID",
          tags = {"Tasks"},
          parameters = @OpenApiParameter(
              name = "id",
              in = "path",
              description = "Task identifier",
              required = true,
              example = "1"),
          responses = {
              @OpenApiResponse(code = "200", description = "The requested task."),
              @OpenApiResponse(code = "404", description = "Task not found.")
          })
  })
  @GET("/{id}")
  public Response<?> get(final @PathVariable("id") long id) {
    return tasks.findById(id)
        .<Response<?>>map(Response::ok)
        .orElseGet(() -> Response.notFound().body(new ApiError(404, "Task " + id + " not found")));
  }

  /**
   * Creates a new validated task.
   *
   * @param request validated task creation payload
   * @return {@code 201 Created} with {@code Location} header and created task
   */
  @OpenApi({
      @OpenApiOperation(
          operationId = "createTask",
          summary = "Create a task",
          tags = {"Tasks"},
          requestBody = @OpenApiRequestBody(
              description = "Task details to create.",
              example = "{\"title\":\"Write integration tests\",\"description\":\"Cover CRUD endpoints\",\"priority\":\"HIGH\"}"),
          responses = {
              @OpenApiResponse(code = "201", description = "Task created."),
              @OpenApiResponse(code = "400", description = "Validation error."),
              @OpenApiResponse(code = "409", description = "Task store capacity reached.")
          })
  })
  @POST
  @Blocking
  public Response<?> create(final @Valid @RequestBody CreateTaskRequest request) {
    return tasks.create(request)
        .<Response<?>>map(created -> Response.created("/api/tasks/" + created.id()).body(created))
        .orElseGet(() -> Response.status(409)
            .body(new ApiError(409, "Task store capacity reached (" + tasks.maxTasks() + ")")));
  }

  /**
   * Updates an existing task. Uses an exact route so the request body is materialized.
   *
   * @param request validated update payload containing the task ID
   * @return the updated task or {@code 404 Not Found}
   */
  @OpenApi({
      @OpenApiOperation(
          operationId = "updateTask",
          summary = "Update a task",
          tags = {"Tasks"},
          requestBody = @OpenApiRequestBody(
              description = "Updated task fields including the target task ID.",
              example = "{\"id\":1,\"title\":\"Explore Iridium DI\",\"description\":\"Done!\",\"priority\":\"HIGH\",\"completed\":true}"),
          responses = {
              @OpenApiResponse(code = "200", description = "Task updated."),
              @OpenApiResponse(code = "400", description = "Validation error."),
              @OpenApiResponse(code = "404", description = "Task not found.")
          })
  })
  @PUT
  @Blocking
  public Response<?> update(final @Valid @RequestBody UpdateTaskRequest request) {
    return tasks.update(request)
        .<Response<?>>map(Response::ok)
        .orElseGet(() -> Response.notFound()
            .body(new ApiError(404, "Task " + request.id() + " not found")));
  }

  /**
   * Marks a task as completed.
   *
   * @param id task identifier
   * @return the completed task or {@code 404 Not Found}
   */
  @OpenApi({
      @OpenApiOperation(
          operationId = "completeTask",
          summary = "Mark a task as completed",
          tags = {"Tasks"},
          parameters = @OpenApiParameter(
              name = "id",
              in = "path",
              description = "Task identifier",
              required = true,
              example = "1"),
          responses = {
              @OpenApiResponse(code = "200", description = "Task marked completed."),
              @OpenApiResponse(code = "404", description = "Task not found.")
          })
  })
  @PATCH("/{id}/complete")
  public Response<?> complete(final @PathVariable("id") long id) {
    return tasks.complete(id)
        .<Response<?>>map(Response::ok)
        .orElseGet(() -> Response.notFound().body(new ApiError(404, "Task " + id + " not found")));
  }

  /**
   * Deletes a task by ID.
   *
   * @param id task identifier
   * @return {@code 204 No Content} or {@code 404 Not Found}
   */
  @OpenApi({
      @OpenApiOperation(
          operationId = "deleteTask",
          summary = "Delete a task",
          tags = {"Tasks"},
          parameters = @OpenApiParameter(
              name = "id",
              in = "path",
              description = "Task identifier",
              required = true,
              example = "1"),
          responses = {
              @OpenApiResponse(code = "204", description = "Task deleted."),
              @OpenApiResponse(code = "404", description = "Task not found.")
          })
  })
  @DELETE("/{id}")
  public Response<?> delete(final @PathVariable("id") long id) {
    return tasks.delete(id)
        ? Response.noContent().build()
        : Response.notFound().body(new ApiError(404, "Task " + id + " not found"));
  }
}
