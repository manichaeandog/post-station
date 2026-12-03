package acquaintance;

import java.time.LocalDateTime;

/**
 * 本人取件记录。代取不写这张表，走代取申请。
 * 表示层和控制层依赖本接口，不依赖具体类 EPickupRecord。
 */
public interface IAPickupRecord extends IAEntity {
    Long getParcelId();

    void setParcelId(Long parcelId);

    Long getStudentId();

    void setStudentId(Long studentId);

    Long getStaffId();

    void setStaffId(Long staffId);

    LocalDateTime getPickedAt();

    void setPickedAt(LocalDateTime pickedAt);

    String getPickupCodeUsed();

    void setPickupCodeUsed(String pickupCodeUsed);

}
