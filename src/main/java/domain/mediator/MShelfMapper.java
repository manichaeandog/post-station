package domain.mediator;

import acquaintance.IAShelfStatus;
import domain.entity.EShelf;
import foundation.FRow;
import foundation.FSql;

/**
 * 表 shelf 与 EShelf 之间的数据映射。
 * SQL 文本定义在 foundation.FSql，本类只负责列与字段的对应。
 */
public final class MShelfMapper extends MDataMapper<EShelf> {
    public MShelfMapper() {
        super(FSql.SHELF, FSql.INSERT_SHELF, FSql.UPDATE_SHELF);
    }

    @Override
    protected EShelf fromRow(FRow row) {
        EShelf entity = new EShelf();
        entity.setId(row.longRequired("id"));
        entity.setCode(row.stringRequired("code"));
        entity.setArea(row.stringRequired("area"));
        entity.setCapacity(row.intRequired("capacity"));
        entity.setOccupiedCount(row.intRequired("occupied_count"));
        entity.setStatus(IAShelfStatus.fromLabel(row.stringRequired("status")));
        return entity;
    }

    @Override
    protected Object[] insertArgs(EShelf entity) {
        return new Object[] {
            entity.getCode(),
            entity.getArea(),
            entity.getCapacity(),
            entity.getOccupiedCount(),
            entity.getStatus() == null ? null : entity.getStatus().label(),
        };
    }

    @Override
    protected Object[] updateArgs(EShelf entity) {
        return new Object[] {
            entity.getCode(),
            entity.getArea(),
            entity.getCapacity(),
            entity.getOccupiedCount(),
            entity.getStatus() == null ? null : entity.getStatus().label(),
            entity.getId()
        };
    }
}
