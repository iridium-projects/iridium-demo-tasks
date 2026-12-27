package io.iridium4j.demo.tasks.middleware;

import io.iridium4j.core.component.Middleware;
import io.iridium4j.demo.tasks.model.FieldViolation;
import io.iridium4j.demo.tasks.model.ValidationErrorResponse;
import io.iridium4j.validation.ConstraintViolation;
import io.iridium4j.web.middleware.MiddlewareHandler;
import io.iridium4j.web.router.Request;
import io.iridium4j.web.response.Response;

import java.util.List;
import java.util.UUID;

import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Middleware that attaches a request ID and response-time header to every HTTP response
 * and logs request completion.
 */
@Slf4j
@NoArgsConstructor
@Middleware(priority = -10)
public final class RequestLoggingMiddlewareHandler implements MiddlewareHandler {

  private static final String REQUEST_ID_HEADER = "X-Request-Id";
  private static final String RESPONSE_TIME_HEADER = "X-Response-Time-Ms";

  @Override
  public Response<?> handle(final Request request, final Next next) throws Exception {
    final String incomingId = request.header(REQUEST_ID_HEADER);
    final String requestId = (incomingId == null || incomingId.isBlank())
      ? UUID.randomUUID().toString()
      : incomingId;

    final long startNanos = System.nanoTime();
    final Response<?> response = next.proceed();
    final long elapsedMs = (System.nanoTime() - startNanos) / 1_000_000L;

    log.info("[{}] {} {} -> {} ({} ms)",
      requestId,
      request.method(),
      request.path(),
      response.status(),
      elapsedMs
    );

    final Object originalBody = response.body();
    final Object formattedBody = this.formatBody(originalBody);
    final String elapsedHeader = Long.toString(elapsedMs);

    if (formattedBody == originalBody) {
      return response
        .withHeader(REQUEST_ID_HEADER, requestId)
        .withHeader(RESPONSE_TIME_HEADER, elapsedHeader);
    }

    final Response.BodyBuilder builder = Response.status(response.status())
      .responseType(response.responseType())
      .headers(response.headerMap())
      .header(REQUEST_ID_HEADER, requestId)
      .header(RESPONSE_TIME_HEADER, elapsedHeader);

    return formattedBody == null
      ? builder.build()
      : builder.body(formattedBody);
  }

  private Object formatBody(final Object body) {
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
