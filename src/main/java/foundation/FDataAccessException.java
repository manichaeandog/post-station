package foundation;

/**
 * 基础层的数据访问失败。不携带 JDBC 类型，上层只需阅读消息。
 */
public final class FDataAccessException extends RuntimeException {
    public FDataAccessException(String message) {
        super(message);
    }

    public FDataAccessException(String message, Throwable cause) {
        super(message, cause);
    }
}
