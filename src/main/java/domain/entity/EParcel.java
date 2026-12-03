package domain.entity;

import acquaintance.IAConstants;
import acquaintance.IAParcel;
import acquaintance.IAParcelState;
import java.time.LocalDateTime;

/**
 * 包裹。状态取值为已入库、待取、已取、超时、退回、异常。
 * 对应表 parcel。实体只携带数据，不访问中介层或基础层。
 */
public final class EParcel implements IAParcel {
    private Long id;
    private String trackingNo;
    private Long studentId;
    private Long shelfId;
    private String carrier;
    private IAParcelState state;
    private String pickupCode;
    private LocalDateTime inboundAt;
    private LocalDateTime dueAt;
    private LocalDateTime pickedAt;
    private Integer weightGrams;
    private String remark;

    @Override
    public String entityKind() {
        return IAConstants.KIND_PARCEL;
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
    public String getTrackingNo() {
        return trackingNo;
    }

    @Override
    public void setTrackingNo(String trackingNo) {
        this.trackingNo = trackingNo;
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
    public Long getShelfId() {
        return shelfId;
    }

    @Override
    public void setShelfId(Long shelfId) {
        this.shelfId = shelfId;
    }

    @Override
    public String getCarrier() {
        return carrier;
    }

    @Override
    public void setCarrier(String carrier) {
        this.carrier = carrier;
    }

    @Override
    public IAParcelState getState() {
        return state;
    }

    @Override
    public void setState(IAParcelState state) {
        this.state = state;
    }

    @Override
    public String getPickupCode() {
        return pickupCode;
    }

    @Override
    public void setPickupCode(String pickupCode) {
        this.pickupCode = pickupCode;
    }

    @Override
    public LocalDateTime getInboundAt() {
        return inboundAt;
    }

    @Override
    public void setInboundAt(LocalDateTime inboundAt) {
        this.inboundAt = inboundAt;
    }

    @Override
    public LocalDateTime getDueAt() {
        return dueAt;
    }

    @Override
    public void setDueAt(LocalDateTime dueAt) {
        this.dueAt = dueAt;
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
    public Integer getWeightGrams() {
        return weightGrams;
    }

    @Override
    public void setWeightGrams(Integer weightGrams) {
        this.weightGrams = weightGrams;
    }

    @Override
    public String getRemark() {
        return remark;
    }

    @Override
    public void setRemark(String remark) {
        this.remark = remark;
    }

}
