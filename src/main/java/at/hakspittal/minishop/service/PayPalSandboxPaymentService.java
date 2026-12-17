package at.hakspittal.minishop.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;

import at.hakspittal.minishop.entity.Order;
import at.hakspittal.minishop.entity.OrderProduct;
import at.hakspittal.minishop.entity.PaymentMethod;
import at.hakspittal.minishop.entity.PaymentStatus;
import at.hakspittal.minishop.repository.OrderRepository;

// Service für Zahlungen über die PayPal Sandbox API
@Service
public class PayPalSandboxPaymentService implements PaymentService {

    private final OrderRepository orderRepository;

    // RestClient = Werkzeug von Spring, um HTTP-Anfragen (GET/POST) an andere Server (hier PayPal) zu senden
    private final RestClient restClient;

    // Zugangsdaten und URLs aus application.properties
    private final String clientId;
    private final String clientSecret;
    private final String baseUrl;
    private final String appBaseUrl;

    // Konstruktor: Spring füllt die @Value-Felder automatisch aus application.properties
    public PayPalSandboxPaymentService(
            OrderRepository orderRepository,
            @Value("${paypal.client-id:}") String clientId,
            @Value("${paypal.client-secret:}") String clientSecret,
            @Value("${paypal.base-url:https://api-m.sandbox.paypal.com}") String baseUrl,
            @Value("${app.base-url:http://localhost:8080}") String appBaseUrl) {
        this.orderRepository = orderRepository;
        this.restClient = RestClient.create(); // Erzeugt einen neuen RestClient
        this.clientId = clientId;
        this.clientSecret = clientSecret;
        this.baseUrl = baseUrl;
        this.appBaseUrl = appBaseUrl;
    }

    // Dieser Service ist für PaymentMethod.PAYPAL zuständig
    @Override
    public PaymentMethod supports() {
        return PaymentMethod.PAYPAL;
    }

    // Startet die PayPal-Zahlung und gibt die URL zurück, auf der der Nutzer bei PayPal freigibt
    @Override
    @Transactional // Datenbankänderungen laufen als Einheit ("alles oder nichts")
    public String initiatePayment(Order order) {
        // Prüfen, ob Client ID und Secret überhaupt ausgefüllt sind
        if (clientId == null || clientId.isBlank() || clientSecret == null || clientSecret.isBlank()) {
            throw new IllegalStateException("PayPal Sandbox Credentials fehlen in application.properties.");
        }

        // 1. Zuerst ein Access-Token von PayPal holen (damit wir uns ausweisen dürfen)
        String accessToken = fetchAccessToken();

        // 2. Gesamtbetrag der Bestellung aus den Positionen berechnen
        BigDecimal totalAmount = calculateOrderTotal(order);

        // 3. Anfrage-Daten (Body) für eine neue PayPal-Order zusammenbauen.
        // Map.of(...) erstellt ein Schlüssel-Wert-Paar (wie ein JSON-Objekt: {"key": "value"})
        Map<String, Object> payload = Map.of(
                "intent", "CAPTURE", // "CAPTURE" = Zahlung nach Zustimmung direkt einziehen
                "purchase_units", List.of( // List.of(...) = eine Liste mit Einträgen (wie ein JSON-Array [...])
                        Map.of(
                                "reference_id", String.valueOf(order.getId()), // Unsere Bestellnummer als Referenz
                                "amount", Map.of(
                                        "currency_code", "EUR", // Währung Euro
                                        "value", totalAmount.toPlainString() // Betrag als Text, z. B. "29.90"
                                )
                        )
                ),
                "payment_source", Map.of(
                        "paypal", Map.of(
                                "experience_context", Map.of(
                                        // Wohin PayPal nach erfolgreicher Zahlung zurückleitet
                                        "return_url", appBaseUrl + "/payment/paypal/success?orderId=" + order.getId(),
                                        // Wohin PayPal leitet, wenn der Nutzer abbricht
                                        "cancel_url", appBaseUrl + "/payment/paypal/cancel?orderId=" + order.getId()
                                )
                        )
                )
        );

        // 4. POST-Anfrage an PayPal schicken, um eine Order anzulegen.
        // PayPal antwortet mit JSON, das wir in ein PayPalOrderResponse-Objekt umwandeln lassen.
        PayPalOrderResponse response = restClient.post()
                .uri(baseUrl + "/v2/checkout/orders")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken) // Token im Header mitschicken
                .contentType(MediaType.APPLICATION_JSON) // Wir senden JSON
                .body(payload) // Unsere Daten mitgeben
                .retrieve() // Antwort abrufen
                .body(PayPalOrderResponse.class); // JSON in Java-Klasse umwandeln (kein unsicheres Map-Casting nötig!)

        if (response == null || response.id() == null) {
            throw new IllegalStateException("Keine gültige Antwort von PayPal erhalten.");
        }

        // 5. PayPal-Order-ID in unserer Bestellung speichern und Status auf PENDING setzen
        order.setPaymentMethod(PaymentMethod.PAYPAL);
        order.setPaymentStatus(PaymentStatus.PENDING);
        order.setPaymentReference(response.id());
        orderRepository.save(order);

