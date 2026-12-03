package presentation;

import acquaintance.IAConstants;

/** 关于本迭代的说明，状态页和登录页共用。 */
final class PAboutText {
    static final String BODY =
            "这一迭代打通一条闭环：入库 → 上架并生成取件码 → 到件通知 → 学生凭取件码核销。\n"
                    + "登录只用来进入工作人员或学生，没有更细的权限。\n\n"
                    + "超时提醒已实现：待取且已过应取时间的包裹改为「超时」，并给该生发一封超时通知。\n"
                    + "代取已实现：学生在「代取」页提交或完成，工作人员在待审列表里通过或拒绝。通过后给代取学生发一封「系统」通知。\n"
                    + "批量入库、拦截退回、破损丢失、审计查询和日报已实现：工作人员页有对应页签。拦截演示用 YT2101，破损演示用 YT2102，批量入库可用 YT3001 起。\n\n"
                    + "允许的依赖：\n"
                    + "presentation → control → domain.mediator → domain.entity / foundation\n"
                    + "各层都可以依赖 acquaintance。foundation 不向上依赖。\n"
                    + "控制层不访问 foundation，也不依赖具体的 E* 类。\n\n"
                    + "数据库：" + IAConstants.DATABASE_NAME + "\n"
                    + "配置：" + IAConstants.CONFIG_PATH + "\n"
                    + "建库脚本：" + IAConstants.SCHEMA_PATH + "\n"
                    + "演示数据：sql/seed-demo.sql";

    private PAboutText() {
    }
}
