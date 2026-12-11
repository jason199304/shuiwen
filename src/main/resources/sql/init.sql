CREATE DATABASE IF NOT EXISTS shuiwen
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_unicode_ci;

USE shuiwen;

CREATE TABLE IF NOT EXISTS demo_user (
    id         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    username   VARCHAR(64)     NOT NULL COMMENT '用户名',
    email      VARCHAR(128)    NULL COMMENT '邮箱',
    created_at DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_demo_user_username (username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='测试用户表';

INSERT INTO demo_user (username, email)
SELECT 'test_user', 'test@example.com'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM demo_user WHERE username = 'test_user');

INSERT INTO demo_user (username, email)
SELECT 'bad_user', NULL
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM demo_user WHERE username = 'bad_user');

ALTER TABLE demo_user ADD COLUMN status VARCHAR(32) NOT NULL DEFAULT 'PENDING' COMMENT 'sync status';
ALTER TABLE demo_user ADD COLUMN last_sync_at DATETIME NULL COMMENT 'last sync time';

CREATE TABLE IF NOT EXISTS job_run_log (
    id             BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    job_name       VARCHAR(64)     NOT NULL COMMENT '任务名',
    success        TINYINT(1)      NOT NULL COMMENT '是否成功',
    processed_count INT            NOT NULL DEFAULT 0 COMMENT '处理条数',
    message        VARCHAR(512)    NULL COMMENT '结果说明',
    started_at     DATETIME        NOT NULL COMMENT '开始时间',
    finished_at    DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '结束时间',
    PRIMARY KEY (id),
    KEY idx_job_run_log_started (started_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='定时任务执行日志';
