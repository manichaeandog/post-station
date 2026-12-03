package acquaintance;

/**
 * 启动检查的结果。
 * 定义在 acquaintance，表示层可以显示它，而不必依赖中介层或基础层的具体类。
 */
public interface IADatabaseStatus {
    /** 配置可用且已连上 MySQL 时为 true。 */
    boolean ready();

    /** 给人看的说明。未就绪时说明缺什么，不包含口令。 */
    String message();
}
