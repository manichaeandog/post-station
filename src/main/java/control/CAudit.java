package control;

import domain.mediator.MMediator;
import java.util.Objects;

/**
 * 审计用例的控制对象。
 * 后续迭代记录并查询工作人员的关键操作。
 * 只依赖中介层入口，不访问基础层，也不依赖具体实体类。
 */
public final class CAudit {
    private final MMediator mediator;

    public CAudit(MMediator mediator) {
        this.mediator = Objects.requireNonNull(mediator, "mediator");
    }

    /** 后续迭代通过该入口使用数据映射、Identity Map 和 Unit of Work。 */
    MMediator mediator() {
        return mediator;
    }
}
