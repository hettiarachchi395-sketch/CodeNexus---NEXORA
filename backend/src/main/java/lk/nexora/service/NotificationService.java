
package lk.nexora.service;

import lk.nexora.model.Notification;
import lk.nexora.repo.NotificationRepo;
import lk.nexora.repo.StudentRepo;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import java.util.List;

@Service
public class NotificationService {

    private final NotificationRepo notificationRepo;
    private final StudentRepo studentRepo;

    // Constructor Injection
    public NotificationService(
            NotificationRepo notificationRepo,
            StudentRepo studentRepo) {

        this.notificationRepo = notificationRepo;
        this.studentRepo = studentRepo;
    }

    // 1. Create Notification
    public Notification createNotification(
            Long studentId,
            String title,
            String message,
            String type,
            String targetUrl) {

        if (!studentRepo.existsById(studentId)) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Student not found"
            );
        }

        Notification notification = new Notification(
            studentId,
            title,
            message,
            type,
            targetUrl
        );

        return notificationRepo.save(notification);
    }

    // 2. Get Student Notifications
    public List<Notification> getStudentNotifications(
            Long studentId) {

        return notificationRepo
            .findByStudentIdOrderByCreatedAtDesc(studentId);
    }

    // 3. Get Unread Notifications
    public List<Notification> getUnreadNotifications(
            Long studentId) {

        return notificationRepo
            .findByStudentIdAndReadFalse(studentId);
    }

    // 4. Get Unread Count
    public long getUnreadCount(Long studentId) {

        return notificationRepo
            .countByStudentIdAndReadFalse(studentId);
    }

    // 5. Mark Notification as Read
    @Transactional
    public Notification markAsRead(
            Long notificationId,
            Long studentId) {

        Notification notification = notificationRepo
            .findById(notificationId)
            .orElseThrow(() ->
                new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Notification not found"
                )
            );

        if (!notification.getStudentId().equals(studentId)) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Notification not found"
            );
        }

        notification.setRead(true);

        return notificationRepo.save(notification);
    }

    // 6. Mark All Notifications as Read
    @Transactional
    public void markAllAsRead(Long studentId) {

        List<Notification> notifications =
            notificationRepo
                .findByStudentIdAndReadFalse(studentId);

        for (Notification notification : notifications) {
            notification.setRead(true);
        }

        notificationRepo.saveAll(notifications);
    }
}
