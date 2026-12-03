package control;

/** 一次进入系统的人。界面只拿这个对象，不拿具体实体。 */
public final class CActor {
    private final CRole role;
    private final long id;
    private final String number;
    private final String name;

    CActor(CRole role, long id, String number, String name) {
        this.role = role;
        this.id = id;
        this.number = number;
        this.name = name;
    }

    public CRole role() {
        return role;
    }

    public long id() {
        return id;
    }

    public String number() {
        return number;
    }

    public String name() {
        return name;
    }
}
