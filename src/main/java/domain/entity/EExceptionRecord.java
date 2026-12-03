package domain.entity;

import acquaintance.IAConstants;
import acquaintance.IAExceptionRecord;
import acquaintance.IAExceptionKind;
import java.time.LocalDateTime;

/**
 * 破损、丢失、拦截及其他异常。拦截与退回的业务动作在后续用例中实现。
 * 对应表 exception_record。实体只携带数据，不访问中介层或基础层。
 */
public final class EExceptionRecord implements IAExceptionRecord {
    private Long id;
    private Long parcelId;
    private IAExceptionKind kind;
    private String description;
    private LocalDateTime reportedAt;
    private Long staffId;
    private boolean resolved;
    private LocalDateTime resolvedAt;

    @Override
    public String entityKind() {
        return IAConstants.KIND_EXCEPTION_RECORD;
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
    public Long getParcelId() {
        return parcelId;
    }

    @Override
    public void setParcelId(Long parcelId) {
        this.parcelId = parcelId;
    }

    @Override
    public IAExceptionKind getKind() {
        return kind;
    }

    @Override
    public void setKind(IAExceptionKind kind) {
        this.kind = kind;
    }

    @Override
    public String getDescription() {
        return description;
    }

    @Override
    public void setDescription(String description) {
        this.description = description;
    }

    @Override
    public LocalDateTime getReportedAt() {
        return reportedAt;
    }

    @Override
    public void setReportedAt(LocalDateTime reportedAt) {
        this.reportedAt = reportedAt;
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
    public boolean isResolved() {
        return resolved;
    }

    @Override
    public void setResolved(boolean resolved) {
        this.resolved = resolved;
    }

    @Override
    public LocalDateTime getResolvedAt() {
        return resolvedAt;
    }

    @Override
    public void setResolvedAt(LocalDateTime resolvedAt) {
        this.resolvedAt = resolvedAt;
    }

}
