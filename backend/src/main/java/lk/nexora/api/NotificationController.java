
package lk.nexora.api;

import lk.nexora.model.Notification;
import lk.nexora.service.NotificationService;

import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService notificationService;

    // Constructor Injection
    public NotificationController(
            NotificationService notificationService) {

        this.notificationService = notificationService;
    }

    // 1. Get Student Notifications
    @GetMapping
    public List<Notification> getNotifications(
            @RequestParam Long studentId) {

        return notificationService
                .getStudentNotifications(studentId);
    }

    // 2. Get Unread Notifications
    @GetMapping("/unread")
    public List<Notification> getUnreadNotifications(
            @RequestParam Long studentId) {

        return notificationService
                .getUnreadNotifications(studentId);
    }

    // 3. Get Unread Count
    @GetMapping("/unread-count")
    public Map<String, Long> getUnreadCount(
            @RequestParam Long studentId) {

        return Map.of(
            "count",
            notificationService.getUnreadCount(studentId)
        );
    }

    // 4. Mark Notification as Read
    @PatchMapping("/{id}/read")
    public Notification markAsRead(
            @PathVariable Long id,
            @RequestParam Long studentId) {

        return notificationService
                .markAsRead(id, studentId);
    }

    // 5. Mark All Notifications as Read
    @PatchMapping("/read-all")
    public Map<String, String> markAllAsRead(
            @RequestParam Long studentId) {

        notificationService.markAllAsRead(studentId);

        return Map.of(
            "message",
            "All notifications marked as read"
        );
    }
}
