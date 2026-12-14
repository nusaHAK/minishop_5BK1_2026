package at.hakspittal.minishop.service;

import java.awt.Color;
import java.io.IOException;
import java.io.InputStream;
import java.time.format.DateTimeFormatter;
import java.util.List;

import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import com.lowagie.text.BadElementException;
import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.Image;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;

import at.hakspittal.minishop.entity.Order;
import at.hakspittal.minishop.entity.OrderProduct;
import at.hakspittal.minishop.entity.ShippingAddress;
import at.hakspittal.minishop.entity.User;
import at.hakspittal.minishop.repository.OrderProductRepository;
import at.hakspittal.minishop.repository.OrderRepository;
import jakarta.servlet.http.HttpServletResponse;

// @Service markiert diese Klasse als Geschäftslogik-Komponente für Spring Boot
@Service
public class PdfGeneratorService {

    // Pfad im Classpath (entspricht src/main/resources/static/images/logo.png)
    private static final String LOGO_CLASSPATH = "static/images/logo.png";

    // Repositories für den Datenbankzugriff auf Bestellungen und Bestellpositionen
    private final OrderRepository orderRepository;
    private final OrderProductRepository orderProductRepository;

    // Konstruktor-Injection: Spring übergibt automatisch die fertigen Repository-Instanzen
    public PdfGeneratorService(OrderRepository orderRepository, OrderProductRepository orderProductRepository) {
        this.orderRepository = orderRepository;
        this.orderProductRepository = orderProductRepository;
    }

