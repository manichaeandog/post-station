package domain.mediator;

import acquaintance.IANoticeKind;
import domain.entity.ENotice;
import foundation.FRow;
import foundation.FSql;

/**
 * 表 notice 与 ENotice 之间的数据映射。
 * SQL 文本定义在 foundation.FSql，本类只负责列与字段的对应。
 */
public final class MNoticeMapper extends MDataMapper<ENotice> {
    public MNoticeMapper() {
        super(FSql.NOTICE, FSql.INSERT_NOTICE, FSql.UPDATE_NOTICE);
    }

    @Override
    protected ENotice fromRow(FRow row) {
        ENotice entity = new ENotice();
        entity.setId(row.longRequired("id"));
        entity.setStudentId(row.longRequired("student_id"));
        entity.setParcelId(row.longValue("parcel_id"));
        entity.setKind(IANoticeKind.fromLabel(row.stringRequired("notice_kind")));
        entity.setTitle(row.stringRequired("title"));
        entity.setBody(row.stringRequired("body"));
        entity.setCreatedAt(row.dateTimeRequired("created_at"));
        entity.setReadAt(row.dateTime("read_at"));
        return entity;
    }

    @Override
    protected Object[] insertArgs(ENotice entity) {
        return new Object[] {
            entity.getStudentId(),
            entity.getParcelId(),
            entity.getKind() == null ? null : entity.getKind().label(),
            entity.getTitle(),
            entity.getBody(),
            entity.getCreatedAt(),
            entity.getReadAt(),
        };
    }

    @Override
    protected Object[] updateArgs(ENotice entity) {
        return new Object[] {
            entity.getStudentId(),
            entity.getParcelId(),
            entity.getKind() == null ? null : entity.getKind().label(),
            entity.getTitle(),
            entity.getBody(),
            entity.getCreatedAt(),
            entity.getReadAt(),
            entity.getId()
        };
    }
}
