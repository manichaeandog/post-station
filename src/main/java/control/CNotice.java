package control;

import acquaintance.IANotice;
import acquaintance.IANoticeKind;
import acquaintance.IAParcel;
import acquaintance.IAParcelState;
import acquaintance.IAShelf;
import acquaintance.IAStationStore;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;

/**
 * 到件通知。只在包裹已经是「待取」并且还没有到件通知时发送一封。
 */
public final class CNotice {
    private static final DateTimeFormatter WHEN = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final IAStationStore store;

    public CNotice(IAStationStore store) {
        this.store = Objects.requireNonNull(store, "store");
    }

    public IANotice sendArrival(String trackingNo) {
        IAParcel parcel = CLoad.parcel(store, trackingNo);
        if (parcel.getState() != IAParcelState.AWAITING) {
            String label = parcel.getState() == null ? "未知" : parcel.getState().label();
            throw new CRuleException("只有「待取」的包裹可以发送到件通知。当前状态为「" + label + "」。");
        }
        if (parcel.getPickupCode() == null || parcel.getShelfId() == null) {
            throw new CRuleException("包裹还没有货架或取件码，不能发送到件通知。");
        }
        for (IANotice existing : store.findNoticesByParcel(parcel.getId().longValue())) {
            if (existing.getKind() == IANoticeKind.ARRIVAL) {
                throw new CRuleException("这件包裹的到件通知已经发过。");
            }
        }
        IAShelf shelf = store.find(IAShelf.class, parcel.getShelfId().longValue());
        String shelfCode = shelf == null || shelf.getCode() == null ? "未记录" : shelf.getCode();
        String due = parcel.getDueAt() == null ? "尽快" : WHEN.format(parcel.getDueAt());
        IANotice notice = store.create(IANotice.class);
        notice.setStudentId(parcel.getStudentId());
        notice.setParcelId(parcel.getId());
        notice.setKind(IANoticeKind.ARRIVAL);
        notice.setTitle("包裹待取 " + parcel.getTrackingNo());
        notice.setBody("你有一件包裹待取。\n运单号：" + parcel.getTrackingNo()
                + "\n快递公司：" + parcel.getCarrier()
                + "\n货架：" + shelfCode
                + "\n取件码：" + parcel.getPickupCode()
                + "\n请在 " + due + " 前领取。");
        notice.setCreatedAt(java.time.LocalDateTime.now());
        store.insert(notice);
        CTransactions.commit(store);
        return notice;
    }

    public List<IANotice> forStudent(long studentId) {
        return store.findNoticesByStudent(studentId);
    }
}
