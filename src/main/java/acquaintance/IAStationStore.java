package acquaintance;

import java.time.LocalDate;
import java.util.List;

/**
 * 控制层使用的持久化端口。
 * 只提供装载和保存，不判断入库、上架或核销是否合法。实现类在中介层。
 */
public interface IAStationStore {
    IADatabaseStatus databaseStatus();

    void close();

    IAStudent findStudentByNo(String studentNo);

    IAStaff findStaffByNo(String staffNo);

    IAShelf findShelfByCode(String code);

    IAParcel findParcelByTrackingNo(String trackingNo);

    IAParcel findParcelByPickupCode(String pickupCode);

    List<IAParcel> findParcelsByStudentAndState(long studentId, IAParcelState state);

    List<IAParcel> findParcelsByState(IAParcelState state);

    List<IAParcel> findAllParcels();

    List<IANotice> findNoticesByParcel(long parcelId);

    List<IANotice> findNoticesByStudent(long studentId);

    List<IAProxyRequest> findProxyRequestsByParcel(long parcelId);

    List<IAProxyRequest> findProxyRequestsByRequester(long studentId);

    List<IAProxyRequest> findProxyRequestsByProxy(long proxyStudentId);

    List<IAProxyRequest> findProxyRequestsByStatus(IAProxyStatus status);

    List<IAProxyRequest> findAllProxyRequests();

    List<IAExceptionRecord> findExceptionRecordsByParcel(long parcelId);

    List<IAExceptionRecord> findAllExceptionRecords();

    List<IAAuditLog> findAllAuditLogs();

    IADailyStats findDailyStatsByDate(LocalDate statDate);

    List<IADailyStats> findAllDailyStats();

    <T extends IAEntity> T find(Class<T> view, long id);

    <T extends IAEntity> T create(Class<T> view);

    void insert(IAEntity entity);

    void update(IAEntity entity);

    void commit();

    void rollback();
}
