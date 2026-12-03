package control;

import acquaintance.IAParcel;
import acquaintance.IAParcelState;
import acquaintance.IAStationStore;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * 生成取件码。包裹必须已经上架，成功后状态改为「待取」。
 */
public final class CPickupCode {
    static final int HOLD_DAYS = 3;

    private final IAStationStore store;
    private final SecureRandom random = new SecureRandom();

    public CPickupCode(IAStationStore store) {
        this.store = Objects.requireNonNull(store, "store");
    }

    public IAParcel issue(String trackingNo) {
        IAParcel parcel = CLoad.parcel(store, trackingNo);
        if (parcel.getState() != IAParcelState.STORED) {
            String label = parcel.getState() == null ? "未知" : parcel.getState().label();
            throw new CRuleException("只有「已入库」的包裹可以生成取件码。当前状态为「" + label + "」。");
        }
        if (parcel.getShelfId() == null) {
            throw new CRuleException("请先上架，再生成取件码。");
        }
        parcel.setPickupCode(uniqueCode());
        parcel.setState(IAParcelState.AWAITING);
        parcel.setDueAt(LocalDateTime.now().plusDays(HOLD_DAYS));
        store.update(parcel);
        CTransactions.commit(store);
        return parcel;
    }

    private String uniqueCode() {
        for (int attempt = 0; attempt < 8; attempt++) {
            String code = String.format("%06d", Integer.valueOf(random.nextInt(1_000_000)));
            if (store.findParcelByPickupCode(code) == null) {
                return code;
            }
        }
        throw new CRuleException("暂时无法生成不重复的取件码。");
    }
}
