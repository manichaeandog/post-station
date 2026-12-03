package control;

import acquaintance.IAAuditLog;
import acquaintance.IADailyStats;
import acquaintance.IADatabaseStatus;
import acquaintance.IAEntity;
import acquaintance.IAExceptionRecord;
import acquaintance.IANotice;
import acquaintance.IAParcel;
import acquaintance.IAParcelState;
import acquaintance.IAPickupRecord;
import acquaintance.IAProxyRequest;
import acquaintance.IAProxyStatus;
import acquaintance.IAShelf;
import acquaintance.IAStaff;
import acquaintance.IAStationStore;
import acquaintance.IAStudent;
import domain.entity.EAuditLog;
import domain.entity.EDailyStats;
import domain.entity.EExceptionRecord;
import domain.entity.ENotice;
import domain.entity.EParcel;
import domain.entity.EPickupRecord;
import domain.entity.EProxyRequest;
import domain.entity.EShelf;
import domain.entity.EStaff;
import domain.entity.EStudent;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 用例测试用的内存仓储。它实现控制层看到的端口，因此闭环测试不连接 MySQL。
 */
final class CMemoryStore implements IAStationStore {
    private final Map<String, Map<Long, IAEntity>> rows = new HashMap<String, Map<Long, IAEntity>>();
    private long nextId = 1L;

    @Override
    public IADatabaseStatus databaseStatus() {
        return new CReady();
    }

    @Override
    public void close() {
    }

    @Override
    public IAStudent findStudentByNo(String studentNo) {
        return one(IAStudent.class, student -> studentNo.equals(student.getStudentNo()));
    }

    @Override
    public IAStaff findStaffByNo(String staffNo) {
        return one(IAStaff.class, staff -> staffNo.equals(staff.getStaffNo()));
    }

    @Override
    public IAShelf findShelfByCode(String code) {
        return one(IAShelf.class, shelf -> code.equals(shelf.getCode()));
    }

    @Override
    public IAParcel findParcelByTrackingNo(String trackingNo) {
        return one(IAParcel.class, parcel -> trackingNo.equals(parcel.getTrackingNo()));
    }

    @Override
    public IAParcel findParcelByPickupCode(String pickupCode) {
        return one(IAParcel.class, parcel -> pickupCode.equals(parcel.getPickupCode()));
    }

    @Override
    public List<IAParcel> findParcelsByStudentAndState(long studentId, IAParcelState state) {
        List<IAParcel> found = new ArrayList<IAParcel>();
        for (IAParcel parcel : all(IAParcel.class)) {
            if (parcel.getStudentId() != null
                    && parcel.getStudentId().longValue() == studentId
                    && parcel.getState() == state) {
                found.add(parcel);
            }
        }
        found.sort(Comparator.comparing(IAParcel::getInboundAt, Comparator.nullsLast(Comparator.naturalOrder())));
        return found;
    }

    @Override
    public List<IAParcel> findParcelsByState(IAParcelState state) {
        List<IAParcel> found = new ArrayList<IAParcel>();
        for (IAParcel parcel : all(IAParcel.class)) {
            if (parcel.getState() == state) {
                found.add(parcel);
            }
        }
        found.sort(Comparator.comparing(IAParcel::getDueAt, Comparator.nullsLast(Comparator.naturalOrder())));
        return found;
    }

    @Override
    public List<IANotice> findNoticesByParcel(long parcelId) {
        List<IANotice> found = new ArrayList<IANotice>();
        for (IANotice notice : all(IANotice.class)) {
            if (notice.getParcelId() != null && notice.getParcelId().longValue() == parcelId) {
                found.add(notice);
            }
        }
        found.sort(Comparator.comparing(IANotice::getCreatedAt, Comparator.nullsLast(Comparator.naturalOrder())));
        return found;
    }

