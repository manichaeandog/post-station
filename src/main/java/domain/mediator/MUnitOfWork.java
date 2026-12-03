package domain.mediator;

import acquaintance.IAEntity;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Unit of Work：先在内存中登记新建、修改和删除，提交时按这个顺序各写一次。
 * 登记按对象实例而不是 equals 区分。JDBC 事务由 {@link MMediator#commit()} 包在本次提交外面。
 */
public final class MUnitOfWork {
    private final MWriteGateway gateway;
    private final Set<IAEntity> created = Collections.newSetFromMap(new IdentityHashMap<IAEntity, Boolean>());
    private final Set<IAEntity> dirty = Collections.newSetFromMap(new IdentityHashMap<IAEntity, Boolean>());
    private final Set<IAEntity> removed = Collections.newSetFromMap(new IdentityHashMap<IAEntity, Boolean>());

    public MUnitOfWork(MWriteGateway gateway) {
        this.gateway = Objects.requireNonNull(gateway, "gateway");
    }

    public void registerNew(IAEntity entity) {
        Objects.requireNonNull(entity, "entity");
        if (entity.getId() != null) {
            throw new IllegalStateException("已有主键的对象不能登记为新建");
        }
        if (removed.contains(entity)) {
            throw new IllegalStateException("已登记删除的对象不能再登记为新建");
        }
        if (dirty.contains(entity)) {
            throw new IllegalStateException("已登记修改的对象不能再登记为新建");
        }
        created.add(entity);
    }

    /**
     * 新建对象本身就会被插入，不再单独登记修改。
     * 已登记删除的对象保持删除，忽略之后的修改。
     */
    public void registerDirty(IAEntity entity) {
        Objects.requireNonNull(entity, "entity");
        if (removed.contains(entity) || created.contains(entity)) {
            return;
        }
        if (entity.getId() == null) {
            throw new IllegalStateException("没有主键的对象应登记为新建，不能登记为修改");
        }
        dirty.add(entity);
    }

    /**
     * 尚未插入的新建对象被删除时，直接忘掉它，不访问数据库。
     */
    public void registerRemoved(IAEntity entity) {
        Objects.requireNonNull(entity, "entity");
        if (created.remove(entity)) {
            return;
        }
        if (entity.getId() == null) {
            throw new IllegalStateException("没有主键的对象不能登记为删除");
        }
        dirty.remove(entity);
        removed.add(entity);
    }

    public boolean hasChanges() {
        return !created.isEmpty() || !dirty.isEmpty() || !removed.isEmpty();
    }

    /**
     * 按插入、更新、删除的顺序写出。写出过程中失败时保留登记，便于调用方看到这次提交没有完成。
     */
    public void commit() {
        List<IAEntity> toInsert = new ArrayList<IAEntity>(created);
        List<IAEntity> toUpdate = new ArrayList<IAEntity>(dirty);
        List<IAEntity> toDelete = new ArrayList<IAEntity>(removed);
        for (IAEntity entity : toInsert) {
            gateway.insert(entity);
        }
        for (IAEntity entity : toUpdate) {
            gateway.update(entity);
        }
        for (IAEntity entity : toDelete) {
            gateway.delete(entity);
        }
        created.clear();
        dirty.clear();
        removed.clear();
    }

    /** 丢掉尚未写出的登记，不调用网关。 */
    public void rollback() {
        created.clear();
        dirty.clear();
        removed.clear();
    }
}