        // 6. Link suchen, auf dem der Nutzer bei PayPal zustimmt.
        // PayPal schickt eine Liste von Links mit ("rel" = Art des Links, "href" = Ziel-URL).
        if (response.links() != null) {
            for (PayPalLink link : response.links()) {
                // "payer-action" oder "approve" ist der Link, zu dem der Browser geleitet werden muss
                if ("payer-action".equals(link.rel()) || "approve".equals(link.rel())) {
                    return link.href();
                }
            }
        }

        throw new IllegalStateException("Keine Approval-URL von PayPal erhalten.");
    }

    // Wird aufgerufen, wenn der Nutzer von PayPal auf unsere return_url zurückkommt.
    // Hier wird das Geld bei PayPal endgültig eingezogen ("capture") und die Bestellung auf PAID gesetzt.
    @Override
    @Transactional
    public Order completePayment(Long orderId, String externalTokenOrOrderId) {
        Order order = orderRepository.findDetailedById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Bestellung nicht gefunden."));

        // PayPal schickt im Query-Parameter "token" die PayPal-Order-ID mit.
        // Falls kein "token" mitkam, nehmen wir die gespeicherte paymentReference aus der Bestellung.
        String paypalOrderId = (externalTokenOrOrderId != null && !externalTokenOrOrderId.isBlank())
                ? externalTokenOrOrderId
                : order.getPaymentReference();

        if (paypalOrderId == null || paypalOrderId.isBlank()) {
            throw new IllegalStateException("Keine PayPal-Order-ID vorhanden.");
        }

        // Wieder ein Access-Token holen
        String accessToken = fetchAccessToken();

        // POST-Aufruf an /capture, damit PayPal die Zahlung abschließt / einzieht
        restClient.post()
                .uri(baseUrl + "/v2/checkout/orders/" + paypalOrderId + "/capture")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
                .contentType(MediaType.APPLICATION_JSON)
                .retrieve()
                .toBodilessEntity(); // Antwort-Body wird hier nicht weiter benötigt

        // Bestellung in unserer Datenbank als bezahlt (PAID) markieren
        order.setPaymentMethod(PaymentMethod.PAYPAL);
        order.setPaymentStatus(PaymentStatus.PAID);
        order.setPaymentReference(paypalOrderId);
        return orderRepository.save(order);
    }

    // Wird aufgerufen, wenn der Nutzer bei PayPal abbricht -> Status auf CANCELLED setzen
    @Override
    @Transactional
    public Order cancelPayment(Long orderId) {
        Order order = orderRepository.findDetailedById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Bestellung nicht gefunden."));

        order.setPaymentStatus(PaymentStatus.CANCELLED);
        return orderRepository.save(order);
    }

    // Holt ein OAuth2-Access-Token von PayPal mithilfe von Client ID und Client Secret
    private String fetchAccessToken() {
        // Client ID und Secret mit Doppelpunkt verbinden und Base64-kodieren (Standard für Basic Auth)
        String auth = Base64.getEncoder().encodeToString(
                (clientId + ":" + clientSecret).getBytes(StandardCharsets.UTF_8));

        PayPalTokenResponse tokenResponse = restClient.post()
                .uri(baseUrl + "/v1/oauth2/token")
                .header(HttpHeaders.AUTHORIZATION, "Basic " + auth)
                .contentType(MediaType.APPLICATION_FORM_URLENCODED) // Formulardaten statt JSON
                .body("grant_type=client_credentials")
                .retrieve()
                .body(PayPalTokenResponse.class);

        if (tokenResponse == null || tokenResponse.accessToken() == null) {
            throw new IllegalStateException("PayPal Access-Token konnte nicht abgerufen werden.");
        }

        return tokenResponse.accessToken();
    }

    // Berechnet den Gesamtbetrag der Bestellung (Preis * Menge für jedes Produkt) auf 2 Nachkommastellen
    private BigDecimal calculateOrderTotal(Order order) {
        BigDecimal sum = BigDecimal.ZERO;
        if (order.getOrderProducts() != null) {
            for (OrderProduct op : order.getOrderProducts()) {
                BigDecimal price = BigDecimal.valueOf(op.getHistoricalPrice());
                sum = sum.add(price.multiply(BigDecimal.valueOf(op.getQuantity())));
            }
        }
        return sum.setScale(2, RoundingMode.HALF_UP);
    }

    // --- Kleine Hilfs-Records (Datenklassen) für die JSON-Antworten von PayPal ---
    // Ein "record" ist in Java eine kompakte Klasse nur zum Halten von Daten.

    // Antwort beim Anlegen einer PayPal-Order: enthält die ID und die Links
    private record PayPalOrderResponse(String id, List<PayPalLink> links) {
    }

    // Ein einzelner Link aus der PayPal-Antwort: z. B. rel="payer-action", href="https://www.sandbox.paypal.com/..."
    private record PayPalLink(String href, String rel) {
    }

    // Antwort beim Abrufen des Access-Tokens: JSON-Feld heißt "access_token", daher @com.fasterxml.jackson.annotation.JsonProperty
    private record PayPalTokenResponse(
            @com.fasterxml.jackson.annotation.JsonProperty("access_token") String accessToken) {
    }
}