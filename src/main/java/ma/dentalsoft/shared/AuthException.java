package ma.dentalsoft.shared;

/** Échec d'authentification ou d'autorisation. Message volontairement générique (BNF-01). */
public class AuthException extends DentalSoftException {
    public AuthException(String message) {
        super(message);
    }
}