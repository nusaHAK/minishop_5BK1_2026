package at.hakspittal.minishop.service;

import at.hakspittal.minishop.entity.Order;
import at.hakspittal.minishop.entity.PaymentMethod;

// Gemeinsame Vorlage für Dummy- und PayPal-Service
public interface PaymentService {
    PaymentMethod supports(); // Welche Zahlungsart
    String initiatePayment(Order order); // Zahlung starten und Ziel-URL zurückgeben
    Order completePayment(Long orderId, String externalTokenOrOrderId); // Zahlung abschließen
    Order cancelPayment(Long orderId); // Zahlung abbrechen
}