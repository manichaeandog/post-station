package foundation;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/**
 * 全部 SQL 文本。列顺序与 sql/schema.sql、以及中介层数据映射器的参数顺序一致。
 * 表名只接受这里列出的标识符，避免把外部输入拼进语句。
 */
public final class FSql {
    public static final String STUDENT = "student";
    public static final String STAFF = "staff";
    public static final String SHELF = "shelf";
    public static final String PARCEL = "parcel";
    public static final String PICKUP_RECORD = "pickup_record";
    public static final String PROXY_REQUEST = "proxy_request";
    public static final String EXCEPTION_RECORD = "exception_record";
    public static final String NOTICE = "notice";
    public static final String AUDIT_LOG = "audit_log";
    public static final String DAILY_STATS = "daily_stats";

    public static final String INSERT_STUDENT =
            "INSERT INTO student (student_no, name, phone, college, major, password_hash, created_at) "
                    + "VALUES (?, ?, ?, ?, ?, ?, ?)";

    public static final String UPDATE_STUDENT =
            "UPDATE student SET student_no = ?, name = ?, phone = ?, college = ?, major = ?, password_hash = ?, created_at = ? "
                    + "WHERE id = ?";

    public static final String INSERT_STAFF =
            "INSERT INTO staff (staff_no, name, phone, staff_role, password_hash, active, created_at) "
                    + "VALUES (?, ?, ?, ?, ?, ?, ?)";

    public static final String UPDATE_STAFF =
            "UPDATE staff SET staff_no = ?, name = ?, phone = ?, staff_role = ?, password_hash = ?, active = ?, created_at = ? "
                    + "WHERE id = ?";

    public static final String INSERT_SHELF =
            "INSERT INTO shelf (code, area, capacity, occupied_count, status) "
                    + "VALUES (?, ?, ?, ?, ?)";

    public static final String UPDATE_SHELF =
            "UPDATE shelf SET code = ?, area = ?, capacity = ?, occupied_count = ?, status = ? "
                    + "WHERE id = ?";

    public static final String INSERT_PARCEL =
            "INSERT INTO parcel (tracking_no, student_id, shelf_id, carrier, state, pickup_code, inbound_at, due_at, picked_at, weight_grams, remark) "
                    + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

    public static final String UPDATE_PARCEL =
            "UPDATE parcel SET tracking_no = ?, student_id = ?, shelf_id = ?, carrier = ?, state = ?, pickup_code = ?, inbound_at = ?, due_at = ?, picked_at = ?, weight_grams = ?, remark = ? "
                    + "WHERE id = ?";

    public static final String INSERT_PICKUP_RECORD =
            "INSERT INTO pickup_record (parcel_id, student_id, staff_id, picked_at, pickup_code_used) "
                    + "VALUES (?, ?, ?, ?, ?)";

    public static final String UPDATE_PICKUP_RECORD =
            "UPDATE pickup_record SET parcel_id = ?, student_id = ?, staff_id = ?, picked_at = ?, pickup_code_used = ? "
                    + "WHERE id = ?";

    public static final String INSERT_PROXY_REQUEST =
            "INSERT INTO proxy_request (parcel_id, requester_student_id, proxy_student_id, status, reason, requested_at, reviewed_at, reviewer_staff_id) "
                    + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";

    public static final String UPDATE_PROXY_REQUEST =
            "UPDATE proxy_request SET parcel_id = ?, requester_student_id = ?, proxy_student_id = ?, status = ?, reason = ?, requested_at = ?, reviewed_at = ?, reviewer_staff_id = ? "
                    + "WHERE id = ?";

    public static final String INSERT_EXCEPTION_RECORD =
            "INSERT INTO exception_record (parcel_id, exception_kind, description, reported_at, staff_id, resolved, resolved_at) "
                    + "VALUES (?, ?, ?, ?, ?, ?, ?)";

    public static final String UPDATE_EXCEPTION_RECORD =
            "UPDATE exception_record SET parcel_id = ?, exception_kind = ?, description = ?, reported_at = ?, staff_id = ?, resolved = ?, resolved_at = ? "
                    + "WHERE id = ?";

    public static final String INSERT_NOTICE =
            "INSERT INTO notice (student_id, parcel_id, notice_kind, title, body, created_at, read_at) "
                    + "VALUES (?, ?, ?, ?, ?, ?, ?)";

    public static final String UPDATE_NOTICE =
            "UPDATE notice SET student_id = ?, parcel_id = ?, notice_kind = ?, title = ?, body = ?, created_at = ?, read_at = ? "
                    + "WHERE id = ?";

    public static final String INSERT_AUDIT_LOG =
            "INSERT INTO audit_log (staff_id, action, target_type, target_id, detail, created_at) "
                    + "VALUES (?, ?, ?, ?, ?, ?)";

    public static final String UPDATE_AUDIT_LOG =
            "UPDATE audit_log SET staff_id = ?, action = ?, target_type = ?, target_id = ?, detail = ?, created_at = ? "
                    + "WHERE id = ?";

    public static final String INSERT_DAILY_STATS =
            "INSERT INTO daily_stats (stat_date, inbound_count, picked_count, overdue_count, exception_count, proxy_count) "
                    + "VALUES (?, ?, ?, ?, ?, ?)";

