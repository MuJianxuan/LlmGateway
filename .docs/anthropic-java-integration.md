# Anthropic Java SDK 完整集成文档

## 项目信息

- **项目名称**: llmGateway
- **技术栈**: Spring Boot 3.5.8 + Java 21
- **依赖版本**: anthropic-java 2.11.1
- **文档更新时间**: 2025年
- **支持功能**: 消息发送、系统提示、多轮对话、工具调用、流式响应、图片输入、长文本上下文

---

## 功能特性概览

| 功能 | 说明 | API 端点 |
|------|------|----------|
| 基础消息 | 发送单条文本消息 | `POST /api/anthropic/message` |
| 系统提示 | 自定义系统角色指令 | `POST /api/anthropic/message/system` |
| 多轮对话 | 支持上下文的多轮对话 | `POST /api/anthropic/conversation` |
| 工具调用 | Function Calling 功能 | `POST /api/anthropic/tools` |
| 流式响应 | Server-Sent Events 流式输出 | `POST /api/anthropic/stream` |
| 图片输入 | 支持图片的 Vision 功能 | `POST /api/anthropic/vision` |
| 长文本上下文 | 支持 200K Token 上下文 | `POST /api/anthropic/long-context` |

---

## 1. 依赖配置

### Maven 坐标

```xml
<dependency>
    <groupId>com.anthropic</groupId>
    <artifactId>anthropic-java</artifactId>
    <version>2.11.1</version>
</dependency>
```

### 位置说明

该依赖已添加到项目的 `pom.xml` 文件中（第 55-59 行）。

---

## 2. 配置说明

### 2.1 API Key 配置

在 `application.yaml` 中添加 Anthropic API 配置：

```yaml
# Anthropic Claude API 配置
anthropic:
  api-key: ${ANTHROPIC_API_KEY:your-api-key-here}
  # 可选：请求超时时间（毫秒）
  timeout: 60000
  # 可选：API 版本
  version: 2023-06-01
  # 可选：模型版本
  model: claude-3-5-sonnet-20241022
```

### 2.2 环境变量

推荐使用环境变量管理 API Key：

```bash
# macOS / Linux
export ANTHROPIC_API_KEY=sk-ant-xxxxx

# Windows
set ANTHROPIC_API_KEY=sk-ant-xxxxx
```

### 2.3 日志配置

在 `application.yaml` 中配置日志级别：

```yaml
logging:
  level:
    com.anthropic: DEBUG
    org.ai.llmGateway.service.AnthropicService: DEBUG
```

---

## 3. 核心组件实现

### 3.1 配置类 (AnthropicConfig.java)

```java
package org.ai.llmGateway.config;

import com.anthropic.client.AnthropicClient;
import com.anthropic.core.http.HttpResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Anthropic Claude API 配置类
 * 
 * @author llmGateway Team
 */
@Configuration
public class AnthropicConfig {

    @Value("${anthropic.api-key}")
    private String apiKey;

    @Value("${anthropic.timeout:60000}")
    private int timeout;

    @Bean
    public AnthropicClient anthropicClient() {
        return AnthropicClient.builder()
                .apiKey(apiKey)
                .timeout(java.time.Duration.ofMillis(timeout))
                .build();
    }
}
```

### 3.2 完整服务类 (AnthropicService.java)

支持所有 Anthropic Claude API 功能的完整实现：

