package control;

import domain.mediator.MMediator;
import java.util.Objects;

/**
 * 报表用例的控制对象。
 * 后续迭代按日汇总入库、取件、超时、异常和代取数量。
 * 只依赖中介层入口，不访问基础层，也不依赖具体实体类。
 */
public final class CReport {
    private final MMediator mediator;

    public CReport(MMediator mediator) {
        this.mediator = Objects.requireNonNull(mediator, "mediator");
    }

    /** 后续迭代通过该入口使用数据映射、Identity Map 和 Unit of Work。 */
    MMediator mediator() {
        return mediator;
    }
}
