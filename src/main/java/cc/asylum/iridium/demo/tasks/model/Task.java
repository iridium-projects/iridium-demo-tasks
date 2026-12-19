package cc.asylum.iridium.demo.tasks.model;

import cc.asylum.iridium.serialization.Serializable;

/**
 * Task domain entity serialized as JSON or XML.
 *
 * @param id unique task identifier
 * @param title short summary of the task
 * @param description optional task details
 * @param priority priority level ({@code LOW}, {@code MEDIUM}, or {@code HIGH})
 * @param completed whether the task has been completed
 * @param createdAt ISO-8601 creation timestamp
 */
@Serializable({ Serializable.Format.JSON, Serializable.Format.XML })
public record Task(
    long id,
    String title,
    String description,
    String priority,
    boolean completed,
    String createdAt) {
}
