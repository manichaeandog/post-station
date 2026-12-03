package foundation;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * MySQL 连接与事务边界。业务代码不直接使用本类，由中介层在提交 Unit of Work 时调用。
 */
public final class FConnectionManager implements AutoCloseable {
    private final FDbConfig config;
    private Connection connection;
    private boolean transactionOpen;

    private FConnectionManager(FDbConfig config) {
        this.config = config;
    }

    public static FConnectionManager open(FDbConfig config) {
        return new FConnectionManager(config);
    }

    /**
     * 确认账号可以连上服务器。不要求业务表已经存在；表由 sql/schema.sql 创建。
     */
    public void probe() {
        FQuery.query(this, "SELECT 1");
    }

    public void begin() {
        try {
            Connection current = connection();
            current.setAutoCommit(false);
            transactionOpen = true;
        } catch (SQLException ex) {
            throw new FDataAccessException("无法开始事务：" + ex.getMessage(), ex);
        }
    }

    public void commit() {
        try {
            Connection current = connection();
            current.commit();
            current.setAutoCommit(true);
            transactionOpen = false;
        } catch (SQLException ex) {
            throw new FDataAccessException("提交事务失败：" + ex.getMessage(), ex);
        }
    }

    public void rollback() {
        if (connection == null || !transactionOpen) {
            return;
        }
        try {
            connection.rollback();
            connection.setAutoCommit(true);
            transactionOpen = false;
        } catch (SQLException ex) {
            throw new FDataAccessException("回滚事务失败：" + ex.getMessage(), ex);
        }
    }

    @Override
    public void close() {
        if (connection == null) {
            return;
        }
        try {
            connection.close();
        } catch (SQLException ex) {
            throw new FDataAccessException("关闭数据库连接失败：" + ex.getMessage(), ex);
        } finally {
            connection = null;
            transactionOpen = false;
        }
    }

    Connection connection() {
        if (connection != null) {
            return connection;
        }
        try {
            connection = DriverManager.getConnection(config.jdbcUrl(), config.user(), config.password());
            return connection;
        } catch (SQLException ex) {
            String driverMessage = ex.getMessage() == null ? ex.toString() : ex.getMessage();
            if (driverMessage.toLowerCase().contains("no suitable driver")) {
                throw new FDataAccessException(
                        "找不到 MySQL 驱动。请在项目根目录用 mvn exec:java 启动，以便带上 MySQL Connector/J。",
                        ex);
            }
            throw new FDataAccessException(config.connectionFailureMessage(driverMessage), ex);
        }
    }
}
