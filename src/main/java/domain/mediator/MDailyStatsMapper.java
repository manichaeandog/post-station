package domain.mediator;

import domain.entity.EDailyStats;
import foundation.FRow;
import foundation.FSql;

/**
 * 表 daily_stats 与 EDailyStats 之间的数据映射。
 * SQL 文本定义在 foundation.FSql，本类只负责列与字段的对应。
 */
public final class MDailyStatsMapper extends MDataMapper<EDailyStats> {
    public MDailyStatsMapper() {
        super(FSql.DAILY_STATS, FSql.INSERT_DAILY_STATS, FSql.UPDATE_DAILY_STATS);
    }

    @Override
    protected EDailyStats fromRow(FRow row) {
        EDailyStats entity = new EDailyStats();
        entity.setId(row.longRequired("id"));
        entity.setStatDate(row.dateRequired("stat_date"));
        entity.setInboundCount(row.intRequired("inbound_count"));
        entity.setPickedCount(row.intRequired("picked_count"));
        entity.setOverdueCount(row.intRequired("overdue_count"));
        entity.setExceptionCount(row.intRequired("exception_count"));
        entity.setProxyCount(row.intRequired("proxy_count"));
        return entity;
    }

    @Override
    protected Object[] insertArgs(EDailyStats entity) {
        return new Object[] {
            entity.getStatDate(),
            entity.getInboundCount(),
            entity.getPickedCount(),
            entity.getOverdueCount(),
            entity.getExceptionCount(),
            entity.getProxyCount(),
        };
    }

    @Override
    protected Object[] updateArgs(EDailyStats entity) {
        return new Object[] {
            entity.getStatDate(),
            entity.getInboundCount(),
            entity.getPickedCount(),
            entity.getOverdueCount(),
            entity.getExceptionCount(),
            entity.getProxyCount(),
            entity.getId()
        };
    }
}
