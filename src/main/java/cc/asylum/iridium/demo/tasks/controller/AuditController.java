package cc.asylum.iridium.demo.tasks.controller;

import cc.asylum.iridium.core.component.Component;
import cc.asylum.iridium.demo.tasks.api.AuditApi;
import cc.asylum.iridium.demo.tasks.event.TaskAuditListener;
import cc.asylum.iridium.demo.tasks.model.AuditEntry;
import cc.asylum.iridium.demo.tasks.model.AuditListResponse;
import cc.asylum.iridium.web.response.Response;
import java.util.List;

/**
 * Implementation of the generated {@link AuditApi} controller interface.
 */
@Component
public final class AuditController implements AuditApi {

  private final TaskAuditListener audit;

  /**
   * Creates the controller.
   *
   * @param audit the audit event listener
   */
  public AuditController(final TaskAuditListener audit) {
    this.audit = audit;
  }

  @Override
  public Response<AuditListResponse> listAuditEntries(final int limit) {
    final List<AuditEntry> entries = audit.recent(limit);
    return Response.ok(new AuditListResponse(entries, entries.size()));
  }
}
