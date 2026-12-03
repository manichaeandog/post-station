package control;

import acquaintance.IAParcel;
import acquaintance.IAParcelState;
import acquaintance.IAShelf;
import acquaintance.IAShelfStatus;
import acquaintance.IAStationStore;
import java.util.Objects;

/**
 * 上架。只有「已入库」且尚未分配货架的包裹可以放入可用并且未满的货架。
 */
public final class CShelf {
    private final IAStationStore store;

    public CShelf(IAStationStore store) {
        this.store = Objects.requireNonNull(store, "store");
    }

    public IAParcel assign(String trackingNo, String shelfCode) {
        IAParcel parcel = CLoad.parcel(store, trackingNo);
        requireStored(parcel);
        if (parcel.getShelfId() != null) {
            throw new CRuleException("这件包裹已经上架。");
        }
        IAShelf shelf = requireShelf(shelfCode);
        if (shelf.getOccupiedCount() >= shelf.getCapacity()) {
            throw new CRuleException("货架已满。");
        }
        parcel.setShelfId(shelf.getId());
        shelf.setOccupiedCount(shelf.getOccupiedCount() + 1);
        store.update(parcel);
        store.update(shelf);
        CTransactions.commit(store);
        return parcel;
    }

    /** 界面展示货架编号。没有业务判断。 */
    public String codeOf(Long shelfId) {
        if (shelfId == null) {
            return "（未上架）";
        }
        IAShelf shelf = store.find(IAShelf.class, shelfId.longValue());
        if (shelf == null || shelf.getCode() == null) {
            return "货架#" + shelfId;
        }
        return shelf.getCode();
    }

    private IAShelf requireShelf(String shelfCode) {
        String code = CLoad.text(shelfCode, "货架编号");
        IAShelf shelf = store.findShelfByCode(code);
        if (shelf == null) {
            throw new CRuleException("没有这个货架。");
        }
        if (shelf.getStatus() != IAShelfStatus.AVAILABLE) {
            throw new CRuleException("货架已停用。");
        }
        return shelf;
    }

    private static void requireStored(IAParcel parcel) {
        if (parcel.getState() != IAParcelState.STORED) {
            String label = parcel.getState() == null ? "未知" : parcel.getState().label();
            throw new CRuleException("只有「已入库」的包裹可以上架。当前状态为「" + label + "」。");
        }
    }
}
