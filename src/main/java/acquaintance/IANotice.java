package acquaintance;

import java.time.LocalDateTime;

/**
 * 发给学生的通知，例如到件、超时和异常。发送动作在后续用例中实现。
 * 表示层和控制层依赖本接口，不依赖具体类 ENotice。
 */
public interface IANotice extends IAEntity {
    Long getStudentId();

    void setStudentId(Long studentId);

    Long getParcelId();

    void setParcelId(Long parcelId);

    IANoticeKind getKind();

    void setKind(IANoticeKind kind);

    String getTitle();

    void setTitle(String title);

    String getBody();

    void setBody(String body);

    LocalDateTime getCreatedAt();

    void setCreatedAt(LocalDateTime createdAt);

    LocalDateTime getReadAt();

    void setReadAt(LocalDateTime readAt);

}
