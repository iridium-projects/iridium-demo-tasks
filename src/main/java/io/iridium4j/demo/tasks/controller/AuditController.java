package io.iridium4j.demo.tasks.controller;

import io.iridium4j.core.component.Component;
import io.iridium4j.core.component.Inject;
import io.iridium4j.demo.tasks.api.AuditApi;
import io.iridium4j.demo.tasks.event.TaskAuditListener;
import io.iridium4j.demo.tasks.model.AuditEntry;
import io.iridium4j.demo.tasks.model.AuditListResponse;
import io.iridium4j.web.response.Response;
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
  @Inject
  public AuditController(final TaskAuditListener audit) {
    this.audit = audit;
  }

  @Override
  public Response<AuditListResponse> listAuditEntries(final int limit) {
    final List<AuditEntry> entries = audit.recent(limit);
    return Response.ok(new AuditListResponse(entries, entries.size()));
  }
}
