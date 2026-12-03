package control;

import acquaintance.IAParcel;
import acquaintance.IAParcelState;
import acquaintance.IAPickupRecord;
import acquaintance.IAProxyRequest;
import acquaintance.IAProxyStatus;
import acquaintance.IAShelf;
import acquaintance.IAStationStore;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

/**
 * 学生取件核销。只有本人的「待取」包裹，并且取件码一致时，才改为「已取」。
 * 成功后把这件包裹上待审和已通过的代取申请改为已取消。
 */
public final class CCheckout {
    private final IAStationStore store;

    public CCheckout(IAStationStore store) {
        this.store = Objects.requireNonNull(store, "store");
    }

    public List<IAParcel> pending(long studentId) {
        return store.findParcelsByStudentAndState(studentId, IAParcelState.AWAITING);
    }

    public IAParcel checkout(long studentId, String trackingNo, String pickupCode) {
        String code = CLoad.text(pickupCode, "取件码");
        IAParcel parcel = CLoad.parcel(store, trackingNo);
        if (parcel.getStudentId() == null || parcel.getStudentId().longValue() != studentId) {
            throw new CRuleException("这不是你的包裹。");
        }
        if (parcel.getState() != IAParcelState.AWAITING) {
            throw new CRuleException(reject(parcel.getState()));
        }
        if (parcel.getPickupCode() == null || !parcel.getPickupCode().equals(code)) {
            throw new CRuleException("取件码不正确。");
        }
        LocalDateTime now = LocalDateTime.now();
        parcel.setState(IAParcelState.PICKED);
        parcel.setPickedAt(now);
        IAPickupRecord record = store.create(IAPickupRecord.class);
        record.setParcelId(parcel.getId());
        record.setStudentId(Long.valueOf(studentId));
        record.setPickedAt(now);
        record.setPickupCodeUsed(code);
        store.insert(record);
        store.update(parcel);
        releaseShelf(parcel.getShelfId());
        cancelOpenProxyRequests(parcel.getId());
        CTransactions.commit(store);
        return parcel;
    }

    private void cancelOpenProxyRequests(Long parcelId) {
        if (parcelId == null) {
            return;
        }
        for (IAProxyRequest request : store.findProxyRequestsByParcel(parcelId.longValue())) {
            if (request.getStatus() != IAProxyStatus.PENDING && request.getStatus() != IAProxyStatus.APPROVED) {
                continue;
            }
            request.setStatus(IAProxyStatus.CANCELLED);
            store.update(request);
        }
    }

    private void releaseShelf(Long shelfId) {
        if (shelfId == null) {
            return;
        }
        IAShelf shelf = store.find(IAShelf.class, shelfId.longValue());
        if (shelf == null || shelf.getOccupiedCount() <= 0) {
            return;
        }
        shelf.setOccupiedCount(shelf.getOccupiedCount() - 1);
        store.update(shelf);
    }

    private static String reject(IAParcelState state) {
        if (state == IAParcelState.STORED) {
            return "包裹还不能核销：请先上架并生成取件码。当前状态为「已入库」。";
        }
        if (state == IAParcelState.PICKED) {
            return "包裹已经取走。";
        }
        if (state == null) {
            return "包裹状态未知，不能核销。";
        }
        return "当前状态为「" + state.label() + "」，不能核销。";
    }
}
