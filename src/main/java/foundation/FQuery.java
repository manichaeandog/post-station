package foundation;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 执行基础层里的 SQL。连接由 {@link FConnectionManager} 持有，本类不决定事务边界。
 */
public final class FQuery {
    private FQuery() {
    }

    public static List<FRow> query(FConnectionManager database, String sql, Object... args) {
        try (PreparedStatement statement = prepare(database.connection(), sql, args);
                ResultSet result = statement.executeQuery()) {
            return read(result);
        } catch (SQLException ex) {
            throw new FDataAccessException("查询失败：" + ex.getMessage(), ex);
        }
    }

    public static int execute(FConnectionManager database, String sql, Object... args) {
        try (PreparedStatement statement = prepare(database.connection(), sql, args)) {
            return statement.executeUpdate();
        } catch (SQLException ex) {
            throw new FDataAccessException("更新失败：" + ex.getMessage(), ex);
        }
    }

    public static long insert(FConnectionManager database, String sql, Object... args) {
        Connection connection = database.connection();
        try (PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bind(statement, args);
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new FDataAccessException("插入未返回主键");
                }
                return keys.getLong(1);
            }
        } catch (SQLException ex) {
            throw new FDataAccessException("插入失败：" + ex.getMessage(), ex);
        }
    }

    private static PreparedStatement prepare(Connection connection, String sql, Object[] args) throws SQLException {
        PreparedStatement statement = connection.prepareStatement(sql);
        try {
            bind(statement, args);
            return statement;
        } catch (SQLException ex) {
            statement.close();
            throw ex;
        }
    }

    private static void bind(PreparedStatement statement, Object[] args) throws SQLException {
        if (args == null) {
            return;
        }
        for (int i = 0; i < args.length; i++) {
            Object arg = args[i];
            int index = i + 1;
            if (arg == null) {
                statement.setNull(index, Types.NULL);
            } else if (arg instanceof LocalDateTime dateTime) {
                statement.setTimestamp(index, Timestamp.valueOf(dateTime));
            } else if (arg instanceof LocalDate date) {
                statement.setDate(index, Date.valueOf(date));
            } else if (arg instanceof Boolean flag) {
                statement.setInt(index, flag.booleanValue() ? 1 : 0);
            } else {
                statement.setObject(index, arg);
            }
        }
    }

    private static List<FRow> read(ResultSet result) throws SQLException {
        ResultSetMetaData meta = result.getMetaData();
        int columns = meta.getColumnCount();
        List<FRow> rows = new ArrayList<FRow>();
        while (result.next()) {
            Map<String, Object> values = new LinkedHashMap<String, Object>();
            for (int i = 1; i <= columns; i++) {
                values.put(meta.getColumnLabel(i), result.getObject(i));
            }
            rows.add(new FRow(values));
        }
        return rows;
    }
}
