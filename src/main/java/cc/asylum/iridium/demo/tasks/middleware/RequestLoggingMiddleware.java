package cc.asylum.iridium.demo.tasks.middleware;

import cc.asylum.iridium.core.component.Component;
import cc.asylum.iridium.demo.tasks.model.FieldViolation;
import cc.asylum.iridium.demo.tasks.model.ValidationErrorResponse;
import cc.asylum.iridium.validation.ConstraintViolation;
import cc.asylum.iridium.web.middleware.Middleware;
import cc.asylum.iridium.web.router.Request;
import cc.asylum.iridium.web.response.Response;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Middleware that attaches a request ID and response-time header to every HTTP response
 * and logs request completion.
 */
@Component
public final class RequestLoggingMiddleware implements Middleware {

  private static final Logger LOG = LoggerFactory.getLogger(RequestLoggingMiddleware.class);
  private static final String REQUEST_ID_HEADER = "X-Request-Id";
  private static final String RESPONSE_TIME_HEADER = "X-Response-Time-Ms";

  /**
   * Creates the middleware.
   */
  public RequestLoggingMiddleware() {
  }

  @Override
  public int priority() {
    return -10;
  }

  @Override
  public Response<?> handle(final Request request, final Next next) throws Exception {
    final String incomingId = request.header(REQUEST_ID_HEADER);
    final String requestId = (incomingId == null || incomingId.isBlank())
        ? UUID.randomUUID().toString()
        : incomingId;

    final long startNanos = System.nanoTime();
    final Response<?> response = next.proceed();
    final long elapsedMs = (System.nanoTime() - startNanos) / 1_000_000L;

    LOG.info("[{}] {} {} -> {} ({} ms)",
        requestId, request.method(), request.path(), response.status(), elapsedMs);

    final Response.BodyBuilder builder = Response.status(response.status())
        .responseType(response.responseType());
    response.headers().forEach(builder::header);
    builder.header(REQUEST_ID_HEADER, requestId);
    builder.header(RESPONSE_TIME_HEADER, Long.toString(elapsedMs));

    final Object body = formatBody(response.body());
    return body == null
        ? builder.build()
        : builder.body(body);
  }

  private static Object formatBody(final Object body) {
    if (body instanceof List<?> list
        && !list.isEmpty()
        && list.getFirst() instanceof ConstraintViolation) {
      final List<FieldViolation> violations = list.stream()
          .map(ConstraintViolation.class::cast)
          .map(v -> new FieldViolation(
              v.field(),
              v.message(),
              v.invalidValue() == null ? null : String.valueOf(v.invalidValue())))
          .toList();
      return new ValidationErrorResponse(400, "Validation failed", violations);
    }
    return body;
  }
}
