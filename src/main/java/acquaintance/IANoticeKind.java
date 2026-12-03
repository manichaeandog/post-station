package acquaintance;

/** 通知种类。取值写入 notice.notice_kind。 */
public enum IANoticeKind {
    ARRIVAL("到件"),
    OVERDUE("超时"),
    EXCEPTION("异常"),
    SYSTEM("系统");

    private final String label;

    IANoticeKind(String label) {
        this.label = label;
    }

    /** 写入数据库、并在界面上显示的中文取值。 */
    public String label() {
        return label;
    }

    /** 按数据库中的中文取值还原。空值返回 null。 */
    public static IANoticeKind fromLabel(String label) {
        if (label == null) {
            return null;
        }
        for (IANoticeKind value : values()) {
            if (value.label.equals(label)) {
                return value;
            }
        }
        throw new IllegalArgumentException("无法识别的通知种类: " + label);
    }
}
