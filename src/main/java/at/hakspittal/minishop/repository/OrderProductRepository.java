package at.hakspittal.minishop.repository;

// JpaRepository = der fertige Datenbank-Helfer von Spring 
import org.springframework.data.jpa.repository.JpaRepository;

// unsere Entity, für die der Helfer arbeiten soll
import at.hakspittal.minishop.entity.OrderProduct;

// Basisinfo für auch Nicht-Programmierer
// Java-Objekte gibt es nur im Arbeitsspeicher -> App aus = Objekte weg.
// Damit sie bleiben, müssen sie in MySQL, und MySQL versteht nur SQL.
// Der Helfer übersetzt:   op speichern   ->   INSERT INTO order_product ...

// interface statt class -> wir schreiben nur WAS wir wollen, nicht WIE.
//      Die Methoden schreibt Spring beim Start selbst 

// extends JpaRepository -> wir erben alle fertigen Methoden:
//      save(op)         -> INSERT INTO order_product ...  (UPDATE, wenn die id schon gesetzt ist)
//      findAll()        -> SELECT * FROM order_product
//      findById(1L)     -> SELECT * FROM order_product WHERE id = 1
//      deleteById(1L)   -> DELETE FROM order_product WHERE id = 1
//
// <OrderProduct, Long> -> erstes Wort  = für welche Entity (Tabelle order_product)
//                         zweites Wort = Datentyp der id (in OrderProduct.java: private Long id;)

// Ohne Spring:
//   public class OrderProductRepository {
//       public void save(OrderProduct op) { ... INSERT selbst schreiben ... }
//       public List<OrderProduct> findAll() { ... SELECT selbst schreiben ... }
//       ...
//   }
//   und das für JEDE Tabelle (Product, User, Order, ...)


//   order_repo.save(order);  -> speichert die Bestellung UND alle OrderProducts darin
//   (das macht cascade = CascadeType.ALL in Order.java)
//
//   Ohne cascade müssten wir jede Zeile selbst speichern:
//     orderProduct_repo.save(op1);
//     orderProduct_repo.save(op2);  ...
//   So nur die ORDER (=save(order))

// @Repository fehlt absichtlich: Spring erkennt den Helfer schon an "extends JpaRepository"
public interface OrderProductRepository extends JpaRepository<OrderProduct, Long> {

    // leer -> die geerbten Methoden reichen, wir brauchen keine eigenen Abfragen
    // (im UserRepository stehen z. B. eigene wie findByUsername(...))

}