
package lk.nexora.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record NotificationRequest(
    @NotNull Long studentId,

    @NotBlank
    @Size(max = 255)
    String title,

    @NotBlank String message,

    @NotBlank
    @Size(max = 255)
    String type,

    @Size(max = 255)
    String targetUrl
) {
}
