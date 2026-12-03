package acquaintance;

/** 异常种类。取值写入 exception_record.exception_kind。 */
public enum IAExceptionKind {
    DAMAGED("破损"),
    LOST("丢失"),
    INTERCEPTED("拦截"),
    OTHER("其他");

    private final String label;

    IAExceptionKind(String label) {
        this.label = label;
    }

    /** 写入数据库、并在界面上显示的中文取值。 */
    public String label() {
        return label;
    }

    /** 按数据库中的中文取值还原。空值返回 null。 */
    public static IAExceptionKind fromLabel(String label) {
        if (label == null) {
            return null;
        }
        for (IAExceptionKind value : values()) {
            if (value.label.equals(label)) {
                return value;
            }
        }
        throw new IllegalArgumentException("无法识别的异常种类: " + label);
    }
}
