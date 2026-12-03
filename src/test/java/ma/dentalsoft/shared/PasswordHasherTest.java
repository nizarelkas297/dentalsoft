package ma.dentalsoft.shared;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PasswordHasherTest {

    @Test
    void motDePasseCorrectEstAccepte() {
        String stocke = PasswordHasher.hash("Secret#1");
        assertTrue(PasswordHasher.verify("Secret#1", stocke));
    }

    @Test
    void motDePasseFauxEstRefuse() {
        String stocke = PasswordHasher.hash("Secret#1");
        assertFalse(PasswordHasher.verify("autre", stocke));
    }

    @Test
    void deuxHashDuMemeMotDePasseSontDifferents() {
        assertNotEquals(PasswordHasher.hash("a1"), PasswordHasher.hash("a1"));
    }

    @Test
    void leHashNeContientPasLeMotDePasse() {
        assertFalse(PasswordHasher.hash("Secret#1").contains("Secret#1"));
    }

    @Test
    void formatInvalideEstRefuseSansException() {
        assertFalse(PasswordHasher.verify("x", null));
        assertFalse(PasswordHasher.verify("x", "A_REMPLACER_PAR_HASH"));
        assertFalse(PasswordHasher.verify(null, "PBKDF2WithHmacSHA256$1$AA==$AA=="));
    }
}