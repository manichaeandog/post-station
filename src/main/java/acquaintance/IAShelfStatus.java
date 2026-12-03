package acquaintance;

/** 货架状态。取值写入 shelf.status。 */
public enum IAShelfStatus {
    AVAILABLE("可用"),
    DISABLED("停用");

    private final String label;

    IAShelfStatus(String label) {
        this.label = label;
    }

    /** 写入数据库、并在界面上显示的中文取值。 */
    public String label() {
        return label;
    }

    /** 按数据库中的中文取值还原。空值返回 null。 */
    public static IAShelfStatus fromLabel(String label) {
        if (label == null) {
            return null;
        }
        for (IAShelfStatus value : values()) {
            if (value.label.equals(label)) {
                return value;
            }
        }
        throw new IllegalArgumentException("无法识别的货架状态: " + label);
    }
}
