package domain.mediator;

import acquaintance.IAStaffRole;
import domain.entity.EStaff;
import foundation.FRow;
import foundation.FSql;

/**
 * 表 staff 与 EStaff 之间的数据映射。
 * SQL 文本定义在 foundation.FSql，本类只负责列与字段的对应。
 */
public final class MStaffMapper extends MDataMapper<EStaff> {
    public MStaffMapper() {
        super(FSql.STAFF, FSql.INSERT_STAFF, FSql.UPDATE_STAFF);
    }

    @Override
    protected EStaff fromRow(FRow row) {
        EStaff entity = new EStaff();
        entity.setId(row.longRequired("id"));
        entity.setStaffNo(row.stringRequired("staff_no"));
        entity.setName(row.stringRequired("name"));
        entity.setPhone(row.stringRequired("phone"));
        entity.setRole(IAStaffRole.fromLabel(row.stringRequired("staff_role")));
        entity.setPasswordHash(row.stringRequired("password_hash"));
        entity.setActive(row.bool("active"));
        entity.setCreatedAt(row.dateTimeRequired("created_at"));
        return entity;
    }

    @Override
    protected Object[] insertArgs(EStaff entity) {
        return new Object[] {
            entity.getStaffNo(),
            entity.getName(),
            entity.getPhone(),
            entity.getRole() == null ? null : entity.getRole().label(),
            entity.getPasswordHash(),
            entity.isActive(),
            entity.getCreatedAt(),
        };
    }

    @Override
    protected Object[] updateArgs(EStaff entity) {
        return new Object[] {
            entity.getStaffNo(),
            entity.getName(),
            entity.getPhone(),
            entity.getRole() == null ? null : entity.getRole().label(),
            entity.getPasswordHash(),
            entity.isActive(),
            entity.getCreatedAt(),
            entity.getId()
        };
    }
}