```java
package org.ai.llmGateway.service;

import com.anthropic.client.AnthropicClient;
import com.anthropic.models.messages.*;
import com.anthropic.models.*;
import com.anthropic.core.StreamOptions;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Anthropic Claude API 服务类
 * 提供完整功能支持：消息发送、工具调用、流式响应、图片输入等
 * 
 * @author llmGateway Team
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class AnthropicService {

    private final AnthropicClient anthropicClient;

    /**
     * 默认模型
     */
    private static final String DEFAULT_MODEL = "claude-3-5-sonnet-20241022";

    /**
     * 最大 Token 数
     */
    private static final int MAX_TOKENS = 4096;

    // ==================== 基础消息功能 ====================

    /**
     * 发送消息并获取响应
     * 
     * @param request 消息请求参数
     * @return Claude 的响应
     */
    public MessageCreateResponse sendMessage(MessageRequest request) {
        log.info("发送消息到 Anthropic API: model={}, message={}", 
                request.getModel(), request.getMessage());

        MessageCreateParams.Builder paramsBuilder = MessageCreateParams.builder()
                .model(Model.of(request.getModel() != null ? request.getModel() : DEFAULT_MODEL))
                .maxTokens(request.getMaxTokens() != null ? request.getMaxTokens() : MAX_TOKENS);

        // 系统提示词
        if (request.getSystemPrompt() != null && !request.getSystemPrompt().isEmpty()) {
            paramsBuilder.system(request.getSystemPrompt());
        }

        // 温度参数
        if (request.getTemperature() != null) {
            paramsBuilder.temperature(request.getTemperature());
        }

        // TopP 参数
        if (request.getTopP() != null) {
            paramsBuilder.topP(request.getTopP());
        }

        // TopK 参数
        if (request.getTopK() != null) {
            paramsBuilder.topK(request.getTopK());
        }

        // 停止序列
        if (request.getStopSequences() != null && !request.getStopSequences().isEmpty()) {
            paramsBuilder.stopSequences(request.getStopSequences());
        }

        // 用户消息
        paramsBuilder.addUserMessage(request.getMessage());

        // 工具定义
        if (request.getTools() != null && !request.getTools().isEmpty()) {
            for (ToolDefinition tool : request.getTools()) {
                paramsBuilder.addTool(Tool.builder()
                        .name(tool.getName())
                        .description(tool.getDescription())
                        .inputSchema(tool.getInputSchema())
                        .build());
            }
        }

        MessageCreateParams params = paramsBuilder.build();
        MessageCreateResponse response = anthropicClient.messages().create(params);

        log.info("收到 Anthropic API 响应: id={}, type={}", 
                response.id(), response.type());
        return response;
    }

    /**
     * 多轮对话
     * 
     * @param request 对话请求参数
     * @return Claude 的响应
     */
    public MessageCreateResponse sendConversation(ConversationRequest request) {
        log.info("发送多轮对话到 Anthropic API, 历史消息数: {}, 新消息: {}", 
                request.getHistory().size(), request.getNewMessage());

        MessageCreateParams.Builder paramsBuilder = MessageCreateParams.builder()
                .model(Model.of(request.getModel() != null ? request.getModel() : DEFAULT_MODEL))
                .maxTokens(request.getMaxTokens() != null ? request.getMaxTokens() : MAX_TOKENS);

        // 系统提示词
        if (request.getSystemPrompt() != null) {
            paramsBuilder.system(request.getSystemPrompt());
        }

        // 添加历史消息
        for (ConversationMessage msg : request.getHistory()) {
            if (msg.isUser()) {
                if (msg.getImageData() != null && !msg.getImageData().isEmpty()) {
                    // 支持图片输入
                    paramsBuilder.addUserMessage(UserMessage.builder()
                            .content(ContentBlock.Text.of(msg.getContent()))
                            .content(ContentBlock.Image.builder()
                                    .type(ImageType.BASE64)
                                    .mediaType(MediaType.IMAGE_JPEG)
                                    .data(msg.getImageData())
                                    .build())
                            .build());
                } else {
                    paramsBuilder.addUserMessage(msg.getContent());
                }
            } else {
                paramsBuilder.addAssistantMessage(msg.getContent());
            }
        }

        // 添加新消息
        paramsBuilder.addUserMessage(request.getNewMessage());

        // 工具调用结果处理
        if (request.getToolResults() != null && !request.getToolResults().isEmpty()) {
            for (ToolResult result : request.getToolResults()) {
                paramsBuilder.addToolResult(
                        ToolResultBlock.builder()
                                .toolUseId(result.getToolUseId())
                                .content(result.getContent())
                                . isError(result.isError())
                                .build());
            }
        }

        MessageCreateResponse response = anthropicClient.messages().create(paramsBuilder.build());
        return response;
    }

    // ==================== 工具调用功能 ====================

    /**
     * 发送带工具调用的消息
     * 
     * @param request 工具调用请求
     * @return Claude 的响应（可能包含工具调用请求）
     */
    public MessageCreateResponse sendWithTools(ToolCallRequest request) {
        log.info("发送工具调用请求: tools={}, message={}", 
                request.getTools().size(), request.getMessage());

        MessageCreateParams.Builder paramsBuilder = MessageCreateParams.builder()
                .model(Model.of(request.getModel() != null ? request.getModel() : DEFAULT_MODEL))
                .maxTokens(request.getMaxTokens() != null ? request.getMaxTokens() : MAX_TOKENS);

        // 添加系统提示词（指导 AI 使用工具）
        if (request.getSystemPrompt() != null) {
            paramsBuilder.system(request.getSystemPrompt());
        }

        // 添加工具定义
        for (ToolDefinition tool : request.getTools()) {
            paramsBuilder.addTool(Tool.builder()
                    .name(tool.getName())
                    .description(tool.getDescription())
                    .inputSchema(tool.getInputSchema())
                    .build());
        }

        // 添加用户消息
        paramsBuilder.addUserMessage(request.getMessage());

        MessageCreateResponse response = anthropicClient.messages().create(paramsBuilder.build());
        
        // 检查响应中是否包含工具调用
        List<ToolUseBlock> toolUseBlocks = response.content().stream()
                .filter(content -> content.type() == ContentType.TOOL_USE)
                .map(content -> (ToolUseBlock) content)
                .collect(Collectors.toList());
        
        if (!toolUseBlocks.isEmpty()) {
            log.info("AI 请求调用 {} 个工具", toolUseBlocks.size());
        }
        
        return response;
    }

    /**
     * 继续工具调用对话（提交工具执行结果）
     * 
     * @param request 工具结果请求
     * @return Claude 的响应
     */
    public MessageCreateResponse continueToolCall(ToolResultRequest request) {
        log.info("提交工具执行结果: toolUseId={}", request.getToolUseId());

        MessageCreateParams.Builder paramsBuilder = MessageCreateParams.builder()
                .model(Model.of(request.getModel() != null ? request.getModel() : DEFAULT_MODEL))
                .maxTokens(request.getMaxTokens() != null ? request.getMaxTokens() : MAX_TOKENS);

        // 重建之前的对话上下文
        if (request.getPreviousResponseId() != null) {
            paramsBuilder.addUserMessage(request.getOriginalUserMessage());
            
            for (ConversationMessage msg : request.getConversationHistory()) {
                if (msg.isUser()) {
                    paramsBuilder.addUserMessage(msg.getContent());
                } else {
                    paramsBuilder.addAssistantMessage(msg.getContent());
                }
            }
        }

        // 添加工具执行结果
        paramsBuilder.addToolResult(
                ToolResultBlock.builder()
                        .toolUseId(request.getToolUseId())
                        .content(request.getResult())
                        .isError(request.isError())
                        .build());

        return anthropicClient.messages().create(paramsBuilder.build());
    }

    // ==================== 流式响应功能 ====================

    /**
     * 发送消息并返回流式响应
     * 
     * @param request 消息请求
     * @return Server-Sent Event 流
     */
    public Flux<ServerSentEvent<String>> sendMessageStream(MessageRequest request) {
        log.info("发送流式消息请求: model={}, message={}", 
                request.getModel(), request.getMessage());

        return Flux.create(sink -> {
            try {
                MessageCreateParams.Builder paramsBuilder = MessageCreateParams.builder()
                        .model(Model.of(request.getModel() != null ? request.getModel() : DEFAULT_MODEL))
                        .maxTokens(request.getMaxTokens() != null ? request.getMaxTokens() : MAX_TOKENS);

                if (request.getSystemPrompt() != null) {
                    paramsBuilder.system(request.getSystemPrompt());
                }

                paramsBuilder.addUserMessage(request.getMessage());

                // 工具定义
                if (request.getTools() != null) {
                    for (ToolDefinition tool : request.getTools()) {
                        paramsBuilder.addTool(Tool.builder()
                                .name(tool.getName())
                                .description(tool.getDescription())
                                .inputSchema(tool.getInputSchema())
                                .build());
                    }
                }

                MessageCreateParams params = paramsBuilder.build();

                // 创建流式响应
                anthropicClient.messages()
                        .stream(params)
                        .messageStream()
                        .forEach(event -> {
                            switch (event.type()) {
                                case MESSAGE_START:
                                    sink.next(ServerSentEvent.builder()
                                            .event("message_start")
                                            .data(event.message().id())
                                            .build());
                                    break;
                                case CONTENT_BLOCK_START:
                                    sink.next(ServerSentEvent.builder()
                                            .event("content_block_start")
                                            .data(event.contentBlock().type().toString())
                                            .build());
                                    break;
                                case CONTENT_BLOCK_DELTA:
                                    if (event.delta() != null && event.delta().type() == ContentType.TEXT) {
                                        String text = event.delta().text();
                                        sink.next(ServerSentEvent.builder()
                                                .event("content_block_delta")
                                                .data(text)
                                                .build());
                                    }
                                    break;
                                case MESSAGE_DELTA:
                                    sink.next(ServerSentEvent.builder()
                                            .event("message_delta")
                                            .data(String.valueOf(event.delta().stopReason()))
                                            .build());
                                    break;
                                case MESSAGE_STOP:
                                    sink.next(ServerSentEvent.builder()
                                            .event("message_stop")
                                            .data("done")
                                            .build());
                                    sink.complete();
                                    break;
                            }
                        });

            } catch (Exception e) {
                log.error("流式响应发生错误", e);
                sink.error(e);
            }
        });
    }

    // ==================== Vision/图片输入功能 ====================

    /**
     * 发送包含图片的消息
     * 
     * @param request Vision 请求
     * @return Claude 的响应
     */
    public MessageCreateResponse sendVisionMessage(VisionRequest request) {
        log.info("发送 Vision 请求: imageType={}, imageSize={}", 
                request.getImageMediaType(), request.getImageData().length());

        MessageCreateParams params = MessageCreateParams.builder()
                .model(Model.of(request.getModel() != null ? request.getModel() : DEFAULT_MODEL))
                .maxTokens(request.getMaxTokens() != null ? request.getMaxTokens() : MAX_TOKENS)
                .addUserMessage(UserMessage.builder()
                        .content(ContentBlock.Text.of(request.getMessage()))
                        .content(ContentBlock.Image.builder()
                                .type(ImageType.BASE64)
                                .mediaType(request.getImageMediaType())
                                .data(request.getImageData())
                                .build())
                        .build())
                .build();

        return anthropicClient.messages().create(params);
    }

    // ==================== 长文本上下文功能 ====================

    /**
     * 发送长文本上下文消息（支持 200K tokens）
     * 
     * @param request 长文本请求
     * @return Claude 的响应
     */
    public MessageCreateResponse sendLongContext(LongContextRequest request) {
        log.info("发送长文本上下文请求: contextSize={}", 
                request.getContextMessages().size());

        MessageCreateParams.Builder paramsBuilder = MessageCreateParams.builder()
                .model(Model.of("claude-3-5-sonnet-20241022")) // 使用支持长上下文的模型
                .maxTokens(request.getMaxTokens() != null ? request.getMaxTokens() : 4096);

        // 添加系统提示词
        if (request.getSystemPrompt() != null) {
            paramsBuilder.system(request.getSystemPrompt());
        }

        // 添加所有上下文消息
        for (ConversationMessage msg : request.getContextMessages()) {
            if (msg.isUser()) {
                paramsBuilder.addUserMessage(msg.getContent());
            } else {
                paramsBuilder.addAssistantMessage(msg.getContent());
            }
        }

        // 添加新消息
        paramsBuilder.addUserMessage(request.getNewMessage());

        return anthropicClient.messages().create(paramsBuilder.build());
    }

    // ==================== 辅助方法 ====================

    /**
     * 从响应中提取文本内容
     */
    public String extractTextContent(MessageCreateResponse response) {
        return response.content().stream()
                .filter(content -> content.type() == ContentType.TEXT)
                .map(content -> ((ContentBlock.Text) content).text())
                .collect(Collectors.joining("\n"));
    }

    /**
     * 从响应中提取工具调用
     */
    public List<ToolUseBlock> extractToolUseBlocks(MessageCreateResponse response) {
        return response.content().stream()
                .filter(content -> content.type() == ContentType.TOOL_USE)
                .map(content -> (ToolUseBlock) content)
                .collect(Collectors.toList());
    }

    /**
     * 编码图片为 Base64
     */
    public String encodeImageToBase64(byte[] imageBytes) {
        return Base64.getEncoder().encodeToString(imageBytes);
    }
}
```

