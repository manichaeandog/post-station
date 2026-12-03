package foundation;

import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;

/**
 * 一行查询结果。列名与 sql/schema.sql 中的列名一致。中介层只看到普通 Java 值，看不到 JDBC 类型。
 */
public final class FRow {
    private final Map<String, Object> values;

    FRow(Map<String, Object> values) {
        this.values = values;
    }

    public String string(String column) {
        Object value = raw(column);
        if (value == null) {
            return null;
        }
        if (value instanceof String text) {
            return text;
        }
        throw new FDataAccessException("列 " + column + " 不是字符串：" + value.getClass().getName());
    }

    public String stringRequired(String column) {
        String value = string(column);
        if (value == null) {
            throw new FDataAccessException("列 " + column + " 不应为空");
        }
        return value;
    }

    public Long longValue(String column) {
        Object value = raw(column);
        if (value == null) {
            return null;
        }
        if (value instanceof Number number) {
            return Long.valueOf(number.longValue());
        }
        throw new FDataAccessException("列 " + column + " 不是整数：" + value.getClass().getName());
    }

    public Long longRequired(String column) {
        Long value = longValue(column);
        if (value == null) {
            throw new FDataAccessException("列 " + column + " 不应为空");
        }
        return value;
    }

    public Integer intValue(String column) {
        Long value = longValue(column);
        if (value == null) {
            return null;
        }
        return Integer.valueOf(Math.toIntExact(value.longValue()));
    }

    public int intRequired(String column) {
        Integer value = intValue(column);
        if (value == null) {
            throw new FDataAccessException("列 " + column + " 不应为空");
        }
        return value.intValue();
    }

    public boolean bool(String column) {
        Object value = raw(column);
        if (value == null) {
            return false;
        }
        if (value instanceof Boolean flag) {
            return flag.booleanValue();
        }
        if (value instanceof Number number) {
            return number.intValue() != 0;
        }
        throw new FDataAccessException("列 " + column + " 不是布尔值：" + value.getClass().getName());
    }

    public LocalDateTime dateTime(String column) {
        Object value = raw(column);
        if (value == null) {
            return null;
        }
        if (value instanceof Timestamp timestamp) {
            return timestamp.toLocalDateTime();
        }
        if (value instanceof LocalDateTime dateTime) {
            return dateTime;
        }
        throw new FDataAccessException("列 " + column + " 不是日期时间：" + value.getClass().getName());
    }

    public LocalDateTime dateTimeRequired(String column) {
        LocalDateTime value = dateTime(column);
        if (value == null) {
            throw new FDataAccessException("列 " + column + " 不应为空");
        }
        return value;
    }

    public LocalDate date(String column) {
        Object value = raw(column);
        if (value == null) {
            return null;
        }
        if (value instanceof java.sql.Date sqlDate) {
            return sqlDate.toLocalDate();
        }
        if (value instanceof LocalDate date) {
            return date;
        }
        throw new FDataAccessException("列 " + column + " 不是日期：" + value.getClass().getName());
    }

    public LocalDate dateRequired(String column) {
        LocalDate value = date(column);
        if (value == null) {
            throw new FDataAccessException("列 " + column + " 不应为空");
        }
        return value;
    }

    private Object raw(String column) {
        if (!values.containsKey(column)) {
            throw new FDataAccessException("结果集中没有列 " + column);
        }
        return values.get(column);
    }
}
