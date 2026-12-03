package control;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import acquaintance.IANotice;
import acquaintance.IANoticeKind;
import acquaintance.IAParcel;
import acquaintance.IAParcelState;
import acquaintance.IAProxyRequest;
import acquaintance.IAProxyStatus;
import acquaintance.IAShelf;
import acquaintance.IAShelfStatus;
import acquaintance.IAStaffRole;
import domain.entity.EShelf;
import domain.entity.EStaff;
import domain.entity.EStudent;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * 代取申请、审核、取消和完成。仓储是内存实现，不需要 MySQL。
 */
class CProxyPickupTest {
    private CMemoryStore store;
    private CSession session;
    private long shelfId;
    private CActor recipient;
    private CActor proxy;
    private CActor staff;

    @BeforeEach
    void open() {
        store = new CMemoryStore();
        EStaff clerk = new EStaff();
        clerk.setStaffNo("S001");
        clerk.setName("陈站务");
        clerk.setPhone("13900000001");
        clerk.setRole(IAStaffRole.CLERK);
        clerk.setPasswordHash(CLogin.hash("staff123"));
        clerk.setActive(true);
        store.insert(clerk);

        EStudent owner = new EStudent();
        owner.setStudentNo("20210001");
        owner.setName("李明");
        owner.setPhone("13900000002");
        owner.setCollege("计算机学院");
        owner.setMajor("软件工程");
        owner.setPasswordHash(CLogin.hash("student123"));
        store.insert(owner);

        EStudent agent = new EStudent();
        agent.setStudentNo("20210002");
        agent.setName("王芳");
        agent.setPhone("13900000003");
        agent.setCollege("计算机学院");
        agent.setMajor("软件工程");
        agent.setPasswordHash(CLogin.hash("student123"));
        store.insert(agent);

        EShelf shelf = new EShelf();
        shelf.setCode("A-01");
        shelf.setArea("东区");
        shelf.setCapacity(10);
        shelf.setOccupiedCount(0);
        shelf.setStatus(IAShelfStatus.AVAILABLE);
        store.insert(shelf);
        shelfId = shelf.getId().longValue();

        session = new CSession(store);
        recipient = session.login().loginStudent("20210001", "student123");
        proxy = session.login().loginStudent("20210002", "student123");
        staff = session.login().loginStaff("S001", "staff123");
    }

    @Test
    void apply_ownAwaitingParcel_isPending() {
        awaiting("YT1001");

        IAProxyRequest request = session.proxy().apply(recipient.id(), "YT1001", "20210002", " 出差 ");

        assertEquals(IAProxyStatus.PENDING, request.getStatus());
        assertEquals("待审", request.getStatus().label());
        assertEquals("出差", request.getReason());
        assertEquals(Long.valueOf(recipient.id()), request.getRequesterStudentId());
        assertEquals(Long.valueOf(proxy.id()), request.getProxyStudentId());
        assertEquals(store.findParcelByTrackingNo("YT1001").getId(), request.getParcelId());
        assertNull(request.getReviewedAt());
        assertNull(request.getReviewerStaffId());
        assertEquals(IAParcelState.AWAITING, store.findParcelByTrackingNo("YT1001").getState());
        assertEquals(1, session.proxy().forRequester(recipient.id()).size());
        assertTrue(session.proxy().pendingReviews().contains(request));
        assertTrue(session.proxy().approvedForProxy(proxy.id()).isEmpty());
    }