### 3.3 数据传输对象 (DTOs)

#### 3.3.1 基础消息 DTO

```java
package org.ai.llmGateway.dto;

import com.anthropic.core.JsonValue;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 消息请求参数（支持完整功能）
 */
@Data
@Schema(description = "消息请求参数")
public class MessageRequest {
    
    @Schema(description = "用户消息内容", example = "你好，请介绍一下 Java")
    private String message;
    
    @Schema(description = "模型名称", example = "claude-3-5-sonnet-20241022")
    private String model;
    
    @Schema(description = "系统提示词", example = "你是一个专业的编程助手")
    private String systemPrompt;
    
    @Schema(description = "最大生成 Token 数", example = "4096")
    private Integer maxTokens;
    
    @Schema(description = "温度参数 (0.0-1.0)", example = "0.7")
    private Double temperature;
    
    @Schema(description = "TopP 采样参数 (0.0-1.0)", example = "0.9")
    private Double topP;
    
    @Schema(description = "TopK 采样参数", example = "40")
    private Integer topK;
    
    @Schema(description = "停止序列")
    private List<String> stopSequences;
    
    @Schema(description = "工具定义列表")
    private List<ToolDefinition> tools;
}
```

#### 3.3.2 对话消息 DTO

```java
package org.ai.llmGateway.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 对话消息传输对象
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "对话消息")
public class ConversationMessage {
    
    @Schema(description = "是否为用户消息 (true=用户, false=助手)")
    private boolean isUser;
    
    @Schema(description = "消息内容")
    private String content;
    
    @Schema(description = "图片 Base64 数据 (Vision 功能)")
    private String imageData;
}
```

