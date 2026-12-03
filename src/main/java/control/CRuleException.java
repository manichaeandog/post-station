package control;

/**
 * 用例规则不通过。消息可以直接显示给操作的人。
 */
public final class CRuleException extends RuntimeException {
    public CRuleException(String message) {
        super(message);
    }
}
