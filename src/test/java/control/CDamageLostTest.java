package control;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import acquaintance.IAExceptionKind;
import acquaintance.IAExceptionRecord;
import acquaintance.IANotice;
import acquaintance.IANoticeKind;
import acquaintance.IAParcel;
import acquaintance.IAParcelState;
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
 * 破损与丢失。仓储是内存实现，不需要 MySQL。
 */
class CDamageLostTest {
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
    void reportDamaged_marksExceptionReleasesShelfAndNotifies() {
        String code = awaiting("YT2102");
        CActor student = session.login().loginStudent("20210001", "student123");
        session.proxy().apply(student.id(), "YT2102", "20210002", "同学代取");
        int occupied = store.find(IAShelf.class, shelfId).getOccupiedCount();
        CActor staff = session.login().loginStaff("S001", "staff123");

        IAExceptionRecord record = session.damageLost().reportDamaged(staff.id(), "YT2102", " 外包装破损 ");

        IAParcel parcel = store.findParcelByTrackingNo("YT2102");
        assertEquals(IAParcelState.EXCEPTION, parcel.getState());
        assertEquals(code, parcel.getPickupCode());
        assertEquals(occupied - 1, store.find(IAShelf.class, shelfId).getOccupiedCount());
        assertEquals(IAExceptionKind.DAMAGED, record.getKind());
        assertEquals("破损", record.getKind().label());
        assertEquals("外包装破损", record.getDescription());
        assertFalse(record.isResolved());
        assertEquals(null, record.getResolvedAt());
        assertEquals(Long.valueOf(staff.id()), record.getStaffId());
        assertEquals(IAProxyStatus.CANCELLED,
                store.findProxyRequestsByParcel(parcel.getId().longValue()).get(0).getStatus());

        List<IANotice> notices = exceptionNotices(parcel.getId().longValue());
        assertEquals(1, notices.size());
        IANotice notice = notices.get(0);
        assertEquals(IANoticeKind.EXCEPTION, notice.getKind());
        assertEquals(parcel.getStudentId(), notice.getStudentId());
        assertTrue(notice.getTitle().contains("YT2102"));
        assertTrue(notice.getBody().contains("破损"));
        assertTrue(notice.getBody().contains("YT2102"));
        assertTrue(notice.getBody().contains("顺丰"));
        assertTrue(notice.getBody().contains("A-01"));
        assertTrue(notice.getBody().contains("外包装破损"));
        assertEquals("破损登记", session.audit().search(null, "破损登记", null, null).get(0).getAction());
    }

    @Test
    void reportLost_writesLostNoticeAndAudit() {
        awaiting("YT2103");
        CActor staff = session.login().loginStaff("S001", "staff123");

        IAExceptionRecord record = session.damageLost().reportLost(staff.id(), "YT2103", "货架找不到");

        IAParcel parcel = store.findParcelByTrackingNo("YT2103");
        assertEquals(IAParcelState.EXCEPTION, parcel.getState());
        assertEquals(IAExceptionKind.LOST, record.getKind());
        assertEquals("丢失", record.getKind().label());
        assertFalse(record.isResolved());
        IANotice notice = exceptionNotices(parcel.getId().longValue()).get(0);
        assertTrue(notice.getBody().contains("丢失"));
        assertEquals("丢失登记", session.audit().search(null, "丢失登记", null, null).get(0).getAction());
        assertEquals(0, store.find(IAShelf.class, shelfId).getOccupiedCount());
    }

    @Test
    void reportDamaged_storedWithoutShelf_noticeSaysUnrecorded() {
        CActor staff = session.login().loginStaff("S001", "staff123");
        session.inbound().receive(staff.id(), "YT2102", "20210001", "申通", null, null);

        session.damageLost().reportDamaged(staff.id(), "YT2102", "开箱破损");

        IAParcel parcel = store.findParcelByTrackingNo("YT2102");
        assertEquals(IAParcelState.EXCEPTION, parcel.getState());
        assertEquals(null, parcel.getShelfId());
        String body = exceptionNotices(parcel.getId().longValue()).get(0).getBody();
        assertTrue(body.contains("货架：未记录"));
        assertTrue(body.contains("申通"));
    }

