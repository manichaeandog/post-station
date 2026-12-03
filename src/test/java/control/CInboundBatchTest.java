package control;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import acquaintance.IAAuditLog;
import acquaintance.IAParcel;
import acquaintance.IAParcelState;
import acquaintance.IAShelfStatus;
import acquaintance.IAStaffRole;
import domain.entity.EShelf;
import domain.entity.EStaff;
import domain.entity.EStudent;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * 批量入库。仓储是内存实现，不需要 MySQL。
 */
class CInboundBatchTest {
    private CMemoryStore store;
    private CSession session;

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

        session = new CSession(store);
    }

    @Test
    void receiveBatch_writesAllAsStoredWithoutShelfOrCode() {
        CActor staff = session.login().loginStaff("S001", "staff123");
        List<CInboundLine> lines = new ArrayList<CInboundLine>();
        lines.add(new CInboundLine(" YT3001 ", "20210001", "圆通", Integer.valueOf(800), " 易碎 "));
        lines.add(new CInboundLine("YT3002", "20210001", "中通", null, null));

        List<IAParcel> created = session.inbound().receiveBatch(staff.id(), lines);

        assertEquals(2, created.size());
        IAParcel first = store.findParcelByTrackingNo("YT3001");
        IAParcel second = store.findParcelByTrackingNo("YT3002");
        assertEquals(IAParcelState.STORED, first.getState());
        assertEquals(IAParcelState.STORED, second.getState());
        assertEquals("圆通", first.getCarrier());
        assertEquals(Integer.valueOf(800), first.getWeightGrams());
        assertEquals("易碎", first.getRemark());
        assertNull(first.getShelfId());
        assertNull(first.getPickupCode());
        assertTrue(first.getInboundAt() != null);
        assertEquals(first.getInboundAt(), second.getInboundAt());
        assertEquals(2, store.findAllParcels().size());

        List<IAAuditLog> logs = session.audit().search(null, "批量入库", null, null);
        assertEquals(1, logs.size());
        assertEquals("批量入库", logs.get(0).getAction());
        assertEquals("parcel", logs.get(0).getTargetType());
        assertNull(logs.get(0).getTargetId());
        assertTrue(logs.get(0).getDetail().contains("YT3001"));
        assertTrue(logs.get(0).getDetail().contains("YT3002"));
        assertEquals(Long.valueOf(staff.id()), logs.get(0).getStaffId());
    }

    @Test
    void receive_singleParcel_writesInboundAudit() {
        CActor staff = session.login().loginStaff("S001", "staff123");
        IAParcel parcel = session.inbound().receive(staff.id(), "YT1001", "20210001", "顺丰", null, null);

        assertEquals(IAParcelState.STORED, parcel.getState());
        List<IAAuditLog> logs = session.audit().search(null, null, null, null);
        assertEquals(1, logs.size());
        assertEquals("入库", logs.get(0).getAction());
        assertEquals(parcel.getId(), logs.get(0).getTargetId());
        assertTrue(logs.get(0).getDetail().contains("YT1001"));
    }

    @Test
    void receiveBatch_emptyOrNull_isRejected() {
        CActor staff = session.login().loginStaff("S001", "staff123");

        CRuleException empty = assertThrows(CRuleException.class,
                () -> session.inbound().receiveBatch(staff.id(), new ArrayList<CInboundLine>()));
        assertEquals("请至少填写一件要入库的包裹。", empty.getMessage());

        CRuleException missing = assertThrows(CRuleException.class,
                () -> session.inbound().receiveBatch(staff.id(), null));
        assertEquals("请至少填写一件要入库的包裹。", missing.getMessage());
        assertTrue(store.findAllParcels().isEmpty());
        assertTrue(session.audit().search(null, null, null, null).isEmpty());
    }

    @Test
    void receiveBatch_duplicateInBatch_writesNothing() {
        CActor staff = session.login().loginStaff("S001", "staff123");
        List<CInboundLine> lines = new ArrayList<CInboundLine>();
        lines.add(new CInboundLine("YT3001", "20210001", "圆通", null));
        lines.add(new CInboundLine("YT3001", "20210001", "中通", null));

        CRuleException duplicate = assertThrows(CRuleException.class,
                () -> session.inbound().receiveBatch(staff.id(), lines));
        assertEquals("运单号在本批中重复：YT3001。", duplicate.getMessage());
        assertTrue(store.findAllParcels().isEmpty());
        assertTrue(session.audit().search(null, null, null, null).isEmpty());
    }

    @Test
    void receiveBatch_existingTracking_rejectsWholeBatch() {
        CActor staff = session.login().loginStaff("S001", "staff123");
        session.inbound().receive(staff.id(), "YT3001", "20210001", "顺丰", null, null);
        List<CInboundLine> lines = new ArrayList<CInboundLine>();
        lines.add(new CInboundLine("YT3002", "20210001", "圆通", null));
        lines.add(new CInboundLine("YT3001", "20210001", "中通", null));

        CRuleException existing = assertThrows(CRuleException.class,
                () -> session.inbound().receiveBatch(staff.id(), lines));
        assertEquals("运单号已入库：YT3001。", existing.getMessage());
        assertNull(store.findParcelByTrackingNo("YT3002"));
        assertEquals(1, store.findAllParcels().size());
        assertEquals(1, session.audit().search(null, null, null, null).size());
    }

    @Test
    void receiveBatch_rejectsMissingStudentNegativeWeightAndBlankLine() {
        CActor staff = session.login().loginStaff("S001", "staff123");
        List<CInboundLine> unknown = new ArrayList<CInboundLine>();
        unknown.add(new CInboundLine("YT3001", "20219999", "圆通", null));
        CRuleException missing = assertThrows(CRuleException.class,
                () -> session.inbound().receiveBatch(staff.id(), unknown));
        assertEquals("没有这个学号。", missing.getMessage());

        List<CInboundLine> heavy = new ArrayList<CInboundLine>();
        heavy.add(new CInboundLine("YT3001", "20210001", "圆通", Integer.valueOf(-1)));
        CRuleException weight = assertThrows(CRuleException.class,
                () -> session.inbound().receiveBatch(staff.id(), heavy));
        assertEquals("重量不能为负数。", weight.getMessage());

        List<CInboundLine> blank = new ArrayList<CInboundLine>();
        blank.add(new CInboundLine("YT3001", "20210001", "圆通", null));
        blank.add(null);
        CRuleException empty = assertThrows(CRuleException.class,
                () -> session.inbound().receiveBatch(staff.id(), blank));
        assertEquals("第 2 件没有填写。", empty.getMessage());

        assertTrue(store.findAllParcels().isEmpty());
    }
}
