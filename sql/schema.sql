-- 校园快递驿站管理系统
-- 数据库名：campus_parcel
--
-- 在项目根目录执行（命令提示符）：
--   mysql -u root -p < sql/schema.sql
-- PowerShell：
--   Get-Content sql\schema.sql -Raw -Encoding utf8 | mysql -u root -p
--
-- 重复执行会删除并重建下列业务表，表中已有数据会丢失。
-- 本脚本不插入业务数据，也不创建 MySQL 账号。演示账号在 sql/seed-demo.sql。
--
-- 包裹状态与 acquaintance.IAParcelState 的中文标签一致：
--   已入库、待取、已取、超时、退回、异常
-- 需要 MySQL 8.0.16 或更高版本（使用了 CHECK 约束）。

CREATE DATABASE IF NOT EXISTS campus_parcel
  DEFAULT CHARACTER SET utf8mb4
  DEFAULT COLLATE utf8mb4_unicode_ci;

USE campus_parcel;

SET NAMES utf8mb4;

DROP TABLE IF EXISTS daily_stats;
DROP TABLE IF EXISTS audit_log;
DROP TABLE IF EXISTS notice;
DROP TABLE IF EXISTS exception_record;
DROP TABLE IF EXISTS proxy_request;
DROP TABLE IF EXISTS pickup_record;
DROP TABLE IF EXISTS parcel;
DROP TABLE IF EXISTS shelf;
DROP TABLE IF EXISTS staff;
DROP TABLE IF EXISTS student;

