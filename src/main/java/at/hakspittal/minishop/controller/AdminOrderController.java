package at.hakspittal.minishop.controller;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.server.ResponseStatusException;

import at.hakspittal.minishop.entity.Order;
import at.hakspittal.minishop.entity.OrderProduct;
import at.hakspittal.minishop.service.OrderService;

// Alle Routen unter /admin/** sind in der SecurityConfig auf ROLE_ADMIN beschränkt.
@RequestMapping("/admin/orders")
@Controller
public class AdminOrderController {

    private final OrderService order_service;

    // Der Service liefert Bestellungen und ihre gespeicherten Kaufpreise.
    public AdminOrderController(OrderService orderService) {
        this.order_service = orderService;
    }

    // Zeigt alle Bestellungen mit der neuesten Bestellung zuerst.
    @GetMapping
    public String listOrders(Model model) {
        List<Order> orders = order_service.getAllOrdersForAdmin();

        // Die Liste enthält Bestellnummer, Datum und den Namen des Kunden.
        model.addAttribute("orders", orders);
        return "admin/admin_orders";
    }

    // Zeigt die vollständigen Daten einer einzelnen Bestellung.
    @GetMapping("/{id}")
    public String showOrder(@PathVariable Long id, Model model) {
        // Falls es die Bestellnummer nicht gibt, wird eine echte 404-Antwort geliefert.
        Order order = order_service.getOrderDetails(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Bestellung nicht gefunden"));

        // Positionen werden einzeln auf zwei Nachkommastellen gerundet.
        List<BigDecimal> lineTotals = new ArrayList<>();
        BigDecimal orderTotal = BigDecimal.ZERO;
        for (OrderProduct orderProduct : order.getOrderProducts()) {
            BigDecimal lineTotal = BigDecimal.valueOf(orderProduct.getHistoricalPrice())
                    .multiply(BigDecimal.valueOf(orderProduct.getQuantity()))
                    .setScale(2, RoundingMode.HALF_UP);
            lineTotals.add(lineTotal);
            orderTotal = orderTotal.add(lineTotal);
        }

        // Bestellung, Positionssummen und Gesamtsumme werden an das Template übergeben.
        model.addAttribute("order", order);
        model.addAttribute("lineTotals", lineTotals);
        model.addAttribute("orderTotal", orderTotal);
        return "admin/admin_order_detail";
    }
}
