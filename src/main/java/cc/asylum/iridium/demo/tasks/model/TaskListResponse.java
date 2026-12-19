package cc.asylum.iridium.demo.tasks.model;

import cc.asylum.iridium.serialization.Serializable;
import java.util.List;

/**
 * Wrapper for a list of tasks, serializable to both JSON and XML.
 *
 * @param tasks matching tasks
 * @param total number of returned tasks
 */
@Serializable({ Serializable.Format.JSON, Serializable.Format.XML })
public record TaskListResponse(List<Task> tasks, int total) {
}
