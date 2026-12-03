package control;

import acquaintance.IANotice;
import acquaintance.IANoticeKind;
import acquaintance.IAParcel;
import acquaintance.IAParcelState;
import acquaintance.IAProxyRequest;
import acquaintance.IAProxyStatus;
import acquaintance.IAShelf;
import acquaintance.IAStaff;
import acquaintance.IAStationStore;
import acquaintance.IAStudent;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * 代取。收件学生为自己的「待取」包裹指定另一名学生。
 * 工作人员审核待审申请；通过时给代取学生发一封「系统」通知。
 * 代取人凭取件码完成，不写取件记录。
 */
public final class CProxyPickup {
    private final IAStationStore store;

    public CProxyPickup(IAStationStore store) {
        this.store = Objects.requireNonNull(store, "store");
    }

    /**
     * 提交代取申请。不符合条件时抛出 {@link CRuleException}，不提交。
     */
    public IAProxyRequest apply(long requesterStudentId, String trackingNo, String proxyStudentNo, String reason) {
        IAParcel parcel = CLoad.parcel(store, trackingNo);
        if (!owns(parcel, requesterStudentId)) {
            throw new CRuleException("这不是你的包裹。");
        }
        if (parcel.getState() != IAParcelState.AWAITING) {
            throw new CRuleException(notAwaiting(parcel.getState()));
        }
        if (parcel.getId() == null) {
            throw new CRuleException("包裹资料不完整，不能申请代取。");
        }
        String number = CLoad.text(proxyStudentNo, "代取学号");
        IAStudent proxy = store.findStudentByNo(number);
        if (proxy == null || proxy.getId() == null) {
            throw new CRuleException("没有这个学号。");
        }
        if (proxy.getId().longValue() == requesterStudentId) {
            throw new CRuleException("不能指定自己代取。");
        }
        if (hasOpenRequest(parcel.getId().longValue())) {
            throw new CRuleException("这件包裹已经有一份待审或已通过的代取申请。");
        }
        IAProxyRequest request = store.create(IAProxyRequest.class);
        request.setParcelId(parcel.getId());
        request.setRequesterStudentId(Long.valueOf(requesterStudentId));
        request.setProxyStudentId(proxy.getId());
        request.setStatus(IAProxyStatus.PENDING);
        request.setReason(blankToNull(reason));
        request.setRequestedAt(LocalDateTime.now());
        store.insert(request);
        CTransactions.commit(store);
        return request;
    }

    /** 通过一份待审申请，并给代取学生发一封「系统」通知。 */
    public IAProxyRequest approve(long staffId, long requestId) {
        return review(staffId, requestId, true);
    }

    /** 拒绝一份待审申请。不发通知。 */
    public IAProxyRequest reject(long staffId, long requestId) {
        return review(staffId, requestId, false);
    }

    /** 申请人取消待审，或尚未完成的已通过申请。 */
    public IAProxyRequest cancel(long requesterStudentId, long requestId) {
        IAProxyRequest request = load(requestId);
        if (request.getRequesterStudentId() == null
                || request.getRequesterStudentId().longValue() != requesterStudentId) {
            throw new CRuleException("只有申请人可以取消这份代取申请。");
        }
        if (!open(request.getStatus())) {
            throw new CRuleException(cannotCancel(request.getStatus()));
        }
        request.setStatus(IAProxyStatus.CANCELLED);
        store.update(request);
        CTransactions.commit(store);
        return request;
    }

    /**
     * 代取学生凭取件码完成已通过的申请。包裹改为「已取」，货架占用减一，不写取件记录。
     */
    public IAProxyRequest complete(long proxyStudentId, long requestId, String pickupCode) {
        String code = CLoad.text(pickupCode, "取件码");
        IAProxyRequest request = load(requestId);
        if (request.getStatus() != IAProxyStatus.APPROVED) {
            throw new CRuleException(notApproved(request.getStatus()));
        }
        if (request.getProxyStudentId() == null
                || request.getProxyStudentId().longValue() != proxyStudentId) {
            throw new CRuleException("这不是指定给你的代取申请。");
        }
        if (request.getParcelId() == null) {
            throw new CRuleException("代取申请缺少包裹，不能完成。");
        }
        IAParcel parcel = store.find(IAParcel.class, request.getParcelId().longValue());
        if (parcel == null) {
            throw new CRuleException("没有这件包裹。");
        }
        if (parcel.getState() != IAParcelState.AWAITING) {
            throw new CRuleException(parcelNotAwaiting(parcel.getState()));
        }
        if (parcel.getPickupCode() == null || !parcel.getPickupCode().equals(code)) {
            throw new CRuleException("取件码不正确。");
        }
        LocalDateTime now = LocalDateTime.now();
        request.setStatus(IAProxyStatus.COMPLETED);
        parcel.setState(IAParcelState.PICKED);
        parcel.setPickedAt(now);
        store.update(request);
        store.update(parcel);
        releaseShelf(parcel.getShelfId());
        CTransactions.commit(store);
        return request;
    }

    /** 待审申请。只按状态装载。 */
    public List<IAProxyRequest> pendingReviews() {
        return store.findProxyRequestsByStatus(IAProxyStatus.PENDING);
    }

