package control;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import acquaintance.IAAuditLog;
import acquaintance.IAShelfStatus;
import acquaintance.IAStaffRole;
import domain.entity.EShelf;
import domain.entity.EStaff;
import domain.entity.EStudent;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * 审计查询。仓储是内存实现，不需要 MySQL。
 */
class CAuditTest {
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

        EStaff other = new EStaff();
        other.setStaffNo("S002");
        other.setName("赵助手");
        other.setRole(IAStaffRole.CLERK);
        other.setPasswordHash(CLogin.hash("staff123"));
        other.setActive(true);
        store.insert(other);

        EStudent student = new EStudent();
        student.setStudentNo("20210001");
        student.setName("李明");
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
    void search_filtersByStaffActionAndTime() {
        CActor clerk = session.login().loginStaff("S001", "staff123");
        CActor helper = session.login().loginStaff("S002", "staff123");
        session.inbound().receive(clerk.id(), "YT3001", "20210001", "圆通", null, null);
        session.inbound().receiveBatch(helper.id(), List.of(
                new CInboundLine("YT3002", "20210001", "中通", null),
                new CInboundLine("YT3003", "20210001", "申通", null)));
        session.intercept().intercept(clerk.id(), "YT3001", "拦截演示");

        List<IAAuditLog> all = session.audit().search(null, null, null, null);
        assertEquals(3, all.size());
        LocalDateTime t0 = LocalDateTime.of(2026, 11, 1, 10, 0);
        all.get(2).setCreatedAt(t0);
        all.get(1).setCreatedAt(t0.plusHours(1));
        all.get(0).setCreatedAt(t0.plusHours(2));

        List<IAAuditLog> inbound = session.audit().search(null, "入库", null, null);
        assertEquals(2, inbound.size());

        List<IAAuditLog> batch = session.audit().search(null, "批量入库", null, null);
        assertEquals(1, batch.size());
        assertEquals("批量入库", batch.get(0).getAction());
        assertEquals(Long.valueOf(helper.id()), batch.get(0).getStaffId());

        List<IAAuditLog> clerkLogs = session.audit().search("S001", null, null, null);
        assertEquals(2, clerkLogs.size());
        assertEquals("拦截退回", clerkLogs.get(0).getAction());
        assertEquals("入库", clerkLogs.get(1).getAction());

        List<IAAuditLog> beforeSecond = session.audit().search(null, null, null, t0.plusMinutes(30));
        assertEquals(1, beforeSecond.size());
        assertEquals("入库", beforeSecond.get(0).getAction());
        assertTrue(beforeSecond.get(0).getDetail().contains("YT3001"));
    }

    @Test
    void search_unknownStaffAndInvalidRange_areRejected() {
        CRuleException unknown = assertThrows(CRuleException.class,
                () -> session.audit().search("S404", null, null, null));
        assertEquals("没有这个工号。", unknown.getMessage());

        LocalDateTime now = LocalDateTime.now();
        CRuleException same = assertThrows(CRuleException.class,
                () -> session.audit().search(null, null, now, now));
        assertEquals("开始时间必须早于结束时间。", same.getMessage());

        CRuleException reversed = assertThrows(CRuleException.class,
                () -> session.audit().search(null, null, now.plusMinutes(1), now));
        assertEquals("开始时间必须早于结束时间。", reversed.getMessage());
    }

    @Test
    void recentAndByStaff_returnExistingLogs() {
        CActor clerk = session.login().loginStaff("S001", "staff123");
        CActor helper = session.login().loginStaff("S002", "staff123");
        session.inbound().receive(clerk.id(), "YT3001", "20210001", "圆通", null, null);
        session.inbound().receive(helper.id(), "YT3002", "20210001", "中通", null, null);

        assertEquals(2, session.audit().recent().size());
        assertEquals(1, session.audit().byStaff(clerk.id()).size());
        assertEquals("入库", session.audit().byStaff(clerk.id()).get(0).getAction());
        assertEquals(1, session.audit().byTarget("parcel",
                store.findParcelByTrackingNo("YT3001").getId()).size());
    }
}
