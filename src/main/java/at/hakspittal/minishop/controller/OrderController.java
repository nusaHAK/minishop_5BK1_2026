package at.hakspittal.minishop.controller;

import java.io.IOException;
import java.security.Principal;
import java.util.ArrayList;
import java.util.List;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;

import at.hakspittal.minishop.entity.CartItem;
import at.hakspittal.minishop.entity.Order;
import at.hakspittal.minishop.entity.ShippingAddress;
import at.hakspittal.minishop.service.CartService;
import at.hakspittal.minishop.service.OrderService;
import at.hakspittal.minishop.service.PdfGeneratorService;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;


@Controller
public class OrderController {
    //OrderService speichert die Bestellung in der Datenbank
    private final OrderService order_service;

    //Cart Service wird benötigt, da die aktuellen Daten aus dem Warenkorb dort liegen
    private final CartService cart_service;

    private final PdfGeneratorService pdfGeneratorService;

    public OrderController(OrderService order_service, CartService cart_service, PdfGeneratorService pdfGeneratorService) {
        this.order_service = order_service;
        this.cart_service = cart_service;
        this.pdfGeneratorService = pdfGeneratorService;
    }

    @GetMapping("order/new")
    public String viewOrderNewPage(HttpSession session, Model model) {

        //erstllt in der var. items eine liste mit den gepeicherten items in cart
        List<CartItem> items = cart_service.getItems(session);

        if (items.isEmpty()) {
            return "redirect:/cart";
        }

        //speicher die Items unter dem Namen cart Items View ins Model
        model.addAttribute("cartItemsView", items);
        model.addAttribute("cartCountView", cart_service.getItemCount(session));
        model.addAttribute("cartTotalView", cart_service.getTotal(session));

        //Leeres Shipping Address Objekt, das über das Formular befüllt wird
        model.addAttribute("shippingAddress", new ShippingAddress());

        //Seitennamen laut Projektvereinbarung: templates/order/order_form.html
        return "order/order_form";
    }

    //Nach Klick auf Kostenpflichtig bestellen zur confirmation Seite weiterleiten
    @PostMapping("order/confirmation")
    public String submitOrder(@Valid @ModelAttribute ShippingAddress shippingAddress, BindingResult result,
                              HttpSession session, Model model) {

        List<CartItem>items = cart_service.getItems(session);

        //speicher die Items unter dem Namen cart Items View ins Model
        // NEU: new ArrayList<>(items) legt eine KOPIE der Liste an. cart_service.clear(session) leert
        //      weiter unten die Original-Liste im Warenkorb. Ohne Kopie wäre die Tabelle auf der
        //      Bestätigungsseite leer, weil das Model sonst auf dieselbe (dann leere) Liste zeigt.
        model.addAttribute("cartItemsView", new ArrayList<>(items));
        model.addAttribute("cartCountView", cart_service.getItemCount(session));
        model.addAttribute("cartTotalView", cart_service.getTotal(session));

        //Adresse nicht richtig ausgefüllt -> Formular mit den Fehlermeldungen nochmal anzeigen
        //(gleich wie in AdminProductController.saveProduct)
        if (result.hasErrors()) {
            return "order/order_form";
        }

        //Bestellung über den OrderService speichern
        //createOrder meldet Probleme (z. B. leerer Warenkorb, Produkt inzwischen gelöscht) mit einer
        //IllegalArgumentException -> abfangen wie in AuthController.processRegistration

        Order order; // NEU: Variable außerhalb vom try-Block anlegen, damit wir unten auf order.getId() zugreifen können
        try {
            order = order_service.createOrder(shippingAddress, items); // GEÄNDERT: ohne "Order " davor und ohne model.addAttribute
        } catch (IllegalArgumentException e) {
            model.addAttribute("errorMessage", e.getMessage());
            return "order/order_form";
        }

        // Warenkorb nach dem Bestellen leeren
        cart_service.clear(session);

        // GEÄNDERT: statt "order/order_confirm" jetzt Weiterleitung zur Zahlungsseite
        return "redirect:/payment/start/" + order.getId();
    }

    @GetMapping("/order/order_customers")
    public String viewOrderCustomer(Principal principal, Model model) {
        try {
            //Security context holder = dort ist gespeichert wer aktuell eingeloggt ist
            //Im Authentication Objekt stehen die Benutzer Daten Daten
            //getContext und getAuthentication da es verschachtelt ist
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            String username = (authentication != null) ? authentication.getName() : "";

            List<Order> orders = order_service.getOrdersForLoggedInUser();

            model.addAttribute("username", username);
            model.addAttribute("orders", orders);

            return "order/order_customers";
        } catch (IllegalArgumentException e) {
            return "redirect:/login";
        }
    }


    @GetMapping("/order/{id}/pdf")
    public void downloadCustomerInvoicePdf(@PathVariable Long id,
                                        HttpServletResponse response) throws IOException {
        // 1. Prüfen, ob die Bestellung wirklich dem eingeloggten Kunden gehört
        order_service.getOwnedOrderForLoggedInUser(id);

        // 2. PDF-Antwort vorbereiten und erzeugen
        response.setContentType("application/pdf");
        response.setHeader("Content-Disposition", "attachment; filename=Rechnung_" + id + ".pdf");

        this.pdfGeneratorService.export(response, id);
    }

}

    