    @Override
    public List<IANotice> findNoticesByStudent(long studentId) {
        List<IANotice> found = new ArrayList<IANotice>();
        for (IANotice notice : all(IANotice.class)) {
            if (notice.getStudentId() != null && notice.getStudentId().longValue() == studentId) {
                found.add(notice);
            }
        }
        found.sort(Comparator.comparing(IANotice::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder())));
        return found;
    }

    @Override
    public List<IAProxyRequest> findProxyRequestsByParcel(long parcelId) {
        return proxies(request -> request.getParcelId() != null && request.getParcelId().longValue() == parcelId);
    }

    @Override
    public List<IAProxyRequest> findProxyRequestsByRequester(long studentId) {
        return proxies(request -> request.getRequesterStudentId() != null
                && request.getRequesterStudentId().longValue() == studentId);
    }

    @Override
    public List<IAProxyRequest> findProxyRequestsByProxy(long proxyStudentId) {
        return proxies(request -> request.getProxyStudentId() != null
                && request.getProxyStudentId().longValue() == proxyStudentId);
    }

    @Override
    public List<IAProxyRequest> findProxyRequestsByStatus(IAProxyStatus status) {
        return proxies(request -> request.getStatus() == status);
    }

    private List<IAProxyRequest> proxies(CMatch<IAProxyRequest> match) {
        List<IAProxyRequest> found = new ArrayList<IAProxyRequest>();
        for (IAProxyRequest request : all(IAProxyRequest.class)) {
            if (match.matches(request)) {
                found.add(request);
            }
        }
        found.sort(Comparator.comparing(IAProxyRequest::getRequestedAt, Comparator.nullsLast(Comparator.naturalOrder())));
        return found;
    }


    @Override
    public List<IAParcel> findAllParcels() {
        List<IAParcel> found = all(IAParcel.class);
        found.sort(Comparator.comparing(IAParcel::getInboundAt, Comparator.nullsLast(Comparator.naturalOrder())));
        return found;
    }

    @Override
    public List<IAProxyRequest> findAllProxyRequests() {
        return proxies(request -> true);
    }

    @Override
    public List<IAExceptionRecord> findExceptionRecordsByParcel(long parcelId) {
        List<IAExceptionRecord> found = new ArrayList<IAExceptionRecord>();
        for (IAExceptionRecord record : all(IAExceptionRecord.class)) {
            if (record.getParcelId() != null && record.getParcelId().longValue() == parcelId) {
                found.add(record);
            }
        }
        found.sort(Comparator.comparing(IAExceptionRecord::getReportedAt, Comparator.nullsLast(Comparator.naturalOrder())));
        return found;
    }

    @Override
    public List<IAExceptionRecord> findAllExceptionRecords() {
        List<IAExceptionRecord> found = all(IAExceptionRecord.class);
        found.sort(Comparator.comparing(IAExceptionRecord::getReportedAt, Comparator.nullsLast(Comparator.naturalOrder())));
        return found;
    }

    @Override
    public List<IAAuditLog> findAllAuditLogs() {
        List<IAAuditLog> found = all(IAAuditLog.class);
        found.sort(Comparator.comparing(IAAuditLog::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder())));
        return found;
    }

    @Override
    public IADailyStats findDailyStatsByDate(LocalDate statDate) {
        return one(IADailyStats.class, stats -> statDate != null && statDate.equals(stats.getStatDate()));
    }

    @Override
    public List<IADailyStats> findAllDailyStats() {
        List<IADailyStats> found = all(IADailyStats.class);
        found.sort(Comparator.comparing(IADailyStats::getStatDate, Comparator.nullsLast(Comparator.naturalOrder())));
        return found;
    }
    @Override
    public <T extends IAEntity> T find(Class<T> view, long id) {
        IAEntity found = bucket(kindOf(view)).get(Long.valueOf(id));
        return found == null ? null : view.cast(found);
    }

    @Override
    public <T extends IAEntity> T create(Class<T> view) {
        return view.cast(instantiate(view));
    }

    @Override
    public void insert(IAEntity entity) {
        if (entity.getId() == null) {
            entity.setId(Long.valueOf(nextId));
            nextId++;
        }
        bucket(entity.entityKind()).put(entity.getId(), entity);
    }

    @Override
    public void update(IAEntity entity) {
        if (entity.getId() == null) {
            throw new IllegalStateException("没有主键，不能更新");
        }
        bucket(entity.entityKind()).put(entity.getId(), entity);
    }

    @Override
    public void commit() {
    }

    @Override
    public void rollback() {
    }

    List<IAPickupRecord> pickupRecords() {
        return all(IAPickupRecord.class);
    }

    private <T extends IAEntity> T one(Class<T> view, CMatch<T> match) {
        T found = null;
        for (T candidate : all(view)) {
            if (!match.matches(candidate)) {
                continue;
            }
            if (found != null) {
                throw new IllegalStateException("查询返回了多行：" + view.getSimpleName());
            }
            found = candidate;
        }
        return found;
    }

    private <T extends IAEntity> List<T> all(Class<T> view) {
        List<T> found = new ArrayList<T>();
        for (IAEntity entity : bucket(kindOf(view)).values()) {
            found.add(view.cast(entity));
        }
        return found;
    }

    private Map<Long, IAEntity> bucket(String kind) {
        Map<Long, IAEntity> bucket = rows.get(kind);
        if (bucket == null) {
            bucket = new HashMap<Long, IAEntity>();
            rows.put(kind, bucket);
        }
        return bucket;
    }

    private static String kindOf(Class<?> view) {
        return instantiate(view).entityKind();
    }

    private static IAEntity instantiate(Class<?> view) {
        if (view == IAStudent.class) {
            return new EStudent();
        }
        if (view == IAStaff.class) {
            return new EStaff();
        }
        if (view == IAShelf.class) {
            return new EShelf();
        }
        if (view == IAParcel.class) {
            return new EParcel();
        }
        if (view == IAPickupRecord.class) {
            return new EPickupRecord();
        }
        if (view == IAProxyRequest.class) {
            return new EProxyRequest();
        }
        if (view == IAExceptionRecord.class) {
            return new EExceptionRecord();
        }
        if (view == IANotice.class) {
            return new ENotice();
        }
        if (view == IAAuditLog.class) {
            return new EAuditLog();
        }
        if (view == IADailyStats.class) {
            return new EDailyStats();
        }
        throw new IllegalArgumentException("未知的实体接口: " + view.getName());
    }

    private interface CMatch<T> {
        boolean matches(T candidate);
    }

    private static final class CReady implements IADatabaseStatus {
        @Override
        public boolean ready() {
            return true;
        }

        @Override
        public String message() {
            return "内存仓储";
        }
    }
}
