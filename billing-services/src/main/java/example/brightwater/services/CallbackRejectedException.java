package example.brightwater.services;

/** A payment provider callback was refused: bad signature, unknown invoice or a mismatch with our records. */
public class CallbackRejectedException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final boolean retryable;

    public CallbackRejectedException(String message, boolean retryable) {
        super(message);
        this.retryable = retryable;
    }

    /** True when the provider should retry later (the payment is still being processed on our side). */
    public boolean isRetryable() {
        return retryable;
    }
}