CREATE TABLE student (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  student_no VARCHAR(32) NOT NULL COMMENT '学号',
  name VARCHAR(64) NOT NULL COMMENT '姓名',
  phone VARCHAR(20) NOT NULL COMMENT '手机',
  college VARCHAR(64) NOT NULL COMMENT '学院',
  major VARCHAR(64) NOT NULL COMMENT '专业',
  password_hash VARCHAR(100) NOT NULL COMMENT '口令散列，禁止存明文',
  created_at DATETIME NOT NULL COMMENT '建档时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_student_student_no (student_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='学生';

CREATE TABLE staff (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  staff_no VARCHAR(32) NOT NULL COMMENT '工号',
  name VARCHAR(64) NOT NULL COMMENT '姓名',
  phone VARCHAR(20) NOT NULL COMMENT '手机',
  staff_role VARCHAR(16) NOT NULL COMMENT '角色：管理员、驿站员',
  password_hash VARCHAR(100) NOT NULL COMMENT '口令散列，禁止存明文',
  active TINYINT(1) NOT NULL COMMENT '是否在岗，1 为在岗',
  created_at DATETIME NOT NULL COMMENT '建档时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_staff_staff_no (staff_no),
  CONSTRAINT chk_staff_staff_role CHECK (staff_role IN ('管理员', '驿站员'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='工作人员';

CREATE TABLE shelf (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  code VARCHAR(32) NOT NULL COMMENT '货架编号',
  area VARCHAR(64) NOT NULL COMMENT '区域',
  capacity INT NOT NULL COMMENT '容量',
  occupied_count INT NOT NULL COMMENT '已占用数量',
  status VARCHAR(16) NOT NULL COMMENT '状态：可用、停用',
  PRIMARY KEY (id),
  UNIQUE KEY uk_shelf_code (code),
  CONSTRAINT chk_shelf_status CHECK (status IN ('可用', '停用'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='货架';

CREATE TABLE parcel (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  tracking_no VARCHAR(64) NOT NULL COMMENT '运单号',
  student_id BIGINT NOT NULL COMMENT '收件学生',
  shelf_id BIGINT NULL COMMENT '货架，未分配时为空',
  carrier VARCHAR(64) NOT NULL COMMENT '快递公司',
  state VARCHAR(16) NOT NULL COMMENT '状态',
  pickup_code VARCHAR(16) NULL COMMENT '取件码，生成前为空',
  inbound_at DATETIME NOT NULL COMMENT '入库时间',
  due_at DATETIME NULL COMMENT '应取截止时间',
  picked_at DATETIME NULL COMMENT '取件时间',
  weight_grams INT NULL COMMENT '重量（克）',
  remark VARCHAR(255) NULL COMMENT '备注',
  PRIMARY KEY (id),
  UNIQUE KEY uk_parcel_tracking_no (tracking_no),
  KEY idx_parcel_state (state),
  KEY idx_parcel_student (student_id),
  KEY idx_parcel_pickup_code (pickup_code),
  CONSTRAINT fk_parcel_student_id FOREIGN KEY (student_id) REFERENCES student (id) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT fk_parcel_shelf_id FOREIGN KEY (shelf_id) REFERENCES shelf (id) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT chk_parcel_state CHECK (state IN ('已入库', '待取', '已取', '超时', '退回', '异常'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='包裹';

CREATE TABLE pickup_record (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  parcel_id BIGINT NOT NULL COMMENT '包裹',
  student_id BIGINT NOT NULL COMMENT '取件学生',
  staff_id BIGINT NULL COMMENT '经办工作人员，学生自助核销时为空',
  picked_at DATETIME NOT NULL COMMENT '取件时间',
  pickup_code_used VARCHAR(16) NOT NULL COMMENT '本次使用的取件码',
  PRIMARY KEY (id),
  KEY idx_pickup_parcel (parcel_id),
  CONSTRAINT fk_pickup_record_parcel_id FOREIGN KEY (parcel_id) REFERENCES parcel (id) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT fk_pickup_record_student_id FOREIGN KEY (student_id) REFERENCES student (id) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT fk_pickup_record_staff_id FOREIGN KEY (staff_id) REFERENCES staff (id) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='取件记录';

CREATE TABLE proxy_request (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  parcel_id BIGINT NOT NULL COMMENT '包裹',
  requester_student_id BIGINT NOT NULL COMMENT '申请学生',
  proxy_student_id BIGINT NOT NULL COMMENT '代取学生',
  status VARCHAR(16) NOT NULL COMMENT '状态',
  reason VARCHAR(255) NULL COMMENT '申请说明',
  requested_at DATETIME NOT NULL COMMENT '申请时间',
  reviewed_at DATETIME NULL COMMENT '审核时间',
  reviewer_staff_id BIGINT NULL COMMENT '审核工作人员',
  PRIMARY KEY (id),
  KEY idx_proxy_parcel (parcel_id),
  KEY idx_proxy_status (status),
  CONSTRAINT fk_proxy_request_parcel_id FOREIGN KEY (parcel_id) REFERENCES parcel (id) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT fk_proxy_request_requester_student_id FOREIGN KEY (requester_student_id) REFERENCES student (id) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT fk_proxy_request_proxy_student_id FOREIGN KEY (proxy_student_id) REFERENCES student (id) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT fk_proxy_request_reviewer_staff_id FOREIGN KEY (reviewer_staff_id) REFERENCES staff (id) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT chk_proxy_request_status CHECK (status IN ('待审', '通过', '拒绝', '已完成', '已取消'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='代取申请';

CREATE TABLE exception_record (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  parcel_id BIGINT NOT NULL COMMENT '包裹',
  exception_kind VARCHAR(16) NOT NULL COMMENT '种类',
  description VARCHAR(500) NOT NULL COMMENT '说明',
  reported_at DATETIME NOT NULL COMMENT '登记时间',
  staff_id BIGINT NOT NULL COMMENT '登记工作人员',
  resolved TINYINT(1) NOT NULL COMMENT '是否已处理',
  resolved_at DATETIME NULL COMMENT '处理时间',
  PRIMARY KEY (id),
  KEY idx_exception_parcel (parcel_id),
  CONSTRAINT fk_exception_record_parcel_id FOREIGN KEY (parcel_id) REFERENCES parcel (id) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT fk_exception_record_staff_id FOREIGN KEY (staff_id) REFERENCES staff (id) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT chk_exception_record_exception_kind CHECK (exception_kind IN ('破损', '丢失', '拦截', '其他'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='异常记录';

CREATE TABLE notice (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  student_id BIGINT NOT NULL COMMENT '接收学生',
  parcel_id BIGINT NULL COMMENT '相关包裹，可空',
  notice_kind VARCHAR(16) NOT NULL COMMENT '种类',
  title VARCHAR(128) NOT NULL COMMENT '标题',
  body VARCHAR(1000) NOT NULL COMMENT '正文',
  created_at DATETIME NOT NULL COMMENT '创建时间',
  read_at DATETIME NULL COMMENT '阅读时间，未读为空',
  PRIMARY KEY (id),
  KEY idx_notice_student (student_id),
  KEY idx_notice_created (created_at),
  CONSTRAINT fk_notice_student_id FOREIGN KEY (student_id) REFERENCES student (id) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT fk_notice_parcel_id FOREIGN KEY (parcel_id) REFERENCES parcel (id) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT chk_notice_notice_kind CHECK (notice_kind IN ('到件', '超时', '异常', '系统'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='通知';

CREATE TABLE audit_log (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  staff_id BIGINT NULL COMMENT '操作工作人员，可空',
  action VARCHAR(64) NOT NULL COMMENT '动作',
  target_type VARCHAR(32) NOT NULL COMMENT '对象种类',
  target_id BIGINT NULL COMMENT '对象主键，可空',
  detail VARCHAR(500) NULL COMMENT '补充说明',
  created_at DATETIME NOT NULL COMMENT '发生时间',
  PRIMARY KEY (id),
  KEY idx_audit_created (created_at),
  KEY idx_audit_target (target_type, target_id),
  CONSTRAINT fk_audit_log_staff_id FOREIGN KEY (staff_id) REFERENCES staff (id) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='审计日志';

CREATE TABLE daily_stats (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  stat_date DATE NOT NULL COMMENT '统计日',
  inbound_count INT NOT NULL COMMENT '入库件数',
  picked_count INT NOT NULL COMMENT '取件件数',
  overdue_count INT NOT NULL COMMENT '超时件数',
  exception_count INT NOT NULL COMMENT '异常件数',
  proxy_count INT NOT NULL COMMENT '代取申请数',
  PRIMARY KEY (id),
  UNIQUE KEY uk_daily_stats_stat_date (stat_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='每日统计';
