package domain.mediator;

import acquaintance.IAAuditLog;
import acquaintance.IAConstants;
import acquaintance.IADailyStats;
import acquaintance.IADatabaseStatus;
import acquaintance.IAEntity;
import acquaintance.IAExceptionRecord;
import acquaintance.IANotice;
import acquaintance.IAParcel;
import acquaintance.IAPickupRecord;
import acquaintance.IAProxyRequest;
import acquaintance.IAProxyStatus;
import acquaintance.IAParcelState;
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
import foundation.FConnectionManager;
import foundation.FDataAccessException;
import foundation.FDbConfig;
import foundation.FSql;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 控制层使用的中介层入口。
 * 向上返回 acquaintance 接口；向下组合数据映射器、Identity Map、Unit of Work 和基础层连接。
 * 本类负责按条件装载和在事务里保存。入库、上架、取件码、通知和核销的规则在控制层。
 */
public final class MMediator implements IAStationStore {
    private final Map<String, MDataMapper<?>> mappersByKind = new HashMap<String, MDataMapper<?>>();
    private final MIdentityMap identityMap = new MIdentityMap();
    private final MUnitOfWork unitOfWork;
    private FConnectionManager connections;

    public MMediator() {
        register(IAConstants.KIND_STUDENT, new MStudentMapper());
        register(IAConstants.KIND_STAFF, new MStaffMapper());
        register(IAConstants.KIND_SHELF, new MShelfMapper());
        register(IAConstants.KIND_PARCEL, new MParcelMapper());
        register(IAConstants.KIND_PICKUP_RECORD, new MPickupRecordMapper());
        register(IAConstants.KIND_PROXY_REQUEST, new MProxyRequestMapper());
        register(IAConstants.KIND_EXCEPTION_RECORD, new MExceptionRecordMapper());
        register(IAConstants.KIND_NOTICE, new MNoticeMapper());
        register(IAConstants.KIND_AUDIT_LOG, new MAuditLogMapper());
        register(IAConstants.KIND_DAILY_STATS, new MDailyStatsMapper());
        this.unitOfWork = new MUnitOfWork(new MJdbcGateway());
    }

    public MIdentityMap identityMap() {
        return identityMap;
    }

    public MUnitOfWork unitOfWork() {
        return unitOfWork;
    }

    /** 创建尚未持久化的实体。控制层用接口类型接收，从而不依赖具体 E* 类。 */
    @Override
    public <T extends IAEntity> T create(Class<T> view) {
        return view.cast(instantiate(Objects.requireNonNull(view, "view")));
    }

    /**
     * 按主键装载。Identity Map 中已有该实例时直接返回，不再访问数据库。
     */
    @Override
    public <T extends IAEntity> T find(Class<T> view, long id) {
        String kind = kindOf(Objects.requireNonNull(view, "view"));
        IAEntity cached = identityMap.get(kind, id);
        if (cached != null) {
            return view.cast(cached);
        }
        IAEntity loaded = mapperOf(kind).findById(database(), id);
        if (loaded == null) {
            return null;
        }
        identityMap.put(loaded);
        return view.cast(loaded);
    }

    public void registerNew(IAEntity entity) {
        unitOfWork.registerNew(entity);
    }

    public void registerDirty(IAEntity entity) {
        unitOfWork.registerDirty(entity);
    }

    public void registerRemoved(IAEntity entity) {
        unitOfWork.registerRemoved(entity);
    }

    @Override
    public void insert(IAEntity entity) {
        registerNew(entity);
    }

    @Override
    public void update(IAEntity entity) {
        registerDirty(entity);
    }

    /**
     * 用一个 JDBC 事务写出已登记的插入、更新和删除。
     * 写出失败时回滚数据库事务。失败之后不要假定内存中的登记还能安全重试。
     */
    @Override
    public void commit() {
        FConnectionManager database = database();
        database.begin();
        try {
            unitOfWork.commit();
            database.commit();
        } catch (RuntimeException ex) {
            database.rollback();
            throw ex;
        }
    }

    /** 丢掉尚未写出的登记。如果数据库事务还开着，一并回滚。 */
    @Override
    public void rollback() {
        unitOfWork.rollback();
        if (connections != null) {
            connections.rollback();
        }
    }

    /** 每次检查都重新读配置，因此改完配置文件后可以再次检查而无需重启。 */
    @Override
    public IADatabaseStatus databaseStatus() {
        return checkDatabase();
    }

