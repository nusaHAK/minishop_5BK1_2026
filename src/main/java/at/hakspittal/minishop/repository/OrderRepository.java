package at.hakspittal.minishop.repository;

// JpaRepository = der fertige Datenbank-Helfer von Spring 
import org.springframework.data.jpa.repository.JpaRepository;

// unsere Entity, für die der Helfer arbeiten soll
import at.hakspittal.minishop.entity.Order;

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

    // leer -> die geerbten Methoden reichen, wir brauchen keine eigenen Abfragen

}