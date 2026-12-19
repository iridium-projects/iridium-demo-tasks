package cc.asylum.iridium.demo.tasks.model;

import cc.asylum.iridium.serialization.Serializable;
import cc.asylum.iridium.validation.annotation.EscapeHtml;
import cc.asylum.iridium.validation.annotation.Min;
import cc.asylum.iridium.validation.annotation.NotBlank;
import cc.asylum.iridium.validation.annotation.Pattern;
import cc.asylum.iridium.validation.annotation.Size;

/**
 * Validated request payload for updating an existing task.
 *
 * @param id identifier of the task to update
 * @param title updated title (2..120 chars), HTML-escaped on ingress
 * @param description updated description (up to 500 chars), HTML-escaped on ingress
 * @param priority updated priority ({@code LOW}, {@code MEDIUM}, or {@code HIGH})
 * @param completed updated completion flag
 */
@Serializable
public record UpdateTaskRequest(
    @Min(1) long id,
    @EscapeHtml @NotBlank @Size(min = 2, max = 120) String title,
    @EscapeHtml @Size(max = 500) String description,
    @Pattern(regexp = "LOW|MEDIUM|HIGH") String priority,
    boolean completed) {
}
