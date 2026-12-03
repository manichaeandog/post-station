package control;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import acquaintance.IANotice;
import acquaintance.IANoticeKind;
import acquaintance.IAParcel;
import acquaintance.IAParcelState;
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
 * 超时提醒。仓储是内存实现，不需要 MySQL。
 */
class COverdueTest {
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
    void remind_overdueAwaiting_becomesOverdueAndSendsOneNotice() {
        IAParcel awaiting = awaiting("YT1001");
        expire(awaiting);
        int occupied = store.find(IAShelf.class, shelfId).getOccupiedCount();
        Long studentId = awaiting.getStudentId();
        Long parcelShelf = awaiting.getShelfId();
        String code = awaiting.getPickupCode();
        LocalDateTime due = awaiting.getDueAt();
        LocalDateTime inboundAt = awaiting.getInboundAt();
        String carrier = awaiting.getCarrier();

        IAParcel reminded = session.overdue().remind("YT1001");

        assertEquals(IAParcelState.OVERDUE, reminded.getState());
        assertEquals(IAParcelState.OVERDUE, store.findParcelByTrackingNo("YT1001").getState());
        assertEquals("YT1001", reminded.getTrackingNo());
        assertEquals(studentId, reminded.getStudentId());
        assertEquals(parcelShelf, reminded.getShelfId());
        assertEquals(code, reminded.getPickupCode());
        assertEquals(due, reminded.getDueAt());
        assertEquals(inboundAt, reminded.getInboundAt());
        assertEquals(carrier, reminded.getCarrier());
        assertEquals(null, reminded.getPickedAt());
        assertEquals(occupied, store.find(IAShelf.class, shelfId).getOccupiedCount());
        List<IANotice> notices = overdueNotices(reminded.getId().longValue());
        assertEquals(1, notices.size());
        IANotice notice = notices.get(0);
        assertEquals(IANoticeKind.OVERDUE, notice.getKind());
        assertEquals("超时", notice.getKind().label());
        assertEquals(reminded.getStudentId(), notice.getStudentId());
        assertEquals(reminded.getId(), notice.getParcelId());
        assertTrue(notice.getBody().contains("已超时"));
        assertTrue(notice.getBody().contains("YT1001"));
        assertTrue(notice.getBody().contains(code));
        assertTrue(notice.getBody().contains("A-01"));
        assertEquals(1, session.notice().forStudent(reminded.getStudentId().longValue()).size());
        List<IAParcel> listed = session.overdue().overdueParcels();
        assertEquals(1, listed.size());
        assertEquals("YT1001", listed.get(0).getTrackingNo());
        assertEquals(IAParcelState.OVERDUE, listed.get(0).getState());
    }

    @Test
    void remind_alreadyOverdue_isRejectedWithoutAnotherNotice() {
        IAParcel awaiting = awaiting("YT1001");
        IANotice arrival = session.notice().sendArrival("YT1001");
        String arrivalBody = arrival.getBody();
        LocalDateTime arrivalCreated = arrival.getCreatedAt();
        expire(awaiting);
        session.overdue().remind("YT1001");
        IAParcel marked = store.findParcelByTrackingNo("YT1001");
        Long studentId = marked.getStudentId();
        Long parcelShelf = marked.getShelfId();
        String code = marked.getPickupCode();
        LocalDateTime due = marked.getDueAt();
        LocalDateTime inboundAt = marked.getInboundAt();
        LocalDateTime pickedAt = marked.getPickedAt();
        Integer weight = marked.getWeightGrams();
        String remark = marked.getRemark();
        IANotice overdue = overdueNotices(marked.getId().longValue()).get(0);
        String title = overdue.getTitle();
        String body = overdue.getBody();
        Long noticeId = overdue.getId();
        LocalDateTime noticeCreated = overdue.getCreatedAt();

        CRuleException again = assertThrows(CRuleException.class,
                () -> session.overdue().remind("YT1001"));
        assertTrue(again.getMessage().contains("当前状态为「超时」"));
        assertSameParcel(marked, studentId, parcelShelf, code, due, inboundAt, pickedAt, weight, remark);
        assertEquals(1, overdueNotices(marked.getId().longValue()).size());
        assertEquals(noticeId, overdue.getId());
        assertEquals(IANoticeKind.OVERDUE, overdue.getKind());
        assertEquals("超时", overdue.getKind().label());
        assertEquals(title, overdue.getTitle());
        assertEquals(body, overdue.getBody());
        assertEquals(noticeCreated, overdue.getCreatedAt());
        assertEquals(arrivalBody, arrival.getBody());
        assertEquals(arrivalCreated, arrival.getCreatedAt());
        assertEquals(IANoticeKind.ARRIVAL, arrival.getKind());

        assertTrue(session.overdue().remindDue().isEmpty());
        assertSameParcel(marked, studentId, parcelShelf, code, due, inboundAt, pickedAt, weight, remark);
        assertEquals(1, overdueNotices(marked.getId().longValue()).size());
        assertEquals(body, overdue.getBody());
        assertEquals(noticeCreated, overdue.getCreatedAt());
        assertEquals(2, store.findNoticesByParcel(marked.getId().longValue()).size());
    }