    @Test
    void apply_rejectsSelfUnknownStudentAndNonAwaitingParcel() {
        IAParcel awaiting = awaiting("YT1001");
        CRuleException self = assertThrows(CRuleException.class,
                () -> session.proxy().apply(recipient.id(), "YT1001", "20210001", null));
        assertEquals("不能指定自己代取。", self.getMessage());
        CRuleException unknown = assertThrows(CRuleException.class,
                () -> session.proxy().apply(recipient.id(), "YT1001", "20219999", null));
        assertEquals("没有这个学号。", unknown.getMessage());
        CRuleException foreign = assertThrows(CRuleException.class,
                () -> session.proxy().apply(proxy.id(), "YT1001", "20210002", null));
        assertEquals("这不是你的包裹。", foreign.getMessage());
        assertEquals(IAParcelState.AWAITING, store.findParcelByTrackingNo("YT1001").getState());
        assertTrue(session.proxy().forRequester(recipient.id()).isEmpty());
        assertEquals(awaiting.getPickupCode(), store.findParcelByTrackingNo("YT1001").getPickupCode());

        stored("YT1002");
        assertRejectedState("YT1002", "已入库");
        awaiting("YT1003");
        session.checkout().checkout(recipient.id(), "YT1003", store.findParcelByTrackingNo("YT1003").getPickupCode());
        assertRejectedState("YT1003", "已取");

        IAParcel late = awaiting("YT1004");
        late.setDueAt(LocalDateTime.now().minusHours(1));
        session.overdue().remind("YT1004");
        assertRejectedState("YT1004", "超时");

        IAParcel returned = awaiting("YT1005");
        returned.setState(IAParcelState.RETURNED);
        assertRejectedState("YT1005", "退回");
        IAParcel exception = awaiting("YT1006");
        exception.setState(IAParcelState.EXCEPTION);
        assertRejectedState("YT1006", "异常");
        assertTrue(session.proxy().forRequester(recipient.id()).isEmpty());
    }

    @Test
    void apply_rejectsWhenPendingOrApprovedAlreadyExists() {
        awaiting("YT1001");
        IAProxyRequest pending = session.proxy().apply(recipient.id(), "YT1001", "20210002", "出差");
        CRuleException duplicate = assertThrows(CRuleException.class,
                () -> session.proxy().apply(recipient.id(), "YT1001", "20210002", "再申请"));
        assertEquals("这件包裹已经有一份待审或已通过的代取申请。", duplicate.getMessage());
        assertEquals(IAProxyStatus.PENDING, pending.getStatus());
        assertEquals(1, session.proxy().forRequester(recipient.id()).size());

        session.proxy().reject(staff.id(), pending.getId().longValue());
        IAProxyRequest again = session.proxy().apply(recipient.id(), "YT1001", "20210002", "重新申请");
        assertEquals(IAProxyStatus.PENDING, again.getStatus());
        session.proxy().approve(staff.id(), again.getId().longValue());
        CRuleException whileApproved = assertThrows(CRuleException.class,
                () -> session.proxy().apply(recipient.id(), "YT1001", "20210002", "第三次"));
        assertEquals("这件包裹已经有一份待审或已通过的代取申请。", whileApproved.getMessage());
        assertEquals(IAProxyStatus.APPROVED, again.getStatus());
        assertEquals(2, session.proxy().forRequester(recipient.id()).size());
    }

