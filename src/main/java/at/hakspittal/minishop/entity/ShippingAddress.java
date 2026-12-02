package at.hakspittal.minishop.entity;

// JPA (Java/Jakarta Persistence API) = Regeln + Annotationen (@Entity, @Id, ...),
//      um Java-Objekte dauerhaft in der DB zu speichern, ohne selbst SQL zu schreiben.
//      Hibernate setzt diese Regeln um und erzeugt das SQL für MySQL.
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Entity 
// lt. AI: Hibernate übersetzt die Klasse: 
// Aus ShippingAddress wird die Tabelle shipping_address
public class ShippingAddress { 

    // Attribute
    //Name, Straße, PLZ, Ort, Land
    @Id 
    @GeneratedValue(strategy = GenerationType.IDENTITY) // strategy = GenerationType.IDENTITY MySQL: AUTO_INCREMENT
    private Long id;

    @NotBlank(message = "{NotBlank.shippingAddress.name}")
    @Size(max = 255, message = "{Size.shippingAddress.name}") //'' geht nicht, nur ""
    private String name;

    // Straße und Hausnummer stehen gemeinsam in einem Feld
    @NotBlank(message = "{NotBlank.shippingAddress.street}")
    @Size(max = 255, message = "{Size.shippingAddress.street}")
    private String street;

    @NotBlank(message = "{NotBlank.shippingAddress.zipCode}")
    @Size(min = 4, max = 10, message = "{Size.shippingAddress.zipCode}")
    private String zipCode;

    @NotBlank(message = "{NotBlank.shippingAddress.city}")
    @Size(max = 255, message = "{Size.shippingAddress.city}")
    private String city;

    @NotBlank(message = "{NotBlank.shippingAddress.country}")
    @Size(max = 255, message = "{Size.shippingAddress.country}")
    private String country;

    // Standardkonstruktor

    //JPA/Hibernate BRAUCHT ihn, weil es
    // beim Laden aus der DB zuerst ein leeres Objekt erzeugt und dann die Felder
    // mit den Werten aus der Tabelle befüllt.

    public  ShippingAddress(){ //Jede Klasse in Java erbt automatisch von Objekt "Object" als ob "extends Object" dastehen würde
        super();               // public class ShippingAddress extends Object {
    }
    // Damit kann man Objekt Methoden wie toString(), equals(), hashCode() verwenden

    //public ShippingAddress() { super(); } ist das gleiche wie 
    //public ShippingAddress() { }
    //          super() könnte man auch weglassen, Java fügt es automatisch ein.




    // individueller Konstruktor; ohne id (wird automatisch hochgezählt) -->
    //@GeneratedValue(strategy = GenerationType.IDENTITY)
    public ShippingAddress(String name, String street, String zipCode, String city, String country) {
        this.name = name;
        this.street = street;
        this.zipCode = zipCode;
        this.city = city;
        this.country = country;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getStreet() {
        return street;
    }

    public void setStreet(String street) {
        this.street = street;
    }

    public String getZipCode() {
        return zipCode;
    }

    public void setZipCode(String zipCode) {
        this.zipCode = zipCode;
    }

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = city;
    }

    public String getCountry() {
        return country;
    }

    public void setCountry(String country) {
        this.country = country;
    }

    

}
