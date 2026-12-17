package at.hakspittal.minishop.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import at.hakspittal.minishop.entity.Order;
import at.hakspittal.minishop.entity.PaymentMethod;
import at.hakspittal.minishop.service.OrderService;
import at.hakspittal.minishop.service.PaymentOrchestratorService;

// Controller für die Zahlungsseiten und PayPal-Rückleitungen
@Controller
public class PaymentController {

    private final OrderService orderService;
    private final PaymentOrchestratorService paymentOrchestratorService;

    public PaymentController(OrderService orderService,
                             PaymentOrchestratorService paymentOrchestratorService) {
        this.orderService = orderService;
        this.paymentOrchestratorService = paymentOrchestratorService;
    }

    // Seite zum Auswählen und Starten der Zahlung anzeigen
    @GetMapping("/payment/start/{orderId}")
    public String showPaymentStart(@PathVariable Long orderId, Model model) {
        Order order = orderService.getOwnedOrderForLoggedInUser(orderId);
        model.addAttribute("order", order);
        model.addAttribute("paymentMethods", PaymentMethod.values());
        return "payment/payment_start";
    }

    // Zahlung starten und weiterleiten
    @PostMapping("/payment/start/{orderId}")
    public String startPayment(@PathVariable Long orderId,
                               @RequestParam(defaultValue = "DUMMY") PaymentMethod paymentMethod,
                               Model model) {
        try {
            String redirectTarget = paymentOrchestratorService.startPayment(orderId, paymentMethod);
            return "redirect:" + redirectTarget;
        } catch (Exception e) {
            // Bei Fehler wieder auf die Startseite zurück und Meldung anzeigen
            Order order = orderService.getOwnedOrderForLoggedInUser(orderId);
            model.addAttribute("order", order);
            model.addAttribute("paymentMethods", PaymentMethod.values());
            model.addAttribute("errorMessage", e.getMessage());
            return "payment/payment_start";
        }
    }

    // Dummy-Zahlung bestätigen und auf Erfolgsseite leiten
    @GetMapping("/payment/dummy/confirm/{orderId}")
    public String confirmDummyPayment(@PathVariable Long orderId) {
        paymentOrchestratorService.confirmDummyPayment(orderId);
        return "redirect:/payment/success?orderId=" + orderId;
    }

    // Wird aufgerufen, wenn der Nutzer nach erfolgreicher PayPal-Zahlung zurückkommt
    @GetMapping("/payment/paypal/success")
    public String payPalSuccess(@RequestParam Long orderId,
                                @RequestParam(required = false) String token,
                                Model model) {
        try {
            paymentOrchestratorService.completePayPalPayment(orderId, token);
            return "redirect:/payment/success?orderId=" + orderId;
        } catch (Exception e) {
            Order order = orderService.getOwnedOrderForLoggedInUser(orderId);
            model.addAttribute("order", order);
            model.addAttribute("paymentMethods", PaymentMethod.values());
            model.addAttribute("errorMessage", "PayPal-Zahlung konnte nicht abgeschlossen werden: " + e.getMessage());
            return "payment/payment_start";
        }
    }

    // Wird aufgerufen, wenn der Nutzer bei PayPal abbricht
    @GetMapping("/payment/paypal/cancel")
    public String payPalCancel(@RequestParam Long orderId, Model model) {
        paymentOrchestratorService.cancelPayment(orderId, PaymentMethod.PAYPAL);
        Order order = orderService.getOwnedOrderForLoggedInUser(orderId);
        model.addAttribute("order", order);
        model.addAttribute("paymentMethods", PaymentMethod.values());
        model.addAttribute("errorMessage", "Die PayPal-Zahlung wurde abgebrochen.");
        return "payment/payment_start";
    }

    // Seite "Zahlung erfolgreich" anzeigen
    @GetMapping("/payment/success")
    public String paymentSuccess(@RequestParam Long orderId, Model model) {
        Order order = orderService.getOwnedOrderForLoggedInUser(orderId);
        model.addAttribute("order", order);
        return "payment/payment_success";
    }
}