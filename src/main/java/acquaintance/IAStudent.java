package acquaintance;

import java.time.LocalDateTime;

/**
 * 学生，包裹的收件人。
 * 表示层和控制层依赖本接口，不依赖具体类 EStudent。
 */
public interface IAStudent extends IAEntity {
    String getStudentNo();

    void setStudentNo(String studentNo);

    String getName();

    void setName(String name);

    String getPhone();

    void setPhone(String phone);

    String getCollege();

    void setCollege(String college);

    String getMajor();

    void setMajor(String major);

    String getPasswordHash();

    void setPasswordHash(String passwordHash);

    LocalDateTime getCreatedAt();

    void setCreatedAt(LocalDateTime createdAt);

}
