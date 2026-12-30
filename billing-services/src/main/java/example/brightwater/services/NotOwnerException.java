package example.brightwater.services;

/** The signed-in customer asked for data that belongs to another customer. */
public class NotOwnerException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public NotOwnerException() {
        super("This resource belongs to another customer.");
    }
}
