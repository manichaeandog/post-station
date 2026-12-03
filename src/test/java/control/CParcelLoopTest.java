package control;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import acquaintance.IANoticeKind;
import acquaintance.IAParcel;
import acquaintance.IAParcelState;
import acquaintance.IAPickupRecord;
import acquaintance.IAShelf;
import acquaintance.IAShelfStatus;
import acquaintance.IAStaff;
import acquaintance.IAStaffRole;
import acquaintance.IAStudent;
import domain.entity.EShelf;
import domain.entity.EStaff;
import domain.entity.EStudent;
import java.time.LocalDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * 入库到核销的闭环。仓储是内存实现，不需要 MySQL。
 */
class CParcelLoopTest {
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
        shelf.setCapacity(2);
        shelf.setOccupiedCount(0);
        shelf.setStatus(IAShelfStatus.AVAILABLE);
        store.insert(shelf);
        shelfId = shelf.getId().longValue();

        session = new CSession(store);
    }

    @Test
    void inbound_recordsStoredParcelWithoutShelfOrCode() {
        CActor actor = session.login().loginStaff("S001", "staff123");
        IAParcel parcel = session.inbound().receive(actor.id(), " YT1001 ", "20210001", "顺丰", Integer.valueOf(500), null);

        assertEquals(IAParcelState.STORED, parcel.getState());
        assertEquals("YT1001", parcel.getTrackingNo());
        assertNull(parcel.getShelfId());
        assertNull(parcel.getPickupCode());
        assertTrue(parcel.getInboundAt() != null);

        CRuleException duplicate = assertThrows(CRuleException.class,
                () -> session.inbound().receive(actor.id(), "YT1001", "20210001", "顺丰", null, null));
        assertTrue(duplicate.getMessage().contains("运单号已入库"));

        CRuleException missing = assertThrows(CRuleException.class,
                () -> session.inbound().receive(actor.id(), "YT1002", "20219999", "顺丰", null, null));
        assertEquals("没有这个学号。", missing.getMessage());

        CRuleException weight = assertThrows(CRuleException.class,
                () -> session.inbound().receive(actor.id(), "YT1002", "20210001", "顺丰", Integer.valueOf(-1), null));
        assertEquals("重量不能为负数。", weight.getMessage());
    }

    @Test
    void shelfCodeAndNotice_moveParcelToAwaiting() {
        CActor actor = session.login().loginStaff("S001", "staff123");
        session.inbound().receive(actor.id(), "YT1001", "20210001", "顺丰", null, null);

        CRuleException earlyCode = assertThrows(CRuleException.class,
                () -> session.pickupCode().issue("YT1001"));
        assertEquals("请先上架，再生成取件码。", earlyCode.getMessage());

        IAParcel shelved = session.shelf().assign("YT1001", "A-01");
        assertEquals(Long.valueOf(shelfId), shelved.getShelfId());
        assertEquals(IAParcelState.STORED, shelved.getState());
        assertEquals(1, store.find(IAShelf.class, shelfId).getOccupiedCount());

        IAParcel coded = session.pickupCode().issue("YT1001");
        assertEquals(IAParcelState.AWAITING, coded.getState());
        assertTrue(coded.getPickupCode().matches("\\d{6}"));
        assertTrue(coded.getDueAt().isAfter(LocalDateTime.now().plusDays(2)));

        CRuleException shelveAgain = assertThrows(CRuleException.class,
                () -> session.shelf().assign("YT1001", "A-01"));
        assertTrue(shelveAgain.getMessage().contains("只有「已入库」"));

        var notice = session.notice().sendArrival("YT1001");
        assertEquals(IANoticeKind.ARRIVAL, notice.getKind());
        assertTrue(notice.getBody().contains(coded.getPickupCode()));
        assertTrue(notice.getBody().contains("A-01"));
        assertTrue(notice.getBody().contains("YT1001"));
        assertEquals(1, session.notice().forStudent(coded.getStudentId().longValue()).size());

        CRuleException again = assertThrows(CRuleException.class,
                () -> session.notice().sendArrival("YT1001"));
        assertEquals("这件包裹的到件通知已经发过。", again.getMessage());
        assertEquals(1, store.findNoticesByParcel(coded.getId().longValue()).size());
    }

    @Test
    void checkout_withCorrectCode_marksPickedAndWritesRecord() {
        String code = awaiting("YT1001");
        CActor student = session.login().loginStudent("20210001", "student123");

        assertEquals(1, session.checkout().pending(student.id()).size());
        IAParcel picked = session.checkout().checkout(student.id(), "YT1001", " " + code + " ");

        assertEquals(IAParcelState.PICKED, picked.getState());
        assertTrue(picked.getPickedAt() != null);
        assertEquals(0, session.checkout().pending(student.id()).size());
        assertEquals(0, store.find(IAShelf.class, shelfId).getOccupiedCount());

        assertEquals(1, store.pickupRecords().size());
        IAPickupRecord record = store.pickupRecords().get(0);
        assertEquals(code, record.getPickupCodeUsed());
        assertNull(record.getStaffId());
        assertEquals(Long.valueOf(student.id()), record.getStudentId());
    }

    @Test
    void checkout_withWrongCode_keepsAwaiting() {
        awaiting("YT1001");
        CActor student = session.login().loginStudent("20210001", "student123");

        CRuleException wrong = assertThrows(CRuleException.class,
                () -> session.checkout().checkout(student.id(), "YT1001", "000000"));
        assertEquals("取件码不正确。", wrong.getMessage());

        IAParcel parcel = store.findParcelByTrackingNo("YT1001");
        assertEquals(IAParcelState.AWAITING, parcel.getState());
        assertNull(parcel.getPickedAt());
        assertEquals(0, store.pickupRecords().size());
        assertEquals(1, store.find(IAShelf.class, shelfId).getOccupiedCount());
    }

    @Test
    void checkout_rejectsStoredPickedAndForeignParcels() {
        CActor actor = session.login().loginStaff("S001", "staff123");
        session.inbound().receive(actor.id(), "YT1001", "20210001", "顺丰", null, null);
        CActor student = session.login().loginStudent("20210001", "student123");

        CRuleException stored = assertThrows(CRuleException.class,
                () -> session.checkout().checkout(student.id(), "YT1001", "123456"));
        assertTrue(stored.getMessage().contains("当前状态为「已入库」"));
        assertEquals(IAParcelState.STORED, store.findParcelByTrackingNo("YT1001").getState());

        store.findParcelByTrackingNo("YT1001").setState(IAParcelState.OVERDUE);
        CRuleException overdue = assertThrows(CRuleException.class,
                () -> session.checkout().checkout(student.id(), "YT1001", "123456"));
        assertTrue(overdue.getMessage().contains("当前状态为「超时」"));
        assertEquals(IAParcelState.OVERDUE, store.findParcelByTrackingNo("YT1001").getState());

        String code = awaiting("YT2002");
        session.checkout().checkout(student.id(), "YT2002", code);
        CRuleException picked = assertThrows(CRuleException.class,
                () -> session.checkout().checkout(student.id(), "YT2002", code));
        assertEquals("包裹已经取走。", picked.getMessage());

        EStudent other = new EStudent();
        other.setStudentNo("20210002");
        other.setName("王五");
        other.setPasswordHash(CLogin.hash("student123"));
        store.insert(other);
        String held = awaiting("YT3003");
        CRuleException foreign = assertThrows(CRuleException.class,
                () -> session.checkout().checkout(other.getId().longValue(), "YT3003", held));
        assertEquals("这不是你的包裹。", foreign.getMessage());
        assertEquals(IAParcelState.AWAITING, store.findParcelByTrackingNo("YT3003").getState());
    }

    @Test
    void shelf_rejectsMissingDisabledAndFullShelves() {
        CActor actor = session.login().loginStaff("S001", "staff123");
        session.inbound().receive(actor.id(), "YT1001", "20210001", "顺丰", null, null);
        session.inbound().receive(actor.id(), "YT1002", "20210001", "中通", null, null);

        CRuleException missing = assertThrows(CRuleException.class,
                () -> session.shelf().assign("YT1001", "Z-99"));
        assertEquals("没有这个货架。", missing.getMessage());

        EShelf disabled = new EShelf();
        disabled.setCode("C-01");
        disabled.setArea("西区");
        disabled.setCapacity(5);
        disabled.setOccupiedCount(0);
        disabled.setStatus(IAShelfStatus.DISABLED);
        store.insert(disabled);
        CRuleException stopped = assertThrows(CRuleException.class,
                () -> session.shelf().assign("YT1001", "C-01"));
        assertEquals("货架已停用。", stopped.getMessage());

        EShelf narrow = new EShelf();
        narrow.setCode("B-01");
        narrow.setArea("西区");
        narrow.setCapacity(1);
        narrow.setOccupiedCount(0);
        narrow.setStatus(IAShelfStatus.AVAILABLE);
        store.insert(narrow);
        session.shelf().assign("YT1001", "B-01");
        CRuleException full = assertThrows(CRuleException.class,
                () -> session.shelf().assign("YT1002", "B-01"));
        assertEquals("货架已满。", full.getMessage());
        assertNull(store.findParcelByTrackingNo("YT1002").getShelfId());
        assertEquals(1, store.find(IAShelf.class, narrow.getId().longValue()).getOccupiedCount());
    }

    @Test
    void login_rejectsUnknownNumberWrongPasswordAndInactiveStaff() {
        assertEquals("10176e7b7b24d317acfcf8d2064cfd2f24e154f7b5a96603077d5ef813d6a6b6", CLogin.hash("staff123"));
        assertEquals("703b0a3d6ad75b649a28adde7d83c6251da457549263bc7ff45ec709b0a8448b", CLogin.hash("student123"));

        CRuleException unknown = assertThrows(CRuleException.class,
                () -> session.login().loginStaff("S404", "staff123"));
        assertEquals("没有这个工号。", unknown.getMessage());

        CRuleException password = assertThrows(CRuleException.class,
                () -> session.login().loginStudent("20210001", "wrong"));
        assertEquals("口令不正确。", password.getMessage());

        IAStaff staff = store.findStaffByNo("S001");
        staff.setActive(false);
        CRuleException inactive = assertThrows(CRuleException.class,
                () -> session.login().loginStaff("S001", "staff123"));
        assertEquals("该工作人员已停用。", inactive.getMessage());
    }

    private String awaiting(String trackingNo) {
        CActor actor = session.login().loginStaff("S001", "staff123");
        session.inbound().receive(actor.id(), trackingNo, "20210001", "顺丰", null, null);
        session.shelf().assign(trackingNo, "A-01");
        IAParcel parcel = session.pickupCode().issue(trackingNo);
        session.notice().sendArrival(trackingNo);
        return parcel.getPickupCode();
    }
}