#### 3.3.3 对话请求 DTO

```java
package org.ai.llmGateway.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 多轮对话请求参数
 */
@Data
@Schema(description = "多轮对话请求")
public class ConversationRequest {
    
    @Schema(description = "模型名称")
    private String model;
    
    @Schema(description = "系统提示词")
    private String systemPrompt;
    
    @Schema(description = "对话历史")
    private List<ConversationMessage> history;
    
    @Schema(description = "新消息")
    private String newMessage;
    
    @Schema(description = "最大 Token 数")
    private Integer maxTokens;
    
    @Schema(description = "工具执行结果")
    private List<ToolResult> toolResults;
}
```

#### 3.3.4 工具相关 DTO

```java
package org.ai.llmGateway.dto;

import com.anthropic.core.JsonValue;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 工具定义
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "工具定义")
public class ToolDefinition {
    
    @Schema(description = "工具名称", example = "get_weather")
    private String name;
    
    @Schema(description = "工具描述", example = "获取指定城市的天气信息")
    private String description;
    
    @Schema(description = "工具输入参数的 JSON Schema")
    private JsonValue inputSchema;
}

/**
 * 工具调用请求
 */
@Data
@Schema(description = "工具调用请求")
public class ToolCallRequest {
    
    @Schema(description = "用户消息")
    private String message;
    
    @Schema(description = "模型名称")
    private String model;
    
    @Schema(description = "系统提示词（指导 AI 使用工具）")
    private String systemPrompt;
    
    @Schema(description = "工具定义列表")
    private List<ToolDefinition> tools;
    
    @Schema(description = "最大 Token 数")
    private Integer maxTokens;
}

/**
 * 工具执行结果
 */
@Data
@AllArgsConstructor
@Schema(description = "工具执行结果")
public class ToolResult {
    
    @Schema(description = "工具调用 ID")
    private String toolUseId;
    
    @Schema(description = "执行结果内容")
    private String content;
    
    @Schema(description = "是否为错误")
    private boolean isError;
}

/**
 * 工具结果请求（继续对话）
 */
@Data
@Schema(description = "工具结果请求")
public class ToolResultRequest {
    
    @Schema(description = "工具调用 ID")
    private String toolUseId;
    
    @Schema(description = "工具执行结果")
    private String result;
    
    @Schema(description = "是否为错误结果")
    private boolean isError = false;
    
    @Schema(description = "模型名称")
    private String model;
    
    @Schema(description = "最大 Token 数")
    private Integer maxTokens;
    
    @Schema(description = "之前的响应 ID")
    private String previousResponseId;
    
    @Schema(description = "原始用户消息")
    private String originalUserMessage;
    
    @Schema(description = "对话历史")
    private List<ConversationMessage> conversationHistory;
}
```

