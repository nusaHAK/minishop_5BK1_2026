package at.hakspittal.minishop.service;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import at.hakspittal.minishop.entity.Order;
import at.hakspittal.minishop.entity.PaymentMethod;
import at.hakspittal.minishop.repository.OrderRepository;

// Wählt den passenden PaymentService aus und prüft, ob die Bestellung dem User gehört
@Service
public class PaymentOrchestratorService {

    // Speichert zu jeder Zahlungsart den passenden Service
    private final Map<PaymentMethod, PaymentService> services = new EnumMap<>(PaymentMethod.class);
    private final OrderService orderService;
    private final OrderRepository orderRepository;

    // Alle PaymentService-Implementierungen automatisch einsammeln
    public PaymentOrchestratorService(List<PaymentService> paymentServices,
                                      OrderService orderService,
                                      OrderRepository orderRepository) {
        for (PaymentService service : paymentServices) {
            services.put(service.supports(), service);
        }
        this.orderService = orderService;
        this.orderRepository = orderRepository;
    }

    // Zahlung starten
    @Transactional
    public String startPayment(Long orderId, PaymentMethod method) {
        // Prüfen, ob die Bestellung dem eingeloggten User gehört
        Order order = orderService.getOwnedOrderForLoggedInUser(orderId);

        // Zahlungsart speichern (Standard: DUMMY)
        PaymentMethod selectedMethod = (method != null) ? method : PaymentMethod.DUMMY;
        order.setPaymentMethod(selectedMethod);
        orderRepository.save(order);

        // Passenden Service aufrufen
        PaymentService service = resolveService(selectedMethod);
        return service.initiatePayment(order);
    }

    // Dummy-Zahlung abschließen
    @Transactional
    public Order confirmDummyPayment(Long orderId) {
        orderService.getOwnedOrderForLoggedInUser(orderId);
        return resolveService(PaymentMethod.DUMMY).completePayment(orderId, null);
    }

    // PayPal-Zahlung abschließen
    @Transactional
    public Order completePayPalPayment(Long orderId, String token) {
        orderService.getOwnedOrderForLoggedInUser(orderId);
        return resolveService(PaymentMethod.PAYPAL).completePayment(orderId, token);
    }

    // Zahlung abbrechen
    @Transactional
    public Order cancelPayment(Long orderId, PaymentMethod method) {
        orderService.getOwnedOrderForLoggedInUser(orderId);
        return resolveService(method != null ? method : PaymentMethod.DUMMY).cancelPayment(orderId);
    }

    // Service zur Zahlungsart finden
    private PaymentService resolveService(PaymentMethod method) {
        PaymentService service = services.get(method);
        if (service == null) {
            throw new IllegalArgumentException("Unbekannte Zahlungsart: " + method);
        }
        return service;
    }
}