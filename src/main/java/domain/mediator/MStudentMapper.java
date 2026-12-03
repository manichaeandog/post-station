package domain.mediator;

import domain.entity.EStudent;
import foundation.FRow;
import foundation.FSql;

/**
 * 表 student 与 EStudent 之间的数据映射。
 * SQL 文本定义在 foundation.FSql，本类只负责列与字段的对应。
 */
public final class MStudentMapper extends MDataMapper<EStudent> {
    public MStudentMapper() {
        super(FSql.STUDENT, FSql.INSERT_STUDENT, FSql.UPDATE_STUDENT);
    }

    @Override
    protected EStudent fromRow(FRow row) {
        EStudent entity = new EStudent();
        entity.setId(row.longRequired("id"));
        entity.setStudentNo(row.stringRequired("student_no"));
        entity.setName(row.stringRequired("name"));
        entity.setPhone(row.stringRequired("phone"));
        entity.setCollege(row.stringRequired("college"));
        entity.setMajor(row.stringRequired("major"));
        entity.setPasswordHash(row.stringRequired("password_hash"));
        entity.setCreatedAt(row.dateTimeRequired("created_at"));
        return entity;
    }

    @Override
    protected Object[] insertArgs(EStudent entity) {
        return new Object[] {
            entity.getStudentNo(),
            entity.getName(),
            entity.getPhone(),
            entity.getCollege(),
            entity.getMajor(),
            entity.getPasswordHash(),
            entity.getCreatedAt(),
        };
    }

    @Override
    protected Object[] updateArgs(EStudent entity) {
        return new Object[] {
            entity.getStudentNo(),
            entity.getName(),
            entity.getPhone(),
            entity.getCollege(),
            entity.getMajor(),
            entity.getPasswordHash(),
            entity.getCreatedAt(),
            entity.getId()
        };
    }
}
