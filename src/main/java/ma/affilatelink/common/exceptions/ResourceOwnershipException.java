package ma.affilatelink.common.exceptions;

public class ResourceOwnershipException extends RuntimeException {
    public ResourceOwnershipException() {
        super("Access denied");
    }
}
