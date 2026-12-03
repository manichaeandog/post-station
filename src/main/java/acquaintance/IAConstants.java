package acquaintance;

/**
 * 跨层共享的常量。实体种类与数据表同名，具体 SQL 仍只定义在基础层。
 */
public final class IAConstants {
    public static final String DATABASE_NAME = "campus_parcel";
    public static final String CONFIG_PATH = "config/database.properties";
    public static final String SCHEMA_PATH = "sql/schema.sql";

    public static final String KIND_STUDENT = "student";
    public static final String KIND_STAFF = "staff";
    public static final String KIND_SHELF = "shelf";
    public static final String KIND_PARCEL = "parcel";
    public static final String KIND_PICKUP_RECORD = "pickup_record";
    public static final String KIND_PROXY_REQUEST = "proxy_request";
    public static final String KIND_EXCEPTION_RECORD = "exception_record";
    public static final String KIND_NOTICE = "notice";
    public static final String KIND_AUDIT_LOG = "audit_log";
    public static final String KIND_DAILY_STATS = "daily_stats";

    private IAConstants() {
    }
}
