package control;

import acquaintance.IAAuditLog;
import acquaintance.IAStaff;
import acquaintance.IAConstants;
import acquaintance.IAStationStore;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * 审计。记录并查询工作人员的关键操作。
 * 其它控制类在同一事务里调用 {@link #append}，本类的 {@link #record} 会单独提交。
 */
public final class CAudit {
    private final IAStationStore store;

    public CAudit(IAStationStore store) {
        this.store = Objects.requireNonNull(store, "store");
    }


    public List<IAAuditLog> search(String staffNo, String action, LocalDateTime from, LocalDateTime to) {
        if (from != null && to != null && !from.isBefore(to)) {
            throw new CRuleException("开始时间必须早于结束时间。");
        }
        Long staffId = null;
        if (staffNo != null && !staffNo.trim().isEmpty()) {
            IAStaff staff = store.findStaffByNo(staffNo.trim());
            if (staff == null) {
                throw new CRuleException("没有这个工号。");
            }
            staffId = staff.getId();
        }
        String act = action == null || action.trim().isEmpty() ? null : action.trim();
        List<IAAuditLog> found = new ArrayList<IAAuditLog>();
        for (IAAuditLog log : store.findAllAuditLogs()) {
            if (staffId != null && (log.getStaffId() == null || log.getStaffId().longValue() != staffId.longValue())) {
                continue;
            }
            if (act != null && (log.getAction() == null || !log.getAction().contains(act))) {
                continue;
            }
            LocalDateTime at = log.getCreatedAt();
            if (from != null && (at == null || at.isBefore(from))) {
                continue;
            }
            if (to != null && (at == null || !at.isBefore(to))) {
                continue;
            }
            found.add(log);
        }
        return found;
    }
    public List<IAAuditLog> recent() {
        return store.findAllAuditLogs();
    }

    public List<IAAuditLog> byStaff(long staffId) {
        List<IAAuditLog> found = new ArrayList<IAAuditLog>();
        for (IAAuditLog log : store.findAllAuditLogs()) {
            if (log.getStaffId() != null && log.getStaffId().longValue() == staffId) {
                found.add(log);
            }
        }
        return found;
    }

    public List<IAAuditLog> byTarget(String targetType, Long targetId) {
        String type = CLoad.text(targetType, "对象种类");
        List<IAAuditLog> found = new ArrayList<IAAuditLog>();
        for (IAAuditLog log : store.findAllAuditLogs()) {
            if (!type.equals(log.getTargetType())) {
                continue;
            }
            if (targetId == null) {
                if (log.getTargetId() == null) {
                    found.add(log);
                }
                continue;
            }
            if (targetId.equals(log.getTargetId())) {
                found.add(log);
            }
        }
        return found;
    }

    public List<IAAuditLog> between(LocalDateTime from, LocalDateTime to) {
        if (from == null || to == null) {
            throw new CRuleException("请填写查询的起止时间。");
        }
        if (!from.isBefore(to)) {
            throw new CRuleException("开始时间必须早于结束时间。");
        }
        List<IAAuditLog> found = new ArrayList<IAAuditLog>();
        for (IAAuditLog log : store.findAllAuditLogs()) {
            LocalDateTime at = log.getCreatedAt();
            if (at == null) {
                continue;
            }
            if (!at.isBefore(from) && at.isBefore(to)) {
                found.add(log);
            }
        }
        return found;
    }

    public IAAuditLog record(Long staffId, String action, String targetType, Long targetId, String detail) {
        if (staffId != null) {
            CLoad.activeStaff(store, staffId.longValue());
        }
        IAAuditLog log = append(store, staffId, action, targetType, targetId, detail);
        CTransactions.commit(store);
        return log;
    }

    static IAAuditLog append(IAStationStore store, Long staffId, String action, String targetType, Long targetId,
            String detail) {
        String act = CLoad.text(action, "动作");
        String type = targetType == null || targetType.trim().isEmpty()
                ? IAConstants.KIND_PARCEL
                : targetType.trim();
        IAAuditLog log = store.create(IAAuditLog.class);
        log.setStaffId(staffId);
        log.setAction(act);
        log.setTargetType(type);
        log.setTargetId(targetId);
        if (detail != null && !detail.trim().isEmpty()) {
            log.setDetail(detail.trim());
        }
        log.setCreatedAt(LocalDateTime.now());
        store.insert(log);
        return log;
    }
}