#### 3.3.5 Vision 相关 DTO

```java
package org.ai.llmGateway.dto;

import com.anthropic.models.messages.MediaType;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * Vision 图片请求
 */
@Data
@Schema(description = "Vision 图片请求")
public class VisionRequest {
    
    @Schema(description = "用户消息（关于图片的问题或描述）")
    private String message;
    
    @Schema(description = "图片 Base64 数据")
    private String imageData;
    
    @Schema(description = "图片媒体类型", example = "image/jpeg")
    private MediaType imageMediaType;
    
    @Schema(description = "模型名称")
    private String model;
    
    @Schema(description = "最大 Token 数")
    private Integer maxTokens;
}
```

#### 3.3.6 长文本上下文 DTO

```java
package org.ai.llmGateway.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 长文本上下文请求（支持 200K tokens）
 */
@Data
@Schema(description = "长文本上下文请求")
public class LongContextRequest {
    
    @Schema(description = "系统提示词")
    private String systemPrompt;
    
    @Schema(description = "上下文消息列表（可包含大量历史对话）")
    private List<ConversationMessage> contextMessages;
    
    @Schema(description = "新消息")
    private String newMessage;
    
    @Schema(description = "最大 Token 数", example = "4096")
    private Integer maxTokens;
}
```

---

## 4. REST API 接口

### 4.1 完整控制器 (AnthropicController.java)

