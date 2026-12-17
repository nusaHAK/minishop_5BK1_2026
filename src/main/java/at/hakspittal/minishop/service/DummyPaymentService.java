package at.hakspittal.minishop.service;

import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import at.hakspittal.minishop.entity.Order;
import at.hakspittal.minishop.entity.PaymentMethod;
import at.hakspittal.minishop.entity.PaymentStatus;
import at.hakspittal.minishop.repository.OrderRepository;

// Simulierte Zahlung ohne echten Anbieter
@Service
public class DummyPaymentService implements PaymentService {

    private final OrderRepository orderRepository;

    public DummyPaymentService(OrderRepository orderRepository) {
        this.orderRepository = orderRepository;
    }

    @Override
    public PaymentMethod supports() {
        return PaymentMethod.DUMMY;
    }

    // Auf PENDING setzen und zur Dummy-Bestätigung leiten
    @Override
    @Transactional //alles oder nichts-Prizip
    public String initiatePayment(Order order) {
        order.setPaymentMethod(PaymentMethod.DUMMY);
        order.setPaymentStatus(PaymentStatus.PENDING);
        orderRepository.save(order);
        return "/payment/dummy/confirm/" + order.getId();
    }

    // Bestellung als bezahlt (PAID) markieren und Dummy-Referenz speichern
    @Override
    @Transactional
    public Order completePayment(Long orderId, String externalTokenOrOrderId) {
        Order order = orderRepository.findDetailedById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Bestellung nicht gefunden."));

        order.setPaymentMethod(PaymentMethod.DUMMY);
        order.setPaymentStatus(PaymentStatus.PAID);
        if (order.getPaymentReference() == null || order.getPaymentReference().isBlank()) {
            order.setPaymentReference("DUMMY-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        }
        return orderRepository.save(order);
    }

    // Bestellung als abgebrochen (CANCELLED) markieren
    @Override
    @Transactional
    public Order cancelPayment(Long orderId) {
        Order order = orderRepository.findDetailedById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Bestellung nicht gefunden."));

        order.setPaymentStatus(PaymentStatus.CANCELLED);
        return orderRepository.save(order);
    }
}