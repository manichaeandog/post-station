package control;

import acquaintance.IAConstants;
import acquaintance.IAParcel;
import acquaintance.IAParcelState;
import acquaintance.IAStaff;
import acquaintance.IAStationStore;
import acquaintance.IAStudent;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * 入库。新包裹的状态固定为「已入库」，此时还没有货架和取件码。
 * 批量入库先校验全部条目，再一起写入，最后提交一次。
 */
public final class CInbound {
    private final IAStationStore store;

    public CInbound(IAStationStore store) {
        this.store = Objects.requireNonNull(store, "store");
    }

    public IAParcel receive(long staffId, String trackingNo, String studentNo, String carrier,
            Integer weightGrams, String remark) {
        List<CInboundLine> lines = new ArrayList<CInboundLine>();
        lines.add(new CInboundLine(trackingNo, studentNo, carrier, weightGrams, remark));
        return receiveBatch(staffId, lines).get(0);
    }

    public List<IAParcel> receiveBatch(long staffId, List<? extends CInboundLine> lines) {
        CLoad.activeStaff(store, staffId);
        if (lines == null || lines.isEmpty()) {
            throw new CRuleException("请至少填写一件要入库的包裹。");
        }
        List<CPrepared> prepared = new ArrayList<CPrepared>();
        Set<String> seen = new LinkedHashSet<String>();
        for (int i = 0; i < lines.size(); i++) {
            CInboundLine item = lines.get(i);
            if (item == null) {
                throw new CRuleException("第 " + (i + 1) + " 件没有填写。");
            }
            String tracking = CLoad.text(item.trackingNo(), "运单号");
            String studentNumber = CLoad.text(item.studentNo(), "学号");
            String company = CLoad.text(item.carrier(), "快递公司");
            if (item.weightGrams() != null && item.weightGrams().intValue() < 0) {
                throw new CRuleException("重量不能为负数。");
            }
            if (!seen.add(tracking)) {
                throw new CRuleException("运单号在本批中重复：" + tracking + "。");
            }
            if (store.findParcelByTrackingNo(tracking) != null) {
                throw new CRuleException("运单号已入库：" + tracking + "。");
            }
            IAStudent student = store.findStudentByNo(studentNumber);
            if (student == null) {
                throw new CRuleException("没有这个学号。");
            }
            prepared.add(new CPrepared(tracking, student, company, item.weightGrams(), item.remark()));
        }
        LocalDateTime now = LocalDateTime.now();
        List<IAParcel> created = new ArrayList<IAParcel>();
        StringBuilder numbers = new StringBuilder();
        for (CPrepared row : prepared) {
            IAParcel parcel = store.create(IAParcel.class);
            parcel.setTrackingNo(row.tracking);
            parcel.setStudentId(row.student.getId());
            parcel.setCarrier(row.carrier);
            parcel.setState(IAParcelState.STORED);
            parcel.setInboundAt(now);
            parcel.setWeightGrams(row.weightGrams);
            if (row.remark != null && !row.remark.trim().isEmpty()) {
                parcel.setRemark(row.remark.trim());
            }
            store.insert(parcel);
            created.add(parcel);
            if (numbers.length() > 0) {
                numbers.append("、");
            }
            numbers.append(row.tracking);
        }
        CAudit.append(store, Long.valueOf(staffId), created.size() == 1 ? "入库" : "批量入库",
                IAConstants.KIND_PARCEL, created.size() == 1 ? created.get(0).getId() : null,
                "运单号：" + numbers);
        CTransactions.commit(store);
        return created;
    }

    private static final class CPrepared {
        private final String tracking;
        private final IAStudent student;
        private final String carrier;
        private final Integer weightGrams;
        private final String remark;

        private CPrepared(String tracking, IAStudent student, String carrier, Integer weightGrams, String remark) {
            this.tracking = tracking;
            this.student = student;
            this.carrier = carrier;
            this.weightGrams = weightGrams;
            this.remark = remark;
        }
    }
}
