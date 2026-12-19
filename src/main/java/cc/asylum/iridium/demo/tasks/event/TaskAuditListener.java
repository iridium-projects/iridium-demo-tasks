package cc.asylum.iridium.demo.tasks.event;

import cc.asylum.iridium.core.component.Component;
import cc.asylum.iridium.demo.tasks.model.AuditEntry;
import cc.asylum.iridium.event.Subscribe;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedDeque;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Listens for {@link TaskChangedEvent}s on Iridium's {@code EventBus} and maintains
 * a bounded in-memory audit log.
 */
@Component
public final class TaskAuditListener {

  private static final Logger LOG = LoggerFactory.getLogger(TaskAuditListener.class);
  private static final int MAX_ENTRIES = 200;

  private final Deque<AuditEntry> entries = new ConcurrentLinkedDeque<>();

  /**
   * Creates the audit listener.
   */
  public TaskAuditListener() {
  }

  /**
   * Handles a task lifecycle event asynchronously on an event worker thread.
   *
   * @param event the published task event
   */
  @Subscribe
  public void onTaskChanged(final TaskChangedEvent event) {
    final AuditEntry entry = new AuditEntry(
        event.action(),
        event.taskId(),
        event.title(),
        event.timestamp());
    entries.addFirst(entry);
    while (entries.size() > MAX_ENTRIES) {
      entries.pollLast();
    }
    LOG.info("Audit event: action={} taskId={} title='{}'",
        event.action(), event.taskId(), event.title());
  }

  /**
   * Returns up to {@code limit} most recent audit entries (newest first).
   *
   * @param limit maximum number of entries to return
   * @return immutable snapshot of recent audit entries
   */
  public List<AuditEntry> recent(final int limit) {
    final int cap = Math.max(1, Math.min(limit, MAX_ENTRIES));
    final List<AuditEntry> result = new ArrayList<>();
    for (final AuditEntry entry : entries) {
      if (result.size() >= cap) {
        break;
      }
      result.add(entry);
    }
    return List.copyOf(result);
  }
}
