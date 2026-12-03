package acquaintance;

/**
 * 货架。occupiedCount 只保存已占用格数，分配规则在后续用例中实现。
 * 表示层和控制层依赖本接口，不依赖具体类 EShelf。
 */
public interface IAShelf extends IAEntity {
    String getCode();

    void setCode(String code);

    String getArea();

    void setArea(String area);

    int getCapacity();

    void setCapacity(int capacity);

    int getOccupiedCount();

    void setOccupiedCount(int occupiedCount);

    IAShelfStatus getStatus();

    void setStatus(IAShelfStatus status);

}
