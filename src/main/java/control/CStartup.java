package control;

import acquaintance.IADatabaseStatus;
import acquaintance.IAStationStore;
import domain.mediator.MMediator;
import java.util.Objects;

/**
 * 启动检查。只确认配置文件和数据库能否连通，不登录，也不加载业务数据。
 */
public final class CStartup {
    private final IAStationStore store;

    public CStartup() {
        this(new MMediator());
    }

    public CStartup(IAStationStore store) {
        this.store = Objects.requireNonNull(store, "store");
    }

    public IADatabaseStatus databaseStatus() {
        return store.databaseStatus();
    }

    public void shutdown() {
        store.close();
    }
}
