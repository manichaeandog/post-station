package control;

import acquaintance.IAConstants;
import acquaintance.IAExceptionKind;
import acquaintance.IAExceptionRecord;
import acquaintance.IAParcel;
import acquaintance.IAParcelState;
import acquaintance.IAStaff;
import acquaintance.IAStationStore;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * 拦截与退回。为仍在驿站的包裹登记种类为「拦截」的异常，并把状态改为「退回」。
 * 若占用了货架则释放；未完成的代取申请改为已取消。
 */
public final class CInterceptReturn {
    private final IAStationStore store;

    public CInterceptReturn(IAStationStore store) {
        this.store = Objects.requireNonNull(store, "store");
    }

    /** 当前可以拦截退回的包裹：已入库、待取或超时。 */
    public List<IAParcel> candidates() {
        List<IAParcel> found = new ArrayList<IAParcel>();
        found.addAll(store.findParcelsByState(IAParcelState.STORED));
        found.addAll(store.findParcelsByState(IAParcelState.AWAITING));
        found.addAll(store.findParcelsByState(IAParcelState.OVERDUE));
        return found;
    }

    public IAExceptionRecord intercept(long staffId, String trackingNo, String description) {
        IAStaff staff = CLoad.activeStaff(store, staffId);
        IAParcel parcel = CLoad.parcel(store, trackingNo);
        String detail = CLoad.text(description, "说明");
        requireInterceptable(parcel);
        LocalDateTime now = LocalDateTime.now();
        parcel.setState(IAParcelState.RETURNED);
        IAExceptionRecord record = store.create(IAExceptionRecord.class);
        record.setParcelId(parcel.getId());
        record.setKind(IAExceptionKind.INTERCEPTED);
        record.setDescription(detail);
        record.setReportedAt(now);
        record.setStaffId(staff.getId());
        record.setResolved(true);
        record.setResolvedAt(now);
        store.insert(record);
        store.update(parcel);
        CLoad.releaseShelf(store, parcel.getShelfId());
        CLoad.cancelOpenProxyRequests(store, parcel.getId());
        CAudit.append(store, staff.getId(), "拦截退回", IAConstants.KIND_PARCEL, parcel.getId(),
                "运单号：" + parcel.getTrackingNo() + "。" + detail);
        CTransactions.commit(store);
        return record;
    }

    private static void requireInterceptable(IAParcel parcel) {
        IAParcelState state = parcel.getState();
        if (state == IAParcelState.STORED || state == IAParcelState.AWAITING || state == IAParcelState.OVERDUE) {
            return;
        }
        String label = state == null ? "未知" : state.label();
        throw new CRuleException("当前状态为「" + label + "」，不能拦截退回。");
    }
}
