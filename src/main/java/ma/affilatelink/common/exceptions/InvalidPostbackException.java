package ma.affilatelink.common.exceptions;

import lombok.Getter;

@Getter
public class InvalidPostbackException extends RuntimeException {

    private final RaisonRefus raison;

    public InvalidPostbackException(RaisonRefus raison, String message) {
        super(message);
        this.raison = raison;
    }
}
