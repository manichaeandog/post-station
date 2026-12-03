package domain.mediator;

import domain.entity.EPickupRecord;
import foundation.FRow;
import foundation.FSql;

/**
 * 表 pickup_record 与 EPickupRecord 之间的数据映射。
 * SQL 文本定义在 foundation.FSql，本类只负责列与字段的对应。
 */
public final class MPickupRecordMapper extends MDataMapper<EPickupRecord> {
    public MPickupRecordMapper() {
        super(FSql.PICKUP_RECORD, FSql.INSERT_PICKUP_RECORD, FSql.UPDATE_PICKUP_RECORD);
    }

    @Override
    protected EPickupRecord fromRow(FRow row) {
        EPickupRecord entity = new EPickupRecord();
        entity.setId(row.longRequired("id"));
        entity.setParcelId(row.longRequired("parcel_id"));
        entity.setStudentId(row.longRequired("student_id"));
        entity.setStaffId(row.longValue("staff_id"));
        entity.setPickedAt(row.dateTimeRequired("picked_at"));
        entity.setPickupCodeUsed(row.stringRequired("pickup_code_used"));
        return entity;
    }

    @Override
    protected Object[] insertArgs(EPickupRecord entity) {
        return new Object[] {
            entity.getParcelId(),
            entity.getStudentId(),
            entity.getStaffId(),
            entity.getPickedAt(),
            entity.getPickupCodeUsed(),
        };
    }

    @Override
    protected Object[] updateArgs(EPickupRecord entity) {
        return new Object[] {
            entity.getParcelId(),
            entity.getStudentId(),
            entity.getStaffId(),
            entity.getPickedAt(),
            entity.getPickupCodeUsed(),
            entity.getId()
        };
    }
}
