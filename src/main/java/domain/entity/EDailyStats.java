package domain.entity;

import acquaintance.IAConstants;
import acquaintance.IADailyStats;
import java.time.LocalDate;

/**
 * 按日汇总的数量。统计口径在后续报表用例中实现，本类只保存一行一天的计数。
 * 对应表 daily_stats。实体只携带数据，不访问中介层或基础层。
 */
public final class EDailyStats implements IADailyStats {
    private Long id;
    private LocalDate statDate;
    private int inboundCount;
    private int pickedCount;
    private int overdueCount;
    private int exceptionCount;
    private int proxyCount;

    @Override
    public String entityKind() {
        return IAConstants.KIND_DAILY_STATS;
    }

    @Override
    public Long getId() {
        return id;
    }

    @Override
    public void setId(Long id) {
        this.id = id;
    }

    @Override
    public LocalDate getStatDate() {
        return statDate;
    }

    @Override
    public void setStatDate(LocalDate statDate) {
        this.statDate = statDate;
    }

    @Override
    public int getInboundCount() {
        return inboundCount;
    }

    @Override
    public void setInboundCount(int inboundCount) {
        this.inboundCount = inboundCount;
    }

    @Override
    public int getPickedCount() {
        return pickedCount;
    }

    @Override
    public void setPickedCount(int pickedCount) {
        this.pickedCount = pickedCount;
    }

    @Override
    public int getOverdueCount() {
        return overdueCount;
    }

    @Override
    public void setOverdueCount(int overdueCount) {
        this.overdueCount = overdueCount;
    }

    @Override
    public int getExceptionCount() {
        return exceptionCount;
    }

    @Override
    public void setExceptionCount(int exceptionCount) {
        this.exceptionCount = exceptionCount;
    }

    @Override
    public int getProxyCount() {
        return proxyCount;
    }

    @Override
    public void setProxyCount(int proxyCount) {
        this.proxyCount = proxyCount;
    }

}
