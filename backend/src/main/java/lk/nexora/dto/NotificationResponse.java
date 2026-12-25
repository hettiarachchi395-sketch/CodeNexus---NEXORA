package lk.nexora.dto;

public record NotificationResponse(
    Long id,
    Long assignmentId,
    String title,
    String message,
    String createdAt,
    boolean isRead
) {
}