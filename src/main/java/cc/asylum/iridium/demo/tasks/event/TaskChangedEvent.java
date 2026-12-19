package cc.asylum.iridium.demo.tasks.event;

import cc.asylum.iridium.event.Event;

/**
 * In-process event published whenever a task is created, updated, completed, or deleted.
 *
 * @param action lifecycle action name
 * @param taskId identifier of the affected task
 * @param title title of the affected task
 * @param timestamp ISO-8601 timestamp when the change occurred
 */
@Event
public record TaskChangedEvent(
    String action,
    long taskId,
    String title,
    String timestamp) {
}
