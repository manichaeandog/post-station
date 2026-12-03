package domain.entity;

import acquaintance.IAConstants;
import acquaintance.IAAuditLog;
import java.time.LocalDateTime;

/**
 * 操作审计。staffId 为空表示尚无登录人的系统动作。
 * 对应表 audit_log。实体只携带数据，不访问中介层或基础层。
 */
public final class EAuditLog implements IAAuditLog {
    private Long id;
    private Long staffId;
    private String action;
    private String targetType;
    private Long targetId;
    private String detail;
    private LocalDateTime createdAt;

    @Override
    public String entityKind() {
        return IAConstants.KIND_AUDIT_LOG;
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
    public Long getStaffId() {
        return staffId;
    }

    @Override
    public void setStaffId(Long staffId) {
        this.staffId = staffId;
    }

    @Override
    public String getAction() {
        return action;
    }

    @Override
    public void setAction(String action) {
        this.action = action;
    }

    @Override
    public String getTargetType() {
        return targetType;
    }

    @Override
    public void setTargetType(String targetType) {
        this.targetType = targetType;
    }

    @Override
    public Long getTargetId() {
        return targetId;
    }

    @Override
    public void setTargetId(Long targetId) {
        this.targetId = targetId;
    }

    @Override
    public String getDetail() {
        return detail;
    }

    @Override
    public void setDetail(String detail) {
        this.detail = detail;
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
