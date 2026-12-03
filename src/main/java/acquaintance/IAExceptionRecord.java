package acquaintance;

import java.time.LocalDateTime;

/**
 * 破损、丢失、拦截及其他异常。拦截与退回的业务动作在后续用例中实现。
 * 表示层和控制层依赖本接口，不依赖具体类 EExceptionRecord。
 */
public interface IAExceptionRecord extends IAEntity {
    Long getParcelId();

    void setParcelId(Long parcelId);

    IAExceptionKind getKind();

    void setKind(IAExceptionKind kind);

    String getDescription();

    void setDescription(String description);

    LocalDateTime getReportedAt();

    void setReportedAt(LocalDateTime reportedAt);

    Long getStaffId();

    void setStaffId(Long staffId);

    boolean isResolved();

    void setResolved(boolean resolved);

    LocalDateTime getResolvedAt();

    void setResolvedAt(LocalDateTime resolvedAt);

}
