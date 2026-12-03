-- 演示账号和两个货架。可重复执行：工号、学号或货架编号已存在时不再插入。
--
-- 请先执行 sql/schema.sql。若库是上一迭代建的，请重新执行 schema.sql 再执行本脚本。
-- 重新建表会清空数据。本迭代把 pickup_record.staff_id 改成可空，学生自助核销时不填工作人员。
--
-- 口令不是明文，也不写入 Java 源码。摘要是 SHA-256、UTF-8、小写十六进制，与 control.CLogin.hash 一致。
--   工作人员  工号 S001      口令 staff123
--   学生      学号 20210001  口令 student123
--   学生      学号 20210002  口令 student123   王芳，代取演示，摘要与 20210001 相同
--
-- 命令提示符：
--   mysql -u root -p campus_parcel < sql/seed-demo.sql
-- PowerShell：
--   Get-Content sql\seed-demo.sql -Raw -Encoding utf8 | mysql -u root -p campus_parcel

USE campus_parcel;

SET NAMES utf8mb4;

INSERT INTO staff (staff_no, name, phone, staff_role, password_hash, active, created_at)
SELECT 'S001', '陈站务', '13900000001', '驿站员',
       '10176e7b7b24d317acfcf8d2064cfd2f24e154f7b5a96603077d5ef813d6a6b6',
       1, NOW()
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM staff WHERE staff_no = 'S001');

INSERT INTO student (student_no, name, phone, college, major, password_hash, created_at)
SELECT '20210001', '李明', '13900000002', '计算机学院', '软件工程',
       '703b0a3d6ad75b649a28adde7d83c6251da457549263bc7ff45ec709b0a8448b',
       NOW()
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM student WHERE student_no = '20210001');

-- 代取演示的第二名学生。学号已存在时不再插入。
-- 下面这条可以单独在已经建好的 campus_parcel 上执行，不必运行 schema.sql：
--   USE campus_parcel;
--   INSERT INTO student (student_no, name, phone, college, major, password_hash, created_at)
--   SELECT '20210002', '王芳', '13900000003', '计算机学院', '软件工程',
--          '703b0a3d6ad75b649a28adde7d83c6251da457549263bc7ff45ec709b0a8448b',
--          NOW()
--   FROM DUAL
--   WHERE NOT EXISTS (SELECT 1 FROM student WHERE student_no = '20210002');
INSERT INTO student (student_no, name, phone, college, major, password_hash, created_at)
SELECT '20210002', '王芳', '13900000003', '计算机学院', '软件工程',
       '703b0a3d6ad75b649a28adde7d83c6251da457549263bc7ff45ec709b0a8448b',
       NOW()
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM student WHERE student_no = '20210002');

INSERT INTO shelf (code, area, capacity, occupied_count, status)
SELECT 'A-01', '东区', 20, 0, '可用'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM shelf WHERE code = 'A-01');

INSERT INTO shelf (code, area, capacity, occupied_count, status)
SELECT 'B-01', '西区', 20, 0, '可用'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM shelf WHERE code = 'B-01');
