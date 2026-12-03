-- 演示账号、货架，以及五个待完成用例所需的示例数据。
-- 可重复执行：工号、学号、货架编号、运单号或已有统计日已存在时不再插入。
--
-- 请先执行 sql/schema.sql。若库是上一迭代建的，请重新执行 schema.sql 再执行本脚本。
-- 重新建表会清空数据。本迭代把 pickup_record.staff_id 改成可空，学生自助核销时不填工作人员。
--
-- 口令不是明文，也不写入 Java 源码。摘要是 SHA-256、UTF-8、小写十六进制，与 control.CLogin.hash 一致。
--   工作人员  工号 S001      口令 staff123
--   学生      学号 20210001  口令 student123
--   学生      学号 20210002  口令 student123   王芳，代取演示，摘要与 20210001 相同
--
-- 本脚本不插入 YT1001，闭环演示仍用该运单现场入库。
-- 五个用例的演示数据：
--   YT2101  李明  待取  货架 A-01  取件码 210101  拦截退回演示
--   YT2102  李明  待取  货架 A-01  取件码 210102  破损丢失演示
--   YT2103  王芳  超时  货架 B-01  取件码 210103  日报超时件数
--   YT2104  李明  已取  无货架     取件码 210104  日报取件件数（今日取件）
--   YT2105  李明  退回  无货架     已登记异常「拦截」
--   YT2106  王芳  异常  无货架     已登记异常「破损」（未处理）
--   昨日 daily_stats 一行；审计日志两条（拦截退回、破损登记）
-- 批量入库请现场使用尚未占用的运单，例如 YT3001、YT3002、YT3003。
-- 插入后会按「待取 / 超时 / 已入库且已占货架」重算 A-01、B-01 的占用数。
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

-- ===== 五个用例的演示包裹与相关记录 =====

INSERT INTO parcel (tracking_no, student_id, shelf_id, carrier, state, pickup_code, inbound_at, due_at, picked_at, weight_grams, remark)
SELECT 'YT2101', s.id, sh.id, '圆通', '待取', '210101',
       DATE_SUB(NOW(), INTERVAL 1 DAY), DATE_ADD(NOW(), INTERVAL 2 DAY), NULL, 500, '拦截退回演示'
FROM student s
JOIN shelf sh ON sh.code = 'A-01'
WHERE s.student_no = '20210001'
  AND NOT EXISTS (SELECT 1 FROM parcel WHERE tracking_no = 'YT2101');

INSERT INTO parcel (tracking_no, student_id, shelf_id, carrier, state, pickup_code, inbound_at, due_at, picked_at, weight_grams, remark)
SELECT 'YT2102', s.id, sh.id, '中通', '待取', '210102',
       DATE_SUB(NOW(), INTERVAL 1 DAY), DATE_ADD(NOW(), INTERVAL 2 DAY), NULL, 800, '破损丢失演示'
FROM student s
JOIN shelf sh ON sh.code = 'A-01'
WHERE s.student_no = '20210001'
  AND NOT EXISTS (SELECT 1 FROM parcel WHERE tracking_no = 'YT2102');

INSERT INTO parcel (tracking_no, student_id, shelf_id, carrier, state, pickup_code, inbound_at, due_at, picked_at, weight_grams, remark)
SELECT 'YT2103', s.id, sh.id, '申通', '超时', '210103',
       DATE_SUB(NOW(), INTERVAL 5 DAY), DATE_SUB(NOW(), INTERVAL 1 DAY), NULL, 300, '日报超时演示'
FROM student s
JOIN shelf sh ON sh.code = 'B-01'
WHERE s.student_no = '20210002'
  AND NOT EXISTS (SELECT 1 FROM parcel WHERE tracking_no = 'YT2103');

INSERT INTO parcel (tracking_no, student_id, shelf_id, carrier, state, pickup_code, inbound_at, due_at, picked_at, weight_grams, remark)
SELECT 'YT2104', s.id, NULL, '顺丰', '已取', '210104',
       DATE_SUB(NOW(), INTERVAL 2 DAY), DATE_ADD(NOW(), INTERVAL 1 DAY), NOW(), 600, '日报取件演示'
FROM student s
WHERE s.student_no = '20210001'
  AND NOT EXISTS (SELECT 1 FROM parcel WHERE tracking_no = 'YT2104');

INSERT INTO parcel (tracking_no, student_id, shelf_id, carrier, state, pickup_code, inbound_at, due_at, picked_at, weight_grams, remark)
SELECT 'YT2105', s.id, NULL, '韵达', '退回', '210105',
       DATE_SUB(NOW(), INTERVAL 3 DAY), DATE_SUB(NOW(), INTERVAL 1 DAY), NULL, 400, '已拦截退回'
FROM student s
WHERE s.student_no = '20210001'
  AND NOT EXISTS (SELECT 1 FROM parcel WHERE tracking_no = 'YT2105');

