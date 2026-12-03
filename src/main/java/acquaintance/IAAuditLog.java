package acquaintance;

import java.time.LocalDateTime;

/**
 * 操作审计。staffId 为空表示尚无登录人的系统动作。
 * 表示层和控制层依赖本接口，不依赖具体类 EAuditLog。
 */
public interface IAAuditLog extends IAEntity {
    Long getStaffId();

    void setStaffId(Long staffId);

    String getAction();

    void setAction(String action);

    String getTargetType();

    void setTargetType(String targetType);

    Long getTargetId();

    void setTargetId(Long targetId);

    String getDetail();

    void setDetail(String detail);

    LocalDateTime getCreatedAt();

    void setCreatedAt(LocalDateTime createdAt);

}
