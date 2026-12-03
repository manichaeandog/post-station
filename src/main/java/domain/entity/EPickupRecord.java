package domain.entity;

import acquaintance.IAConstants;
import acquaintance.IAPickupRecord;
import java.time.LocalDateTime;

/**
 * 本人取件记录。代取不写这张表，走代取申请。
 * 对应表 pickup_record。实体只携带数据，不访问中介层或基础层。
 */
public final class EPickupRecord implements IAPickupRecord {
    private Long id;
    private Long parcelId;
    private Long studentId;
    private Long staffId;
    private LocalDateTime pickedAt;
    private String pickupCodeUsed;

    @Override
    public String entityKind() {
        return IAConstants.KIND_PICKUP_RECORD;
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
    public Long getStudentId() {
        return studentId;
    }

    @Override
    public void setStudentId(Long studentId) {
        this.studentId = studentId;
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
    public LocalDateTime getPickedAt() {
        return pickedAt;
    }

    @Override
    public void setPickedAt(LocalDateTime pickedAt) {
        this.pickedAt = pickedAt;
    }

    @Override
    public String getPickupCodeUsed() {
        return pickupCodeUsed;
    }

    @Override
    public void setPickupCodeUsed(String pickupCodeUsed) {
        this.pickupCodeUsed = pickupCodeUsed;
    }

}
