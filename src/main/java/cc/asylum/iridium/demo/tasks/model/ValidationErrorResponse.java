package cc.asylum.iridium.demo.tasks.model;

import cc.asylum.iridium.serialization.Serializable;
import java.util.List;

/**
 * Structured 400 Bad Request payload returned when request validation fails.
 *
 * @param status HTTP status code (400)
 * @param error summary message
 * @param violations list of field-level constraint violations
 */
@Serializable
public record ValidationErrorResponse(int status, String error, List<FieldViolation> violations) {
}
