package cc.asylum.iridium.demo.tasks.model;

import cc.asylum.iridium.serialization.Serializable;
import java.util.List;

/**
 * Wrapper for audit log entries.
 *
 * @param entries recorded audit entries (newest first)
 * @param total total number of entries returned
 */
@Serializable
public record AuditListResponse(List<AuditEntry> entries, int total) {
}