    /**
     * Erzeugt on-the-fly eine PDF-Rechnung für eine bestimmte Bestellung
     * und schreibt sie direkt in den OutputStream der HTTP-Antwort.
     */
    public void export(HttpServletResponse response, Long orderId) throws IOException {

        // 1. Gewünschte Bestellung anhand ihrer ID aus der Tabelle 'orders' laden
        // Falls die ID nicht existiert, wird eine Exception geworfen
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Bestellung mit ID " + orderId + " nicht gefunden."));

        // 2. Alle zugehörigen Produktpositionen aus der Tabelle 'order_product' herausfiltern
        List<OrderProduct> items = orderProductRepository.findAll().stream()
                .filter(op -> op.getOrder().getId().equals(orderId))
                .toList();

        // 3. Neues DIN-A4-Dokument mit 40pt Seitenrand erstellen (try-with-resources schließt es am Ende automatisch)
        try (Document document = new Document(PageSize.A4, 40, 40, 40, 40)) {

            // Verknüpft das PDF-Dokument direkt mit dem Browser-Download-Stream
            PdfWriter.getInstance(document, response.getOutputStream());
            document.open();

            // Schriftarten und Schriftgrößen für Überschriften und normalen Text festlegen
            Font fontShop = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 20);
            Font fontTitle = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16);
            Font fontBold = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12);
            Font fontParagraph = FontFactory.getFont(FontFactory.HELVETICA, 12);

            // --- ABSCHNITT 1: SUS-Logo & Shop-Name / Firmenkopf ---
            PdfPTable headerTable = new PdfPTable(2);
            headerTable.setWidthPercentage(100);
            headerTable.setWidths(new float[]{1f, 3f});

            PdfPCell logoCell = new PdfPCell();
            logoCell.setBorder(PdfPCell.NO_BORDER);
            logoCell.setVerticalAlignment(Element.ALIGN_MIDDLE);

            Image logo = loadLogoImage(45f); // Max. Höhe 45pt
            if (logo != null) {
                logoCell.addElement(logo);
            }
            headerTable.addCell(logoCell);

            PdfPCell shopCell = new PdfPCell();
            shopCell.setBorder(PdfPCell.NO_BORDER);
            shopCell.setVerticalAlignment(Element.ALIGN_MIDDLE);
            Paragraph shopHeader = new Paragraph("SUS Shopping", fontShop);
            shopHeader.setAlignment(Paragraph.ALIGN_RIGHT);
            shopCell.addElement(shopHeader);
            headerTable.addCell(shopCell);

            document.add(headerTable);

            // --- ABSCHNITT 2: Rechnungsnummer & Bestelldatum ---
            Paragraph title = new Paragraph("Rechnung Nr.: RE-" + order.getId(), fontTitle);
            title.setSpacingBefore(15); // Abstand nach oben
            document.add(title);

            // Datum aus der Datenbank in ein lesbares deutsches Format umwandeln
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");
            Paragraph dateParagraph = new Paragraph("Bestelldatum: " + order.getOrderDate().format(formatter), fontParagraph);
            dateParagraph.setSpacingAfter(15); // Abstand nach unten zur Adresse
            document.add(dateParagraph);

            // --- ABSCHNITT 3: Kundendaten & Lieferadresse (aus 'users' und 'shipping_address') ---
            User user = order.getUser();
            ShippingAddress address = order.getShippingAddress();

            document.add(new Paragraph("Kundendaten & Lieferadresse:", fontBold));
            document.add(new Paragraph(address.getName() + " (" + user.getEmail() + ")", fontParagraph));
            document.add(new Paragraph(address.getStreet(), fontParagraph));

            Paragraph cityLine = new Paragraph(address.getZipCode() + " " + address.getCity() + ", " + address.getCountry(), fontParagraph);
            cityLine.setSpacingAfter(20); // Abstand vor der Produkttabelle
            document.add(cityLine);

            // --- ABSCHNITT 4: Tabelle der bestellten Produkte ---
            PdfPTable table = new PdfPTable(4); // Tabelle mit 4 Spalten anlegen
            table.setWidthPercentage(100);      // Tabelle nutzt die volle Seitenbreite
            table.setWidths(new float[]{4f, 1.5f, 2f, 2.5f}); // Relative Spaltenbreiten festlegen

            // Tabellenkopf (Spaltenüberschriften) erstellen und grau hinterlegen
            String[] headers = {"Produkt", "Anzahl", "Einzelpreis", "Gesamt"};
            for (String h : headers) {
                PdfPCell cell = new PdfPCell(new Phrase(h, fontBold));
                cell.setBackgroundColor(new Color(235, 235, 235));
                cell.setPadding(6);
                table.addCell(cell);
            }

            // Variable zum Aufaddieren der Gesamtsumme aller Positionen
            double totalSum = 0.0;

            // Jede bestellte Position aus der Datenbank als eigene Tabellenzeile einfügen
            for (OrderProduct item : items) {
                // Wichtig: historicalPrice nutzen, falls sich der Shop-Preis später geändert hat
                double unitPrice = item.getHistoricalPrice();
                double rowTotal = unitPrice * item.getQuantity();
                totalSum += rowTotal;

                // Produktname und Marke kombinieren
                String productLabel = item.getProduct().getName() + " (" + item.getProduct().getBrand() + ")";

                // Spalte 1: Produktname (linksbündig)
                PdfPCell cellName = new PdfPCell(new Phrase(productLabel, fontParagraph));
                cellName.setPadding(6);
                table.addCell(cellName);

                // Spalte 2: Bestellmenge (zentriert)
                PdfPCell cellQty = new PdfPCell(new Phrase(String.valueOf(item.getQuantity()), fontParagraph));
                cellQty.setHorizontalAlignment(Element.ALIGN_CENTER);
                cellQty.setPadding(6);
                table.addCell(cellQty);

                // Spalte 3: Einzelpreis auf 2 Nachkommastellen formatiert (rechtsbündig)
                PdfPCell cellUnit = new PdfPCell(new Phrase(String.format("%.2f €", unitPrice), fontParagraph));
                cellUnit.setHorizontalAlignment(Element.ALIGN_RIGHT);
                cellUnit.setPadding(6);
                table.addCell(cellUnit);

                // Spalte 4: Zeilensumme auf 2 Nachkommastellen formatiert (rechtsbündig)
                PdfPCell cellTotal = new PdfPCell(new Phrase(String.format("%.2f €", rowTotal), fontParagraph));
                cellTotal.setHorizontalAlignment(Element.ALIGN_RIGHT);
                cellTotal.setPadding(6);
                table.addCell(cellTotal);
            }

            // Fertige Tabelle dem PDF hinzufügen
            document.add(table);

            // --- ABSCHNITT 5: Gesamtsumme unterhalb der Tabelle ---
            Paragraph totalParagraph = new Paragraph(String.format("Gesamtsumme: %.2f €", totalSum), fontTitle);
            totalParagraph.setAlignment(Paragraph.ALIGN_RIGHT);
            totalParagraph.setSpacingBefore(15);
            document.add(totalParagraph);
        }
    }

    /**
     * Lädt das Logo aus dem Classpath und skaliert es proportional auf die gewünschte Maximalhöhe.
     */
    private Image loadLogoImage(float maxHeight) throws IOException {
        ClassPathResource resource = new ClassPathResource(LOGO_CLASSPATH);
        if (!resource.exists()) {
            return null;
        }
        try (InputStream is = resource.getInputStream()) {
            byte[] bytes = is.readAllBytes();
            Image img = Image.getInstance(bytes);
            img.scaleToFit(140f, maxHeight);
            return img;
        } catch (BadElementException e) {
            throw new IOException("Logo-Bild konnte nicht als PDF-Element geladen werden.", e);
        }
    }
}