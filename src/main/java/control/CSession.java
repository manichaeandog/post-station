package control;

import acquaintance.IADatabaseStatus;
import acquaintance.IAStationStore;
import domain.mediator.MMediator;
import java.util.Objects;

/**
 * 控制层的组合根。界面只创建它，从而不接触中介层。
 * 同一次进入共用一个仓储，所以上架能看见刚刚入库的包裹。
 */
public final class CSession {
    private final CStartup startup;
    private final CLogin login;
    private final CInbound inbound;
    private final CShelf shelf;
    private final CPickupCode pickupCode;
    private final CNotice notice;
    private final CCheckout checkout;
    private final COverdue overdue;
    private final CProxyPickup proxy;
    private final CInterceptReturn interceptReturn;
    private final CDamageLost damageLost;
    private final CAudit audit;
    private final CReport report;

    public CSession() {
        this(new MMediator());
    }

    public CSession(IAStationStore store) {
        IAStationStore shared = Objects.requireNonNull(store, "store");
        this.startup = new CStartup(shared);
        this.login = new CLogin(shared);
        this.inbound = new CInbound(shared);
        this.shelf = new CShelf(shared);
        this.pickupCode = new CPickupCode(shared);
        this.notice = new CNotice(shared);
        this.checkout = new CCheckout(shared);
        this.overdue = new COverdue(shared);
        this.proxy = new CProxyPickup(shared);
        this.interceptReturn = new CInterceptReturn(shared);
        this.damageLost = new CDamageLost(shared);
        this.audit = new CAudit(shared);
        this.report = new CReport(shared);
    }

    public IADatabaseStatus databaseStatus() {
        return startup.databaseStatus();
    }

    public void shutdown() {
        startup.shutdown();
    }

    public CLogin login() {
        return login;
    }

    public CInbound inbound() {
        return inbound;
    }

    public CShelf shelf() {
        return shelf;
    }

    public CPickupCode pickupCode() {
        return pickupCode;
    }

    public CNotice notice() {
        return notice;
    }

    public CCheckout checkout() {
        return checkout;
    }

    public COverdue overdue() {
        return overdue;
    }

    public CProxyPickup proxy() {
        return proxy;
    }

    public CInterceptReturn intercept() {
        return interceptReturn;
    }

    public CInterceptReturn interceptReturn() {
        return interceptReturn;
    }

    public CDamageLost damageLost() {
        return damageLost;
    }

    public CAudit audit() {
        return audit;
    }

    public CReport report() {
        return report;
    }
}
