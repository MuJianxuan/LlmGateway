# API密钥功能修复指南

> **问题**: 数据库表 `api_keys` 缺少 `is_legacy` 字段
> **原因**: 数据库迁移脚本未执行
> **解决方案**: 手动添加字段并重启应用

---

## 📋 问题分析

### 错误信息
```
[SQLITE_ERROR] SQL error or missing database (table api_keys has no column named is_legacy)
```

### 根本原因
1. ✅ 代码已更新（实体类包含 `is_legacy` 字段）
2. ❌ 数据库未迁移（表结构缺少 `is_legacy` 列）
3. ❌ Hibernate 的 `ddl-auto=update` 未生效（SQLite限制）

---

## 🔧 修复步骤

### 步骤1: 停止应用

```bash
# 停止所有Spring Boot进程
pkill -f llmGateway
ps aux | grep llmGateway | grep -v grep
```

### 步骤2: 备份数据库

```bash
# 备份当前数据库
cp data.db data.db.backup.$(date +%Y%m%d_%H%M%S)

# 验证备份
ls -lh data.db.backup.*
```

### 步骤3: 执行数据库迁移

```bash
# 方法1: 使用SQLite命令行
sqlite3 data.db << 'EOF'
-- 添加加密密钥字段（如果不存在）
ALTER TABLE api_keys ADD COLUMN key_encrypted VARCHAR(255);

-- 添加legacy标识字段
ALTER TABLE api_keys ADD COLUMN is_legacy BOOLEAN DEFAULT 1;

-- 验证字段已添加
PRAGMA table_info(api_keys);
EOF

# 方法2: 使用迁移脚本（推荐）
sqlite3 data.db < src/main/resources/db/migration/V2__add_encrypted_api_key.sql
```

### 步骤4: 验证数据库结构

```bash
# 查看表结构
sqlite3 data.db ".schema api_keys"

# 预期输出应包含：
# CREATE TABLE api_keys (
#     ...
#     key_encrypted varchar(255),
#     is_legacy BOOLEAN DEFAULT 1,
#     ...
# );

# 查看字段详情
sqlite3 data.db "PRAGMA table_info(api_keys);"

# 预期输出应包含：
# 8|key_encrypted|varchar(255)|0||0
# 9|is_legacy|BOOLEAN|0|1|0
```

### 步骤5: 更新已有数据（可选）

```bash
# 将已有密钥标记为legacy
sqlite3 data.db "UPDATE api_keys SET is_legacy = 1 WHERE is_legacy IS NULL;"

# 验证更新
sqlite3 data.db "SELECT id, name, is_legacy, key_encrypted FROM api_keys;"
```

### 步骤6: 重新编译并启动应用

```bash
# 清理并编译（跳过测试）
mvn clean package -DskipTests

# 启动应用（方法1：使用Maven）
mvn spring-boot:run

# 或启动应用（方法2：使用JAR）
# 注意：需要先确保target目录下有JAR文件
java -jar target/llmGateway-0.0.1-SNAPSHOT.jar
```

### 步骤7: 测试功能

```bash
# 等待应用启动（约10-20秒）
sleep 15

# 测试1: 创建新密钥
curl -X POST http://localhost:8080/admin/api/keys \
  -H "Content-Type: application/json" \
  -d '{"name": "测试密钥"}' \
  | python3 -m json.tool

# 预期输出:
# {
#     "id": 3,
#     "keyPrefix": "lgw_abc123...",
#     "fullKey": "lgw_xxx...",
#     "name": "测试密钥",
#     "enabled": true,
#     "rateLimitRpm": 1000,
#     "rateLimitRpd": 10000,
#     "createdAt": "2026-01-21T12:30:00",
#     "updatedAt": "2026-01-21T12:30:00"
# }

# 测试2: 查看完整密钥
curl -X GET http://localhost:8080/admin/api/keys/3/reveal \
  | python3 -m json.tool

# 预期输出:
# {
#     "id": 3,
#     "fullKey": "lgw_xxx...",
#     "name": "测试密钥",
#     "isLegacy": false,
#     "createdAt": "2026-01-21T12:30:00",
#     "updatedAt": "2026-01-21T12:30:00"
# }

# 测试3: 更新密钥
curl -X PATCH http://localhost:8080/admin/api/keys/3 \
  -H "Content-Type: application/json" \
  -d '{"name": "新名称", "rateLimitRpm": 2000}' \
  | python3 -m json.tool

# 预期输出:
# {
#     "id": 3,
#     "name": "新名称",
#     "rateLimitRpm": 2000,
#     ...
# }
```

---

## ✅ 验证清单

- [ ] 应用成功启动，无错误日志
- [ ] 能够创建新密钥
- [ ] 能够查看完整密钥
- [ ] 能够编辑密钥信息
- [ ] Legacy密钥继续可用
- [ ] 数据库包含 `is_legacy` 和 `key_encrypted` 字段

---

## 🐛 常见问题

### Q1: SQLite 不支持多条 ALTER TABLE

**问题**: SQLite 限制了 ALTER TABLE 的功能
**解决**: 逐条执行 ALTER TABLE 语句

