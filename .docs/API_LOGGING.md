# API 日志记录功能文档

## 概述

本项目实现了完整的 API 接口日志记录功能，通过 AOP（面向切面编程）技术自动记录所有控制器的请求参数、响应结果和执行时间。

## 功能特性

### 1. 请求日志
- 记录请求ID（UUID）
- 记录请求时间戳
- 记录HTTP方法类型
- 记录请求URI
- 记录控制器类名和方法名
- 记录请求参数（已过滤敏感信息）

### 2. 响应日志
- 记录请求处理时间
- 记录请求是否成功
- 记录响应结果
- 记录错误类型和错误信息（如请求失败）

### 3. 安全性
- 自动过滤包含敏感关键词的参数（如password, secret, token, key）
- 使用 `***FILTERED***` 替换敏感数据

## 技术实现

### 核心组件

1. **ApiLogAspect.java**
   - AOP切面类，实现日志记录功能
   - 使用 `@Around` 环绕通知拦截控制器方法
   - 记录方法执行前后的完整信息

2. **LogConfig.java**
   - 启用AOP自动代理配置

### 切点定义

```java
@Pointcut("execution(public * org.ai.llmGateway.controller..*(..))")
```

切点匹配所有在 `org.ai.llmGateway.controller` 包下的公共方法。

## 日志格式

### 请求开始日志
```
API请求开始 - requestId=xxx, timestamp=xxx, method=POST, uri=/v1/chat/completions, className=ChatCompletionController, methodName=createChatCompletion, params=xxx
```

### 请求成功日志
```
API请求成功 - requestId=xxx, timestamp=xxx, method=POST, uri=/v1/chat/completions, className=ChatCompletionController, methodName=createChatCompletion, params=xxx, duration=xxxms, success=true, result=xxx
```

### 请求失败日志
```
API请求失败 - requestId=xxx, timestamp=xxx, method=POST, uri=/v1/chat/completions, className=ChatCompletionController, methodName=createChatCompletion, params=xxx, duration=xxxms, success=false, errorType=xxx, errorMessage=xxx
```

## 配置

### Maven 依赖

已添加 Spring Boot AOP Starter：

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-aop</artifactId>
</dependency>
```

### 日志级别配置

在 `application.yaml` 中配置：

```yaml
logging:
  level:
    org.ai.llmGateway.aspect.ApiLogAspect: INFO
    org.ai.llmGateway.controller: INFO
```

## 使用示例

所有控制器方法都会自动记录日志，无需额外配置。例如：

```java
@PostMapping("/completions")
public ResponseEntity<?> createChatCompletion(@Valid @RequestBody ChatCompletionRequest request) {
    // 这个方法会自动被日志切面拦截并记录
}
```

## 注意事项

1. **性能影响**：日志记录会略微增加请求处理时间，但在生产环境中影响微乎其微
2. **敏感数据**：系统会自动过滤包含特定关键词的敏感数据
3. **日志存储**：日志按应用配置输出到控制台和文件
4. **扩展性**：如需添加更多日志内容，可修改 `ApiLogAspect.java` 中的相应方法