package domain.entity;

import acquaintance.IAConstants;
import acquaintance.IAStudent;
import java.time.LocalDateTime;

/**
 * 学生，包裹的收件人。
 * 对应表 student。实体只携带数据，不访问中介层或基础层。
 */
public final class EStudent implements IAStudent {
    private Long id;
    private String studentNo;
    private String name;
    private String phone;
    private String college;
    private String major;
    private String passwordHash;
    private LocalDateTime createdAt;

    @Override
    public String entityKind() {
        return IAConstants.KIND_STUDENT;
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
    public String getStudentNo() {
        return studentNo;
    }

    @Override
    public void setStudentNo(String studentNo) {
        this.studentNo = studentNo;
    }

    @Override
    public String getName() {
        return name;
    }

    @Override
    public void setName(String name) {
        this.name = name;
    }

    @Override
    public String getPhone() {
        return phone;
    }

    @Override
    public void setPhone(String phone) {
        this.phone = phone;
    }

    @Override
    public String getCollege() {
        return college;
    }

    @Override
    public void setCollege(String college) {
        this.college = college;
    }

    @Override
    public String getMajor() {
        return major;
    }

    @Override
    public void setMajor(String major) {
        this.major = major;
    }

    @Override
    public String getPasswordHash() {
        return passwordHash;
    }

    @Override
    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    @Override
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    @Override
    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

}
