package acquaintance;

/** 包裹状态。取值写入 parcel.state，与建库脚本中的检查约束一致。 */
public enum IAParcelState {
    STORED("已入库"),
    AWAITING("待取"),
    PICKED("已取"),
    OVERDUE("超时"),
    RETURNED("退回"),
    EXCEPTION("异常");

    private final String label;

    IAParcelState(String label) {
        this.label = label;
    }

    /** 写入数据库、并在界面上显示的中文取值。 */
    public String label() {
        return label;
    }

    /** 按数据库中的中文取值还原。空值返回 null。 */
    public static IAParcelState fromLabel(String label) {
        if (label == null) {
            return null;
        }
        for (IAParcelState value : values()) {
            if (value.label.equals(label)) {
                return value;
            }
        }
        throw new IllegalArgumentException("无法识别的包裹状态: " + label);
    }
}
