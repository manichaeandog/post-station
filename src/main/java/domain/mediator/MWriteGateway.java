package domain.mediator;

import acquaintance.IAEntity;

/**
 * Unit of Work 写出变更时调用的端口。
 * 生产实现走数据映射器和基础层；单元测试提供只记录调用的实现，因此测试不需要 MySQL。
 */
public interface MWriteGateway {
    void insert(IAEntity entity);

    void update(IAEntity entity);

    void delete(IAEntity entity);
}
