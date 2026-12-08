package ma.affilatelink.common.exceptions;

public class ParticipationAlreadyExistsException extends RuntimeException {

    public ParticipationAlreadyExistsException() {
        super("Publisher already participates in this campaign");
    }
}
