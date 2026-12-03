package acquaintance;

import java.time.LocalDateTime;

/**
 * 驿站工作人员。
 * 表示层和控制层依赖本接口，不依赖具体类 EStaff。
 */
public interface IAStaff extends IAEntity {
    String getStaffNo();

    void setStaffNo(String staffNo);

    String getName();

    void setName(String name);

    String getPhone();

    void setPhone(String phone);

    IAStaffRole getRole();

    void setRole(IAStaffRole role);

    String getPasswordHash();

    void setPasswordHash(String passwordHash);

    boolean isActive();

    void setActive(boolean active);

    LocalDateTime getCreatedAt();

    void setCreatedAt(LocalDateTime createdAt);

}
