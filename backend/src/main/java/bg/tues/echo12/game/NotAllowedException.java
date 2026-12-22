package bg.tues.echo12.game;

/** The request makes sense, but the rules of the game do not allow it now. */
public class NotAllowedException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public NotAllowedException(String message) {
        super(message);
    }
}
