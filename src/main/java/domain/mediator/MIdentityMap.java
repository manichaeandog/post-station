package domain.mediator;

import acquaintance.IAEntity;
import java.util.HashMap;
import java.util.Map;

/**
 * Identity Map：同一种类、同一个主键在一次会话中只保留一个实例。
 */
public final class MIdentityMap {
    private final Map<MObjectKey, IAEntity> objects = new HashMap<MObjectKey, IAEntity>();

    public IAEntity get(String kind, long id) {
        return objects.get(new MObjectKey(kind, id));
    }

    public boolean contains(String kind, long id) {
        return objects.containsKey(new MObjectKey(kind, id));
    }

    /**
     * 放入已持久化的对象。同一个实例重复放入没有影响；
     * 同一主键的另一个实例会被拒绝，避免会话里出现两份拷贝。
     */
    public void put(IAEntity entity) {
        if (entity.getId() == null) {
            throw new IllegalArgumentException("未分配主键的对象不能放入 Identity Map");
        }
        MObjectKey key = new MObjectKey(entity.entityKind(), entity.getId().longValue());
        IAEntity existing = objects.get(key);
        if (existing != null && existing != entity) {
            throw new IllegalStateException(
                    "Identity Map 中已有另一个 " + key.kind() + "#" + key.id() + " 实例");
        }
        objects.put(key, entity);
    }

    public void remove(String kind, long id) {
        objects.remove(new MObjectKey(kind, id));
    }

    public void clear() {
        objects.clear();
    }

    public int size() {
        return objects.size();
    }
}