    public static final String UPDATE_DAILY_STATS =
            "UPDATE daily_stats SET stat_date = ?, inbound_count = ?, picked_count = ?, overdue_count = ?, exception_count = ?, proxy_count = ? "
                    + "WHERE id = ?";

    public static final String SELECT_STUDENT_BY_NO =
            "SELECT * FROM student WHERE student_no = ?";

    public static final String SELECT_STAFF_BY_NO =
            "SELECT * FROM staff WHERE staff_no = ?";

    public static final String SELECT_SHELF_BY_CODE =
            "SELECT * FROM shelf WHERE code = ?";

    public static final String SELECT_PARCEL_BY_TRACKING =
            "SELECT * FROM parcel WHERE tracking_no = ?";

    public static final String SELECT_PARCEL_BY_PICKUP_CODE =
            "SELECT * FROM parcel WHERE pickup_code = ?";

    public static final String SELECT_PARCELS_BY_STUDENT_AND_STATE =
            "SELECT * FROM parcel WHERE student_id = ? AND state = ? ORDER BY inbound_at";

    public static final String SELECT_PARCELS_BY_STATE =
            "SELECT * FROM parcel WHERE state = ? ORDER BY due_at";

    public static final String SELECT_NOTICES_BY_PARCEL =
            "SELECT * FROM notice WHERE parcel_id = ? ORDER BY created_at";

    public static final String SELECT_NOTICES_BY_STUDENT =
            "SELECT * FROM notice WHERE student_id = ? ORDER BY created_at DESC";

    public static final String SELECT_PROXY_REQUESTS_BY_PARCEL =
            "SELECT * FROM proxy_request WHERE parcel_id = ? ORDER BY requested_at";

    public static final String SELECT_PROXY_REQUESTS_BY_REQUESTER =
            "SELECT * FROM proxy_request WHERE requester_student_id = ? ORDER BY requested_at";

    public static final String SELECT_PROXY_REQUESTS_BY_PROXY =
            "SELECT * FROM proxy_request WHERE proxy_student_id = ? ORDER BY requested_at";

    public static final String SELECT_PROXY_REQUESTS_BY_STATUS =
            "SELECT * FROM proxy_request WHERE status = ? ORDER BY requested_at";

    public static final String SELECT_EXCEPTIONS_BY_PARCEL =
            "SELECT * FROM exception_record WHERE parcel_id = ? ORDER BY reported_at";

    public static final String SELECT_EXCEPTIONS_BY_KIND =
            "SELECT * FROM exception_record WHERE exception_kind = ? ORDER BY reported_at";

    public static final String SELECT_UNRESOLVED_EXCEPTIONS =
            "SELECT * FROM exception_record WHERE resolved = 0 ORDER BY reported_at";

    public static final String SELECT_AUDIT_LOGS_BY_STAFF =
            "SELECT * FROM audit_log WHERE staff_id = ? ORDER BY created_at DESC";

    public static final String SELECT_AUDIT_LOGS_BY_TARGET =
            "SELECT * FROM audit_log WHERE target_type = ? AND target_id = ? ORDER BY created_at DESC";

    public static final String SELECT_AUDIT_LOGS_BETWEEN =
            "SELECT * FROM audit_log WHERE created_at >= ? AND created_at < ? ORDER BY created_at DESC";

    public static final String SELECT_DAILY_STATS_BY_DATE =
            "SELECT * FROM daily_stats WHERE stat_date = ?";

    public static final String SELECT_DAILY_STATS_BETWEEN =
            "SELECT * FROM daily_stats WHERE stat_date >= ? AND stat_date <= ? ORDER BY stat_date";

    public static final String SELECT_ALL_PARCELS =
            "SELECT * FROM parcel ORDER BY inbound_at";

    public static final String SELECT_ALL_PROXY_REQUESTS =
            "SELECT * FROM proxy_request ORDER BY requested_at";

    public static final String SELECT_ALL_EXCEPTION_RECORDS =
            "SELECT * FROM exception_record ORDER BY reported_at";

    public static final String SELECT_ALL_AUDIT_LOGS =
            "SELECT * FROM audit_log ORDER BY created_at DESC";

    public static final String SELECT_ALL_DAILY_STATS =
            "SELECT * FROM daily_stats ORDER BY stat_date";

    private static final Set<String> TABLES;

    static {
        Set<String> known = new HashSet<String>();
        known.add(STUDENT);
        known.add(STAFF);
        known.add(SHELF);
        known.add(PARCEL);
        known.add(PICKUP_RECORD);
        known.add(PROXY_REQUEST);
        known.add(EXCEPTION_RECORD);
        known.add(NOTICE);
        known.add(AUDIT_LOG);
        known.add(DAILY_STATS);
        TABLES = Collections.unmodifiableSet(known);
    }

    private FSql() {
    }

    public static void requireTable(String table) {
        if (!TABLES.contains(table)) {
            throw new FDataAccessException("拒绝未知的表名: " + table);
        }
    }

    public static String selectById(String table) {
        requireTable(table);
        return "SELECT * FROM " + table + " WHERE id = ?";
    }

    public static String deleteById(String table) {
        requireTable(table);
        return "DELETE FROM " + table + " WHERE id = ?";
    }
}
