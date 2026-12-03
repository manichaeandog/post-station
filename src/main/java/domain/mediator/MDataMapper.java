package domain.mediator;

import acquaintance.IAEntity;
import foundation.FConnectionManager;
import foundation.FDataAccessException;
import foundation.FQuery;
import foundation.FRow;
import foundation.FSql;
import java.util.ArrayList;
import java.util.List;

/**
 * 数据映射器。子类只描述一张表的列与实体字段如何对应，SQL 文本在基础层。
 */
public abstract class MDataMapper<E extends IAEntity> {
    private final String table;
    private final String insertSql;
    private final String updateSql;

    protected MDataMapper(String table, String insertSql, String updateSql) {
        this.table = table;
        this.insertSql = insertSql;
        this.updateSql = updateSql;
    }

    public final String table() {
        return table;
    }

    public final List<E> query(FConnectionManager database, String sql, Object... args) {
        List<FRow> rows = FQuery.query(database, sql, args);
        List<E> found = new ArrayList<E>();
        for (FRow row : rows) {
            found.add(fromRow(row));
        }
        return found;
    }

    public final E findById(FConnectionManager database, long id) {
        List<FRow> rows = FQuery.query(database, FSql.selectById(table), Long.valueOf(id));
        if (rows.isEmpty()) {
            return null;
        }
        if (rows.size() != 1) {
            throw new FDataAccessException("主键查询返回了 " + rows.size() + " 行：" + table);
        }
        return fromRow(rows.get(0));
    }

    public final void insertRow(FConnectionManager database, IAEntity entity) {
        E typed = cast(entity);
        long id = FQuery.insert(database, insertSql, insertArgs(typed));
        typed.setId(Long.valueOf(id));
    }

    public final void updateRow(FConnectionManager database, IAEntity entity) {
        E typed = cast(entity);
        if (typed.getId() == null) {
            throw new IllegalArgumentException("更新要求对象已有主键");
        }
        FQuery.execute(database, updateSql, updateArgs(typed));
    }

    public final void deleteRow(FConnectionManager database, IAEntity entity) {
        if (entity.getId() == null) {
            throw new IllegalArgumentException("删除要求对象已有主键");
        }
        FQuery.execute(database, FSql.deleteById(table), entity.getId());
    }

    protected abstract E fromRow(FRow row);

    protected abstract Object[] insertArgs(E entity);

    protected abstract Object[] updateArgs(E entity);

    @SuppressWarnings("unchecked")
    private E cast(IAEntity entity) {
        return (E) entity;
    }
}
