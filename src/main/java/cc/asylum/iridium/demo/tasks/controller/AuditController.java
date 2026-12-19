package cc.asylum.iridium.demo.tasks.controller;

import cc.asylum.iridium.demo.tasks.event.TaskAuditListener;
import cc.asylum.iridium.demo.tasks.model.AuditEntry;
import cc.asylum.iridium.demo.tasks.model.AuditListResponse;
import cc.asylum.iridium.web.controller.RestController;
import cc.asylum.iridium.web.controller.mapping.GET;
import cc.asylum.iridium.web.controller.parameter.RequestParam;
import cc.asylum.iridium.web.openapi.annotation.OpenApi;
import cc.asylum.iridium.web.openapi.annotation.OpenApiOperation;
import cc.asylum.iridium.web.openapi.annotation.OpenApiParameter;
import cc.asylum.iridium.web.openapi.annotation.OpenApiResponse;
import cc.asylum.iridium.web.openapi.annotation.OpenApiTag;
import cc.asylum.iridium.web.response.Response;
import java.util.List;

/**
 * REST endpoint exposing recent audit entries captured via Iridium's {@code EventBus}.
 */
@OpenApiTag(name = "Audit", description = "Inspect task lifecycle events captured asynchronously.")
@RestController("/api/audit")
public final class AuditController {

  private final TaskAuditListener audit;

  /**
   * Creates the controller.
   *
   * @param audit the audit event listener
   */
  public AuditController(final TaskAuditListener audit) {
    this.audit = audit;
  }

  /**
   * Returns recent task lifecycle audit entries.
   *
   * @param limit maximum number of entries to return (default 20)
   * @return JSON audit log response
   */
  @OpenApi({
      @OpenApiOperation(
          operationId = "listAuditEntries",
          summary = "List recent audit events",
          description = "Returns recent task lifecycle events captured asynchronously via EventBus.",
          tags = {"Audit"},
          parameters = @OpenApiParameter(
              name = "limit",
              in = "query",
              description = "Maximum number of entries to return",
              required = false,
              example = "20"),
          responses = @OpenApiResponse(
              code = "200",
              description = "Recent audit entries, newest first."))
  })
  @GET
  public Response<AuditListResponse> recent(
      final @RequestParam(defaultValue = "20") int limit) {
    final List<AuditEntry> entries = audit.recent(limit);
    return Response.ok(new AuditListResponse(entries, entries.size()));
  }
}
