package cc.asylum.iridium.demo.tasks.model;

import cc.asylum.iridium.serialization.Serializable;
import cc.asylum.iridium.validation.annotation.EscapeHtml;
import cc.asylum.iridium.validation.annotation.NotBlank;
import cc.asylum.iridium.validation.annotation.Pattern;
import cc.asylum.iridium.validation.annotation.Size;

/**
 * Validated request payload for creating a task.
 *
 * @param title non-blank title (2..120 chars), HTML-escaped on ingress
 * @param description optional description (up to 500 chars), HTML-escaped on ingress
 * @param priority optional priority ({@code LOW}, {@code MEDIUM}, or {@code HIGH})
 */
@Serializable
public record CreateTaskRequest(
    @EscapeHtml @NotBlank @Size(min = 2, max = 120) String title,
    @EscapeHtml @Size(max = 500) String description,
    @Pattern(regexp = "LOW|MEDIUM|HIGH") String priority) {
}
