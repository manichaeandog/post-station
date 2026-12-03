package control;

import acquaintance.IAStationStore;

/** 用例在改完对象后提交一次。失败时丢掉尚未写出的登记。 */
final class CTransactions {
    private CTransactions() {
    }

    static void commit(IAStationStore store) {
        try {
            store.commit();
        } catch (RuntimeException ex) {
            try {
                store.rollback();
            } catch (RuntimeException ignored) {
                // 保留原来的失败原因。
            }
            throw ex;
        }
    }
}
