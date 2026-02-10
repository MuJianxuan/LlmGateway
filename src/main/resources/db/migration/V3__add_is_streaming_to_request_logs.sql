-- ============================================
-- 流式请求日志记录功能 - 数据库迁移脚本
-- 版本: v3.0
-- 日期: 2025-01-20
-- ============================================

-- 步骤1: 添加is_streaming字段到request_logs表
ALTER TABLE request_logs ADD COLUMN is_streaming BOOLEAN NOT NULL DEFAULT 0;

-- 步骤2: 添加索引（提高查询性能）
CREATE INDEX IF NOT EXISTS idx_request_logs_is_streaming ON request_logs(is_streaming);

-- ============================================
-- 数据迁移说明
-- ============================================
-- 1. 已有日志记录：
--    - is_streaming 默认设置为 0 (FALSE)
--    - 表示这些记录是非流式请求的日志
--
-- 2. 新日志记录：
--    - 流式请求: is_streaming = 1 (TRUE)
--    - 非流式请求: is_streaming = 0 (FALSE)
--
-- 3. 查询优化：
--    - 可以通过is_streaming字段快速区分流式和非流式请求
--    - 支持按请求类型进行统计分析
--
-- ============================================
-- 回滚方案
-- ============================================
-- 如果需要回滚，执行以下SQL：
--
-- DROP INDEX IF EXISTS idx_request_logs_is_streaming;
-- ALTER TABLE request_logs DROP COLUMN is_streaming;
--
-- 注意：SQLite的ALTER TABLE限制较多，建议使用以下方式回滚：
-- 1. 创建新表（不包含is_streaming字段）
-- 2. 复制数据（除了is_streaming列）
-- 3. 删除旧表
-- 4. 重命名新表
--
-- ============================================
