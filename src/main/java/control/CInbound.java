package control;

import acquaintance.IAParcel;
import acquaintance.IAParcelState;
import acquaintance.IAStaff;
import acquaintance.IAStationStore;
import acquaintance.IAStudent;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * 入库。新包裹的状态固定为「已入库」，此时还没有货架和取件码。
 */
public final class CInbound {
    private final IAStationStore store;

    public CInbound(IAStationStore store) {
        this.store = Objects.requireNonNull(store, "store");
    }

    public IAParcel receive(long staffId, String trackingNo, String studentNo, String carrier,
            Integer weightGrams, String remark) {
        IAStaff staff = store.find(IAStaff.class, staffId);
        if (staff == null || !staff.isActive()) {
            throw new CRuleException("当前工作人员不可用。");
        }
        String tracking = CLoad.text(trackingNo, "运单号");
        String studentNumber = CLoad.text(studentNo, "学号");
        String company = CLoad.text(carrier, "快递公司");
        if (weightGrams != null && weightGrams.intValue() < 0) {
            throw new CRuleException("重量不能为负数。");
        }
        if (store.findParcelByTrackingNo(tracking) != null) {
            throw new CRuleException("运单号已入库：" + tracking + "。");
        }
        IAStudent student = store.findStudentByNo(studentNumber);
        if (student == null) {
            throw new CRuleException("没有这个学号。");
        }
        IAParcel parcel = store.create(IAParcel.class);
        parcel.setTrackingNo(tracking);
        parcel.setStudentId(student.getId());
        parcel.setCarrier(company);
        parcel.setState(IAParcelState.STORED);
        parcel.setInboundAt(LocalDateTime.now());
        parcel.setWeightGrams(weightGrams);
        if (remark != null && !remark.trim().isEmpty()) {
            parcel.setRemark(remark.trim());
        }
        store.insert(parcel);
        CTransactions.commit(store);
        return parcel;
    }
}
