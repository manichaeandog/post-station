package acquaintance;

import java.time.LocalDateTime;

/**
 * 包裹。状态取值为已入库、待取、已取、超时、退回、异常。
 * 表示层和控制层依赖本接口，不依赖具体类 EParcel。
 */
public interface IAParcel extends IAEntity {
    String getTrackingNo();

    void setTrackingNo(String trackingNo);

    Long getStudentId();

    void setStudentId(Long studentId);

    Long getShelfId();

    void setShelfId(Long shelfId);

    String getCarrier();

    void setCarrier(String carrier);

    IAParcelState getState();

    void setState(IAParcelState state);

    String getPickupCode();

    void setPickupCode(String pickupCode);

    LocalDateTime getInboundAt();

    void setInboundAt(LocalDateTime inboundAt);

    LocalDateTime getDueAt();

    void setDueAt(LocalDateTime dueAt);

    LocalDateTime getPickedAt();

    void setPickedAt(LocalDateTime pickedAt);

    Integer getWeightGrams();

    void setWeightGrams(Integer weightGrams);

    String getRemark();

    void setRemark(String remark);

}
