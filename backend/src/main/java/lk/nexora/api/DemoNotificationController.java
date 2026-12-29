
package lk.nexora.api;

import lk.nexora.dto.NotificationRequest;
import lk.nexora.model.Notification;
import lk.nexora.service.NotificationService;

import jakarta.validation.Valid;

import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@Profile("demo")
@RestController
@RequestMapping("/api/notifications")
public class DemoNotificationController {

    private final NotificationService notificationService;

    public DemoNotificationController(
            NotificationService notificationService) {

        this.notificationService = notificationService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Notification createNotification(
            @Valid @RequestBody NotificationRequest request) {

        return notificationService.createNotification(
            request.studentId(),
            request.title(),
            request.message(),
            request.type(),
            request.targetUrl()
        );
    }
}
