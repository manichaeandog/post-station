package control;

import acquaintance.IANotice;
import acquaintance.IANoticeKind;
import acquaintance.IAParcel;
import acquaintance.IAParcelState;
import acquaintance.IAShelf;
import acquaintance.IAStationStore;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * 超时提醒。只处理「待取」并且应取时间已过的包裹：改为「超时」，并给该生发一封超时通知。
 * 每件包裹最多一封。未到期、不是「待取」、或已经发过的，不改状态，也不再发一封。
 */
public final class COverdue {
    private static final DateTimeFormatter WHEN = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final IAStationStore store;

    public COverdue(IAStationStore store) {
        this.store = Objects.requireNonNull(store, "store");
    }

    /**
     * 处理一件包裹。不符合条件时抛出 {@link CRuleException}，不提交。
     */
    public IAParcel remind(String trackingNo) {
        IAParcel parcel = CLoad.parcel(store, trackingNo);
        LocalDateTime now = LocalDateTime.now();
        if (parcel.getState() != IAParcelState.AWAITING) {
            throw new CRuleException(reject(parcel.getState()));
        }
        if (!pastDue(parcel, now)) {
            throw new CRuleException("这件包裹还没到应取时间，不能标为超时。");
        }
        if (parcel.getId() == null || parcel.getStudentId() == null) {
            throw new CRuleException("包裹资料不完整，不能发送超时通知。");
        }
        if (hasOverdueNotice(parcel)) {
            throw new CRuleException("这件包裹的超时通知已经发过。");
        }
        markOverdue(parcel);
        CTransactions.commit(store);
        return parcel;
    }

    /**
     * 已经处于「超时」的包裹。只按状态装载，不再判断应取时间。
     */
    public List<IAParcel> overdueParcels() {
        return store.findParcelsByState(IAParcelState.OVERDUE);
    }

    /**
     * 扫描全部「待取」包裹。只改应取时间已过、且还没有超时通知的那些。
     * 未到期的跳过。其他状态不在这次查询里，因此也不会被改动。有变更时提交一次。
     */
    public List<IAParcel> remindDue() {
        LocalDateTime now = LocalDateTime.now();
        List<IAParcel> due = new ArrayList<IAParcel>();
        for (IAParcel parcel : store.findParcelsByState(IAParcelState.AWAITING)) {
            if (!pastDue(parcel, now) || hasOverdueNotice(parcel)) {
                continue;
            }
            if (parcel.getId() == null || parcel.getStudentId() == null) {
                continue;
            }
            due.add(parcel);
        }
        if (due.isEmpty()) {
            return due;
        }
        for (IAParcel parcel : due) {
            markOverdue(parcel);
        }
        CTransactions.commit(store);
        return due;
    }

    private void markOverdue(IAParcel parcel) {
        parcel.setState(IAParcelState.OVERDUE);
        IANotice notice = store.create(IANotice.class);
        notice.setStudentId(parcel.getStudentId());
        notice.setParcelId(parcel.getId());
        notice.setKind(IANoticeKind.OVERDUE);
        notice.setTitle("包裹超时 " + parcel.getTrackingNo());
        notice.setBody(body(parcel));
        notice.setCreatedAt(LocalDateTime.now());
        store.update(parcel);
        store.insert(notice);
    }

    private String body(IAParcel parcel) {
        String shelfCode = "未记录";
        if (parcel.getShelfId() != null) {
            IAShelf shelf = store.find(IAShelf.class, parcel.getShelfId().longValue());
            if (shelf != null && shelf.getCode() != null) {
                shelfCode = shelf.getCode();
            }
        }
        String due = parcel.getDueAt() == null ? "未记录" : WHEN.format(parcel.getDueAt());
        String code = parcel.getPickupCode() == null ? "未记录" : parcel.getPickupCode();
        String carrier = parcel.getCarrier() == null ? "未记录" : parcel.getCarrier();
        return "你有一件包裹已超时。\n运单号：" + parcel.getTrackingNo()
                + "\n快递公司：" + carrier
                + "\n货架：" + shelfCode
                + "\n取件码：" + code
                + "\n应取时间：" + due
                + "\n请尽快到驿站处理。";
    }

    private boolean hasOverdueNotice(IAParcel parcel) {
        if (parcel.getId() == null) {
            return false;
        }
        for (IANotice existing : store.findNoticesByParcel(parcel.getId().longValue())) {
            if (existing.getKind() == IANoticeKind.OVERDUE) {
                return true;
            }
        }
        return false;
    }

    private static boolean pastDue(IAParcel parcel, LocalDateTime now) {
        return parcel.getDueAt() != null && parcel.getDueAt().isBefore(now);
    }

    private static String reject(IAParcelState state) {
        String label = state == null ? "未知" : state.label();
        return "只有「待取」且已过应取时间的包裹可以标为超时。当前状态为「" + label + "」。";
    }
}
