package io.iridium4j.demo.tasks.service;

import io.iridium4j.core.component.Inject;
import io.iridium4j.core.component.Service;
import io.iridium4j.demo.tasks.config.TaskConfig;
import io.iridium4j.demo.tasks.event.TaskChangedEvent;
import io.iridium4j.demo.tasks.model.CreateTaskRequest;
import io.iridium4j.demo.tasks.model.Task;
import io.iridium4j.demo.tasks.model.UpdateTaskRequest;
import io.iridium4j.event.EventBus;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * In-memory task store and business logic service.
 */
@Slf4j
@Service
public final class TaskService {

  private final TaskConfig config;
  private final EventBus eventBus;
  private final ConcurrentHashMap<Long, Task> store = new ConcurrentHashMap<>();
  private final AtomicLong idSequence = new AtomicLong(0);

  /**
   * Creates the task service and optionally seeds initial sample tasks.
   *
   * @param config task manager configuration
   * @param eventBus in-process event bus for publishing task lifecycle events
   */
  @Inject
  public TaskService(final TaskConfig config, final EventBus eventBus) {
    this.config = config;
    this.eventBus = eventBus;

    if (config.seedSampleData()) {
      this.seed();
    }
  }

  /**
   * Lists all tasks, optionally filtered by completion state and/or priority.
   *
   * @param completed optional completion filter
   * @param priority optional priority filter (case-insensitive)
   * @return matching tasks ordered by ID ascending
   */
  @SuppressWarnings("OptionalUsedAsFieldOrParameterType")
  public List<Task> list(final Optional<Boolean> completed, final Optional<String> priority) {
    return store.values().stream()
        .filter(task -> completed.map(flag -> task.completed() == flag).orElse(true))
        .filter(task -> priority.map(p -> task.priority().equalsIgnoreCase(p)).orElse(true))
        .sorted(Comparator.comparingLong(Task::id))
        .toList();
  }

  /**
   * Looks up a task by its ID.
   *
   * @param id task identifier
   * @return the task if found
   */
  public Optional<Task> findById(final long id) {
    return Optional.ofNullable(store.get(id));
  }

  /**
   * Creates and stores a new task, publishing a {@code CREATED} event.
   *
   * @param request validated creation payload
   * @return the created task, or empty if the configured capacity limit has been reached
   */
  public Optional<Task> create(final CreateTaskRequest request) {
    if (store.size() >= config.maxTasks()) {
      return Optional.empty();
    }

    final long id = idSequence.incrementAndGet();
    final String priority = request.priority() == null || request.priority().isBlank()
        ? config.defaultPriority()
        : request.priority();

    final String description = request.description() == null ? "" : request.description();
    final Task task = new Task(
        id,
        request.title(),
        description,
        priority,
        false,
        Instant.now().toString());

    store.put(id, task);
    this.publish("CREATED", task);
    return Optional.of(task);
  }

  /**
   * Replaces an existing task's mutable fields, publishing an {@code UPDATED} event.
   *
   * @param request validated update payload
   * @return the updated task, or empty if no task with that ID exists
   */
  public Optional<Task> update(final UpdateTaskRequest request) {
    final Task existing = store.get(request.id());
    if (existing == null) {
      return Optional.empty();
    }

    final String priority = request.priority() == null || request.priority().isBlank()
        ? existing.priority()
        : request.priority();

    final String description = request.description() == null ? "" : request.description();
    final Task updated = new Task(
        existing.id(),
        request.title(),
        description,
        priority,
        request.completed(),
        existing.createdAt());

    store.put(updated.id(), updated);
    this.publish("UPDATED", updated);
    return Optional.of(updated);
  }

  /**
   * Marks an existing task as completed, publishing a {@code COMPLETED} event.
   *
   * @param id task identifier
   * @return the updated task, or empty if not found
   */
  public Optional<Task> complete(final long id) {
    final Task existing = store.get(id);
    if (existing == null) {
      return Optional.empty();
    }

    final Task completed = new Task(
        existing.id(),
        existing.title(),
        existing.description(),
        existing.priority(),
        true,
        existing.createdAt());

    store.put(id, completed);
    this.publish("COMPLETED", completed);
    return Optional.of(completed);
  }

  /**
   * Deletes a task by ID, publishing a {@code DELETED} event.
   *
   * @param id task identifier
   * @return {@code true} if the task existed and was removed
   */
  public boolean delete(final long id) {
    final Task removed = store.remove(id);
    if (removed == null) {
      return false;
    }

    this.publish("DELETED", removed);
    return true;
  }

  /**
   * @return current number of stored tasks
   */
  public int count() {
    return store.size();
  }

  /**
   * @return configured maximum task capacity
   */
  public int maxTasks() {
    return config.maxTasks();
  }

  private void seed() {
    seedTask(
        "Explore Iridium compile-time DI",
        "Check generated BeanRegistrarGenerated and WebRegistrarGenerated classes.",
        "HIGH");
    seedTask(
        "Inspect OpenAPI documentation",
        "Open /api-docs in a browser or fetch /api-docs/openapi.json.",
        "MEDIUM");
    seedTask(
        "Check Actuator health and metrics",
        "Query /actuator/health, /actuator/info, and /actuator/metrics.",
        "LOW");
  }

  private void seedTask(final String title, final String description, final String priority) {
    final long id = idSequence.incrementAndGet();
    final Task task = new Task(id, title, description, priority, false, Instant.now().toString());
    store.put(id, task);
  }

  private void publish(final String action, final Task task) {
    if (eventBus == null) {
      return;
    }

    eventBus.publish(new TaskChangedEvent(
            action,
            task.id(),
            task.title(),
            Instant.now().toString()))
        .ifErr(err -> log.warn("Failed to publish task event {}: {}", action, err.getMessage()));
  }
}
