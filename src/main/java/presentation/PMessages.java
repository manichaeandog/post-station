package presentation;

import control.CRuleException;

/** 把控制层拒绝的原因整理成界面上的一句话。 */
final class PMessages {
    private PMessages() {
    }

    static String text(Throwable cause) {
        if (cause instanceof CRuleException) {
            return cause.getMessage();
        }
        if (cause == null || cause.getMessage() == null || cause.getMessage().isBlank()) {
            return "操作没有完成。";
        }
        return cause.getMessage();
    }
}
