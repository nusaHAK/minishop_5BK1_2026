
package at.hakspittal.minishop.controller;

import java.io.IOException;
//genaue berechnung von Geldbeträgen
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
import at.hakspittal.minishop.service.PdfGeneratorService;
import jakarta.servlet.http.HttpServletResponse;

// Alle Routen unter /admin/** sind in der SecurityConfig
// auf ROLE_ADMIN beschränkt.

// Hier wird die Grundadresse für deinen Controller festgelegt.
@RequestMapping("/admin/orders")
@Controller
public class AdminOrderController {
    
    // Speichert den OrderService, um Bestellungen abrufen
    // zu können. 
    private final OrderService order_service;
    //speichert PdfGeneratorService um PDF zu erstellen
    private final PdfGeneratorService pdfGeneratorService;

    // Der Service liefert Bestellungen und ihre
    // gespeicherten Kaufpreise.
    public AdminOrderController(OrderService orderService, PdfGeneratorService pdfGeneratorService) {

        //Spring Boot übergibt beim Erstellen des Controllers
        //automatisch den benötigten OrderService und pdfgeneratorservice
        this.order_service = orderService;
        this.pdfGeneratorService = pdfGeneratorService;
    }

    // Zeigt alle Bestellungen mit der neuesten Bestellung zuerst.
    //Diese Annotation legt fest, dass die Methode ausgeführt
    //wird, wenn der Administrator folgende Seite aufruft:
    //http://localhost:8080/admin/orders

    //Da oben bereits @RequestMapping("/admin/orders") steht,
    //musst du die Adresse nicht noch einmal angeben.
    @GetMapping

    // Methode zum Abrufen und Anzeigen aller Bestellungen.
    public String listOrders(Model model)  {

        //// Ruft alle Bestellungen über den Service ab
        // und speichert sie in einer Liste.

        //bedeutet, dass diese Liste mehrere Objekte
        //vom Typ Order enthält.
        List<Order> orders =
                order_service.getAllOrdersForAdmin();

        // Die Liste enthält Bestellnummer, Datum und
        // den Namen des Kunden.

        //damit übergeben wir die Liste an die html Datei
        model.addAttribute("orders", orders);

        //Damit sagst man Spring Boot, welche HTML-Datei
        //angezeigt werden soll.
        return "admin/admin_orders";
    }

    // Dynamische Route zum Anzeigen einer bestimmten
    // Bestellung anhand ihrer ID.

    //erstellt dynamische Routen, die auf eine bestimmte
    //Bestellung verweisen. {id} ist ein Platzhalter
    //für die Bestellnummer.
    @GetMapping("/{id}")

    //Damit wird die Bestellnummer aus der URL ausgelesen
    //und in der Variable id gespeichert.
    public String showOrder(@PathVariable Long id, Model model) {

        // Falls es die Bestellnummer nicht gibt,
        // wird eine echte 404-Antwort geliefert.

        //Der Service sucht nach der Bestellung
        //mit der übergebenen ID.
        Order order = order_service.getOrderDetails(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Bestellung nicht gefunden"));

        // Positionen werden einzeln auf zwei
        // Nachkommastellen gerundet.

        //Hier erstellt man eine leere Liste, in der die
        //berechneten Summen der einzelnen Produktpositionen
        //gespeichert werden.
        List<BigDecimal> lineTotals = new ArrayList<>();

        //Die Gesamtsumme wird am Anfang auf 0 gesetzt
        BigDecimal orderTotal = BigDecimal.ZERO;

        //for each schleife, Sie geht jedes bestellte Produkt
        //innerhalb der Bestellung einzeln durch.
        for (OrderProduct orderProduct : order.getOrderProducts()) {

            //eigentliche preisberechnung

            //gespeicherter kaupreis des produkts abgerufen
            //weil sich preise ändern können
            BigDecimal lineTotal = BigDecimal.valueOf(
                    orderProduct.getHistoricalPrice())

                    //Multipliziert zwei Zahlen miteinander.
                    //getQuantity() Liefert die bestellte Menge
                    //des Produkts.
                    .multiply(BigDecimal.valueOf(
                            orderProduct.getQuantity()))

                    //Rundet das Ergebnis kaufmännisch
                    //auf zwei Nachkommastellen.
                    .setScale(2, RoundingMode.HALF_UP);

            //Positionssummen speichern und Gesamtsumme berechnen

            //Fügt die gerade berechnete Positionssumme
            //zur Liste hinzu.
            lineTotals.add(lineTotal);

            //Addiert die aktuelle Positionssumme
            //zur bisherigen Gesamtsumme.
            orderTotal = orderTotal.add(lineTotal);
        }

        // Bestellung, Positionssummen und Gesamtsumme
        // werden an das Template übergeben.
        model.addAttribute("order", order);
        model.addAttribute("lineTotals", lineTotals);
        model.addAttribute("orderTotal", orderTotal);
        return "admin/admin_order_detail";
    }

    // http://localhost:8080/admin/orders/{id}/pdf
    @GetMapping("/{id}/pdf")
    public void downloadInvoicePdf(@PathVariable Long id, HttpServletResponse response) throws IOException {
        
        // Dem Browser mitteilen, dass die Antwort eine PDF-Datei ist
        response.setContentType("application/pdf");

        // Erzwingt den direkten Download der Datei mit der Bestellnummer im Dateinamen
        String headerKey = "Content-Disposition";
        String headerValue = "attachment; filename=Rechnung_" + id + ".pdf";
        response.setHeader(headerKey, headerValue);

        // PDF-Erstellung für genau diese Bestell-ID an deinen Service übergeben
        this.pdfGeneratorService.export(response, id);
    }
}


