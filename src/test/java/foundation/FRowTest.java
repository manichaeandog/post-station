package foundation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class FRowTest {
    @Test
    void readsNumbersBooleansAndSqlDatesWithoutLeavingJdbcTypes() {
        LocalDateTime inbound = LocalDateTime.of(2026, 3, 1, 9, 30);
        Map<String, Object> values = new LinkedHashMap<String, Object>();
        values.put("id", Long.valueOf(4L));
        values.put("weight_grams", Integer.valueOf(800));
        values.put("active", Integer.valueOf(1));
        values.put("resolved", Boolean.FALSE);
        values.put("remark", null);
        values.put("inbound_at", Timestamp.valueOf(inbound));
        values.put("stat_date", java.sql.Date.valueOf(LocalDate.of(2026, 3, 1)));
        FRow row = new FRow(values);

        assertEquals(Long.valueOf(4L), row.longRequired("id"));
        assertEquals(800, row.intRequired("weight_grams"));
        assertTrue(row.bool("active"));
        assertFalse(row.bool("resolved"));
        assertNull(row.string("remark"));
        assertEquals(inbound, row.dateTimeRequired("inbound_at"));
        assertEquals(LocalDate.of(2026, 3, 1), row.dateRequired("stat_date"));
    }

    @Test
    void missingColumnIsAnError() {
        FRow row = new FRow(new LinkedHashMap<String, Object>());

        assertThrows(FDataAccessException.class, () -> row.string("student_no"));
    }
}
