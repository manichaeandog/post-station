package control;

import acquaintance.IADailyStats;
import acquaintance.IAExceptionRecord;
import acquaintance.IAParcel;
import acquaintance.IAParcelState;
import acquaintance.IAProxyRequest;
import acquaintance.IAStationStore;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * 日报与驿站报表。按日汇总入库、取件、超时、异常和代取数量，写入 daily_stats。
 * 超时按应取日统计仍为「超时」的包裹；异常按当天登记的异常记录计件，含拦截。
 */
public final class CReport {
    private final IAStationStore store;

    public CReport(IAStationStore store) {
        this.store = Objects.requireNonNull(store, "store");
    }

    public IADailyStats daily(LocalDate date) {
        return of(date);
    }

    public IADailyStats refresh(LocalDate date) {
        return summarize(date);
    }

    public IADailyStats of(LocalDate date) {
        LocalDate day = requireDate(date);
        IADailyStats existing = store.findDailyStatsByDate(day);
        if (existing != null) {
            return existing;
        }
        return summarize(day);
    }

    public List<IADailyStats> all() {
        return store.findAllDailyStats();
    }

    public List<IADailyStats> range(LocalDate from, LocalDate to) {
        LocalDate start = requireDate(from);
        LocalDate end = requireDate(to);
        if (end.isBefore(start)) {
            throw new CRuleException("开始日期不能晚于结束日期。");
        }
        List<IADailyStats> found = new ArrayList<IADailyStats>();
        for (IADailyStats row : store.findAllDailyStats()) {
            if (row.getStatDate() == null) {
                continue;
            }
            if (!row.getStatDate().isBefore(start) && !row.getStatDate().isAfter(end)) {
                found.add(row);
            }
        }
        return found;
    }

    public IADailyStats summarize(LocalDate date) {
        LocalDate day = requireDate(date);
        LocalDateTime start = day.atStartOfDay();
        LocalDateTime end = day.plusDays(1).atStartOfDay();
        int inbound = 0;
        int picked = 0;
        int overdue = 0;
        int exception = 0;
        int proxy = 0;
        for (IAParcel parcel : store.findAllParcels()) {
            if (inRange(parcel.getInboundAt(), start, end)) {
                inbound++;
            }
            if (inRange(parcel.getPickedAt(), start, end)) {
                picked++;
            }
            if (parcel.getState() == IAParcelState.OVERDUE && inRange(parcel.getDueAt(), start, end)) {
                overdue++;
            }
        }
        for (IAExceptionRecord record : store.findAllExceptionRecords()) {
            if (inRange(record.getReportedAt(), start, end)) {
                exception++;
            }
        }
        for (IAProxyRequest request : store.findAllProxyRequests()) {
            if (inRange(request.getRequestedAt(), start, end)) {
                proxy++;
            }
        }
        IADailyStats stats = store.findDailyStatsByDate(day);
        if (stats == null) {
            stats = store.create(IADailyStats.class);
            stats.setStatDate(day);
            apply(stats, inbound, picked, overdue, exception, proxy);
            store.insert(stats);
        } else {
            apply(stats, inbound, picked, overdue, exception, proxy);
            store.update(stats);
        }
        CAudit.append(store, null, "生成日报", "daily_stats", stats.getId(),
                day + " 入库" + inbound + " 取件" + picked + " 超时" + overdue
                        + " 异常" + exception + " 代取" + proxy);
        CTransactions.commit(store);
        return stats;
    }

    private static void apply(IADailyStats stats, int inbound, int picked, int overdue, int exception, int proxy) {
        stats.setInboundCount(inbound);
        stats.setPickedCount(picked);
        stats.setOverdueCount(overdue);
        stats.setExceptionCount(exception);
        stats.setProxyCount(proxy);
    }

    private static boolean inRange(LocalDateTime value, LocalDateTime start, LocalDateTime end) {
        return value != null && !value.isBefore(start) && value.isBefore(end);
    }

    private static LocalDate requireDate(LocalDate date) {
        if (date == null) {
            throw new CRuleException("请填写统计日期。");
        }
        return date;
    }
}
