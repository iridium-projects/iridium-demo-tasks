package cc.asylum.iridium.demo.tasks.model;

import cc.asylum.iridium.serialization.Serializable;

/**
 * Recorded audit trail entry produced from task lifecycle events.
 *
 * @param action lifecycle action ({@code CREATED}, {@code UPDATED}, {@code COMPLETED}, {@code DELETED})
 * @param taskId affected task identifier
 * @param title task title at the time of the event
 * @param timestamp ISO-8601 event timestamp
 */
@Serializable
public record AuditEntry(String action, long taskId, String title, String timestamp) {
}