    @Test
    void review_approveSendsOneSystemNotice_andOnlyPendingCanBeReviewed() {
        String code = awaiting("YT1001").getPickupCode();
        IAProxyRequest request = session.proxy().apply(recipient.id(), "YT1001", "20210002", "出差");

        IAProxyRequest approved = session.proxy().approve(staff.id(), request.getId().longValue());

        assertEquals(IAProxyStatus.APPROVED, approved.getStatus());
        assertEquals("通过", approved.getStatus().label());
        assertEquals(Long.valueOf(staff.id()), approved.getReviewerStaffId());
        assertTrue(approved.getReviewedAt() != null);
        List<IANotice> system = systemNotices(proxy.id());
        assertEquals(1, system.size());
        IANotice notice = system.get(0);
        assertEquals(IANoticeKind.SYSTEM, notice.getKind());
        assertEquals("系统", notice.getKind().label());
        assertEquals(Long.valueOf(proxy.id()), notice.getStudentId());
        assertTrue(notice.getBody().contains("YT1001"));
        assertTrue(notice.getBody().contains("A-01"));
        assertTrue(notice.getBody().contains(code));
        assertEquals(1, session.proxy().approvedForProxy(proxy.id()).size());
        assertTrue(session.proxy().pendingReviews().isEmpty());
        assertTrue(systemNotices(recipient.id()).isEmpty());

        LocalDateTime reviewedAt = approved.getReviewedAt();
        CRuleException again = assertThrows(CRuleException.class,
                () -> session.proxy().approve(staff.id(), request.getId().longValue()));
        assertTrue(again.getMessage().contains("当前状态为「通过」"));
        CRuleException rejectApproved = assertThrows(CRuleException.class,
                () -> session.proxy().reject(staff.id(), request.getId().longValue()));
        assertTrue(rejectApproved.getMessage().contains("当前状态为「通过」"));
        assertEquals(IAProxyStatus.APPROVED, request.getStatus());
        assertEquals(reviewedAt, request.getReviewedAt());
        assertEquals(Long.valueOf(staff.id()), request.getReviewerStaffId());
        assertEquals(1, systemNotices(proxy.id()).size());

        IAProxyRequest other = session.proxy().apply(recipient.id(), awaiting("YT1002").getTrackingNo(), "20210002", null);
        IAProxyRequest rejected = session.proxy().reject(staff.id(), other.getId().longValue());
        assertEquals(IAProxyStatus.REJECTED, rejected.getStatus());
        assertEquals("拒绝", rejected.getStatus().label());
        assertEquals(Long.valueOf(staff.id()), rejected.getReviewerStaffId());
        assertTrue(rejected.getReviewedAt() != null);
        assertEquals(1, systemNotices(proxy.id()).size());
        LocalDateTime rejectedAt = rejected.getReviewedAt();
        CRuleException reviewRejected = assertThrows(CRuleException.class,
                () -> session.proxy().approve(staff.id(), other.getId().longValue()));
        assertTrue(reviewRejected.getMessage().contains("当前状态为「拒绝」"));
        assertEquals(rejectedAt, other.getReviewedAt());
        assertEquals(IAProxyStatus.REJECTED, other.getStatus());
    }

    @Test
    void cancel_pendingAndApproved_rejectsCompletedAndRejected() {
        IAProxyRequest pending = session.proxy().apply(recipient.id(), awaiting("YT1001").getTrackingNo(), "20210002", null);
        CRuleException byProxy = assertThrows(CRuleException.class,
                () -> session.proxy().cancel(proxy.id(), pending.getId().longValue()));
        assertEquals("只有申请人可以取消这份代取申请。", byProxy.getMessage());
        assertEquals(IAProxyStatus.PENDING, pending.getStatus());

        IAProxyRequest cancelled = session.proxy().cancel(recipient.id(), pending.getId().longValue());
        assertEquals(IAProxyStatus.CANCELLED, cancelled.getStatus());
        assertEquals("已取消", cancelled.getStatus().label());

        IAProxyRequest approved = session.proxy().apply(recipient.id(), "YT1001", "20210002", null);
        session.proxy().approve(staff.id(), approved.getId().longValue());
        assertEquals(IAProxyStatus.CANCELLED, session.proxy().cancel(recipient.id(), approved.getId().longValue()).getStatus());

        IAProxyRequest finished = session.proxy().apply(recipient.id(), awaiting("YT1002").getTrackingNo(), "20210002", null);
        session.proxy().approve(staff.id(), finished.getId().longValue());
        session.proxy().complete(proxy.id(), finished.getId().longValue(),
                store.findParcelByTrackingNo("YT1002").getPickupCode());
        CRuleException completed = assertThrows(CRuleException.class,
                () -> session.proxy().cancel(recipient.id(), finished.getId().longValue()));
        assertTrue(completed.getMessage().contains("当前状态为「已完成」"));
        assertEquals(IAProxyStatus.COMPLETED, finished.getStatus());
        CRuleException reviewFinished = assertThrows(CRuleException.class,
                () -> session.proxy().reject(staff.id(), finished.getId().longValue()));
        assertTrue(reviewFinished.getMessage().contains("当前状态为「已完成」"));
        assertEquals(IAProxyStatus.COMPLETED, finished.getStatus());

        IAProxyRequest refused = session.proxy().apply(recipient.id(), awaiting("YT1003").getTrackingNo(), "20210002", null);
        session.proxy().reject(staff.id(), refused.getId().longValue());
        CRuleException rejected = assertThrows(CRuleException.class,
                () -> session.proxy().cancel(recipient.id(), refused.getId().longValue()));
        assertTrue(rejected.getMessage().contains("当前状态为「拒绝」"));
        assertEquals(IAProxyStatus.REJECTED, refused.getStatus());
        assertEquals(IAParcelState.AWAITING, store.findParcelByTrackingNo("YT1003").getState());
    }

