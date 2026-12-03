package domain.entity;

import acquaintance.IAConstants;
import acquaintance.IAShelf;
import acquaintance.IAShelfStatus;

/**
 * 货架。occupiedCount 只保存已占用格数，分配规则在后续用例中实现。
 * 对应表 shelf。实体只携带数据，不访问中介层或基础层。
 */
public final class EShelf implements IAShelf {
    private Long id;
    private String code;
    private String area;
    private int capacity;
    private int occupiedCount;
    private IAShelfStatus status;

    @Override
    public String entityKind() {
        return IAConstants.KIND_SHELF;
    }

    @Override
    public Long getId() {
        return id;
    }

    @Override
    public void setId(Long id) {
        this.id = id;
    }

    @Override
    public String getCode() {
        return code;
    }

    @Override
    public void setCode(String code) {
        this.code = code;
    }

    @Override
    public String getArea() {
        return area;
    }

    @Override
    public void setArea(String area) {
        this.area = area;
    }

    @Override
    public int getCapacity() {
        return capacity;
    }

    @Override
    public void setCapacity(int capacity) {
        this.capacity = capacity;
    }

    @Override
    public int getOccupiedCount() {
        return occupiedCount;
    }

    @Override
    public void setOccupiedCount(int occupiedCount) {
        this.occupiedCount = occupiedCount;
    }

    @Override
    public IAShelfStatus getStatus() {
        return status;
    }

    @Override
    public void setStatus(IAShelfStatus status) {
        this.status = status;
    }

}
