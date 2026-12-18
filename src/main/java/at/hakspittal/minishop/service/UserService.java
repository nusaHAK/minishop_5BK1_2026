package at.hakspittal.minishop.service;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Locale;
import java.util.UUID;

import org.springframework.transaction.annotation.Transactional;

import at.hakspittal.minishop.entity.Role;
import at.hakspittal.minishop.entity.User;
import at.hakspittal.minishop.repository.UserRepository;

/**
 * Service-Klasse für die Benutzerverwaltung.
 * Hier liegt die Geschäftslogik für das Registrieren und Anlegen neuer Benutzer.
 */
@Service 
public class UserService {

    // Repository für den Datenbankzugriff auf die Tabelle "users"
    private final UserRepository userRepository;

    // PasswordEncoder (BCrypt) aus der SecurityConfig zum sicheren Verschlüsseln von Passwörtern
    private final PasswordEncoder passwordEncoder;

    // Konstruktor-Injektion: Spring übergibt Repository und PasswordEncoder automatisch beim Start
    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    /**
     * Registriert einen neuen Kunden über das Registrierungsformular.
     * Prüft auf Duplikate, verschlüsselt das Passwort und vergibt die Rolle CUSTOMER.
     */
    public void registerCustomer(User user) {
        // 1. Prüfen, ob der Benutzername in der Datenbank schon existiert
        if (userRepository.existsByUsername(user.getUsername())) {
            throw new IllegalArgumentException("Dieser Benutzername ist bereits vergeben.");
        }

        // 2. Prüfen, ob die E-Mail-Adresse in der Datenbank schon existiert
        if (userRepository.existsByEmail(user.getEmail())) {
            throw new IllegalArgumentException("Diese E-Mail-Adresse wird bereits verwendet.");
        }

        // 3. Passwort aus Sicherheitsgründen mit BCrypt hashen (nie im Klartext speichern!)
        String hashedPassword = passwordEncoder.encode(user.getPassword());
        user.setPassword(hashedPassword);

        // 4. Standardwerte setzen: Neue Nutzer über /register sind immer Kunden (CUSTOMER) und aktiv
        user.setRole(Role.CUSTOMER);
        user.setEnabled(true);

        // 5. Fertiges User-Objekt in der Datenbank speichern
        userRepository.save(user);
    }

    /**
     * Hilfsmethode für den DataSeeder beim Programmstart:
     * Legt einen Benutzer (z. B. ADMIN oder Test-CUSTOMER) nur dann an,
     * wenn Benutzername und E-Mail noch nicht in der Datenbank vorhanden sind.
     */
    public void createUserIfNotExists(String username, String email, String rawPassword, Role role) {

        if (!userRepository.existsByUsername(username) && !userRepository.existsByEmail(email)) {
            User user = new User();
            user.setUsername(username);
            user.setEmail(email);
            // Auch Start-Passwörter müssen verschlüsselt werden, sonst funktioniert der Login nicht
            user.setPassword(passwordEncoder.encode(rawPassword));
            user.setRole(role);
            user.setEnabled(true);

            userRepository.save(user);
        }

    }
    @Transactional
    public User findOrCreateOAuthUser(String registrationId, String providerId, String email, String preferredUsername) {
        if (email != null && !email.isBlank()) {
            var existingByEmail = userRepository.findByEmail(email.trim());
            if (existingByEmail.isPresent()) {
                return existingByEmail.get();
            }
        }

        String resolvedEmail = (email != null && !email.isBlank())
                ? email.trim()
                : registrationId + "_" + providerId + "@oauth.local";

        var existingByFallbackEmail = userRepository.findByEmail(resolvedEmail);
        if (existingByFallbackEmail.isPresent()) {
            return existingByFallbackEmail.get();
        }

        String baseUsername = sanitizeUsername(
                (preferredUsername != null && !preferredUsername.isBlank())
                        ? preferredUsername
                        : (email != null && email.contains("@"))
                                ? email.substring(0, email.indexOf('@'))
                                : registrationId + "_" + providerId
        );

        String candidateUsername = baseUsername;
        int suffix = 1;
        while (userRepository.existsByUsername(candidateUsername)) {
            candidateUsername = baseUsername + "_" + suffix++;
        }

        User newUser = new User();
        newUser.setUsername(candidateUsername);
        newUser.setEmail(resolvedEmail);
        newUser.setPassword(passwordEncoder.encode(UUID.randomUUID().toString()));
        newUser.setRole(Role.CUSTOMER);
        newUser.setEnabled(true);

        return userRepository.save(newUser);
    }

    private String sanitizeUsername(String raw) {
        String cleaned = raw.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9._-]", "_")
                .replaceAll("_+", "_");
        if (cleaned.isBlank()) {
            cleaned = "user";
        }
        return cleaned.length() > 40 ? cleaned.substring(0, 40) : cleaned;
    }
}
