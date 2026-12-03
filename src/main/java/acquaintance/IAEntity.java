package acquaintance;

/**
 * 持久化对象的公共接口。
 * 具体类位于 domain.entity。对象是否为同一个实例，由中介层 Identity Map
 * 按 entityKind 与主键判断，实体本身不按业务字段实现 equals。
 */
public interface IAEntity {
    Long getId();

    void setId(Long id);

    /**
     * 实体种类，取 {@link IAConstants} 中的 KIND_*，并与数据表同名。
     */
    String entityKind();
}
