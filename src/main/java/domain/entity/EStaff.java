package domain.entity;

import acquaintance.IAConstants;
import acquaintance.IAStaff;
import acquaintance.IAStaffRole;
import java.time.LocalDateTime;

/**
 * 驿站工作人员。
 * 对应表 staff。实体只携带数据，不访问中介层或基础层。
 */
public final class EStaff implements IAStaff {
    private Long id;
    private String staffNo;
    private String name;
    private String phone;
    private IAStaffRole role;
    private String passwordHash;
    private boolean active;
    private LocalDateTime createdAt;

    @Override
    public String entityKind() {
        return IAConstants.KIND_STAFF;
    }

    @Override
    public Long getId() {
        return id;
    }

    @Override
    public void setId(Long id) {
        this.id = id;
    }

    @Override
    public String getStaffNo() {
        return staffNo;
    }

    @Override
    public void setStaffNo(String staffNo) {
        this.staffNo = staffNo;
    }

    @Override
    public String getName() {
        return name;
    }

    @Override
    public void setName(String name) {
        this.name = name;
    }

    @Override
    public String getPhone() {
        return phone;
    }

    @Override
    public void setPhone(String phone) {
        this.phone = phone;
    }

    @Override
    public IAStaffRole getRole() {
        return role;
    }

    @Override
    public void setRole(IAStaffRole role) {
        this.role = role;
    }

    @Override
    public String getPasswordHash() {
        return passwordHash;
    }

    @Override
    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    @Override
    public boolean isActive() {
        return active;
    }

    @Override
    public void setActive(boolean active) {
        this.active = active;
    }

    @Override
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    @Override
    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

}