    /** 某位学生提交过的申请。 */
    public List<IAProxyRequest> forRequester(long studentId) {
        return store.findProxyRequestsByRequester(studentId);
    }

    /** 已通过、并且指定给这位学生的申请。 */
    public List<IAProxyRequest> approvedForProxy(long proxyStudentId) {
        List<IAProxyRequest> approved = new ArrayList<IAProxyRequest>();
        for (IAProxyRequest request : store.findProxyRequestsByProxy(proxyStudentId)) {
            if (request.getStatus() == IAProxyStatus.APPROVED) {
                approved.add(request);
            }
        }
        return approved;
    }

    private IAProxyRequest review(long staffId, long requestId, boolean approve) {
        IAStaff staff = store.find(IAStaff.class, staffId);
        if (staff == null || !staff.isActive()) {
            throw new CRuleException("当前工作人员不可用。");
        }
        IAProxyRequest request = load(requestId);
        if (request.getStatus() != IAProxyStatus.PENDING) {
            throw new CRuleException(notPending(request.getStatus()));
        }
        IAParcel parcel = parcelOf(request);
        LocalDateTime now = LocalDateTime.now();
        request.setStatus(approve ? IAProxyStatus.APPROVED : IAProxyStatus.REJECTED);
        request.setReviewedAt(now);
        request.setReviewerStaffId(Long.valueOf(staffId));
        store.update(request);
        if (approve) {
            store.insert(systemNotice(request, parcel));
        }
        CTransactions.commit(store);
        return request;
    }

    private IANotice systemNotice(IAProxyRequest request, IAParcel parcel) {
        IANotice notice = store.create(IANotice.class);
        notice.setStudentId(request.getProxyStudentId());
        notice.setParcelId(parcel.getId());
        notice.setKind(IANoticeKind.SYSTEM);
        notice.setTitle("代取通过 " + parcel.getTrackingNo());
        notice.setBody(body(parcel));
        notice.setCreatedAt(LocalDateTime.now());
        return notice;
    }

    private String body(IAParcel parcel) {
        String shelfCode = "未记录";
        if (parcel.getShelfId() != null) {
            IAShelf shelf = store.find(IAShelf.class, parcel.getShelfId().longValue());
            if (shelf != null && shelf.getCode() != null) {
                shelfCode = shelf.getCode();
            }
        }
        String code = parcel.getPickupCode() == null ? "未记录" : parcel.getPickupCode();
        String carrier = parcel.getCarrier() == null ? "未记录" : parcel.getCarrier();
        return "你有一件包裹可以代取。\n运单号：" + parcel.getTrackingNo()
                + "\n快递公司：" + carrier
                + "\n货架：" + shelfCode
                + "\n取件码：" + code
                + "\n请凭取件码到驿站代取。";
    }

    private IAParcel parcelOf(IAProxyRequest request) {
        if (request.getParcelId() == null) {
            throw new CRuleException("代取申请缺少包裹，不能审核。");
        }
        IAParcel parcel = store.find(IAParcel.class, request.getParcelId().longValue());
        if (parcel == null) {
            throw new CRuleException("没有这件包裹。");
        }
        return parcel;
    }

    private boolean hasOpenRequest(long parcelId) {
        for (IAProxyRequest existing : store.findProxyRequestsByParcel(parcelId)) {
            if (open(existing.getStatus())) {
                return true;
            }
        }
        return false;
    }

    private IAProxyRequest load(long requestId) {
        IAProxyRequest request = store.find(IAProxyRequest.class, requestId);
        if (request == null) {
            throw new CRuleException("没有这份代取申请。");
        }
        return request;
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

    private static boolean owns(IAParcel parcel, long studentId) {
        return parcel.getStudentId() != null && parcel.getStudentId().longValue() == studentId;
    }

    private static boolean open(IAProxyStatus status) {
        return status == IAProxyStatus.PENDING || status == IAProxyStatus.APPROVED;
    }

    private static String blankToNull(String reason) {
        if (reason == null || reason.trim().isEmpty()) {
            return null;
        }
        return reason.trim();
    }

    private static String notAwaiting(IAParcelState state) {
        String label = state == null ? "未知" : state.label();
        return "只有「待取」的包裹可以申请代取。当前状态为「" + label + "」。";
    }

    private static String notPending(IAProxyStatus status) {
        String label = status == null ? "未知" : status.label();
        return "只有「待审」的代取申请可以审核。当前状态为「" + label + "」。";
    }

    private static String cannotCancel(IAProxyStatus status) {
        String label = status == null ? "未知" : status.label();
        return "这份代取申请不能取消。当前状态为「" + label + "」。";
    }

    private static String notApproved(IAProxyStatus status) {
        String label = status == null ? "未知" : status.label();
        return "只有「通过」的代取申请可以完成。当前状态为「" + label + "」。";
    }

    private static String parcelNotAwaiting(IAParcelState state) {
        String label = state == null ? "未知" : state.label();
        return "包裹已经不能代取。当前状态为「" + label + "」。";
    }
}
