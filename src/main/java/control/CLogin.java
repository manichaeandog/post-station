package control;

import acquaintance.IAStaff;
import acquaintance.IAStationStore;
import acquaintance.IAStudent;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Objects;

/**
 * 进入系统。只核对工号或学号以及口令散列，不建立权限菜单。
 * 口令用 SHA-256 的十六进制摘要比较，数据库里不存明文。
 */
public final class CLogin {
    private final IAStationStore store;

    public CLogin(IAStationStore store) {
        this.store = Objects.requireNonNull(store, "store");
    }

    public CActor loginStaff(String staffNo, String password) {
        String number = CLoad.text(staffNo, "工号");
        String raw = CLoad.text(password, "口令");
        IAStaff staff = store.findStaffByNo(number);
        if (staff == null) {
            throw new CRuleException("没有这个工号。");
        }
        if (!hash(raw).equals(staff.getPasswordHash())) {
            throw new CRuleException("口令不正确。");
        }
        if (!staff.isActive()) {
            throw new CRuleException("该工作人员已停用。");
        }
        return new CActor(CRole.STAFF, staff.getId().longValue(), staff.getStaffNo(), staff.getName());
    }

    public CActor loginStudent(String studentNo, String password) {
        String number = CLoad.text(studentNo, "学号");
        String raw = CLoad.text(password, "口令");
        IAStudent student = store.findStudentByNo(number);
        if (student == null) {
            throw new CRuleException("没有这个学号。");
        }
        if (!hash(raw).equals(student.getPasswordHash())) {
            throw new CRuleException("口令不正确。");
        }
        return new CActor(CRole.STUDENT, student.getId().longValue(), student.getStudentNo(), student.getName());
    }

    /** 与 sql/seed-demo.sql 里的摘要算法一致。 */
    public static String hash(String raw) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(raw.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder(digest.length * 2);
            for (byte value : digest) {
                hex.append(String.format("%02x", Integer.valueOf(value & 0xff)));
            }
            return hex.toString();
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("运行环境缺少 SHA-256", ex);
        }
    }
}
