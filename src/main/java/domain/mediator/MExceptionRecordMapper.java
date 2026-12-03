package domain.mediator;

import acquaintance.IAExceptionKind;
import domain.entity.EExceptionRecord;
import foundation.FRow;
import foundation.FSql;

/**
 * 表 exception_record 与 EExceptionRecord 之间的数据映射。
 * SQL 文本定义在 foundation.FSql，本类只负责列与字段的对应。
 */
public final class MExceptionRecordMapper extends MDataMapper<EExceptionRecord> {
    public MExceptionRecordMapper() {
        super(FSql.EXCEPTION_RECORD, FSql.INSERT_EXCEPTION_RECORD, FSql.UPDATE_EXCEPTION_RECORD);
    }

    @Override
    protected EExceptionRecord fromRow(FRow row) {
        EExceptionRecord entity = new EExceptionRecord();
        entity.setId(row.longRequired("id"));
        entity.setParcelId(row.longRequired("parcel_id"));
        entity.setKind(IAExceptionKind.fromLabel(row.stringRequired("exception_kind")));
        entity.setDescription(row.stringRequired("description"));
        entity.setReportedAt(row.dateTimeRequired("reported_at"));
        entity.setStaffId(row.longRequired("staff_id"));
        entity.setResolved(row.bool("resolved"));
        entity.setResolvedAt(row.dateTime("resolved_at"));
        return entity;
    }

    @Override
    protected Object[] insertArgs(EExceptionRecord entity) {
        return new Object[] {
            entity.getParcelId(),
            entity.getKind() == null ? null : entity.getKind().label(),
            entity.getDescription(),
            entity.getReportedAt(),
            entity.getStaffId(),
            entity.isResolved(),
            entity.getResolvedAt(),
        };
    }

    @Override
    protected Object[] updateArgs(EExceptionRecord entity) {
        return new Object[] {
            entity.getParcelId(),
            entity.getKind() == null ? null : entity.getKind().label(),
            entity.getDescription(),
            entity.getReportedAt(),
            entity.getStaffId(),
            entity.isResolved(),
            entity.getResolvedAt(),
            entity.getId()
        };
    }
}