```java
package org.ai.llmGateway.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.ai.llmGateway.dto.*;
import org.ai.llmGateway.service.AnthropicService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;

import com.anthropic.models.messages.MessageCreateResponse;
import com.anthropic.models.messages.ToolUseBlock;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Anthropic Claude API 控制器
 * 提供完整功能的 RESTful 接口
 * 
 * @author llmGateway Team
 */
@RestController
@RequestMapping("/api/anthropic")
@RequiredArgsConstructor
@Tag(name = "Anthropic Claude API", description = "Claude AI 完整功能接口")
public class AnthropicController {

    private final AnthropicService anthropicService;

    // ==================== 基础消息接口 ====================

    /**
     * 发送消息（支持完整参数）
     */
    @PostMapping("/message")
    @Operation(summary = "发送消息", description = "向 Claude AI 发送消息，支持完整参数配置")
    public ResponseEntity<MessageResponse> sendMessage(@RequestBody MessageRequest request) {
        MessageCreateResponse response = anthropicService.sendMessage(request);
        String textContent = anthropicService.extractTextContent(response);
        return ResponseEntity.ok(new MessageResponse(textContent, response.id(), response.model()));
    }

    /**
     * 多轮对话
     */
    @PostMapping("/conversation")
    @Operation(summary = "多轮对话", description = "基于历史对话上下文与 Claude AI 进行多轮对话")
    public ResponseEntity<MessageResponse> sendConversation(@RequestBody ConversationRequest request) {
        MessageCreateResponse response = anthropicService.sendConversation(request);
        String textContent = anthropicService.extractTextContent(response);
        return ResponseEntity.ok(new MessageResponse(textContent, response.id(), response.model()));
    }

    // ==================== 工具调用接口 ====================

    /**
     * 发送带工具调用的消息
     */
    @PostMapping("/tools")
    @Operation(summary = "工具调用", description = "发送消息并允许 AI 调用定义的工具")
    public ResponseEntity<ToolCallResponse> sendWithTools(@RequestBody ToolCallRequest request) {
        MessageCreateResponse response = anthropicService.sendWithTools(request);
        
        // 提取文本内容和工具调用
        String textContent = anthropicService.extractTextContent(response);
        List<ToolUseBlock> toolUseBlocks = anthropicService.extractToolUseBlocks(response);
        
        List<ToolCallInfo> toolCalls = toolUseBlocks.stream()
                .map(block -> new ToolCallInfo(
                        block.id(),
                        block.name(),
                        block.input().toString()
                ))
                .collect(Collectors.toList());
        
        return ResponseEntity.ok(new ToolCallResponse(
                response.id(),
                textContent,
                toolCalls,
                response.model()
        ));
    }

    /**
     * 继续工具调用对话
     */
    @PostMapping("/tools/continue")
    @Operation(summary = "继续工具调用", description = "提交工具执行结果并继续对话")
    public ResponseEntity<MessageResponse> continueToolCall(@RequestBody ToolResultRequest request) {
        MessageCreateResponse response = anthropicService.continueToolCall(request);
        String textContent = anthropicService.extractTextContent(response);
        return ResponseEntity.ok(new MessageResponse(textContent, response.id(), response.model()));
    }

    // ==================== 流式响应接口 ====================

    /**
     * 流式响应
     */
    @PostMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    @Operation(summary = "流式响应", description = "以 Server-Sent Events 形式返回流式响应")
    public Flux<org.springframework.http.codec.ServerSentEvent<String>> sendMessageStream(
            @RequestBody MessageRequest request) {
        return anthropicService.sendMessageStream(request);
    }

    // ==================== Vision 接口 ====================

    /**
     * 图片识别
     */
    @PostMapping("/vision")
    @Operation(summary = "图片识别", description = "发送图片并获取 AI 的理解")
    public ResponseEntity<MessageResponse> sendVisionMessage(@RequestBody VisionRequest request) {
        MessageCreateResponse response = anthropicService.sendVisionMessage(request);
        String textContent = anthropicService.extractTextContent(response);
        return ResponseEntity.ok(new MessageResponse(textContent, response.id(), response.model()));
    }

    // ==================== 长文本上下文接口 ====================

    /**
     * 长文本上下文
     */
    @PostMapping("/long-context")
    @Operation(summary = "长文本上下文", description = "处理包含大量历史消息的对话（支持 200K tokens）")
    public ResponseEntity<MessageResponse> sendLongContext(@RequestBody LongContextRequest request) {
        MessageCreateResponse response = anthropicService.sendLongContext(request);
        String textContent = anthropicService.extractTextContent(response);
        return ResponseEntity.ok(new MessageResponse(textContent, response.id(), response.model()));
    }
}
```

### 4.2 响应 DTO

```java
package org.ai.llmGateway.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 消息响应体
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "消息响应")
public class MessageResponse {
    
    @Schema(description = "AI 助手的回复内容")
    private String response;
    
    @Schema(description = "响应 ID")
    private String responseId;
    
    @Schema(description = "使用的模型")
    private String model;
    
    @Schema(description = "响应时间戳")
    private long timestamp;
    
    public MessageResponse(String response, String responseId, String model) {
        this.response = response;
        this.responseId = responseId;
        this.model = model;
        this.timestamp = System.currentTimeMillis();
    }
}

/**
 * 工具调用响应
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "工具调用响应")
public class ToolCallResponse {
    
    @Schema(description = "响应 ID")
    private String responseId;
    
    @Schema(description = "文本回复")
    private String text;
    
    @Schema(description = "工具调用列表")
    private List<ToolCallInfo> toolCalls;
    
    @Schema(description = "使用的模型")
    private String model;
}

/**
 * 工具调用信息
 */
@Data
@AllArgsConstructor
@Schema(description = "工具调用信息")
public class ToolCallInfo {
    
    @Schema(description = "工具调用 ID")
    private String toolUseId;
    
    @Schema(description = "工具名称")
    private String toolName;
    
    @Schema(description = "工具输入参数 (JSON 字符串)")
    private String toolInput;
}
```

