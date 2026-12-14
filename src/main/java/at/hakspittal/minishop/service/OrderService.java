package at.hakspittal.minishop.service;

import java.util.List;
import java.util.Optional;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import at.hakspittal.minishop.entity.CartItem;
import at.hakspittal.minishop.entity.Order;
import at.hakspittal.minishop.entity.OrderProduct;
import at.hakspittal.minishop.entity.Product;
import at.hakspittal.minishop.entity.ShippingAddress;
import at.hakspittal.minishop.entity.User;
import at.hakspittal.minishop.repository.OrderRepository;
import at.hakspittal.minishop.repository.ShippingAddressRepository;
import at.hakspittal.minishop.repository.UserRepository;

// Geschäftslogik für Bestellungen (gleich aufgebaut wie ProductService und UserService)
@Service
public class OrderService {

    // Attribute, die auf die Repositories und den ProductService zeigen
    private final OrderRepository order_repo;
    private final ShippingAddressRepository address_repo;
    private final UserRepository user_repo;
    private final ProductService product_service;

    // Konstruktor-Injection: Spring übergibt alles automatisch beim Start
    public OrderService(OrderRepository order_repo, ShippingAddressRepository address_repo,
                        UserRepository user_repo, ProductService product_service) {
        this.order_repo = order_repo;
        this.address_repo = address_repo;
        this.user_repo = user_repo;
        this.product_service = product_service;
    }


    // Aufgaben des Controllers (Person 2):
    // - vorher: die Adresse mit @Valid prüfen (wie das Produkt in AdminProductController.saveProduct)
    // - nachher: den Warenkorb mit cart_service.clear(session) leeren, das passiert hier NICHT
    // - Klappt etwas nicht (z. B. leerer Warenkorb), kommt eine IllegalArgumentException mit einer
    //   Meldung für den Kunden (gleich wie in UserService.registerCustomer).

    

    // NEU: @Transactional = "alles oder nichts". Tritt mitten in der Methode ein Fehler auf, macht
    //      die Datenbank alles rückgängig, was die Methode bis dahin gespeichert hat.
    @Transactional
    public Order createOrder(ShippingAddress shippingAddress, List<CartItem> cartItems) {

        // 1. Ohne Produkte gibt es keine Bestellung
        if (cartItems == null || cartItems.isEmpty()) {
            // throw bricht die Methode sofort ab und meldet dem Controller den Fehler.
            
            //      Dieser fängt ihn mit try/catch ab (Beispiel: AuthController.processRegistration).
            throw new IllegalArgumentException("Ihr Warenkorb ist leer.");
        }

        // 2. Wer bestellt? -> eingeloggten User holen
        User user = getLoggedInUser();

        

        // 3. Adresse speichern -> sie bekommt eine neue id (die Order braucht sie als address_id).
        //    save() macht bei id == null ein INSERT (neu), bei einer (VORHANDENEN) id ein UPDATE (überschreiben).

        //    Woher sollte eine id kommen? Normalerweise NIRGENDWO: das Formular hat kein id-Feld,
        //    darum ist die id null. Aber Spring füllt das Objekt aus ALLEN Parametern der Anfrage,

        //    nicht nur aus den Feldern im HTML-Formular:
        //      street=Hauptplatz 1 -> setStreet(...)
        //      id=7                -> setId(7)   (geht, weil ShippingAddress setId() hat)
        //    Ein Angreifer kann mit F12 (Entwicklertools) ein verstecktes Feld
        //    <input type="hidden" name="id" value="7"> einbauen -> save() würde dann die
        //    FREMDE Adresse 7 überschreiben (UPDATE).

        //    setId(null) ist die Absicherung:
        //      ehrlicher Kunde -> id ist schon null, ändert nichts
        //      Angreifer       -> id wird gelöscht, es wird trotzdem eine NEUE Adresse angelegt
        shippingAddress.setId(null);
        address_repo.save(shippingAddress);

        // 4. Order-Objekt erstellen und mit User und Adresse verknüpfen
        Order order = new Order(user, shippingAddress);

        // 5. Für jede Position im Warenkorb ein OrderProduct erstellen und zur Bestellung hinzufügen
        for (CartItem item : cartItems) {

            // Produkt frisch aus der DB holen - hat es der Admin inzwischen gelöscht, liefert find() null
            Product product = product_service.find(item.getProduct().getPid());

            if (product == null) {
                throw new IllegalArgumentException(
                        "Das Produkt " + item.getProduct().getName() + " ist nicht mehr verfügbar.");
            }

            // Preis aus dem Warenkorb = der Preis, den der Kunde beim Bestellen gesehen hat
            OrderProduct orderProduct = new OrderProduct(order, product,
                    item.getQuantity(), item.getProduct().getPrice());

            order.getOrderProducts().add(orderProduct);
        }

        // 6. Bestellung speichern (die OrderProducts werden durch cascade mitgespeichert)
        return order_repo.save(order);
    }

    // Holt den User aus der DB, der gerade eingeloggt ist
    private User getLoggedInUser() {

        // NEU: Spring Security merkt sich im SecurityContext, wer gerade eingeloggt ist.
        //      getAuthentication() liefert die Login-Daten, getName() den Benutzernamen daraus.
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String username = authentication.getName();

        // NEU: findByUsername() liefert ein Optional, das ist eine Schachtel, die auch leer sein kann.
        //      orElse(null) holt den User heraus oder liefert null, wenn die Schachtel leer ist
        User user = user_repo.findByUsername(username).orElse(null);
                // Geht auch mit Optional (wie in ShopController.showProductDetail):
        //   Optional<User> optionalUser = user_repo.findByUsername(username);
        //   if (optionalUser.isEmpty()) { throw new IllegalArgumentException("..."); 

        if (user == null) {
            throw new IllegalArgumentException("Bitte melden Sie sich an, um zu bestellen.");
        }

        return user;
    }

    //hinzugefügt von Lea: 
    //holt alle bestellungen und gibt sie sortiert zurück
    public List<Order> getOrdersForLoggedInUser() {
        User user = getLoggedInUser();
    return order_repo.findByUserOrderByIdDesc(user);
}

    // Gibt Bestellungen für den Admin in absteigender Bestellnummer zurück.
    @Transactional(readOnly = true)
    public List<Order> getAllOrdersForAdmin() {
        return order_repo.findAllByOrderByIdDesc();
    }

    // Holt eine Bestellung samt Adresse, Kunde, Positionen und Produktdaten.
    @Transactional(readOnly = true)
    public Optional<Order> getOrderDetails(Long id) {
        return order_repo.findDetailedById(id);
    }

    // Holt eine Bestellung nur, wenn sie dem aktuell eingeloggten User gehört.
    @Transactional(readOnly = true)
    public Order getOwnedOrderForLoggedInUser(Long orderId) {
        User currentUser = getLoggedInUser();

        Order order = order_repo.findDetailedById(orderId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Bestellung nicht gefunden"));

        
        if (order.getUser() == null || !order.getUser().getId().equals(currentUser.getId())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Kein Zugriff auf diese Bestellung");
        }

        return order;
    }

}
