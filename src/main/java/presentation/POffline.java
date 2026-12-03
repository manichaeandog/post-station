package presentation;

import acquaintance.IADatabaseStatus;

/** 检查过程本身失败时，给状态页一条不含口令的说明。 */
final class POffline implements IADatabaseStatus {
    private final String message;

    private POffline(String message) {
        this.message = message;
    }

    static IADatabaseStatus interrupted() {
        return new POffline("数据库检查被中断。");
    }

    static IADatabaseStatus failed(String message) {
        return new POffline("数据库检查失败：" + message);
    }

    @Override
    public boolean ready() {
        return false;
    }

    @Override
    public String message() {
        return message;
    }
}