    public IADatabaseStatus checkDatabase() {
        try {
            return checkDatabase(FDbConfig.load());
        } catch (FDataAccessException ex) {
            return MDatabaseStatus.notReady(ex.getMessage());
        }
    }

    IADatabaseStatus checkDatabase(FDbConfig config) {
        if (!config.credentialsPresent()) {
            return MDatabaseStatus.notReady(config.missingCredentialMessage());
        }
        FConnectionManager probe = FConnectionManager.open(config);
        try {
            probe.probe();
            return MDatabaseStatus.ready(
                    "已连接到数据库 " + config.databaseName()
                            + "（" + config.host() + ":" + config.port() + "）。");
        } catch (FDataAccessException ex) {
            return MDatabaseStatus.notReady(ex.getMessage());
        } finally {
            closeQuietly(probe);
        }
    }

    private static void closeQuietly(FConnectionManager manager) {
        try {
            manager.close();
        } catch (FDataAccessException ignored) {
            // 探测连接关掉失败时，保留原来的检查结论。
        }
    }

    @Override
    public IAStudent findStudentByNo(String studentNo) {
        return one(IAStudent.class, IAConstants.KIND_STUDENT, FSql.SELECT_STUDENT_BY_NO, studentNo);
    }

    @Override
    public IAStaff findStaffByNo(String staffNo) {
        return one(IAStaff.class, IAConstants.KIND_STAFF, FSql.SELECT_STAFF_BY_NO, staffNo);
    }

    @Override
    public IAShelf findShelfByCode(String code) {
        return one(IAShelf.class, IAConstants.KIND_SHELF, FSql.SELECT_SHELF_BY_CODE, code);
    }

    @Override
    public IAParcel findParcelByTrackingNo(String trackingNo) {
        return one(IAParcel.class, IAConstants.KIND_PARCEL, FSql.SELECT_PARCEL_BY_TRACKING, trackingNo);
    }

    @Override
    public IAParcel findParcelByPickupCode(String pickupCode) {
        return one(IAParcel.class, IAConstants.KIND_PARCEL, FSql.SELECT_PARCEL_BY_PICKUP_CODE, pickupCode);
    }

    @Override
    public List<IAParcel> findParcelsByStudentAndState(long studentId, IAParcelState state) {
        return many(IAParcel.class, IAConstants.KIND_PARCEL, FSql.SELECT_PARCELS_BY_STUDENT_AND_STATE,
                Long.valueOf(studentId), state.label());
    }

    @Override
    public List<IAParcel> findParcelsByState(IAParcelState state) {
        return many(IAParcel.class, IAConstants.KIND_PARCEL, FSql.SELECT_PARCELS_BY_STATE, state.label());
    }

    @Override
    public List<IANotice> findNoticesByParcel(long parcelId) {
        return many(IANotice.class, IAConstants.KIND_NOTICE, FSql.SELECT_NOTICES_BY_PARCEL, Long.valueOf(parcelId));
    }

    @Override
    public List<IANotice> findNoticesByStudent(long studentId) {
        return many(IANotice.class, IAConstants.KIND_NOTICE, FSql.SELECT_NOTICES_BY_STUDENT, Long.valueOf(studentId));
    }

    @Override
    public List<IAProxyRequest> findProxyRequestsByParcel(long parcelId) {
        return many(IAProxyRequest.class, IAConstants.KIND_PROXY_REQUEST, FSql.SELECT_PROXY_REQUESTS_BY_PARCEL,
                Long.valueOf(parcelId));
    }

    @Override
    public List<IAProxyRequest> findProxyRequestsByRequester(long studentId) {
        return many(IAProxyRequest.class, IAConstants.KIND_PROXY_REQUEST, FSql.SELECT_PROXY_REQUESTS_BY_REQUESTER,
                Long.valueOf(studentId));
    }

    @Override
    public List<IAProxyRequest> findProxyRequestsByProxy(long proxyStudentId) {
        return many(IAProxyRequest.class, IAConstants.KIND_PROXY_REQUEST, FSql.SELECT_PROXY_REQUESTS_BY_PROXY,
                Long.valueOf(proxyStudentId));
    }

    @Override
    public List<IAProxyRequest> findProxyRequestsByStatus(IAProxyStatus status) {
        return many(IAProxyRequest.class, IAConstants.KIND_PROXY_REQUEST, FSql.SELECT_PROXY_REQUESTS_BY_STATUS,
                status.label());
    }


    @Override
    public List<IAParcel> findAllParcels() {
        return many(IAParcel.class, IAConstants.KIND_PARCEL, FSql.SELECT_ALL_PARCELS);
    }

