# 部署指南

## 目录

1. [环境要求](#环境要求)
2. [本地开发部署](#本地开发部署)
3. [生产环境部署](#生产环境部署)
4. [Docker部署](#docker部署)
5. [配置说明](#配置说明)
6. [监控与维护](#监控与维护)

## 环境要求

### 最低配置

- **CPU**: 2核
- **内存**: 4GB
- **磁盘**: 10GB可用空间
- **操作系统**: Linux/macOS/Windows
- **Java**: JDK 21+
- **Maven**: 3.8+

### 推荐配置

- **CPU**: 4核
- **内存**: 8GB
- **磁盘**: 20GB可用空间

## 本地开发部署

### 1. 克隆项目

```bash
git clone <repository-url>
cd llmGateway
```

### 2. 配置数据库

项目使用SQLite，数据库文件会在首次运行时自动创建在项目根目录的`data.db`。

### 3. 配置环境变量（可选）

```bash
export LLM_GATEWAY_ENCRYPTION_KEY="your-32-character-encryption-key"
export SERVER_PORT=8080
```

### 4. 启动应用

```bash
# 方式1：Maven启动
mvn spring-boot:run

# 方式2：打包后启动
mvn clean package -DskipTests
java -jar target/llmGateway-0.0.1-SNAPSHOT.jar
```

### 5. 验证服务

```bash
curl http://localhost:8080/health
```

## 生产环境部署

### 1. 构建应用

```bash
mvn clean package -DskipTests
```

### 2. 配置系统服务

创建systemd服务文件`/etc/systemd/system/llm-gateway.service`：

```ini
[Unit]
Description=LLM Gateway Service
After=network.target

[Service]
Type=simple
User=llmgateway
Group=llmgateway
WorkingDirectory=/opt/llm-gateway
Environment="LLM_GATEWAY_ENCRYPTION_KEY=your-production-key"
ExecStart=/usr/bin/java -jar /opt/llm-gateway/llmGateway-0.0.1-SNAPSHOT.jar
Restart=on-failure
RestartSec=10

[Install]
WantedBy=multi-user.target
```

启动服务：

```bash
sudo systemctl daemon-reload
sudo systemctl enable llm-gateway
sudo systemctl start llm-gateway
sudo systemctl status llm-gateway
```

### 3. 配置Nginx反向代理

创建Nginx配置`/etc/nginx/sites-available/llm-gateway`：

```nginx
server {
    listen 80;
    server_name your-domain.com;

    location / {
        proxy_pass http://localhost:8080;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto $scheme;
        
        # SSE支持
        proxy_buffering off;
        proxy_cache off;
        proxy_set_header Connection '';
        proxy_http_version 1.1;
        chunked_transfer_encoding off;
    }
}
```

启用配置：

```bash
sudo ln -s /etc/nginx/sites-available/llm-gateway /etc/nginx/sites-enabled/
sudo nginx -t
sudo systemctl reload nginx
```

### 4. 配置HTTPS

使用Let's Encrypt：

```bash
sudo apt install certbot python3-certbot-nginx
sudo certbot --nginx -d your-domain.com
```

## Docker部署

### 1. 创建Dockerfile

```dockerfile
FROM eclipse-temurin:21-jre-alpine

WORKDIR /app

COPY target/llmGateway-0.0.1-SNAPSHOT.jar app.jar

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
```

### 2. 构建镜像

```bash
docker build -t llm-gateway:latest .
```

### 3. 运行容器

```bash
docker run -d \
  --name llm-gateway \
  -p 8080:8080 \
  -v $(pwd)/data:/app/data \
  -e LLM_GATEWAY_ENCRYPTION_KEY="your-key" \
  --restart unless-stopped \
  llm-gateway:latest
```

### 4. Docker Compose部署

创建`docker-compose.yml`：

```yaml
version: '3.8'

services:
  llm-gateway:
    build: .
    container_name: llm-gateway
    ports:
      - "8080:8080"
    volumes:
      - ./data:/app/data
    environment:
      - LLM_GATEWAY_ENCRYPTION_KEY=${ENCRYPTION_KEY}
      - SERVER_PORT=8080
    restart: unless-stopped
    healthcheck:
      test: ["CMD", "curl", "-f", "http://localhost:8080/health"]
      interval: 30s
      timeout: 10s
      retries: 3
```

启动：

```bash
docker-compose up -d
```

## 配置说明

### application.yaml

主要配置项：

```yaml
spring:
  datasource:
    url: jdbc:sqlite:./data.db
    driver-class-name: org.sqlite.JDBC
  
  jpa:
    database-platform: org.hibernate.community.dialect.SQLiteDialect
    hibernate:
      ddl-auto: update

server:
  port: 8080

logging:
  level:
    root: info
    org.ai.llmGateway: debug
```

### 环境变量

| 变量名 | 说明 | 默认值 |
|--------|------|--------|
| `LLM_GATEWAY_ENCRYPTION_KEY` | 加密密钥（32字符） | 内置密钥 |
| `SERVER_PORT` | 服务端口 | 8080 |
| `SPRING_PROFILES_ACTIVE` | 环境配置 | default |

### 生产环境建议

1. **使用强加密密钥**：
```bash
# 生成32字节随机密钥
openssl rand -base64 32
```

2. **配置日志持久化**：
```yaml
logging:
  file:
    name: /var/log/llm-gateway/application.log
  pattern:
    file: "%d{yyyy-MM-dd HH:mm:ss.SSS} [%thread] %-5level %logger{36} - %msg%n"
```

3. **限制文件上传大小**：
```yaml
spring:
  servlet:
    multipart:
      max-file-size: 10MB
      max-request-size: 10MB
```

## 监控与维护

### 日志管理

日志位置：
- **应用日志**: `/var/log/llm-gateway/`
- **数据库文件**: `/app/data/data.db`

日志轮转配置（logback.xml）：

```xml
<appender name="ROLLING" class="ch.qos.logback.core.rolling.RollingFileAppender">
    <file>/var/log/llm-gateway/application.log</file>
    <rollingPolicy class="ch.qos.logback.core.rolling.TimeBasedRollingPolicy">
        <fileNamePattern>/var/log/llm-gateway/application.%d{yyyy-MM-dd}.log</fileNamePattern>
        <maxHistory>30</maxHistory>
    </rollingPolicy>
</appender>
```

### 数据库备份

定期备份SQLite数据库：

```bash
# 创建备份脚本
cat > /opt/llm-gateway/backup.sh << 'EOF'
#!/bin/bash
DATE=$(date +%Y%m%d_%H%M%S)
cp /app/data/data.db /backup/data.db.$DATE
find /backup -name "data.db.*" -mtime +30 -delete
EOF

chmod +x /opt/llm-gateway/backup.sh

# 添加到crontab
crontab -e
# 每天凌晨2点备份
0 2 * * * /opt/llm-gateway/backup.sh
```

### 健康检查

配置健康检查端点：

```bash
# 检查服务健康状态
curl http://localhost:8080/health

# 响应
{
  "status": "UP",
  "components": {
    "db": { "status": "UP" },
    "diskSpace": { "status": "UP" }
  }
}
```

### 性能监控

启用JMX监控：

```bash
java -Dcom.sun.management.jmxremote \
     -Dcom.sun.management.jmxremote.port=9999 \
     -Dcom.sun.management.jmxremote.authenticate=false \
     -Dcom.sun.management.jmxremote.ssl=false \
     -jar llmGateway-0.0.1-SNAPSHOT.jar
```

使用JConsole或VisualVM连接监控。

### 故障排查

#### 常见问题

1. **端口被占用**：
```bash
# 查看端口占用
lsof -i :8080
# 修改配置文件中的端口
vim application.yaml
```

2. **数据库锁定**：
```bash
# SQLite WAL模式锁定，重启服务
systemctl restart llm-gateway
```

3. **内存不足**：
```bash
# 增加JVM内存
java -Xmx2g -Xms1g -jar llmGateway-0.0.1-SNAPSHOT.jar
```

4. **API调用失败**：
- 检查提供商API密钥是否有效
- 检查网络连接
- 查看应用日志：`tail -f /var/log/llm-gateway/application.log`

## 安全建议

1. **网络安全**：
   - 使用HTTPS（生产环境必须）
   - 配置防火墙，限制访问来源
   - 使用强密码和API密钥

2. **应用安全**：
   - 定期更新依赖版本
   - 使用强加密密钥
   - 限制API密钥速率

3. **数据安全**：
   - 定期备份数据库
   - 加密敏感配置
   - 日志脱敏

## 更新升级

### 应用升级

```bash
# 1. 备份数据库
cp data.db data.db.backup

# 2. 停止服务
systemctl stop llm-gateway

# 3. 替换JAR文件
cp llmGateway-0.0.2-SNAPSHOT.jar /opt/llm-gateway/

# 4. 启动服务
systemctl start llm-gateway

# 5. 验证
curl http://localhost:8080/health
```

### 数据库迁移

```bash
# 使用SQLite命令
sqlite3 data.db .dump > backup.sql

# 恢复
sqlite3 new.db < backup.sql
```

## 故障恢复

### 服务崩溃

1. 检查日志：
```bash
tail -100 /var/log/llm-gateway/application.log
```

2. 重启服务：
```bash
systemctl restart llm-gateway
```

3. 如果持续崩溃，检查：
   - 内存使用情况
   - 磁盘空间
   - 数据库文件完整性

### 数据损坏

```bash
# SQLite数据库检查
sqlite3 data.db "PRAGMA integrity_check;"

# 修复
sqlite3 data.db "VACUUM;"
```

---

**最后更新**: 2025-01-17  
**版本**: 0.0.1-SNAPSHOT
