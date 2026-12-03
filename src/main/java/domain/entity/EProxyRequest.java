package domain.entity;

import acquaintance.IAConstants;
import acquaintance.IAProxyRequest;
import acquaintance.IAProxyStatus;
import java.time.LocalDateTime;

/**
 * 代取申请。申请人是收件学生，代取人是另一名学生。
 * 对应表 proxy_request。实体只携带数据，不访问中介层或基础层。
 */
public final class EProxyRequest implements IAProxyRequest {
    private Long id;
    private Long parcelId;
    private Long requesterStudentId;
    private Long proxyStudentId;
    private IAProxyStatus status;
    private String reason;
    private LocalDateTime requestedAt;
    private LocalDateTime reviewedAt;
    private Long reviewerStaffId;

    @Override
    public String entityKind() {
        return IAConstants.KIND_PROXY_REQUEST;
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
    public Long getRequesterStudentId() {
        return requesterStudentId;
    }

    @Override
    public void setRequesterStudentId(Long requesterStudentId) {
        this.requesterStudentId = requesterStudentId;
    }

    @Override
    public Long getProxyStudentId() {
        return proxyStudentId;
    }

    @Override
    public void setProxyStudentId(Long proxyStudentId) {
        this.proxyStudentId = proxyStudentId;
    }

    @Override
    public IAProxyStatus getStatus() {
        return status;
    }

    @Override
    public void setStatus(IAProxyStatus status) {
        this.status = status;
    }

    @Override
    public String getReason() {
        return reason;
    }

    @Override
    public void setReason(String reason) {
        this.reason = reason;
    }

    @Override
    public LocalDateTime getRequestedAt() {
        return requestedAt;
    }

    @Override
    public void setRequestedAt(LocalDateTime requestedAt) {
        this.requestedAt = requestedAt;
    }

    @Override
    public LocalDateTime getReviewedAt() {
        return reviewedAt;
    }

    @Override
    public void setReviewedAt(LocalDateTime reviewedAt) {
        this.reviewedAt = reviewedAt;
    }

    @Override
    public Long getReviewerStaffId() {
        return reviewerStaffId;
    }

    @Override
    public void setReviewerStaffId(Long reviewerStaffId) {
        this.reviewerStaffId = reviewerStaffId;
    }

}
