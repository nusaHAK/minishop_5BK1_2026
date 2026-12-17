package at.hakspittal.minishop.entity;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;


// JPA (Java/Jakarta Persistence API) = Regeln + Annotationen (@Entity, @Id, ...),
//      um Java-Objekte dauerhaft in der DB zu speichern, ohne selbst SQL zu schreiben.
//      Hibernate setzt diese Regeln um und erzeugt das SQL für MySQL.
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

// Eine Bestellung: WER (user) bestellt WANN (orderDate) WAS (orderProducts) WOHIN (shippingAddress)
@Entity
// NEU: @Table legt den Tabellennamen selbst fest. Ohne diese Zeile würde die Tabelle "order" heißen.
//      ORDER ist in SQL aber ein reserviertes Wort (ORDER BY) und führt zu einem Fehler.
@Table(name = "orders")
public class Order {

    // Basisinfo für auch Nicht‑Programmierer
    // Attribute -> werden zu Spalten in der Tabelle orders

    @Id 
    @GeneratedValue(strategy = GenerationType.IDENTITY) // strategy = GenerationType.IDENTITY MySQL: AUTO_INCREMENT
    private Long id;

    // LocalDateTime 2007-12-03T10:15:30
    // "A date-time without a time-zone in the ISO-8601 calendar system"
    @Column(nullable = false)
    private LocalDateTime orderDate;



    // NEU: @ManyToOne = N:1-Beziehung -> VIELE Bestellungen gehören zu EINEM User.
    //      (ER-Diagramm: User 1 - creates - N Order)
    // NEU: @JoinColumn legt den Namen der Fremdschlüssel-Spalte fest. In der Tabelle 
    //      steht nur die user_id,
    //      in Java bekommen wir dazu automatisch das ganze User-Objekt.
    
    @ManyToOne
    // erstes Wort = diese Klasse, zweites Wort = die andere Klasse (das Feld)

    @JoinColumn(name = "user_id", nullable = false)
    private User user;
    // String name = order.getUser().getUsername();   // ganzes User-Objekt da
    

    // NEU: @OneToOne = 1:1-Beziehung -> EINE Bestellung hat genau EINE Lieferadresse.
    //      (ER-Diagramm: Order 1 - has - 1 Address)
    @OneToOne
    @JoinColumn(name = "address_id", nullable = false)
    private ShippingAddress shippingAddress;
    // Man kann dem name in ShippingAdress.java durch 
    // @Column(name = "...") über dem id-Feld ändern




    // NEU: @OneToMany = 1:N -> EINE Bestellung hat VIELE OrderProducts.
    //      (erstes Wort = diese Klasse, zweites Wort = die andere Klasse/das Feld)
    // NEU: Diese Liste ist KEINE Spalte in der Tabelle "orders"! Der Fremdschlüssel
    //      order_id steht in der Tabelle "order_product" (@ManyToOne in OrderProduct).
    //      Die Liste ist nur eine Bequemlichkeit in Java: mit order.getOrderProducts()
    //      bekommt man alle Produkte der Bestellung, ohne selbst einen Join zu schreiben.
    //      Hibernate sucht dafür in order_product alle Zeilen mit dieser order_id.
    //      Man könnte die Liste auch weglassen, dann müsste man die Produkte über das
    //      Repository holen (z. B. orderProductRepository.findByOrder(order)).
    // NEU: mappedBy = "order" -> "order" ist der Name des Feldes in OrderProduct
    //      (private Order order;) Ohne mappedBy würde Hibernate
    //      eine zusätzliche Hilfstabelle anlegen.

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL) //order bei OrderProduct
    private List<OrderProduct> orderProducts = new ArrayList<>();

    // NEU: cascade = CascadeType.ALL -> was mit der Order passiert, passiert auch mit
    //      ihren OrderProducts (Bestellpositionen, NICHT die Produkte selbst!).
    //      Speichern: ein einziges orderRepository.save(order) speichert auch alle
    //      OrderProducts, die in der Liste stecken (Hibernate macht für jedes ein
    //      INSERT in order_product).

    //        Ohne cascade:  orderRepository.save(order);
    //                       orderProductRepository.save(op1);
    //                       orderProductRepository.save(op2);
    // Die OrderProducts in der Liste ignoriert Hibernate, solange man 
    // nicht jedes einzeln mit orderProductRepository.save(...) speichert

    //        Mit cascade:   order.getOrderProducts().add(op1);
    //                       order.getOrderProducts().add(op2);
    //                       orderRepository.save(order); 

    //      WICHTIG: beide Seiten setzen!
    //        op1.setOrder(order);               -> daraus wird die order_id
    //        order.getOrderProducts().add(op1); -> sonst findet cascade es nicht
    //      Die Products (z. B. "Maus, 19,90 €") müssen schon in der DB existieren.
    //      Löschen: wird die Order gelöscht, werden ihre OrderProducts mitgelöscht.

    // Für das Payment zusätzlichen Tabellenspalten
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PaymentMethod paymentMethod = PaymentMethod.DUMMY;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PaymentStatus paymentStatus = PaymentStatus.PENDING;

    private String paymentReference;


    // Standardkonstruktor
    public Order() {
        super(); // könnte man auch weglassen, Java fügt es automatisch ein (Siehe Kommentar bei ShippingAddress)
    }

    // individueller Konstruktor (ohne id, diese wird automatisch hochgezählt)
    // Das Datum wird bei jeder neuen Bestellung automatisch gesetzt.
    public Order(User user, ShippingAddress shippingAddress) {
        this.user = user;
        this.shippingAddress = shippingAddress;
        this.orderDate = LocalDateTime.now();
        this.paymentMethod = PaymentMethod.DUMMY;
        this.paymentStatus = PaymentStatus.PENDING;
    }

    // Getter & Setter
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public LocalDateTime getOrderDate() {
        return orderDate;
    }

    public void setOrderDate(LocalDateTime orderDate) {
        this.orderDate = orderDate;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public ShippingAddress getShippingAddress() {
        return shippingAddress;
    }

    public void setShippingAddress(ShippingAddress shippingAddress) {
        this.shippingAddress = shippingAddress;
    }

    public List<OrderProduct> getOrderProducts() {
        return orderProducts;
    }

    public void setOrderProducts(List<OrderProduct> orderProducts) {
        this.orderProducts = orderProducts;
    }

    public PaymentMethod getPaymentMethod() {
        return paymentMethod;
    }

    public void setPaymentMethod(PaymentMethod paymentMethod) {
        this.paymentMethod = paymentMethod;
    }

    public PaymentStatus getPaymentStatus() {
        return paymentStatus;
    }

    public void setPaymentStatus(PaymentStatus paymentStatus) {
        this.paymentStatus = paymentStatus;
    }

    public String getPaymentReference() {
        return paymentReference;
    }

    public void setPaymentReference(String paymentReference) {
        this.paymentReference = paymentReference;
    }
}