package control;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import acquaintance.IAExceptionKind;
import acquaintance.IAExceptionRecord;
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
 * 拦截退回。仓储是内存实现，不需要 MySQL。
 */
class CInterceptReturnTest {
    private CMemoryStore store;
    private CSession session;
    private long shelfId;

    @BeforeEach
    void open() {
        store = new CMemoryStore();
        EStaff staff = new EStaff();
        staff.setStaffNo("S001");
        staff.setName("陈站务");
        staff.setPhone("13900000001");
        staff.setRole(IAStaffRole.CLERK);
        staff.setPasswordHash(CLogin.hash("staff123"));
        staff.setActive(true);
        store.insert(staff);

        EStudent student = new EStudent();
        student.setStudentNo("20210001");
        student.setName("李明");
        student.setPhone("13900000002");
        student.setCollege("计算机学院");
        student.setMajor("软件工程");
        student.setPasswordHash(CLogin.hash("student123"));
        store.insert(student);

        EStudent proxy = new EStudent();
        proxy.setStudentNo("20210002");
        proxy.setName("王芳");
        proxy.setPasswordHash(CLogin.hash("student123"));
        store.insert(proxy);

        EShelf shelf = new EShelf();
        shelf.setCode("A-01");
        shelf.setArea("东区");
        shelf.setCapacity(5);
        shelf.setOccupiedCount(0);
        shelf.setStatus(IAShelfStatus.AVAILABLE);
        store.insert(shelf);
        shelfId = shelf.getId().longValue();

        session = new CSession(store);
    }

    @Test
    void intercept_awaiting_returnsParcelReleasesShelfAndWritesRecord() {
        String code = awaiting("YT2101");
        CActor student = session.login().loginStudent("20210001", "student123");
        session.proxy().apply(student.id(), "YT2101", "20210002", "同学代取");
        int occupied = store.find(IAShelf.class, shelfId).getOccupiedCount();
        CActor staff = session.login().loginStaff("S001", "staff123");

        IAExceptionRecord record = session.intercept().intercept(staff.id(), "YT2101", " 校内部件拦截 ");

        IAParcel parcel = store.findParcelByTrackingNo("YT2101");
        assertEquals(IAParcelState.RETURNED, parcel.getState());
        assertEquals(code, parcel.getPickupCode());
        assertEquals(Long.valueOf(shelfId), parcel.getShelfId());
        assertEquals(occupied - 1, store.find(IAShelf.class, shelfId).getOccupiedCount());
        assertEquals(IAExceptionKind.INTERCEPTED, record.getKind());
        assertEquals("拦截", record.getKind().label());
        assertEquals("校内部件拦截", record.getDescription());
        assertEquals(parcel.getId(), record.getParcelId());
        assertEquals(Long.valueOf(staff.id()), record.getStaffId());
        assertTrue(record.isResolved());
        assertTrue(record.getResolvedAt() != null);
        assertEquals(1, store.findExceptionRecordsByParcel(parcel.getId().longValue()).size());
        List<IAProxyRequest> requests = store.findProxyRequestsByParcel(parcel.getId().longValue());
        assertEquals(1, requests.size());
        assertEquals(IAProxyStatus.CANCELLED, requests.get(0).getStatus());
        assertEquals("拦截退回", session.audit().search(null, "拦截退回", null, null).get(0).getAction());
        assertTrue(session.audit().search(null, "拦截退回", null, null).get(0).getDetail().contains("YT2101"));
        assertEquals(0, store.findParcelsByState(IAParcelState.AWAITING).size());
    }

    @Test
    void intercept_storedWithoutShelf_doesNotChangeOccupation() {
        CActor staff = session.login().loginStaff("S001", "staff123");
        session.inbound().receive(staff.id(), "YT2101", "20210001", "顺丰", null, null);

        IAExceptionRecord record = session.intercept().intercept(staff.id(), "YT2101", "未上架即拦截");

        IAParcel parcel = store.findParcelByTrackingNo("YT2101");
        assertEquals(IAParcelState.RETURNED, parcel.getState());
        assertEquals(null, parcel.getShelfId());
        assertEquals(0, store.find(IAShelf.class, shelfId).getOccupiedCount());
        assertEquals(IAExceptionKind.INTERCEPTED, record.getKind());
        assertTrue(record.isResolved());
    }