INSERT INTO parcel (tracking_no, student_id, shelf_id, carrier, state, pickup_code, inbound_at, due_at, picked_at, weight_grams, remark)
SELECT 'YT2106', s.id, NULL, '京东', '异常', '210106',
       DATE_SUB(NOW(), INTERVAL 2 DAY), DATE_ADD(NOW(), INTERVAL 1 DAY), NULL, 700, '外包装破损'
FROM student s
WHERE s.student_no = '20210002'
  AND NOT EXISTS (SELECT 1 FROM parcel WHERE tracking_no = 'YT2106');

UPDATE shelf s
SET occupied_count = (
    SELECT COUNT(*) FROM parcel p
    WHERE p.shelf_id = s.id
      AND p.state IN ('已入库', '待取', '超时')
)
WHERE s.code IN ('A-01', 'B-01');

INSERT INTO pickup_record (parcel_id, student_id, staff_id, picked_at, pickup_code_used)
SELECT p.id, p.student_id, NULL, p.picked_at, '210104'
FROM parcel p
WHERE p.tracking_no = 'YT2104'
  AND NOT EXISTS (SELECT 1 FROM pickup_record WHERE parcel_id = p.id);

INSERT INTO exception_record (parcel_id, exception_kind, description, reported_at, staff_id, resolved, resolved_at)
SELECT p.id, '拦截', '演示：运单已拦截并退回。', DATE_SUB(NOW(), INTERVAL 2 DAY), st.id, 1, DATE_SUB(NOW(), INTERVAL 2 DAY)
FROM parcel p
JOIN staff st ON st.staff_no = 'S001'
WHERE p.tracking_no = 'YT2105'
  AND NOT EXISTS (SELECT 1 FROM exception_record WHERE parcel_id = p.id AND exception_kind = '拦截');

INSERT INTO exception_record (parcel_id, exception_kind, description, reported_at, staff_id, resolved, resolved_at)
SELECT p.id, '破损', '演示：外包装破损，尚未处理。', DATE_SUB(NOW(), INTERVAL 1 DAY), st.id, 0, NULL
FROM parcel p
JOIN staff st ON st.staff_no = 'S001'
WHERE p.tracking_no = 'YT2106'
  AND NOT EXISTS (SELECT 1 FROM exception_record WHERE parcel_id = p.id AND exception_kind = '破损');

INSERT INTO notice (student_id, parcel_id, notice_kind, title, body, created_at, read_at)
SELECT p.student_id, p.id, '超时', '包裹已超时',
       CONCAT('运单号：', p.tracking_no, ' 已超过应取时间，请尽快到驿站处理。'),
       DATE_SUB(NOW(), INTERVAL 1 DAY), NULL
FROM parcel p
WHERE p.tracking_no = 'YT2103'
  AND NOT EXISTS (SELECT 1 FROM notice WHERE parcel_id = p.id AND notice_kind = '超时');

INSERT INTO notice (student_id, parcel_id, notice_kind, title, body, created_at, read_at)
SELECT p.student_id, p.id, '异常', '包裹异常通知',
       CONCAT('运单号：', p.tracking_no, ' 已登记为破损，请到驿站确认。'),
       DATE_SUB(NOW(), INTERVAL 1 DAY), NULL
FROM parcel p
WHERE p.tracking_no = 'YT2106'
  AND NOT EXISTS (SELECT 1 FROM notice WHERE parcel_id = p.id AND notice_kind = '异常');

INSERT INTO audit_log (staff_id, action, target_type, target_id, detail, created_at)
SELECT st.id, '拦截退回', 'parcel', p.id, '演示：拦截退回 YT2105', DATE_SUB(NOW(), INTERVAL 2 DAY)
FROM staff st
JOIN parcel p ON p.tracking_no = 'YT2105'
WHERE st.staff_no = 'S001'
  AND NOT EXISTS (
      SELECT 1 FROM audit_log a
      WHERE a.action = '拦截退回' AND a.target_type = 'parcel' AND a.target_id = p.id
  );

INSERT INTO audit_log (staff_id, action, target_type, target_id, detail, created_at)
SELECT st.id, '破损登记', 'parcel', p.id, '演示：破损登记 YT2106', DATE_SUB(NOW(), INTERVAL 1 DAY)
FROM staff st
JOIN parcel p ON p.tracking_no = 'YT2106'
WHERE st.staff_no = 'S001'
  AND NOT EXISTS (
      SELECT 1 FROM audit_log a
      WHERE a.action = '破损登记' AND a.target_type = 'parcel' AND a.target_id = p.id
  );

INSERT INTO daily_stats (stat_date, inbound_count, picked_count, overdue_count, exception_count, proxy_count)
SELECT DATE_SUB(CURDATE(), INTERVAL 1 DAY), 2, 0, 1, 1, 0
FROM DUAL
WHERE NOT EXISTS (
    SELECT 1 FROM daily_stats WHERE stat_date = DATE_SUB(CURDATE(), INTERVAL 1 DAY)
);
