package domain.mediator;

import java.util.Objects;

/**
 * Identity Map 的键：实体种类加数据库主键。
 */
public final class MObjectKey {
    private final String kind;
    private final long id;

    public MObjectKey(String kind, long id) {
        this.kind = Objects.requireNonNull(kind, "kind");
        this.id = id;
    }

    public String kind() {
        return kind;
    }

    public long id() {
        return id;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof MObjectKey)) {
            return false;
        }
        MObjectKey that = (MObjectKey) other;
        return id == that.id && kind.equals(that.kind);
    }

    @Override
    public int hashCode() {
        return Objects.hash(kind, Long.valueOf(id));
    }
}
