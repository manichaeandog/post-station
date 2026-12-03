package acquaintance;

import java.time.LocalDateTime;

/**
 * 代取申请。申请人是收件学生，代取人是另一名学生。
 * 表示层和控制层依赖本接口，不依赖具体类 EProxyRequest。
 */
public interface IAProxyRequest extends IAEntity {
    Long getParcelId();

    void setParcelId(Long parcelId);

    Long getRequesterStudentId();

    void setRequesterStudentId(Long requesterStudentId);

    Long getProxyStudentId();

    void setProxyStudentId(Long proxyStudentId);

    IAProxyStatus getStatus();

    void setStatus(IAProxyStatus status);

    String getReason();

    void setReason(String reason);

    LocalDateTime getRequestedAt();

    void setRequestedAt(LocalDateTime requestedAt);

    LocalDateTime getReviewedAt();

    void setReviewedAt(LocalDateTime reviewedAt);

    Long getReviewerStaffId();

    void setReviewerStaffId(Long reviewerStaffId);

}
