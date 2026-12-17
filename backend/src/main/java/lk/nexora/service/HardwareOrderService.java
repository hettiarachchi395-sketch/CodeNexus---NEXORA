package lk.nexora.service;

import lk.nexora.model.HardwareOrder;
import lk.nexora.model.Payment;
import lk.nexora.model.PredefinedHardwareKit;
import lk.nexora.repo.HardwareOrderRepository;
import lk.nexora.repo.PaymentRepository;
import lk.nexora.repo.PredefinedHardwareKitRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class HardwareOrderService {

    private final PredefinedHardwareKitRepository kitRepo;
    private final HardwareOrderRepository orderRepo;
    private final PaymentRepository paymentRepo;

    public HardwareOrderService(PredefinedHardwareKitRepository kitRepo,
                                HardwareOrderRepository orderRepo,
                                PaymentRepository paymentRepo) {
        this.kitRepo = kitRepo;
        this.orderRepo = orderRepo;
        this.paymentRepo = paymentRepo;
    }

    public PredefinedHardwareKit saveKit(PredefinedHardwareKit kit) {
        return kitRepo.save(kit);
    }

    public PredefinedHardwareKit getKitByCourseId(String courseId) {
        return kitRepo.findByCourseId(courseId)
                .orElseThrow(() -> new RuntimeException("No predefined hardware kit for course: " + courseId));
    }

    public List<PredefinedHardwareKit> getAllKits() {
        return kitRepo.findAll();
    }

    @Transactional
    public HardwareOrder placeOrder(String studentId, String studentName, Long kitId, int quantity,
                                    String paymentMethod, String deliveryAddress) {
        PredefinedHardwareKit kit = kitRepo.findById(kitId)
                .orElseThrow(() -> new RuntimeException("Hardware kit not found"));

        if (kit.getStockQuantity() < quantity) {
            throw new RuntimeException("Insufficient stock for kit: " + kit.getName());
        }

        String method = paymentMethod.toUpperCase();
        if (!method.equals("CARD") && !method.equals("COD")) {
            throw new IllegalArgumentException("Payment method must be CARD or COD");
        }

        BigDecimal total = kit.getPrice().multiply(BigDecimal.valueOf(quantity));
        String trackingId = "NXR-2026-" + (1000 + (int) (Math.random() * 9000));

        HardwareOrder order = new HardwareOrder();
        order.setTrackingId(trackingId);
        order.setStudentId(studentId);
        order.setStudentName(studentName);
        order.setKitId(kit.getId());
        order.setQuantity(quantity);
        order.setUnitPrice(kit.getPrice());
        order.setTotalAmount(total);
        order.setPaymentMethod(method);
        order.setDeliveryAddress(deliveryAddress);
        order.setFulfillmentHandler("LiveZen Hardware Shop");

        if (method.equals("COD")) {
            order.setPaymentStatus("PENDING");
            order.setOrderStatus("CONFIRMED");
        } else {
            order.setPaymentStatus("PENDING");
            order.setOrderStatus("PENDING_PAYMENT");
        }

        HardwareOrder savedOrder = orderRepo.save(order);

        Payment payment = new Payment();
        payment.setOrderId(savedOrder.getId());
        payment.setMethod(method);
        payment.setProvider(method.equals("CARD") ? "SANDBOX_CARD_IPG" : "COD_LIVEZEN");
        payment.setPaymentReference("PAY-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        payment.setAmount(total);
        payment.setStatus(method.equals("CARD") ? "INITIATED" : "PENDING_COD");
        paymentRepo.save(payment);

        kit.setStockQuantity(kit.getStockQuantity() - quantity);
        kitRepo.save(kit);

        return savedOrder;
    }

    @Transactional
    public HardwareOrder confirmSandboxCardPayment(String trackingId, String gatewayTxId) {
        HardwareOrder order = getOrderByTrackingId(trackingId);
        order.setPaymentStatus("PAID");
        order.setOrderStatus("CONFIRMED");
        order.setUpdatedAt(LocalDateTime.now());
        orderRepo.save(order);

        paymentRepo.findByOrderId(order.getId()).ifPresent(p -> {
            p.setStatus("SUCCESS");
            p.setGatewayTransactionId(gatewayTxId != null ? gatewayTxId : "SBX-" + System.currentTimeMillis());
            p.setPaidAt(LocalDateTime.now());
            paymentRepo.save(p);
        });

        return order;
    }

    public HardwareOrder getOrderByTrackingId(String trackingId) {
        return orderRepo.findByTrackingId(trackingId)
                .orElseThrow(() -> new RuntimeException("Order not found for tracking ID: " + trackingId));
    }

    public List<HardwareOrder> getAllOrders() {
        return orderRepo.findAll();
    }

    public List<HardwareOrder> getOrdersByStudent(String studentId) {
        return orderRepo.findByStudentId(studentId);
    }

    @Transactional
    public HardwareOrder updateFulfillmentStatus(String trackingId, String newStatus, String handler, String remarks) {
        HardwareOrder order = getOrderByTrackingId(trackingId);
        order.setOrderStatus(newStatus);
        if (handler != null && !handler.isBlank()) {
            order.setFulfillmentHandler(handler);
        }
        if (remarks != null) {
            order.setRemarks(remarks);
        }
        if ("DELIVERED".equalsIgnoreCase(newStatus) && "COD".equalsIgnoreCase(order.getPaymentMethod())) {
            order.setPaymentStatus("PAID");
            paymentRepo.findByOrderId(order.getId()).ifPresent(p -> {
                p.setStatus("SUCCESS");
                p.setPaidAt(LocalDateTime.now());
                paymentRepo.save(p);
            });
        }
        order.setUpdatedAt(LocalDateTime.now());
        return orderRepo.save(order);
    }
}
