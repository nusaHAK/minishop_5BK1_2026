package at.hakspittal.minishop.repository;

// JpaRepository = der fertige Datenbank-Helfer von Spring 
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;

// unsere Entity, für die der Helfer arbeiten soll
import at.hakspittal.minishop.entity.Order;
import java.util.List;
import java.util.Optional;
import at.hakspittal.minishop.entity.User;

// WIRD im OrderService benutzt:
//   order_repo.save(order);
//     -> die Bestellung selbst speichert save()            (INSERT INTO orders)
//     -> die OrderProducts in der Liste speichert cascade  (INSERT INTO order_product)
//        (cascade = CascadeType.ALL in Order.java, nur bei orderProducts)
//
//   1x save(order) ergibt in der DB:
//     INSERT INTO orders ...          -> Bestellung bekommt eine id (= Bestellnummer)
//     INSERT INTO order_product ...   -> für jede Position im Warenkorb eine Zeile
//
//   NICHT mitgespeichert: die ShippingAddress (dort kein cascade)
//     -> darum im OrderService VORHER address_repo.save(shippingAddress);

// @Repository fehlt absichtlich: Spring erkennt den Helfer schon an "extends JpaRepository"
// Wiederholung der Kommentare (Funktionen) bringt didaktisch was!
public interface OrderRepository extends JpaRepository<Order, Long> {

    List<Order> findByUserOrderByIdDesc(User user);
    //hinnzugefügt von Lea = für alle Order des eingeloggten Users anzeigen
    //WEgen dieser Zeile macht spring data eine Db Abfrage List<Order> = rückgabetyp
    //findby = suche; user = Feld User , order by id = Nach id ordnen,desc = descending (absteigend)

    // Lädt Kunden und Lieferadresse direkt mit, damit die Admin-Liste sie anzeigen kann.
    @EntityGraph(attributePaths = {"user", "shippingAddress"})
    List<Order> findAllByOrderByIdDesc();

    // Lädt auch Bestellpositionen und Produkte für die Detailansicht in einem Zugriff.
    @EntityGraph(attributePaths = {"user", "shippingAddress", "orderProducts", "orderProducts.product"})
    Optional<Order> findDetailedById(Long id);

}


