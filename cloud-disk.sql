-- ============================================================
-- 云盘系统数据库脚本
-- ============================================================

CREATE DATABASE IF NOT EXISTS `cloud_disk` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;

USE `cloud_disk`;

-- ----------------------------
-- 表：sys_user
-- ----------------------------
DROP TABLE IF EXISTS `sys_user`;
CREATE TABLE `sys_user` (
  `id`            BIGINT        NOT NULL AUTO_INCREMENT COMMENT '用户ID',
  `username`      VARCHAR(64)   NOT NULL              COMMENT '登录用户名',
  `password`      VARCHAR(128)  NOT NULL              COMMENT '密码（BCrypt加密）',
  `nickname`      VARCHAR(64)   DEFAULT NULL          COMMENT '显示昵称',
  `avatar`        VARCHAR(255)  DEFAULT NULL          COMMENT '头像URL',
  `space_limit`   BIGINT        DEFAULT 1073741824    COMMENT '存储总容量（字节，默认1GB = 1073741824）',
  `used_space`    BIGINT        DEFAULT 0             COMMENT '已用存储（字节）',
  `status`        TINYINT       DEFAULT 0             COMMENT '状态：0-未审核，1-已审核',
  `role`          INT           DEFAULT 0             COMMENT '角色：0-普通用户，1-管理员',
  `create_time`   DATETIME      DEFAULT NULL          COMMENT '创建时间',
  `update_time`   DATETIME      DEFAULT NULL          COMMENT '更新时间',
  `deleted`       TINYINT       DEFAULT 0             COMMENT '逻辑删除：0-未删除，1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_username` (`username`)
) ENGINE=InnoDB AUTO_INCREMENT=1 DEFAULT CHARSET=utf8mb4 COMMENT='系统用户表';

-- ----------------------------
-- 表：disk_file
-- ----------------------------
DROP TABLE IF EXISTS `disk_file`;
CREATE TABLE `disk_file` (
  `id`            BIGINT        NOT NULL AUTO_INCREMENT COMMENT '文件ID',
  `user_id`       BIGINT        NOT NULL              COMMENT '所属用户ID',
  `file_name`     VARCHAR(255)  NOT NULL              COMMENT '原始文件名',
  `file_path`     VARCHAR(500)  DEFAULT NULL          COMMENT '服务端存储路径',
  `file_size`     BIGINT        DEFAULT 0             COMMENT '文件大小（字节）',
  `file_type`     VARCHAR(50)   DEFAULT NULL          COMMENT '文件扩展名，如 txt、jpg',
  `content_type`  VARCHAR(100)  DEFAULT NULL          COMMENT 'MIME类型，如 text/plain、image/jpeg',
  `is_folder`     TINYINT       DEFAULT 0             COMMENT '是否文件夹：0-文件，1-文件夹',
  `parent_id`     BIGINT        DEFAULT 0             COMMENT '父文件夹ID，0表示根目录',
  `is_shared`     TINYINT       DEFAULT 0             COMMENT '是否分享至公共盘：0-否，1-是',
  `shared_by`     BIGINT        DEFAULT NULL          COMMENT '分享此文件至公共盘的用户',
  `create_time`   DATETIME      DEFAULT NULL          COMMENT '创建时间',
  `update_time`   DATETIME      DEFAULT NULL          COMMENT '更新时间',
  `deleted`       TINYINT       DEFAULT 0             COMMENT '逻辑删除：0-未删除，1-已删除',
  PRIMARY KEY (`id`),
  KEY `idx_user_id`   (`user_id`),
  KEY `idx_parent_id` (`parent_id`),
  KEY `idx_is_shared` (`is_shared`)
) ENGINE=InnoDB AUTO_INCREMENT=1 DEFAULT CHARSET=utf8mb4 COMMENT='网盘文件表';

-- ----------------------------
-- 表：share_link
-- ----------------------------
DROP TABLE IF EXISTS `share_link`;
CREATE TABLE `share_link` (
  `id`            BIGINT        NOT NULL AUTO_INCREMENT COMMENT '分享ID',
  `file_id`       BIGINT        NOT NULL              COMMENT '文件ID',
  `user_id`       BIGINT        NOT NULL              COMMENT '分享者用户ID',
  `share_code`    VARCHAR(8)    NOT NULL              COMMENT '提取码',
  `access_count`  INT           DEFAULT 0             COMMENT '访问次数',
  `create_time`   DATETIME      DEFAULT NULL          COMMENT '创建时间',
  `deleted`       TINYINT       DEFAULT 0             COMMENT '逻辑删除：0-未删除，1-已删除',
  PRIMARY KEY (`id`),
  KEY `idx_share_code` (`share_code`)
) ENGINE=InnoDB AUTO_INCREMENT=1 DEFAULT CHARSET=utf8mb4 COMMENT='文件外部分享表';

-- ----------------------------
-- 说明：新注册用户默认 status=0（未审核），需管理员在用户管理页面审核通过后方可登录。
-- 设置首位管理员：先在前端注册用户名为 'admin' 的账号，
-- 再执行以下 SQL 赋予管理员角色并通过审核：
--   UPDATE sys_user SET role = 1, status = 1 WHERE username = 'admin';
-- ----------------------------
-- 用户可通过前端注册页面自行注册。
-- 如需手动插入用户，请先用 BCryptPasswordEncoder 对密码进行加密。
-- Java 示例代码：
--   BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
--   String hash = encoder.encode("your_password");
--   INSERT INTO sys_user (username, password, nickname, role, status) VALUES ('admin', '<hash>', 'Admin', 1, 1);
