package control;

import domain.mediator.MMediator;
import java.util.Objects;

/**
 * 破损与丢失用例的控制对象。
 * 后续迭代登记破损、丢失等异常，并把包裹状态改为「异常」。
 * 只依赖中介层入口，不访问基础层，也不依赖具体实体类。
 */
public final class CDamageLost {
    private final MMediator mediator;

    public CDamageLost(MMediator mediator) {
        this.mediator = Objects.requireNonNull(mediator, "mediator");
    }

    /** 后续迭代通过该入口使用数据映射、Identity Map 和 Unit of Work。 */
    MMediator mediator() {
        return mediator;
    }
}
