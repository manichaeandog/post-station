package acquaintance;

/** 工作人员角色。取值写入 staff.staff_role。 */
public enum IAStaffRole {
    ADMIN("管理员"),
    CLERK("驿站员");

    private final String label;

    IAStaffRole(String label) {
        this.label = label;
    }

    /** 写入数据库、并在界面上显示的中文取值。 */
    public String label() {
        return label;
    }

    /** 按数据库中的中文取值还原。空值返回 null。 */
    public static IAStaffRole fromLabel(String label) {
        if (label == null) {
            return null;
        }
        for (IAStaffRole value : values()) {
            if (value.label.equals(label)) {
                return value;
            }
        }
        throw new IllegalArgumentException("无法识别的工作人员角色: " + label);
    }
}
