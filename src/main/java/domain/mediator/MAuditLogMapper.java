package domain.mediator;

import domain.entity.EAuditLog;
import foundation.FRow;
import foundation.FSql;

/**
 * 表 audit_log 与 EAuditLog 之间的数据映射。
 * SQL 文本定义在 foundation.FSql，本类只负责列与字段的对应。
 */
public final class MAuditLogMapper extends MDataMapper<EAuditLog> {
    public MAuditLogMapper() {
        super(FSql.AUDIT_LOG, FSql.INSERT_AUDIT_LOG, FSql.UPDATE_AUDIT_LOG);
    }

    @Override
    protected EAuditLog fromRow(FRow row) {
        EAuditLog entity = new EAuditLog();
        entity.setId(row.longRequired("id"));
        entity.setStaffId(row.longValue("staff_id"));
        entity.setAction(row.stringRequired("action"));
        entity.setTargetType(row.stringRequired("target_type"));
        entity.setTargetId(row.longValue("target_id"));
        entity.setDetail(row.string("detail"));
        entity.setCreatedAt(row.dateTimeRequired("created_at"));
        return entity;
    }

    @Override
    protected Object[] insertArgs(EAuditLog entity) {
        return new Object[] {
            entity.getStaffId(),
            entity.getAction(),
            entity.getTargetType(),
            entity.getTargetId(),
            entity.getDetail(),
            entity.getCreatedAt(),
        };
    }

    @Override
    protected Object[] updateArgs(EAuditLog entity) {
        return new Object[] {
            entity.getStaffId(),
            entity.getAction(),
            entity.getTargetType(),
            entity.getTargetId(),
            entity.getDetail(),
            entity.getCreatedAt(),
            entity.getId()
        };
    }
}
