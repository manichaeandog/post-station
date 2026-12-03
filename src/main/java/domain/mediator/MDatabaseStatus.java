package domain.mediator;

import acquaintance.IADatabaseStatus;
import java.util.Objects;

/** {@link IADatabaseStatus} 的中介层实现。表示层只看到接口。 */
public final class MDatabaseStatus implements IADatabaseStatus {
    private final boolean ready;
    private final String message;

    private MDatabaseStatus(boolean ready, String message) {
        this.ready = ready;
        this.message = Objects.requireNonNull(message, "message");
    }

    public static MDatabaseStatus ready(String message) {
        return new MDatabaseStatus(true, message);
    }

    public static MDatabaseStatus notReady(String message) {
        return new MDatabaseStatus(false, message);
    }

    @Override
    public boolean ready() {
        return ready;
    }

    @Override
    public String message() {
        return message;
    }
}