```bash
sqlite3 data.db "ALTER TABLE api_keys ADD COLUMN key_encrypted VARCHAR(255);"
sqlite3 data.db "ALTER TABLE api_keys ADD COLUMN is_legacy BOOLEAN DEFAULT 1;"
```

### Q2: 字段已存在错误

**问题**: 重复执行 ALTER TABLE 会报错
**解决**: 先检查字段是否存在

```bash
# 检查字段是否存在
sqlite3 data.db "PRAGMA table_info(api_keys);" | grep is_legacy

# 如果不存在，再添加
if ! sqlite3 data.db "PRAGMA table_info(api_keys);" | grep -q is_legacy; then
    sqlite3 data.db "ALTER TABLE api_keys ADD COLUMN is_legacy BOOLEAN DEFAULT 1;"
fi
```

### Q3: 应用启动但功能不正常

**问题**: 应用启动但API返回500错误
**解决**: 检查日志中的详细错误信息

```bash
# 查看应用日志
tail -100 /tmp/spring_boot.log

# 或查看控制台输出
mvn spring-boot:run 2>&1 | tee /tmp/spring_boot.log
```

### Q4: 测试编译失败

**问题**: `mvn package` 报测试编译错误
**解决**: 跳过测试或修复测试代码

```bash
# 跳过测试
mvn clean package -DskipTests

# 或修复测试代码（推荐）
# 编辑 src/test/java/org/ai/llmGateway/service/LlmProviderServiceIntegrationTest.java
# 在第42行添加 WebClient.Builder 参数
```

---

## 📊 数据库状态对比

### 修复前
```
CREATE TABLE api_keys (
    id INTEGER PRIMARY KEY,
    created_at TIMESTAMP NOT NULL,
    enabled BOOLEAN NOT NULL,
    key_hash VARCHAR(64) NOT NULL UNIQUE,
    name VARCHAR(100) NOT NULL,
    rate_limit_rpd INTEGER NOT NULL,
    rate_limit_rpm INTEGER NOT NULL,
    updated_at TIMESTAMP NOT NULL,
    key_encrypted VARCHAR(255)  -- 已存在
);
-- 缺少: is_legacy 字段
```

### 修复后
```
CREATE TABLE api_keys (
    id INTEGER PRIMARY KEY,
    created_at TIMESTAMP NOT NULL,
    enabled BOOLEAN NOT NULL,
    key_hash VARCHAR(64) NOT NULL UNIQUE,
    name VARCHAR(100) NOT NULL,
    rate_limit_rpd INTEGER NOT NULL,
    rate_limit_rpm INTEGER NOT NULL,
    updated_at TIMESTAMP NOT NULL,
    key_encrypted VARCHAR(255),   -- 已存在
    is_legacy BOOLEAN DEFAULT 1    -- 新增
);
```

---

## 🚀 一键修复脚本

创建文件 `fix_database.sh`:

```bash
#!/bin/bash
set -e

echo "开始修复数据库..."

# 1. 停止应用
echo "停止应用..."
pkill -f llmGateway || true

# 2. 备份数据库
echo "备份数据库..."
BACKUP_FILE="data.db.backup.$(date +%Y%m%d_%H%M%S)"
cp data.db "$BACKUP_FILE"
echo "数据库已备份到: $BACKUP_FILE"

# 3. 执行迁移
echo "执行数据库迁移..."
sqlite3 data.db << 'EOF'
-- 添加加密密钥字段（如果不存在）
ALTER TABLE api_keys ADD COLUMN key_encrypted VARCHAR(255);

-- 添加legacy标识字段
ALTER TABLE api_keys ADD COLUMN is_legacy BOOLEAN DEFAULT 1;

-- 更新已有数据
UPDATE api_keys SET is_legacy = 1 WHERE is_legacy IS NULL;
EOF

# 4. 验证
echo "验证数据库结构..."
sqlite3 data.db "PRAGMA table_info(api_keys);" | grep -E "key_encrypted|is_legacy"

# 5. 重新编译
echo "重新编译..."
mvn clean package -DskipTests

# 6. 启动应用
echo "启动应用..."
mvn spring-boot:run > /tmp/spring_boot.log 2>&1 &
SPRING_PID=$!

# 7. 等待启动
echo "等待应用启动..."
sleep 15

# 8. 测试
echo "测试API..."
curl -s -X POST http://localhost:8080/admin/api/keys \
  -H "Content-Type: application/json" \
  -d '{"name": "测试密钥"}' | python3 -m json.tool

echo ""
echo "修复完成！"
echo "备份文件: $BACKUP_FILE"
echo "应用日志: tail -f /tmp/spring_boot.log"
```

使用方法：
```bash
chmod +x fix_database.sh
./fix_database.sh
```

---

## 📝 总结

1. ✅ **问题根源**: 数据库缺少 `is_legacy` 字段
2. ✅ **解决方法**: 手动执行 ALTER TABLE 添加字段
3. ✅ **验证步骤**: 检查表结构 → 重启应用 → 测试API
4. ✅ **备份建议**: 执行迁移前务必备份数据库

**下一步**:
- 执行上述修复步骤
- 验证所有功能正常
- 按照 `.docs/API-密钥功能增强-验收标准.md` 进行完整测试
