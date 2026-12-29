package lk.nexora.api;

import lk.nexora.model.HardwareOrder;
import lk.nexora.model.PredefinedHardwareKit;
import lk.nexora.service.HardwareOrderService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/hardware")
@CrossOrigin(origins = "*")
public class HardwareOrderController {

    private final HardwareOrderService hardwareService;

    public HardwareOrderController(HardwareOrderService hardwareService) {
        this.hardwareService = hardwareService;
    }

    // Get all predefined kits
    @GetMapping("/kits")
    public List<PredefinedHardwareKit> getAllKits() {
        return hardwareService.getAllKits();
    }

    // Get predefined kit linked to a specific course
    @GetMapping("/kits/course/{courseId}")
    public PredefinedHardwareKit getKitByCourse(@PathVariable String courseId) {
        return hardwareService.getKitByCourseId(courseId);
    }

    // Admin/Shop: Add or update a predefined hardware kit
    @PostMapping("/kits")
    public PredefinedHardwareKit createKit(@RequestBody PredefinedHardwareKit kit) {
        return hardwareService.saveKit(kit);
    }

    // Student Checkout: Place Hardware Kit Order (CARD or COD)
    @PostMapping("/orders")
    public HardwareOrder placeOrder(@RequestBody Map<String, Object> body) {
        String studentId = (String) body.get("studentId");
        String studentName = (String) body.get("studentName");
        Long kitId = Long.valueOf(body.get("kitId").toString());
        int quantity = Integer.parseInt(body.getOrDefault("quantity", 1).toString());
        String paymentMethod = (String) body.get("paymentMethod"); // "CARD" or "COD"
        String deliveryAddress = (String) body.getOrDefault("deliveryAddress", "");

        return hardwareService.placeOrder(studentId, studentName, kitId, quantity, paymentMethod, deliveryAddress);
    }

    // Option A Payment Gateway: Confirm Sandbox Card Payment
    @PostMapping("/orders/{trackingId}/confirm-card-payment")
    public HardwareOrder confirmCardPayment(@PathVariable String trackingId,
                                            @RequestBody(required = false) Map<String, String> body) {
        String txId = body != null ? body.get("gatewayTransactionId") : null;
        return hardwareService.confirmSandboxCardPayment(trackingId, txId);
    }

    // Track single order by Tracking ID (e.g., NXR-2026-4101)
    @GetMapping("/orders/track/{trackingId}")
    public HardwareOrder trackOrder(@PathVariable String trackingId) {
        return hardwareService.getOrderByTrackingId(trackingId);
    }

    // Student's hardware orders ("My orders")
    @GetMapping("/orders/student/{studentId}")
    public List<HardwareOrder> getStudentOrders(@PathVariable String studentId) {
        return hardwareService.getOrdersByStudent(studentId);
    }

    // LiveZen Hardware Shop / Admin: View all orders
    @GetMapping("/orders")
    public List<HardwareOrder> getAllOrders() {
        return hardwareService.getAllOrders();
    }

    // LiveZen Hardware Shop / Admin: Update fulfillment status (Packed / Dispatched / In Transit / Delivered)
    @PatchMapping("/orders/{trackingId}/status")
    public HardwareOrder updateStatus(@PathVariable String trackingId, @RequestBody Map<String, String> body) {
        String newStatus = body.get("newStatus");
        String handler = body.getOrDefault("fulfillmentHandler", "LiveZen Hardware Shop");
        String remarks = body.getOrDefault("remarks", "");
        return hardwareService.updateFulfillmentStatus(trackingId, newStatus, handler, remarks);
    }
}