    @Test
    void remind_notYetDue_isRejected() {
        IAParcel awaiting = awaiting("YT1001");
        assertTrue(awaiting.getDueAt().isAfter(LocalDateTime.now()));
        String code = awaiting.getPickupCode();
        LocalDateTime due = awaiting.getDueAt();
        Long parcelShelf = awaiting.getShelfId();

        CRuleException early = assertThrows(CRuleException.class,
                () -> session.overdue().remind("YT1001"));
        assertEquals("这件包裹还没到应取时间，不能标为超时。", early.getMessage());
        assertEquals(IAParcelState.AWAITING, store.findParcelByTrackingNo("YT1001").getState());
        assertEquals(0, store.findNoticesByParcel(awaiting.getId().longValue()).size());

        assertTrue(session.overdue().remindDue().isEmpty());
        assertEquals(IAParcelState.AWAITING, store.findParcelByTrackingNo("YT1001").getState());
        assertEquals(0, store.findNoticesByParcel(awaiting.getId().longValue()).size());
        assertTrue(session.overdue().overdueParcels().isEmpty());
        IAParcel still = store.findParcelByTrackingNo("YT1001");
        assertEquals(code, still.getPickupCode());
        assertEquals(due, still.getDueAt());
        assertEquals(parcelShelf, still.getShelfId());
        assertEquals("顺丰", still.getCarrier());
    }

    @Test
    void remind_alreadyPicked_isRejected() {
        IAParcel awaiting = awaiting("YT1001");
        expire(awaiting);
        CActor student = session.login().loginStudent("20210001", "student123");
        session.checkout().checkout(student.id(), "YT1001", awaiting.getPickupCode());

        CRuleException picked = assertThrows(CRuleException.class,
                () -> session.overdue().remind("YT1001"));
        assertTrue(picked.getMessage().contains("当前状态为「已取」"));
        assertEquals(IAParcelState.PICKED, store.findParcelByTrackingNo("YT1001").getState());
        assertEquals(0, overdueNotices(awaiting.getId().longValue()).size());
    }

    @Test
    void remind_stillInbound_isRejected() {
        CActor staff = session.login().loginStaff("S001", "staff123");
        IAParcel stored = session.inbound().receive(staff.id(), "YT1001", "20210001", "顺丰", null, null);

        CRuleException inbound = assertThrows(CRuleException.class,
                () -> session.overdue().remind("YT1001"));
        assertTrue(inbound.getMessage().contains("当前状态为「已入库」"));
        assertEquals(IAParcelState.STORED, store.findParcelByTrackingNo("YT1001").getState());
        assertEquals(0, store.findNoticesByParcel(stored.getId().longValue()).size());
    }