    @Test
    void complete_approvedWithCode_picksParcelWithoutPickupRecord() {
        IAParcel awaiting = awaiting("YT1001");
        String code = awaiting.getPickupCode();
        int occupied = store.find(IAShelf.class, shelfId).getOccupiedCount();
        IAProxyRequest request = session.proxy().apply(recipient.id(), "YT1001", "20210002", "出差");
        session.proxy().approve(staff.id(), request.getId().longValue());

        IAProxyRequest completed = session.proxy().complete(proxy.id(), request.getId().longValue(), " " + code + " ");

        assertEquals(IAProxyStatus.COMPLETED, completed.getStatus());
        assertEquals("已完成", completed.getStatus().label());
        IAParcel picked = store.findParcelByTrackingNo("YT1001");
        assertEquals(IAParcelState.PICKED, picked.getState());
        assertTrue(picked.getPickedAt() != null);
        assertEquals(code, picked.getPickupCode());
        assertEquals(occupied - 1, store.find(IAShelf.class, shelfId).getOccupiedCount());
        assertTrue(store.pickupRecords().isEmpty());
        assertTrue(session.proxy().approvedForProxy(proxy.id()).isEmpty());
        CRuleException second = assertThrows(CRuleException.class,
                () -> session.proxy().complete(proxy.id(), request.getId().longValue(), code));
        assertTrue(second.getMessage().contains("当前状态为「已完成」"));
        assertEquals(IAParcelState.PICKED, store.findParcelByTrackingNo("YT1001").getState());
        assertTrue(store.pickupRecords().isEmpty());
    }

    @Test
    void complete_wrongCodeOrNotApprovedOrParcelNotAwaiting_changesNothing() {
        IAParcel awaiting = awaiting("YT1001");
        String code = awaiting.getPickupCode();
        int occupied = store.find(IAShelf.class, shelfId).getOccupiedCount();
        IAProxyRequest pending = session.proxy().apply(recipient.id(), "YT1001", "20210002", null);

        CRuleException notApproved = assertThrows(CRuleException.class,
                () -> session.proxy().complete(proxy.id(), pending.getId().longValue(), code));
        assertTrue(notApproved.getMessage().contains("当前状态为「待审」"));
        assertEquals(IAProxyStatus.PENDING, pending.getStatus());
        assertEquals(IAParcelState.AWAITING, store.findParcelByTrackingNo("YT1001").getState());
        assertEquals(occupied, store.find(IAShelf.class, shelfId).getOccupiedCount());
        assertTrue(store.pickupRecords().isEmpty());

        session.proxy().approve(staff.id(), pending.getId().longValue());
        LocalDateTime reviewedAt = pending.getReviewedAt();
        CRuleException wrongCode = assertThrows(CRuleException.class,
                () -> session.proxy().complete(proxy.id(), pending.getId().longValue(), "000000"));
        assertEquals("取件码不正确。", wrongCode.getMessage());
        assertEquals(IAProxyStatus.APPROVED, pending.getStatus());
        assertEquals(reviewedAt, pending.getReviewedAt());
        assertEquals(IAParcelState.AWAITING, store.findParcelByTrackingNo("YT1001").getState());
        assertNull(store.findParcelByTrackingNo("YT1001").getPickedAt());
        assertEquals(code, store.findParcelByTrackingNo("YT1001").getPickupCode());
        assertEquals(occupied, store.find(IAShelf.class, shelfId).getOccupiedCount());
        assertTrue(store.pickupRecords().isEmpty());

        CRuleException stranger = assertThrows(CRuleException.class,
                () -> session.proxy().complete(recipient.id(), pending.getId().longValue(), code));
        assertEquals("这不是指定给你的代取申请。", stranger.getMessage());
        assertEquals(IAProxyStatus.APPROVED, pending.getStatus());
        assertEquals(IAParcelState.AWAITING, store.findParcelByTrackingNo("YT1001").getState());

        store.findParcelByTrackingNo("YT1001").setState(IAParcelState.PICKED);
        CRuleException notAwaiting = assertThrows(CRuleException.class,
                () -> session.proxy().complete(proxy.id(), pending.getId().longValue(), code));
        assertTrue(notAwaiting.getMessage().contains("当前状态为「已取」"));
        assertEquals(IAProxyStatus.APPROVED, pending.getStatus());
        assertEquals(IAParcelState.PICKED, store.findParcelByTrackingNo("YT1001").getState());
        assertEquals(occupied, store.find(IAShelf.class, shelfId).getOccupiedCount());
        assertTrue(store.pickupRecords().isEmpty());
    }