    @Override
    public List<IAProxyRequest> findAllProxyRequests() {
        return many(IAProxyRequest.class, IAConstants.KIND_PROXY_REQUEST, FSql.SELECT_ALL_PROXY_REQUESTS);
    }

    @Override
    public List<IAExceptionRecord> findExceptionRecordsByParcel(long parcelId) {
        return many(IAExceptionRecord.class, IAConstants.KIND_EXCEPTION_RECORD, FSql.SELECT_EXCEPTIONS_BY_PARCEL,
                Long.valueOf(parcelId));
    }

    @Override
    public List<IAExceptionRecord> findAllExceptionRecords() {
        return many(IAExceptionRecord.class, IAConstants.KIND_EXCEPTION_RECORD, FSql.SELECT_ALL_EXCEPTION_RECORDS);
    }

    @Override
    public List<IAAuditLog> findAllAuditLogs() {
        return many(IAAuditLog.class, IAConstants.KIND_AUDIT_LOG, FSql.SELECT_ALL_AUDIT_LOGS);
    }

    @Override
    public IADailyStats findDailyStatsByDate(LocalDate statDate) {
        return one(IADailyStats.class, IAConstants.KIND_DAILY_STATS, FSql.SELECT_DAILY_STATS_BY_DATE, statDate);
    }

    @Override
    public List<IADailyStats> findAllDailyStats() {
        return many(IADailyStats.class, IAConstants.KIND_DAILY_STATS, FSql.SELECT_ALL_DAILY_STATS);
    }
    @Override
    public void close() {
        if (connections == null) {
            return;
        }
        connections.close();
        connections = null;
    }

    private void register(String kind, MDataMapper<?> mapper) {
        if (!kind.equals(mapper.table())) {
            throw new IllegalStateException("实体种类与表名不一致: " + kind);
        }
        mappersByKind.put(kind, mapper);
    }

    private FConnectionManager database() {
        if (connections == null) {
            FDbConfig config = FDbConfig.load();
            if (!config.credentialsPresent()) {
                throw new FDataAccessException(config.missingCredentialMessage());
            }
            connections = FConnectionManager.open(config);
        }
        return connections;
    }

    private <E extends IAEntity> E one(Class<E> view, String kind, String sql, Object... args) {
        List<E> rows = this.<E>mapper(kind).query(database(), sql, args);
        if (rows.isEmpty()) {
            return null;
        }
        if (rows.size() != 1) {
            throw new FDataAccessException("查询返回了 " + rows.size() + " 行：" + kind);
        }
        return cache(view, rows.get(0));
    }

    private <E extends IAEntity> List<E> many(Class<E> view, String kind, String sql, Object... args) {
        List<E> rows = this.<E>mapper(kind).query(database(), sql, args);
        List<E> result = new ArrayList<E>();
        for (E row : rows) {
            result.add(cache(view, row));
        }
        return result;
    }

    private <E extends IAEntity> E cache(Class<E> view, E loaded) {
        if (loaded.getId() == null) {
            return loaded;
        }
        IAEntity cached = identityMap.get(loaded.entityKind(), loaded.getId().longValue());
        if (cached != null) {
            return view.cast(cached);
        }
        identityMap.put(loaded);
        return loaded;
    }

    @SuppressWarnings("unchecked")
    private <E extends IAEntity> MDataMapper<E> mapper(String kind) {
        return (MDataMapper<E>) mapperOf(kind);
    }

    private MDataMapper<?> mapperOf(String kind) {
        MDataMapper<?> mapper = mappersByKind.get(kind);
        if (mapper == null) {
            throw new IllegalArgumentException("没有对应的数据映射器: " + kind);
        }
        return mapper;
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

    private static String kindOf(Class<?> view) {
        return instantiate(view).entityKind();
    }

    private final class MJdbcGateway implements MWriteGateway {
        @Override
        public void insert(IAEntity entity) {
            mapperOf(entity.entityKind()).insertRow(database(), entity);
            if (entity.getId() == null) {
                throw new IllegalStateException("插入后没有主键: " + entity.entityKind());
            }
            identityMap.put(entity);
        }

        @Override
        public void update(IAEntity entity) {
            mapperOf(entity.entityKind()).updateRow(database(), entity);
            identityMap.put(entity);
        }

        @Override
        public void delete(IAEntity entity) {
            mapperOf(entity.entityKind()).deleteRow(database(), entity);
            if (entity.getId() != null) {
                identityMap.remove(entity.entityKind(), entity.getId().longValue());
            }
        }
    }
}
