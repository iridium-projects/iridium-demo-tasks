package cc.asylum.iridium.demo.tasks.model;

import cc.asylum.iridium.serialization.Serializable;

/**
 * Serializable representation of a single field constraint violation.
 *
 * @param field failing field name
 * @param message human-readable constraint message
 * @param invalidValue string representation of the rejected value, or {@code null}
 */
@Serializable
public record FieldViolation(String field, String message, String invalidValue) {
}
