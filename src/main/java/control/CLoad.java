package control;

import acquaintance.IAParcel;
import acquaintance.IAStationStore;

/** 几个用例共用的读取和空白检查。不包含状态规则。 */
final class CLoad {
    private CLoad() {
    }

    static String text(String value, String label) {
        if (value == null || value.trim().isEmpty()) {
            throw new CRuleException("请填写" + label + "。");
        }
        return value.trim();
    }

    static IAParcel parcel(IAStationStore store, String trackingNo) {
        String number = text(trackingNo, "运单号");
        IAParcel parcel = store.findParcelByTrackingNo(number);
        if (parcel == null) {
            throw new CRuleException("没有这个运单号。");
        }
        return parcel;
    }
}
