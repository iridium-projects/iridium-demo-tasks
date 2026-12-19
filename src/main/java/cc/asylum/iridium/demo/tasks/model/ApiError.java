package cc.asylum.iridium.demo.tasks.model;

import cc.asylum.iridium.serialization.Serializable;

/**
 * Structured error response payload.
 *
 * @param status HTTP status code
 * @param error human-readable error message
 */
@Serializable
public record ApiError(int status, String error) {
}
