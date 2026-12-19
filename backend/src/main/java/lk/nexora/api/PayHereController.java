package lk.nexora.api;

import lk.nexora.model.HardwareOrder;
import lk.nexora.model.Payment;
import lk.nexora.repo.HardwareOrderRepository;
import lk.nexora.repo.PaymentRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/payments/payhere")
@CrossOrigin(origins = "http://localhost:5173")
public class PayHereController {

    private final HardwareOrderRepository orderRepo;
    private final PaymentRepository paymentRepo;

    @Value("${payhere.merchant.id}")
    private String merchantId;

    @Value("${payhere.merchant.secret}")
    private String merchantSecret;

    @Value("${payhere.currency:LKR}")
    private String currency;

    public PayHereController(HardwareOrderRepository orderRepo, PaymentRepository paymentRepo) {
        this.orderRepo = orderRepo;
        this.paymentRepo = paymentRepo;
    }

    /**
     * 1. Secure Hash Generation:
     * Fetches the real totalAmount from PostgreSQL instead of trusting frontend input.
     */
    @PostMapping("/hash")
    public ResponseEntity<?> generateHash(@RequestBody Map<String, Object> body) {
        try {
            String orderId = String.valueOf(body.get("orderId"));
            if (orderId == null || orderId.isBlank() || "null".equals(orderId)) {
                return ResponseEntity.badRequest().body(Map.of("error", "orderId is required"));
            }

            Optional<HardwareOrder> orderOpt = orderRepo.findByTrackingId(orderId);
            if (orderOpt.isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of("error", "Order not found: " + orderId));
            }

            HardwareOrder order = orderOpt.get();
            BigDecimal amountValue = new BigDecimal(String.valueOf(order.getTotalAmount())).setScale(2, RoundingMode.HALF_UP);
                  
            String amountFormatted = amountValue.toPlainString(); // e.g. "8500.00"

            String hashedSecret = md5(merchantSecret).toUpperCase();
            String raw = merchantId + orderId + amountFormatted + currency + hashedSecret;
            String hash = md5(raw).toUpperCase();

            return ResponseEntity.ok(Map.of(
                    "merchantId", merchantId,
                    "orderId", orderId,
                    "amount", amountFormatted,
                    "currency", currency,
                    "hash", hash
            ));
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Failed to generate PayHere hash: " + e.getMessage()));
        }
    }

    /**
     * 2. PayHere Server-to-Server Webhook (notify_url):
     * Verifies MD5 signature (md5sig) and updates order & payment status on success.
     */
    @PostMapping("/notify")
    public ResponseEntity<String> handlePayHereNotify(@RequestParam Map<String, String> params) {
        try {
            String returnedMerchantId = params.getOrDefault("merchant_id", "");
            String orderId = params.getOrDefault("order_id", "");
            String payhereAmount = params.getOrDefault("payhere_amount", "");
            String payhereCurrency = params.getOrDefault("payhere_currency", "");
            String statusCode = params.getOrDefault("status_code", "");
            String md5sig = params.getOrDefault("md5sig", "");
            String paymentId = params.getOrDefault("payment_id", "");

            // Verify signature: merchant_id + order_id + payhere_amount + payhere_currency + status_code + UPPER(MD5(secret))
            String hashedSecret = md5(merchantSecret).toUpperCase();
            String localMd5Sig = md5(
                    returnedMerchantId + orderId + payhereAmount + payhereCurrency + statusCode + hashedSecret
            ).toUpperCase();

            if (!localMd5Sig.equals(md5sig)) {
                return ResponseEntity.badRequest().body("Invalid signature");
            }

            // status_code == "2" means Payment Success
            if ("2".equals(statusCode)) {
                orderRepo.findByTrackingId(orderId).ifPresent(order -> {
                    if (!"CONFIRMED".equalsIgnoreCase(order.getOrderStatus())) {
                        order.setOrderStatus("CONFIRMED");
                        orderRepo.save(order);
                    }
                    paymentRepo.findByOrderId(order.getId()).ifPresent(payment -> {
                         payment.setStatus("PAID");
                         payment.setGatewayTransactionId(paymentId);
                         payment.setPaidAt(java.time.LocalDateTime.now());
                         paymentRepo.save(payment);
                    });
                });
            }

            return ResponseEntity.ok("OK");
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body("Webhook error: " + e.getMessage());
        }
    }

    private String md5(String input) throws Exception {
        MessageDigest md = MessageDigest.getInstance("MD5");
        byte[] digest = md.digest(input.getBytes(StandardCharsets.UTF_8));
        StringBuilder sb = new StringBuilder();
        for (byte b : digest) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }
}
