package domain.entity;

import acquaintance.IAConstants;
import acquaintance.IANotice;
import acquaintance.IANoticeKind;
import java.time.LocalDateTime;

/**
 * 发给学生的通知，例如到件、超时和异常。发送动作在后续用例中实现。
 * 对应表 notice。实体只携带数据，不访问中介层或基础层。
 */
public final class ENotice implements IANotice {
    private Long id;
    private Long studentId;
    private Long parcelId;
    private IANoticeKind kind;
    private String title;
    private String body;
    private LocalDateTime createdAt;
    private LocalDateTime readAt;

    @Override
    public String entityKind() {
        return IAConstants.KIND_NOTICE;
    }

    @Override
    public Long getId() {
        return id;
    }

    @Override
    public void setId(Long id) {
        this.id = id;
    }

    @Override
    public Long getStudentId() {
        return studentId;
    }

    @Override
    public void setStudentId(Long studentId) {
        this.studentId = studentId;
    }

    @Override
    public Long getParcelId() {
        return parcelId;
    }

    @Override
    public void setParcelId(Long parcelId) {
        this.parcelId = parcelId;
    }

    @Override
    public IANoticeKind getKind() {
        return kind;
    }

    @Override
    public void setKind(IANoticeKind kind) {
        this.kind = kind;
    }

    @Override
    public String getTitle() {
        return title;
    }

    @Override
    public void setTitle(String title) {
        this.title = title;
    }

    @Override
    public String getBody() {
        return body;
    }

    @Override
    public void setBody(String body) {
        this.body = body;
    }

    @Override
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    @Override
    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    @Override
    public LocalDateTime getReadAt() {
        return readAt;
    }

    @Override
    public void setReadAt(LocalDateTime readAt) {
        this.readAt = readAt;
    }

}
