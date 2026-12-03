package domain.mediator;

import acquaintance.IAProxyStatus;
import domain.entity.EProxyRequest;
import foundation.FRow;
import foundation.FSql;

/**
 * 表 proxy_request 与 EProxyRequest 之间的数据映射。
 * SQL 文本定义在 foundation.FSql，本类只负责列与字段的对应。
 */
public final class MProxyRequestMapper extends MDataMapper<EProxyRequest> {
    public MProxyRequestMapper() {
        super(FSql.PROXY_REQUEST, FSql.INSERT_PROXY_REQUEST, FSql.UPDATE_PROXY_REQUEST);
    }

    @Override
    protected EProxyRequest fromRow(FRow row) {
        EProxyRequest entity = new EProxyRequest();
        entity.setId(row.longRequired("id"));
        entity.setParcelId(row.longRequired("parcel_id"));
        entity.setRequesterStudentId(row.longRequired("requester_student_id"));
        entity.setProxyStudentId(row.longRequired("proxy_student_id"));
        entity.setStatus(IAProxyStatus.fromLabel(row.stringRequired("status")));
        entity.setReason(row.string("reason"));
        entity.setRequestedAt(row.dateTimeRequired("requested_at"));
        entity.setReviewedAt(row.dateTime("reviewed_at"));
        entity.setReviewerStaffId(row.longValue("reviewer_staff_id"));
        return entity;
    }

    @Override
    protected Object[] insertArgs(EProxyRequest entity) {
        return new Object[] {
            entity.getParcelId(),
            entity.getRequesterStudentId(),
            entity.getProxyStudentId(),
            entity.getStatus() == null ? null : entity.getStatus().label(),
            entity.getReason(),
            entity.getRequestedAt(),
            entity.getReviewedAt(),
            entity.getReviewerStaffId(),
        };
    }

    @Override
    protected Object[] updateArgs(EProxyRequest entity) {
        return new Object[] {
            entity.getParcelId(),
            entity.getRequesterStudentId(),
            entity.getProxyStudentId(),
            entity.getStatus() == null ? null : entity.getStatus().label(),
            entity.getReason(),
            entity.getRequestedAt(),
            entity.getReviewedAt(),
            entity.getReviewerStaffId(),
            entity.getId()
        };
    }
}