    @Test
    void checkout_cancelsOpenProxyRequests() {
        String approvedCode = awaiting("YT1001").getPickupCode();
        IAProxyRequest approved = session.proxy().apply(recipient.id(), "YT1001", "20210002", null);
        session.proxy().approve(staff.id(), approved.getId().longValue());
        String pendingCode = awaiting("YT1002").getPickupCode();
        IAProxyRequest pending = session.proxy().apply(recipient.id(), "YT1002", "20210002", null);
        IAProxyRequest refused = session.proxy().apply(recipient.id(), awaiting("YT1003").getTrackingNo(), "20210002", null);
        session.proxy().reject(staff.id(), refused.getId().longValue());
        String refusedCode = store.findParcelByTrackingNo("YT1003").getPickupCode();

        CRuleException wrong = assertThrows(CRuleException.class,
                () -> session.checkout().checkout(recipient.id(), "YT1002", "000000"));
        assertEquals("取件码不正确。", wrong.getMessage());
        assertEquals(IAProxyStatus.PENDING, pending.getStatus());
        assertEquals(IAParcelState.AWAITING, store.findParcelByTrackingNo("YT1002").getState());
        assertTrue(store.pickupRecords().isEmpty());

        session.checkout().checkout(recipient.id(), "YT1001", approvedCode);
        session.checkout().checkout(recipient.id(), "YT1002", pendingCode);
        session.checkout().checkout(recipient.id(), "YT1003", refusedCode);

        assertEquals(IAProxyStatus.CANCELLED, approved.getStatus());
        assertEquals(IAProxyStatus.CANCELLED, pending.getStatus());
        assertEquals(IAProxyStatus.REJECTED, refused.getStatus());
        assertEquals(IAParcelState.PICKED, store.findParcelByTrackingNo("YT1001").getState());
        assertEquals(IAParcelState.PICKED, store.findParcelByTrackingNo("YT1002").getState());
        assertEquals(3, store.pickupRecords().size());
        CRuleException afterCheckout = assertThrows(CRuleException.class,
                () -> session.proxy().complete(proxy.id(), approved.getId().longValue(), approvedCode));
        assertTrue(afterCheckout.getMessage().contains("当前状态为「已取消」"));
        assertEquals(IAProxyStatus.CANCELLED, approved.getStatus());
    }

    private void assertRejectedState(String trackingNo, String label) {
        CRuleException error = assertThrows(CRuleException.class,
                () -> session.proxy().apply(recipient.id(), trackingNo, "20210002", null));
        assertTrue(error.getMessage().contains("当前状态为「" + label + "」"));
        assertEquals(label, store.findParcelByTrackingNo(trackingNo).getState().label());
    }

    private IAParcel awaiting(String trackingNo) {
        stored(trackingNo);
        session.shelf().assign(trackingNo, "A-01");
        return session.pickupCode().issue(trackingNo);
    }

    private void stored(String trackingNo) {
        session.inbound().receive(staff.id(), trackingNo, "20210001", "顺丰", null, null);
    }

    private List<IANotice> systemNotices(long studentId) {
        List<IANotice> found = new java.util.ArrayList<IANotice>();
        for (IANotice notice : session.notice().forStudent(studentId)) {
            if (notice.getKind() == IANoticeKind.SYSTEM) {
                found.add(notice);
            }
        }
        return found;
    }
}
