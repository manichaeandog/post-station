package domain.mediator;

import acquaintance.IAParcelState;
import domain.entity.EParcel;
import foundation.FRow;
import foundation.FSql;

/**
 * 表 parcel 与 EParcel 之间的数据映射。
 * SQL 文本定义在 foundation.FSql，本类只负责列与字段的对应。
 */
public final class MParcelMapper extends MDataMapper<EParcel> {
    public MParcelMapper() {
        super(FSql.PARCEL, FSql.INSERT_PARCEL, FSql.UPDATE_PARCEL);
    }

    @Override
    protected EParcel fromRow(FRow row) {
        EParcel entity = new EParcel();
        entity.setId(row.longRequired("id"));
        entity.setTrackingNo(row.stringRequired("tracking_no"));
        entity.setStudentId(row.longRequired("student_id"));
        entity.setShelfId(row.longValue("shelf_id"));
        entity.setCarrier(row.stringRequired("carrier"));
        entity.setState(IAParcelState.fromLabel(row.stringRequired("state")));
        entity.setPickupCode(row.string("pickup_code"));
        entity.setInboundAt(row.dateTimeRequired("inbound_at"));
        entity.setDueAt(row.dateTime("due_at"));
        entity.setPickedAt(row.dateTime("picked_at"));
        entity.setWeightGrams(row.intValue("weight_grams"));
        entity.setRemark(row.string("remark"));
        return entity;
    }

    @Override
    protected Object[] insertArgs(EParcel entity) {
        return new Object[] {
            entity.getTrackingNo(),
            entity.getStudentId(),
            entity.getShelfId(),
            entity.getCarrier(),
            entity.getState() == null ? null : entity.getState().label(),
            entity.getPickupCode(),
            entity.getInboundAt(),
            entity.getDueAt(),
            entity.getPickedAt(),
            entity.getWeightGrams(),
            entity.getRemark(),
        };
    }

    @Override
    protected Object[] updateArgs(EParcel entity) {
        return new Object[] {
            entity.getTrackingNo(),
            entity.getStudentId(),
            entity.getShelfId(),
            entity.getCarrier(),
            entity.getState() == null ? null : entity.getState().label(),
            entity.getPickupCode(),
            entity.getInboundAt(),
            entity.getDueAt(),
            entity.getPickedAt(),
            entity.getWeightGrams(),
            entity.getRemark(),
            entity.getId()
        };
    }
}
