package control;

import acquaintance.IAParcel;
import acquaintance.IAProxyRequest;
import acquaintance.IAProxyStatus;
import acquaintance.IAShelf;
import acquaintance.IAStaff;
import acquaintance.IAStationStore;

/** 几个用例共用的读取、空白检查、货架释放和代取取消。不包含各用例自己的状态规则。 */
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

    static IAStaff activeStaff(IAStationStore store, long staffId) {
        IAStaff staff = store.find(IAStaff.class, staffId);
        if (staff == null || !staff.isActive()) {
            throw new CRuleException("当前工作人员不可用。");
        }
        return staff;
    }

    static void releaseShelf(IAStationStore store, Long shelfId) {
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

    static void cancelOpenProxyRequests(IAStationStore store, Long parcelId) {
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
}
