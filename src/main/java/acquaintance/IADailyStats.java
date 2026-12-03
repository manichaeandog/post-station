package acquaintance;

import java.time.LocalDate;

/**
 * 按日汇总的数量。统计口径在后续报表用例中实现，本类只保存一行一天的计数。
 * 表示层和控制层依赖本接口，不依赖具体类 EDailyStats。
 */
public interface IADailyStats extends IAEntity {
    LocalDate getStatDate();

    void setStatDate(LocalDate statDate);

    int getInboundCount();

    void setInboundCount(int inboundCount);

    int getPickedCount();

    void setPickedCount(int pickedCount);

    int getOverdueCount();

    void setOverdueCount(int overdueCount);

    int getExceptionCount();

    void setExceptionCount(int exceptionCount);

    int getProxyCount();

    void setProxyCount(int proxyCount);

}