    @Test
    void intercept_overdue_isAllowed() {
        IAParcel parcel = awaitingParcel("YT2101");
        parcel.setDueAt(LocalDateTime.now().minusHours(1));
        session.overdue().remind("YT2101");
        CActor staff = session.login().loginStaff("S001", "staff123");

        session.intercept().intercept(staff.id(), "YT2101", "超时后拦截");

        assertEquals(IAParcelState.RETURNED, store.findParcelByTrackingNo("YT2101").getState());
        assertEquals(0, store.find(IAShelf.class, shelfId).getOccupiedCount());
    }

    @Test
    void intercept_rejectsPickedReturnedAndException() {
        String code = awaiting("YT2101");
        CActor student = session.login().loginStudent("20210001", "student123");
        session.checkout().checkout(student.id(), "YT2101", code);
        CActor staff = session.login().loginStaff("S001", "staff123");

        CRuleException picked = assertThrows(CRuleException.class,
                () -> session.intercept().intercept(staff.id(), "YT2101", "已取仍拦截"));
        assertEquals("当前状态为「已取」，不能拦截退回。", picked.getMessage());
        assertEquals(IAParcelState.PICKED, store.findParcelByTrackingNo("YT2101").getState());

        awaiting("YT2102");
        session.intercept().intercept(staff.id(), "YT2102", "先拦截");
        CRuleException again = assertThrows(CRuleException.class,
                () -> session.intercept().intercept(staff.id(), "YT2102", "再拦截"));
        assertEquals("当前状态为「退回」，不能拦截退回。", again.getMessage());
        assertEquals(1, store.findExceptionRecordsByParcel(
                store.findParcelByTrackingNo("YT2102").getId().longValue()).size());

        awaiting("YT2103");
        session.damageLost().reportDamaged(staff.id(), "YT2103", "破损");
        CRuleException exception = assertThrows(CRuleException.class,
                () -> session.intercept().intercept(staff.id(), "YT2103", "异常后再拦截"));
        assertEquals("当前状态为「异常」，不能拦截退回。", exception.getMessage());
    }

    @Test
    void intercept_rejectsUnknownTrackingAndBlankDescription() {
        CActor staff = session.login().loginStaff("S001", "staff123");
        session.inbound().receive(staff.id(), "YT2101", "20210001", "顺丰", null, null);
        IAParcelState state = store.findParcelByTrackingNo("YT2101").getState();

        CRuleException missing = assertThrows(CRuleException.class,
                () -> session.intercept().intercept(staff.id(), "YT9999", "说明"));
        assertEquals("没有这个运单号。", missing.getMessage());

        CRuleException blank = assertThrows(CRuleException.class,
                () -> session.intercept().intercept(staff.id(), "YT2101", "  "));
        assertEquals("请填写说明。", blank.getMessage());
        assertEquals(state, store.findParcelByTrackingNo("YT2101").getState());
        assertTrue(store.findAllExceptionRecords().isEmpty());
    }

    @Test
    void candidates_includeStoredAwaitingAndOverdueOnly() {
        CActor staff = session.login().loginStaff("S001", "staff123");
        session.inbound().receive(staff.id(), "YT1", "20210001", "顺丰", null, null);
        awaiting("YT2");
        IAParcel overdue = awaitingParcel("YT3");
        overdue.setDueAt(LocalDateTime.now().minusHours(1));
        session.overdue().remind("YT3");
        String code = awaiting("YT4");
        CActor student = session.login().loginStudent("20210001", "student123");
        session.checkout().checkout(student.id(), "YT4", code);

        List<IAParcel> found = session.intercept().candidates();
        assertEquals(3, found.size());
        assertEquals("YT1", found.get(0).getTrackingNo());
        assertEquals("YT2", found.get(1).getTrackingNo());
        assertEquals("YT3", found.get(2).getTrackingNo());
    }

    private String awaiting(String trackingNo) {
        return awaitingParcel(trackingNo).getPickupCode();
    }

    private IAParcel awaitingParcel(String trackingNo) {
        CActor staff = session.login().loginStaff("S001", "staff123");
        session.inbound().receive(staff.id(), trackingNo, "20210001", "顺丰", null, null);
        session.shelf().assign(trackingNo, "A-01");
        return session.pickupCode().issue(trackingNo);
    }
}