---

## 5. API 接口文档

### 5.1 接口列表

| 接口路径 | 方法 | 功能描述 |
|---------|------|---------|
| `/api/anthropic/message` | POST | 发送消息（支持完整参数） |
| `/api/anthropic/conversation` | POST | 多轮对话 |
| `/api/anthropic/tools` | POST | 工具调用 (Function Calling) |
| `/api/anthropic/tools/continue` | POST | 继续工具调用 |
| `/api/anthropic/stream` | POST | 流式响应 (SSE) |
| `/api/anthropic/vision` | POST | 图片识别 (Vision) |
| `/api/anthropic/long-context` | POST | 长文本上下文 (200K tokens) |

### 5.2 详细说明

#### 5.2.1 发送消息（完整参数）

**请求**
```http
POST /api/anthropic/message
Content-Type: application/json

{
  "message": "你好，请介绍一下 Java",
  "model": "claude-3-5-sonnet-20241022",
  "systemPrompt": "你是一个专业的编程助手",
  "maxTokens": 4096,
  "temperature": 0.7,
  "topP": 0.9,
  "topK": 40
}
```

**响应**
```http
200 OK
Content-Type: application/json

{
  "response": "Java 是一种广泛使用的面向对象编程语言...",
  "responseId": "msg_abc123",
  "model": "claude-3-5-sonnet-20241022",
  "timestamp": 1704067200000
}
```

**错误响应**
```http
400 Bad Request
{
  "error": "消息内容不能为空"
}

500 Internal Server Error
{
  "error": "Anthropic API 调用失败: API Key 无效"
}
```

#### 5.2.2 多轮对话

**请求**
```http
POST /api/anthropic/conversation
Content-Type: application/json

{
  "model": "claude-3-5-sonnet-20241022",
  "systemPrompt": "你是一个专业的编程助手",
  "history": [
    {"isUser": true, "content": "什么是 Spring Boot？"},
    {"isUser": false, "content": "Spring Boot 是一个简化的 Spring 应用框架..."}
  ],
  "newMessage": "它有哪些优势？"
}
```

**响应**
```http
200 OK
{
  "response": "Spring Boot 的主要优势包括：1. 自动配置...",
  "responseId": "msg_def456",
  "model": "claude-3-5-sonnet-20241022",
  "timestamp": 1704067200000
}
```

#### 5.2.3 工具调用 (Function Calling)

**请求**
```http
POST /api/anthropic/tools
Content-Type: application/json

{
  "message": "北京今天的天气怎么样？",
  "systemPrompt": "你可以使用天气工具来查询天气信息",
  "tools": [
    {
      "name": "get_weather",
      "description": "获取指定城市的天气信息",
      "inputSchema": {
        "type": "object",
        "properties": {
          "city": {"type": "string", "description": "城市名称"}
        },
        "required": ["city"]
      }
    }
  ]
}
```

**响应**
```http
200 OK
{
  "responseId": "msg_tool123",
  "text": "我来帮你查询北京的天气情况。",
  "toolCalls": [
    {
      "toolUseId": "toolu_abc123",
      "toolName": "get_weather",
      "toolInput": "{\"city\":\"北京\"}"
    }
  ],
  "model": "claude-3-5-sonnet-20241022"
}
```

#### 5.2.4 流式响应 (SSE)

**请求**
```http
POST /api/anthropic/stream
Content-Type: application/json

{
  "message": "请详细介绍一下人工智能的发展历程",
  "model": "claude-3-5-sonnet-20241022"
}
```

**响应**
```http
200 OK
Content-Type: text/event-stream

event: message_start
data: msg_789xyz

event: content_block_start
data: TEXT

event: content_block_delta
data: 人工智能

event: content_block_delta
data: 的发展历程

event: content_block_delta
data: 可以追溯到

event: message_stop
data: done
```

#### 5.2.5 图片识别 (Vision)

**请求**
```http
POST /api/anthropic/vision
Content-Type: application/json

{
  "message": "请描述这张图片的内容",
  "imageData": "iVBORw0KGgoAAAANSUhEUgAAAAUA...",
  "imageMediaType": "image/jpeg",
  "model": "claude-3-5-sonnet-20241022"
}
```

**响应**
```http
200 OK
{
  "response": "这是一张展示...的图片",
  "responseId": "msg_vision123",
  "model": "claude-3-5-sonnet-20241022",
  "timestamp": 1704067200000
}
```

