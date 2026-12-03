package ma.dentalsoft.shared;

/** Erreur métier de base : le message est destiné à l'utilisateur, la cause aux logs. */
public class DentalSoftException extends RuntimeException {
    public DentalSoftException(String message) {
        super(message);
    }

    public DentalSoftException(String message, Throwable cause) {
        super(message, cause);
    }
}