    @Test
    void report_rejectsPickedReturnedAndAlreadyException() {
        String code = awaiting("YT2102");
        CActor student = session.login().loginStudent("20210001", "student123");
        session.checkout().checkout(student.id(), "YT2102", code);
        CActor staff = session.login().loginStaff("S001", "staff123");

        CRuleException picked = assertThrows(CRuleException.class,
                () -> session.damageLost().reportLost(staff.id(), "YT2102", "已取丢失"));
        assertEquals("当前状态为「已取」，不能登记破损或丢失。", picked.getMessage());
        assertEquals(IAParcelState.PICKED, store.findParcelByTrackingNo("YT2102").getState());
        assertTrue(store.findAllExceptionRecords().isEmpty());

        awaiting("YT2103");
        session.intercept().intercept(staff.id(), "YT2103", "先退回");
        CRuleException returned = assertThrows(CRuleException.class,
                () -> session.damageLost().reportDamaged(staff.id(), "YT2103", "退回后破损"));
        assertEquals("当前状态为「退回」，不能登记破损或丢失。", returned.getMessage());

        awaiting("YT2104");
        session.damageLost().reportDamaged(staff.id(), "YT2104", "第一次");
        CRuleException again = assertThrows(CRuleException.class,
                () -> session.damageLost().reportLost(staff.id(), "YT2104", "第二次"));
        assertEquals("当前状态为「异常」，不能登记破损或丢失。", again.getMessage());
        assertEquals(1, store.findExceptionRecordsByParcel(
                store.findParcelByTrackingNo("YT2104").getId().longValue()).size());
        assertEquals(1, exceptionNotices(store.findParcelByTrackingNo("YT2104").getId().longValue()).size());
    }

    @Test
    void report_rejectsUnknownTrackingAndBlankDescription() {
        CActor staff = session.login().loginStaff("S001", "staff123");
        session.inbound().receive(staff.id(), "YT2102", "20210001", "顺丰", null, null);

        CRuleException missing = assertThrows(CRuleException.class,
                () -> session.damageLost().reportDamaged(staff.id(), "YT9999", "说明"));
        assertEquals("没有这个运单号。", missing.getMessage());

        CRuleException blank = assertThrows(CRuleException.class,
                () -> session.damageLost().reportLost(staff.id(), "YT2102", " "));
        assertEquals("请填写说明。", blank.getMessage());
        assertEquals(IAParcelState.STORED, store.findParcelByTrackingNo("YT2102").getState());
        assertTrue(store.findAllExceptionRecords().isEmpty());
        assertTrue(store.findNoticesByParcel(store.findParcelByTrackingNo("YT2102").getId().longValue()).isEmpty());
    }

    @Test
    void report_overdue_isAllowed() {
        IAParcel parcel = awaitingParcel("YT2102");
        parcel.setDueAt(LocalDateTime.now().minusHours(1));
        session.overdue().remind("YT2102");
        CActor staff = session.login().loginStaff("S001", "staff123");

        session.damageLost().reportLost(staff.id(), "YT2102", "超时后丢失");

        assertEquals(IAParcelState.EXCEPTION, store.findParcelByTrackingNo("YT2102").getState());
        assertEquals(IAExceptionKind.LOST, store.findAllExceptionRecords().get(0).getKind());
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

    private List<IANotice> exceptionNotices(long parcelId) {
        List<IANotice> found = new java.util.ArrayList<IANotice>();
        for (IANotice notice : store.findNoticesByParcel(parcelId)) {
            if (notice.getKind() == IANoticeKind.EXCEPTION) {
                found.add(notice);
            }
        }
        return found;
    }
}
