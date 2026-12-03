package architecture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import acquaintance.IAConstants;
import acquaintance.IAExceptionKind;
import acquaintance.IANoticeKind;
import acquaintance.IAParcelState;
import acquaintance.IAProxyStatus;
import acquaintance.IAShelfStatus;
import acquaintance.IAStaffRole;
import foundation.FSql;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import org.junit.jupiter.api.Test;

class SchemaContractTest {
    @Test
    void schemaCreatesEachMappedTableAndTheParcelStates() throws Exception {
        String sql = Files.readString(Path.of(IAConstants.SCHEMA_PATH));

        for (String table : new String[] {
            FSql.STUDENT, FSql.STAFF, FSql.SHELF, FSql.PARCEL, FSql.PICKUP_RECORD,
            FSql.PROXY_REQUEST, FSql.EXCEPTION_RECORD, FSql.NOTICE, FSql.AUDIT_LOG, FSql.DAILY_STATS
        }) {
            assertTrue(sql.contains("CREATE TABLE " + table), table);
        }
        assertTrue(sql.contains("CREATE DATABASE IF NOT EXISTS " + IAConstants.DATABASE_NAME));
        assertCheckContains(sql, "chk_parcel_state", IAParcelState.values());
        assertCheckContains(sql, "chk_staff_staff_role", IAStaffRole.values());
        assertCheckContains(sql, "chk_shelf_status", IAShelfStatus.values());
        assertCheckContains(sql, "chk_proxy_request_status", IAProxyStatus.values());
        assertCheckContains(sql, "chk_exception_record_exception_kind", IAExceptionKind.values());
        assertCheckContains(sql, "chk_notice_notice_kind", IANoticeKind.values());
    }

    @Test
    void shippedConfigTemplateHasPlaceholdersAndTheDatabaseName() throws Exception {
        Properties template = new Properties();
        template.load(Files.newBufferedReader(Path.of("src/main/resources/database.properties")));
        Properties local = new Properties();
        local.load(Files.newBufferedReader(Path.of(IAConstants.CONFIG_PATH)));

        assertEquals(IAConstants.DATABASE_NAME, template.getProperty("db.name"));
        assertEquals("CHANGE_ME", template.getProperty("db.user"));
        assertEquals("CHANGE_ME", template.getProperty("db.password"));
        assertEquals("localhost", template.getProperty("db.host"));
        assertEquals("3306", template.getProperty("db.port"));
        for (String key : new String[] {"db.host", "db.port", "db.name", "db.user", "db.password"}) {
            assertTrue(local.getProperty(key) != null && !local.getProperty(key).isBlank(), key);
        }
    }

    private static void assertCheckContains(String sql, String constraint, Enum<?>[] values) {
        int start = sql.indexOf(constraint);
        assertTrue(start >= 0, constraint);
        int end = sql.indexOf(')', start);
        String clause = sql.substring(start, end);
        for (Enum<?> value : values) {
            String label = labelOf(value);
            assertTrue(clause.contains("'" + label + "'"), label);
        }
    }

    private static String labelOf(Enum<?> value) {
        if (value instanceof IAParcelState state) {
            return state.label();
        }
        if (value instanceof IAStaffRole role) {
            return role.label();
        }
        if (value instanceof IAShelfStatus status) {
            return status.label();
        }
        if (value instanceof IAProxyStatus status) {
            return status.label();
        }
        if (value instanceof IAExceptionKind kind) {
            return kind.label();
        }
        if (value instanceof IANoticeKind kind) {
            return kind.label();
        }
        throw new IllegalArgumentException(value.getClass().getName());
    }
}
