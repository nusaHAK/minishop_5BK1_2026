package at.hakspittal.minishop.entity;


// JPA (Java/Jakarta Persistence API) = Regeln + Annotationen (@Entity, @Id, ...),
//      um Java-Objekte dauerhaft in der DB zu speichern, ohne selbst SQL zu schreiben.
//      Hibernate setzt diese Regeln um und erzeugt das SQL für MySQL.
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

// Zwischentabelle zwischen Order und Product (ER-Diagramm: Order N - includes - N Product).
// Eine Zeile bedeutet: In DIESER Bestellung ist DIESES Produkt so oft zu diesem Preis enthalten.

@Entity
//@Table legt den Tabellennamen selbst fest (wie bei Order -> "orders")
//Ohne die Zeile hieße die Tabelle auch order_product. 

// uniqueConstraints = UNIQUE über zwei Spalten. 

// Die Kombination aus order_id und product_id
//      darf nur einmal vorkommen (eigene ID + UNIQUE[SEHR WICHTIG])
//      lt. ER-Diagramm: eigene ID allein würde Duplikate erlauben ->
//      entweder nur die zwei IDs als Primärschlüssel ODER eigene ID + UNIQUE 
//      Wird ein Produkt mehrmals bestellt, erhöht sich nur die quantity!
//      (das macht schon der Warenkorb: CartService.add() erhöht die Menge, statt das Produkt
//       ein zweites Mal hinzuzufügen)

//                     id | order_id | product_id | quantity
//        Ohne UNIQUE:  1 |    1     |     5      |    2
//                      2 |    1     |     5      |    1     


// columnNames = die SPALTENnamen aus @JoinColumn (order_id, product_id) -> nicht die "privat" 
@Table(name = "order_product",
       uniqueConstraints = @UniqueConstraint(columnNames = {"order_id", "product_id"}))
public class OrderProduct {

    // Attribute -> werden zu Spalten in der Tabelle order_product
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY) // strategy = GenerationType.IDENTITY MySQL: AUTO_INCREMENT
    private Long id;

    // @ManyToOne -> VIELE OrderProduct-Zeilen gehören zu EINER Bestellung (Spalte order_id)
    //      (erstes Wort = diese Klasse, zweites Wort = die andere Klasse/das Feld)
    //      Gegenstück zu @OneToMany(mappedBy = "order") in Order.java
    //      -> "order" dort ist genau der Name von DIESEM Feld
    @ManyToOne
    // nullable = false -> jede Zeile MUSS zu einer Bestellung gehören (NOT NULL)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;
    // op.setOrder(order);   -> daraus wird die order_id (siehe WICHTIG in Order.java)
    // Long nr = op.getOrder().getId();   // getOrder() liefert das ganze Order-Objekt,
                                          // getId() holt daraus die ID (IN DER DB steht NUR order_id!!!!)



    // @ManyToOne -> VIELE OrderProduct-Zeilen können dasselbe Produkt enthalten (Spalte product_id)
    //      In Product.java gibt es KEINE Liste dazu -> man kommt nur von OrderProduct zum Produkt,
    //      nicht umgekehrt. Damit ist gemeint => product.getOrderProducts();  // gibt es nicht, das Feld fehlt in Product.java

// ACHTUNG: ein PRODUKT, das schon bestellt wurde, kann der Admin NICHT mehr löschen.
//      MySQL sieht, dass noch Zeilen in order_product mit dieser product_id existieren,
//      und lehnt das DELETE mit einem Fehler ab (Fremdschlüssel).
//      Hier bewusst KEIN cascade -> sonst würden alte Bestellpositionen mitgelöscht.
  
    @ManyToOne
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;
    // String name = op.getProduct().getName();   // ganzes Product-Objekt da (in DB nur prouctid)


    // bestellte Stückzahl (kommt aus dem Warenkorb: CartItem.getQuantity())
    private int quantity;


    // Einzelpreis zum Zeitpunkt des Kaufs (gleicher Datentyp wie price in Product).
    // Er wird hier extra gespeichert, weil der Admin den Preis beim Produkt später ändern kann.
    //   Maus kostet beim Kauf 19,90 € -> Admin ändert später auf 24,90 €
    //   -> in der Bestellung bleiben 19,90 € (die PDF-Rechnung stimmt weiterhin)

    // Hibernate macht aus historicalPrice die Spalte historical_price 
    private float historicalPrice;

    // Standardkonstruktor
    // JPA/Hibernate BRAUCHT ihn, weil es beim Laden aus der DB zuerst ein leeres Objekt
    // erzeugt und dann die Felder mit den Werten aus der Tabelle befüllt (wie in ShippingAddress)
    public OrderProduct() {
        super(); // könnte man auch weglassen, Java fügt es automatisch ein (Siehe Kommentar bei ShippingAddress)
    }

    // individueller Konstruktor (ohne id, diese wird automatisch hochgezählt)
    // wird im OrderService verwendet, für jede Position im Warenkorb:
    //   new OrderProduct(order, product, item.getQuantity(), item.getProduct().getPrice());
    public OrderProduct(Order order, Product product, int quantity, float historicalPrice) {
        this.order = order;
        this.product = product;
        this.quantity = quantity;
        this.historicalPrice = historicalPrice;
    }

    // Getter & Setter
    // Wichtig: wir müssen ALLE Getter/Setter definieren!
    // z. B. Thymeleaf liest ${op.quantity} über getQuantity() (Admin-Ansicht, Rechnung)
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Order getOrder() {
        return order;
    }

    public void setOrder(Order order) {
        this.order = order;
    }

    public Product getProduct() {
        return product;
    }

    public void setProduct(Product product) {
        this.product = product;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public float getHistoricalPrice() {
        return historicalPrice;
    }

    public void setHistoricalPrice(float historicalPrice) {
        this.historicalPrice = historicalPrice;
    }

}