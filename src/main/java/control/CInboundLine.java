package control;

/**
 * 批量入库中的一行。表示层把表格里的一行交给 {@link CInbound#receiveBatch}。
 */
public class CInboundLine {
    private final String trackingNo;
    private final String studentNo;
    private final String carrier;
    private final Integer weightGrams;
    private final String remark;

    public CInboundLine(String trackingNo, String studentNo, String carrier, Integer weightGrams) {
        this(trackingNo, studentNo, carrier, weightGrams, null);
    }

    public CInboundLine(String trackingNo, String studentNo, String carrier, Integer weightGrams, String remark) {
        this.trackingNo = trackingNo;
        this.studentNo = studentNo;
        this.carrier = carrier;
        this.weightGrams = weightGrams;
        this.remark = remark;
    }

    public String trackingNo() {
        return trackingNo;
    }

    public String studentNo() {
        return studentNo;
    }

    public String carrier() {
        return carrier;
    }

    public Integer weightGrams() {
        return weightGrams;
    }

    public String remark() {
        return remark;
    }
}
