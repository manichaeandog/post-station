package control;

import acquaintance.IAConstants;
import acquaintance.IAExceptionKind;
import acquaintance.IAExceptionRecord;
import acquaintance.IANotice;
import acquaintance.IANoticeKind;
import acquaintance.IAParcel;
import acquaintance.IAParcelState;
import acquaintance.IAShelf;
import acquaintance.IAStaff;
import acquaintance.IAStationStore;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * 破损与丢失。为仍在驿站的包裹登记异常，并把状态改为「异常」。
 * 占用货架时释放，未完成的代取申请改为已取消，并给学生发一封异常通知。
 */
public final class CDamageLost {
    private final IAStationStore store;

    public CDamageLost(IAStationStore store) {
        this.store = Objects.requireNonNull(store, "store");
    }

    /** 当前可以登记破损或丢失的包裹：已入库、待取或超时。 */
    public List<IAParcel> candidates() {
        List<IAParcel> found = new ArrayList<IAParcel>();
        found.addAll(store.findParcelsByState(IAParcelState.STORED));
        found.addAll(store.findParcelsByState(IAParcelState.AWAITING));
        found.addAll(store.findParcelsByState(IAParcelState.OVERDUE));
        return found;
    }

    public IAExceptionRecord reportDamaged(long staffId, String trackingNo, String description) {
        return report(staffId, trackingNo, description, IAExceptionKind.DAMAGED);
    }

    public IAExceptionRecord reportLost(long staffId, String trackingNo, String description) {
        return report(staffId, trackingNo, description, IAExceptionKind.LOST);
    }

    private IAExceptionRecord report(long staffId, String trackingNo, String description, IAExceptionKind kind) {
        IAStaff staff = CLoad.activeStaff(store, staffId);
        IAParcel parcel = CLoad.parcel(store, trackingNo);
        String detail = CLoad.text(description, "说明");
        requireReportable(parcel);
        if (parcel.getId() == null || parcel.getStudentId() == null) {
            throw new CRuleException("包裹资料不完整，不能登记异常。");
        }
        LocalDateTime now = LocalDateTime.now();
        parcel.setState(IAParcelState.EXCEPTION);
        IAExceptionRecord record = store.create(IAExceptionRecord.class);
        record.setParcelId(parcel.getId());
        record.setKind(kind);
        record.setDescription(detail);
        record.setReportedAt(now);
        record.setStaffId(staff.getId());
        record.setResolved(false);
        store.insert(record);
        store.update(parcel);
        CLoad.releaseShelf(store, parcel.getShelfId());
        CLoad.cancelOpenProxyRequests(store, parcel.getId());
        IANotice notice = store.create(IANotice.class);
        notice.setStudentId(parcel.getStudentId());
        notice.setParcelId(parcel.getId());
        notice.setKind(IANoticeKind.EXCEPTION);
        notice.setTitle("包裹异常 " + parcel.getTrackingNo());
        notice.setBody(body(parcel, kind, detail));
        notice.setCreatedAt(now);
        store.insert(notice);
        CAudit.append(store, staff.getId(), kind == IAExceptionKind.LOST ? "丢失登记" : "破损登记",
                IAConstants.KIND_PARCEL, parcel.getId(),
                "运单号：" + parcel.getTrackingNo() + "。" + detail);
        CTransactions.commit(store);
        return record;
    }

    private String body(IAParcel parcel, IAExceptionKind kind, String detail) {
        String shelfCode = "未记录";
        if (parcel.getShelfId() != null) {
            IAShelf shelf = store.find(IAShelf.class, parcel.getShelfId().longValue());
            if (shelf != null && shelf.getCode() != null) {
                shelfCode = shelf.getCode();
            }
        }
        String carrier = parcel.getCarrier() == null ? "未记录" : parcel.getCarrier();
        return "你的包裹已登记为「" + kind.label() + "」。\n运单号：" + parcel.getTrackingNo()
                + "\n快递公司：" + carrier
                + "\n货架：" + shelfCode
                + "\n说明：" + detail
                + "\n请与驿站联系处理。";
    }

    private static void requireReportable(IAParcel parcel) {
        IAParcelState state = parcel.getState();
        if (state == IAParcelState.STORED || state == IAParcelState.AWAITING || state == IAParcelState.OVERDUE) {
            return;
        }
        String label = state == null ? "未知" : state.label();
        throw new CRuleException("当前状态为「" + label + "」，不能登记破损或丢失。");
    }
}
