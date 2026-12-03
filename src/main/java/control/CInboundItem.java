package control;

/**
 * 批量入库中的一行，与 {@link CInboundLine} 相同。
 * 已有界面按这个类名构造行；新代码也可以使用 {@link CInboundLine}。
 */
public final class CInboundItem extends CInboundLine {
    public CInboundItem(String trackingNo, String studentNo, String carrier, Integer weightGrams) {
        super(trackingNo, studentNo, carrier, weightGrams);
    }

    public CInboundItem(String trackingNo, String studentNo, String carrier, Integer weightGrams, String remark) {
        super(trackingNo, studentNo, carrier, weightGrams, remark);
    }
}
