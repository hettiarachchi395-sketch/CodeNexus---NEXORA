package lk.nexora.auth;

import jakarta.annotation.PreDestroy;

import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.transaction.event.TransactionPhase;

@Service
public class RecoveryMailService {

    private static final Logger log =
            LoggerFactory.getLogger(RecoveryMailService.class);

    private final ObjectProvider<JavaMailSender> senderProvider;
    private final String from;

    private final ExecutorService executor =
            new ThreadPoolExecutor(
                    1,
                    2,
                    30,
                    TimeUnit.SECONDS,
                    new ArrayBlockingQueue<>(40)
            );

    public RecoveryMailService(
            ObjectProvider<JavaMailSender> senderProvider,
            @Value("${NEXORA_MAIL_FROM:}") String from) {

        this.senderProvider = senderProvider;
        this.from = from;
    }

    public boolean isConfigured() {
        return !from.isBlank()
                && senderProvider.getIfAvailable() != null;
    }

    public record RecoveryMail(
            String recipient,
            String subject,
            String body
    ) {}

    @TransactionalEventListener(
            phase = TransactionPhase.AFTER_COMMIT
    )
    public void queueMail(RecoveryMail event) {

        try {
            executor.execute(() -> sendMail(event));

        } catch (RejectedExecutionException error) {
            log.warn("Recovery mail queue is full.");
        }
    }

    private void sendMail(RecoveryMail event) {

        try {
            JavaMailSender sender = senderProvider.getIfAvailable();

            if (sender == null || from.isBlank()) {
                return;
            }

            SimpleMailMessage message = new SimpleMailMessage();

            message.setFrom(from);
            message.setTo(event.recipient());
            message.setSubject(event.subject());
            message.setText(event.body());

            sender.send(message);

        } catch (RuntimeException error) {
            log.warn("Unable to deliver recovery email.");
        }
    }

    @PreDestroy
    public void shutdown() {
        executor.shutdownNow();
    }
}