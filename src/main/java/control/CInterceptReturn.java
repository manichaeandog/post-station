package control;

import domain.mediator.MMediator;
import java.util.Objects;

/**
 * 拦截与退回用例的控制对象。
 * 后续迭代办理拦截、退回，并把包裹状态改为「退回」。
 * 只依赖中介层入口，不访问基础层，也不依赖具体实体类。
 */
public final class CInterceptReturn {
    private final MMediator mediator;

    public CInterceptReturn(MMediator mediator) {
        this.mediator = Objects.requireNonNull(mediator, "mediator");
    }

    /** 后续迭代通过该入口使用数据映射、Identity Map 和 Unit of Work。 */
    MMediator mediator() {
        return mediator;
    }
}