    @Test
    void remind_returnedAndException_areRejected() {
        IAParcel returned = awaiting("YT1001");
        expire(returned);
        returned.setState(IAParcelState.RETURNED);
        IAParcel exception = awaiting("YT1002");
        expire(exception);
        exception.setState(IAParcelState.EXCEPTION);

        CRuleException returnedError = assertThrows(CRuleException.class,
                () -> session.overdue().remind("YT1001"));
        assertTrue(returnedError.getMessage().contains("当前状态为「退回」"));
        assertEquals(IAParcelState.RETURNED, store.findParcelByTrackingNo("YT1001").getState());
        assertEquals(0, overdueNotices(returned.getId().longValue()).size());

        CRuleException exceptionError = assertThrows(CRuleException.class,
                () -> session.overdue().remind("YT1002"));
        assertTrue(exceptionError.getMessage().contains("当前状态为「异常」"));
        assertEquals(IAParcelState.EXCEPTION, store.findParcelByTrackingNo("YT1002").getState());
        assertEquals(0, overdueNotices(exception.getId().longValue()).size());

        assertTrue(session.overdue().remindDue().isEmpty());
        assertEquals(IAParcelState.RETURNED, store.findParcelByTrackingNo("YT1001").getState());
        assertEquals(IAParcelState.EXCEPTION, store.findParcelByTrackingNo("YT1002").getState());
    }

    @Test
    void remindDue_skipsNotDueAndLeavesOtherStatesUntouched() {
        IAParcel late = awaiting("YT1001");
        expire(late);
        IAParcel waiting = awaiting("YT1002");
        IAParcel picked = awaiting("YT1003");
        expire(picked);
        CActor student = session.login().loginStudent("20210001", "student123");
        session.checkout().checkout(student.id(), "YT1003", picked.getPickupCode());

        List<IAParcel> reminded = session.overdue().remindDue();

        assertEquals(1, reminded.size());
        assertEquals("YT1001", reminded.get(0).getTrackingNo());
        assertEquals(IAParcelState.OVERDUE, store.findParcelByTrackingNo("YT1001").getState());
        assertEquals(IAParcelState.AWAITING, store.findParcelByTrackingNo("YT1002").getState());
        assertEquals(IAParcelState.PICKED, store.findParcelByTrackingNo("YT1003").getState());
        assertEquals(1, overdueNotices(late.getId().longValue()).size());
        assertEquals(0, store.findNoticesByParcel(waiting.getId().longValue()).size());
        assertEquals(0, overdueNotices(picked.getId().longValue()).size());

        assertTrue(session.overdue().remindDue().isEmpty());
        assertEquals(1, overdueNotices(late.getId().longValue()).size());
    }

    private IAParcel awaiting(String trackingNo) {
        CActor staff = session.login().loginStaff("S001", "staff123");
        session.inbound().receive(staff.id(), trackingNo, "20210001", "顺丰", null, null);
        session.shelf().assign(trackingNo, "A-01");
        return session.pickupCode().issue(trackingNo);
    }

    private static void expire(IAParcel parcel) {
        parcel.setDueAt(LocalDateTime.now().minusHours(1));
    }

    private static void assertSameParcel(IAParcel parcel, Long studentId, Long shelf, String code,
            LocalDateTime due, LocalDateTime inboundAt, LocalDateTime pickedAt, Integer weight, String remark) {
        assertEquals(IAParcelState.OVERDUE, parcel.getState());
        assertEquals("YT1001", parcel.getTrackingNo());
        assertEquals("顺丰", parcel.getCarrier());
        assertEquals(studentId, parcel.getStudentId());
        assertEquals(shelf, parcel.getShelfId());
        assertEquals(code, parcel.getPickupCode());
        assertEquals(due, parcel.getDueAt());
        assertEquals(inboundAt, parcel.getInboundAt());
        assertEquals(pickedAt, parcel.getPickedAt());
        assertEquals(weight, parcel.getWeightGrams());
        assertEquals(remark, parcel.getRemark());
    }

    private List<IANotice> overdueNotices(long parcelId) {
        List<IANotice> found = new java.util.ArrayList<IANotice>();
        for (IANotice notice : store.findNoticesByParcel(parcelId)) {
            if (notice.getKind() == IANoticeKind.OVERDUE) {
                found.add(notice);
            }
        }
        return found;
    }
}
