package acquaintance;

/** 代取申请状态。取值写入 proxy_request.status。 */
public enum IAProxyStatus {
    PENDING("待审"),
    APPROVED("通过"),
    REJECTED("拒绝"),
    COMPLETED("已完成"),
    CANCELLED("已取消");

    private final String label;

    IAProxyStatus(String label) {
        this.label = label;
    }

    /** 写入数据库、并在界面上显示的中文取值。 */
    public String label() {
        return label;
    }

    /** 按数据库中的中文取值还原。空值返回 null。 */
    public static IAProxyStatus fromLabel(String label) {
        if (label == null) {
            return null;
        }
        for (IAProxyStatus value : values()) {
            if (value.label.equals(label)) {
                return value;
            }
        }
        throw new IllegalArgumentException("无法识别的代取状态: " + label);
    }
}
