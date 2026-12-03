package control;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import acquaintance.IADailyStats;
import acquaintance.IAParcel;
import acquaintance.IAShelfStatus;
import acquaintance.IAStaffRole;
import domain.entity.EShelf;
import domain.entity.EStaff;
import domain.entity.EStudent;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * 日报报表。仓储是内存实现，不需要 MySQL。
 */
class CReportTest {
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

        session = new CSession(store);
    }

    @Test
    void daily_summarizesInboundPickedOverdueExceptionAndProxy() {
        LocalDate day = LocalDate.of(2026, 11, 1);
        CActor staff = session.login().loginStaff("S001", "staff123");
        CActor student = session.login().loginStudent("20210001", "student123");

        session.inbound().receive(staff.id(), "YT1", "20210001", "顺丰", null, null);
        session.inbound().receive(staff.id(), "YT2", "20210001", "顺丰", null, null);
        session.inbound().receive(staff.id(), "YT3", "20210001", "顺丰", null, null);
        session.inbound().receive(staff.id(), "YT4", "20210001", "顺丰", null, null);
        stampInbound(day.atTime(9, 0), "YT1", "YT2", "YT3", "YT4");

        session.shelf().assign("YT2", "A-01");
        IAParcel picked = session.pickupCode().issue("YT2");
        session.checkout().checkout(student.id(), "YT2", picked.getPickupCode());
        store.findParcelByTrackingNo("YT2").setPickedAt(day.atTime(16, 0));

        session.shelf().assign("YT3", "A-01");
        session.pickupCode().issue("YT3");
        store.findParcelByTrackingNo("YT3").setDueAt(day.atTime(18, 0));
        session.overdue().remind("YT3");

        session.shelf().assign("YT4", "A-01");
        session.pickupCode().issue("YT4");
        session.proxy().apply(student.id(), "YT4", "20210002", "代取");
        store.findProxyRequestsByParcel(store.findParcelByTrackingNo("YT4").getId().longValue())
                .get(0).setRequestedAt(day.atTime(11, 0));
        session.intercept().intercept(staff.id(), "YT1", "拦截");
        store.findAllExceptionRecords().get(0).setReportedAt(day.atTime(10, 0));

        IADailyStats stats = session.report().daily(day);

        assertEquals(day, stats.getStatDate());
        assertEquals(4, stats.getInboundCount());
        assertEquals(1, stats.getPickedCount());
        assertEquals(1, stats.getOverdueCount());
        assertEquals(1, stats.getExceptionCount());
        assertEquals(1, stats.getProxyCount());
        assertEquals("生成日报", session.audit().search(null, "生成日报", null, null).get(0).getAction());
        assertEquals(null, session.audit().search(null, "生成日报", null, null).get(0).getStaffId());
    }

    @Test
    void daily_returnsCachedRowUntilRefresh() {
        LocalDate day = LocalDate.of(2026, 11, 2);
        CActor staff = session.login().loginStaff("S001", "staff123");
        session.inbound().receive(staff.id(), "YT1", "20210001", "顺丰", null, null);
        store.findParcelByTrackingNo("YT1").setInboundAt(day.atTime(9, 0));

        IADailyStats first = session.report().daily(day);
        assertEquals(1, first.getInboundCount());

        session.inbound().receive(staff.id(), "YT2", "20210001", "中通", null, null);
        store.findParcelByTrackingNo("YT2").setInboundAt(day.atTime(10, 0));
        IADailyStats cached = session.report().daily(day);
        assertSame(first, cached);
        assertEquals(1, cached.getInboundCount());

        IADailyStats refreshed = session.report().refresh(day);
        assertEquals(2, refreshed.getInboundCount());
        assertEquals(2, session.report().daily(day).getInboundCount());
    }

    @Test
    void daily_nullDateAndInvalidRange_areRejected() {
        CRuleException missing = assertThrows(CRuleException.class,
                () -> session.report().daily(null));
        assertEquals("请填写统计日期。", missing.getMessage());

        CRuleException range = assertThrows(CRuleException.class,
                () -> session.report().range(LocalDate.of(2026, 11, 3), LocalDate.of(2026, 11, 2)));
        assertEquals("开始日期不能晚于结束日期。", range.getMessage());
        assertTrue(store.findAllDailyStats().isEmpty());
    }

    @Test
    void range_returnsSummariesInDateOrder() {
        LocalDate first = LocalDate.of(2026, 11, 1);
        LocalDate second = LocalDate.of(2026, 11, 2);
        CActor staff = session.login().loginStaff("S001", "staff123");
        session.inbound().receive(staff.id(), "YT1", "20210001", "顺丰", null, null);
        store.findParcelByTrackingNo("YT1").setInboundAt(first.atTime(9, 0));
        session.inbound().receive(staff.id(), "YT2", "20210001", "中通", null, null);
        store.findParcelByTrackingNo("YT2").setInboundAt(second.atTime(9, 0));

        session.report().refresh(first);
        session.report().refresh(second);

        List<IADailyStats> rows = session.report().range(first, second);
        assertEquals(2, rows.size());
        assertEquals(first, rows.get(0).getStatDate());
        assertEquals(1, rows.get(0).getInboundCount());
        assertEquals(second, rows.get(1).getStatDate());
        assertEquals(1, rows.get(1).getInboundCount());
        assertEquals(2, session.report().all().size());
    }

    private void stampInbound(LocalDateTime at, String... trackingNos) {
        for (String trackingNo : trackingNos) {
            store.findParcelByTrackingNo(trackingNo).setInboundAt(at);
        }
    }
}
