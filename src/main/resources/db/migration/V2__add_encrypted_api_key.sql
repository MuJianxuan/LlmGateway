-- ============================================
-- API密钥功能增强 - 数据库迁移脚本
-- 版本: v1.0
-- 日期: 2025-06-18
-- ============================================

-- 步骤1: 备份现有数据（可选，建议执行）
CREATE TABLE IF NOT EXISTS api_keys_backup AS SELECT * FROM api_keys;

-- 步骤2: 添加加密密钥字段
ALTER TABLE api_keys ADD COLUMN key_encrypted TEXT;

-- 步骤3: 添加legacy标识字段
ALTER TABLE api_keys ADD COLUMN is_legacy BOOLEAN DEFAULT 1;

-- 步骤4: 添加索引（提高查询性能）
CREATE INDEX IF NOT EXISTS idx_api_keys_is_legacy ON api_keys(is_legacy);

-- 步骤5: 更新已有数据（标记为legacy）
UPDATE api_keys SET is_legacy = 1 WHERE is_legacy IS NULL;

-- ============================================
-- 数据迁移说明
-- ============================================
-- 1. 已有密钥：
--    - 继续使用 key_hash 字段（SHA256哈希）
--    - is_legacy 标记为 true
--    - 无法查看完整密钥值（不可逆）
--
-- 2. 新密钥：
--    - 使用 key_encrypted 字段（AES-256-GCM加密）
--    - is_legacy 标记为 false
--    - 可以随时查看完整密钥值
--
-- 3. 升级路径：
--    - 用户可以点击"重新生成"按钮升级到加密存储
--    - 重新生成会创建新密钥，旧密钥立即失效
--
-- ============================================
-- 回滚方案
-- ============================================
-- 如果需要回滚，执行以下SQL：
--
-- DROP TABLE api_keys;
-- CREATE TABLE api_keys (
--     id INTEGER PRIMARY KEY AUTOINCREMENT,
--     key_hash TEXT NOT NULL UNIQUE,
--     name TEXT NOT NULL,
--     enabled INTEGER NOT NULL DEFAULT 1,
--     rate_limit_rpm INTEGER NOT NULL DEFAULT 1000,
--     rate_limit_rpd INTEGER NOT NULL DEFAULT 10000,
--     created_at TEXT NOT NULL,
--     updated_at TEXT NOT NULL
-- );
-- INSERT INTO api_keys SELECT * FROM api_keys_backup;
--
-- ============================================