#### 5.2.6 长文本上下文 (200K Tokens)

**请求**
```http
POST /api/anthropic/long-context
Content-Type: application/json

{
  "systemPrompt": "你是一个专业的文档分析助手",
  "contextMessages": [
    {"isUser": true, "content": "这里是大量文档内容..."},
    {"isUser": false, "content": "我已经阅读了文档内容"}
  ],
  "newMessage": "请总结文档的核心观点",
  "maxTokens": 4096
}
```

**响应**
```http
200 OK
{
  "response": "根据文档内容，核心观点是...",
  "responseId": "msg_long123",
  "model": "claude-3-5-sonnet-20241022",
  "timestamp": 1704067200000
}
```

---

## 6. 错误处理

### 6.1 异常处理器

```java
package org.ai.llmGateway.exception;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * 全局异常处理器
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    /**
     * 处理 Anthropic API 异常
     */
    @ExceptionHandler(com.anthropic.core.ApiException.class)
    public ResponseEntity<ErrorResponse> handleAnthropicApiException(
            com.anthropic.core.ApiException e) {
        log.error("Anthropic API 调用失败", e);
        
        ErrorResponse error = new ErrorResponse(
                "ANTHROPIC_API_ERROR",
                "Claude API 调用失败: " + e.getMessage(),
                System.currentTimeMillis()
        );
        
        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(error);
    }

    /**
     * 处理参数校验异常
     */
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorResponse> handleIllegalArgument(
            IllegalArgumentException e) {
        log.error("参数校验失败", e);
        
        ErrorResponse error = new ErrorResponse(
                "INVALID_ARGUMENT",
                e.getMessage(),
                System.currentTimeMillis()
        );
        
        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(error);
    }
}

/**
 * 错误响应体
 */
record ErrorResponse(
        String error,
        String message,
        long timestamp
) {}
```

### 6.2 常见错误

| 错误类型 | HTTP 状态码 | 说明 |
|---------|------------|------|
| `INVALID_ARGUMENT` | 400 | 请求参数不合法 |
| `ANTHROPIC_API_ERROR` | 500 | Anthropic API 调用失败 |
| `UNAUTHORIZED` | 401 | API Key 无效或缺失 |
| `RATE_LIMIT_EXCEEDED` | 429 | 请求频率超限 |

---

## 7. 测试

### 7.1 单元测试

```java
package org.ai.llmGateway.service;

import com.anthropic.client.AnthropicClient;
import com.anthropic.models.messages.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.springframework.boot.test.context.SpringBootTest;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class AnthropicServiceTest {

    @Mock
    private AnthropicClient anthropicClient;

    @Mock
    private MessageCreateResponse response;

    @InjectMocks
    private AnthropicService anthropicService;

    @Test
    void testSendMessage_Success() {
        // Arrange
        String testMessage = "测试消息";
        String expectedResponse = "这是测试响应";
        
        when(anthropicClient.messages().create(any(MessageCreateParams.class)))
                .thenReturn(response);
        
        // Act
        String actualResponse = anthropicService.sendMessage(testMessage);
        
        // Assert
        verify(anthropicClient.messages()).create(any(MessageCreateParams.class));
    }
}
```

### 7.2 集成测试

```bash
# 运行所有测试
mvn test

# 运行特定测试
mvn test -Dtest=AnthropicServiceTest
```

---

## 8. 部署说明

### 8.1 配置检查清单

- [ ] 添加 `ANTHROPIC_API_KEY` 环境变量
- [ ] 配置日志级别
- [ ] 设置请求超时时间（如需要）
- [ ] 配置模型版本（如需要）

### 8.2 启动应用

```bash
# 开发环境
mvn spring-boot:run

# 生产环境
java -jar target/llmGateway-*.jar
```

### 8.3 健康检查

```bash
curl http://localhost:8080/actuator/health
```

---

## 9. 参考资料

- [Anthropic 官方文档](https://docs.anthropic.com)
- [Claude API 消息接口](https://docs.anthropic.com/en/api/messages)
- [Anthropic Java SDK GitHub](https://github.com/anthropics/anthropic-sdk-java)

---

## 10. 附录

### 10.1 支持的模型

| 模型名称 | 说明 |
|---------|------|
| `claude-3-5-sonnet-20241022` | Claude 3.5 Sonnet (推荐) |
| `claude-3-opus-20240229` | Claude 3 Opus |
| `claude-3-sonnet-20240229` | Claude 3 Sonnet |
| `claude-3-haiku-20240307` | Claude 3 Haiku (快速) |

### 10.2 API 限制

- 最大 Token 数: 4096 (可配置)
- 请求超时: 60秒 (默认)
- 速率限制: 取决于 Anthropic 账户级别

---

*文档版本: 1.0.0*
*最后更新: 2025年*
