# OpenAI Java SDK (v4.11.0) 集成文档

## 概述

本文档详细介绍了如何在 `llmGateway` 项目中集成和使用 OpenAI Java SDK v4.11.0，提供了完整的配置指南、API 使用示例和 Web 接口对接文档。特别强调了工具调用（Function Calling）、多条消息处理、完整的 OpenAPI 请求参数等高级功能。

## 依赖信息

### Maven 依赖
```xml
<dependency>
    <groupId>com.openai</groupId>
    <artifactId>openai-java</artifactId>
    <version>4.11.0</version>
</dependency>
```

### SDK 特性
- **官方支持**: OpenAI 官方 Java SDK
- **代码示例**: 202+ 个可用代码片段
- **源信誉**: High（官方高质量库）
- **基准分数**: 83.2/100
- **Context7 ID**: `/openai/openai-java`
- **功能支持**: Chat Completions、工具调用、流式响应、嵌入、内容审核、批量处理等

## 安装与配置

### 1. 环境变量配置
在 `application.yaml` 中添加 OpenAI API 密钥配置：

```yaml
openai:
  api-key: ${OPENAI_API_KEY}
  organization: ${OPENAI_ORG_ID:} # 可选
  base-url: ${OPENAI_BASE_URL:https://api.openai.com/v1} # 可选，支持自定义代理
```

或者通过环境变量：
```bash
export OPENAI_API_KEY=sk-xxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxx
```

### 2. 客户端初始化
创建配置类和客户端 Bean：

```java
@Configuration
public class OpenAIConfig {
    
    @Value("${openai.api-key}")
    private String apiKey;
    
    @Value("${openai.organization:}")
    private String organization;
    
    @Value("${openai.base-url:https://api.openai.com/v1}")
    private String baseUrl;
    
    @Bean
    public OpenAIClient openAIClient() {
        OpenAIClient client = OpenAIOkHttpClient.builder()
            .apiKey(apiKey)
            .organization(organization)
            .baseUrl(baseUrl)
            .build();
        return client;
    }
}
```

### 完整的 Chat Completions 请求参数

OpenAI Java SDK 支持完整的 Chat Completions API 参数，以下是所有可用参数的详细说明：

```java
public class ChatCompletionParams {
    // 必需参数
    private String model;                          // 模型 ID
    private List<ChatCompletionMessageParam> messages; // 消息列表
    
    // 可选参数
    private Integer maxCompletionTokens;          // 最大生成 tokens
    private Integer maxPromptTokens;              // 最大提示 tokens
    private Double temperature;                   // 温度 (0-2)
    private Double topP;                          // Top-p 采样
    private Integer n;                            // 生成数量
    private Boolean stream;                       // 是否流式
    private List<String> stop;                    // 停止序列
    private Double presencePenalty;               // 存在惩罚 (-2.0 到 2.0)
    private Double frequencyPenalty;              // 频率惩罚 (-2.0 到 2.0)
    private Object responseFormat;                // 响应格式
    private Integer seed;                         // 随机种子
    private Map<String, Integer> logitBias;       // Logit 偏差
    private Boolean parallelToolCalls;           // 并行工具调用
    private Object tools;                         // 工具定义
    private String toolChoice;                    // 工具选择策略
    private Object functionCall;                  // 函数调用（旧版）
    private Object functions;                     // 函数定义（旧版）
    private String user;                          // 用户标识
}
```

### 完整的消息参数类型

```java
// 消息角色枚举
public enum ChatCompletionMessageRole {
    SYSTEM,      // 系统消息
    USER,        // 用户消息
    ASSISTANT,   // 助手消息
    DEVELOPER,   // 开发者消息
    TOOL         // 工具消息
}

// 消息参数构建器
public class ChatCompletionMessageParam {
    private ChatCompletionMessageRole role;       // 消息角色
    private String content;                       // 消息内容
    private List<ChatCompletionMessageToolCallParam> toolCalls; // 工具调用
    private String toolCallId;                    // 工具调用ID（仅工具消息）
    private String name;                          // 函数/工具名称（仅函数消息）
}

// 工具调用参数
public class ChatCompletionMessageToolCallParam {
    private String id;                            // 工具调用ID
    private String type;                          // 类型（固定为 "function"）
    private ChatCompletionMessageToolCallFunction function; // 函数信息
}

// 函数信息
public class ChatCompletionMessageToolCallFunction {
    private String name;                          // 函数名称
    private String arguments;                     // JSON 格式的参数
}
```

## 核心 API 使用指南

### 1. Chat Completions（聊天完成）

#### 基础使用 - 完整参数示例
```java
@Service
public class ChatService {
    
    @Autowired
    private OpenAIClient client;
    
    public String chatCompletion(ChatRequest request) {
        // 构建消息列表（支持多种角色）
        List<ChatCompletionMessageParam> messages = Arrays.asList(
            ChatCompletionMessageParam.builder()
                .role(ChatCompletionMessageRole.SYSTEM)
                .content("你是一个有帮助的AI助手，请用中文回答。")
                .build(),
            ChatCompletionMessageParam.builder()
                .role(ChatCompletionMessageRole.DEVELOPER)
                .content("保持回答简洁明了。")
                .build(),
            ChatCompletionMessageParam.builder()
                .role(ChatCompletionMessageRole.USER)
                .content(request.getPrompt())
                .build()
        );
        
        ChatCompletionCreateParams params = ChatCompletionCreateParams.builder()
            .model(ChatModel.GPT_4_1)
            .messages(messages)
            .maxCompletionTokens(request.getMaxTokens())
            .temperature(request.getTemperature())
            .topP(0.9)
            .frequencyPenalty(0.1)
            .presencePenalty(0.1)
            .n(1)
            .seed(request.getSeed())
            .user(request.getUserId())
            .stop(Arrays.asList("\n", "。", "！"))
            .build();
            
        ChatCompletion completion = client.chat().completions().create(params);
        
        return completion.choices().stream()
            .flatMap(choice -> choice.message().content().stream())
            .collect(Collectors.joining());
    }
}

@Data
class ChatRequest {
    @NotBlank
    private String prompt;
    private String model = "gpt-4.1";
    private Double temperature = 0.7;
    private Integer maxTokens = 2048;
    private Integer seed;
    private String userId;
}
```

#### 结构化输出（支持 JSON Schema 验证）
```java
import com.openai.core.JsonSchemaLocalValidation;
import com.fasterxml.jackson.annotation.JsonClassDescription;
import com.fasterxml.jackson.annotation.JsonPropertyDescription;

// 使用 Jackson 注解定义结构化输出
@JsonClassDescription("书籍信息")
class Book {
    @JsonPropertyDescription("书籍标题")
    public String title;
    
    @JsonPropertyDescription("作者信息")
    public Person author;
    
    @JsonPropertyDescription("出版年份")
    public int publicationYear;
    
    @JsonPropertyDescription("ISBN号（可选）")
    public Optional<String> isbn;
}

@JsonClassDescription("书籍列表")
class BookList {
    @JsonPropertyDescription("书籍集合")
    public List<Book> books;
}

// 启用或禁用本地 JSON Schema 验证
public BookList getStructuredResponse(String query) {
    StructuredChatCompletionCreateParams<BookList> params = ChatCompletionCreateParams.builder()
        .addSystemMessage("你是一个图书管理员，请按指定格式返回书籍信息。")
        .addUserMessage(query)
        .model(ChatModel.GPT_4_1)
        .responseFormat(BookList.class, JsonSchemaLocalValidation.YES) // 启用本地验证
        .build();
    
    return client.chat().completions().create(params)
        .choices().get(0)
        .message().content().get(0);
}
```

### 2. 工具调用（Function Calling）完整示例

工具调用是 OpenAI API 的核心功能，允许 AI 模型调用外部函数并获取结果。以下是完整的工具调用实现：

#### 工具定义与注解
```java
import com.fasterxml.jackson.annotation.JsonClassDescription;
import com.fasterxml.jackson.annotation.JsonPropertyDescription;
import com.openai.core.JsonSchemaLocalValidation;

// 工具类 1: 获取天气信息
@JsonClassDescription("获取指定城市的当前天气信息")
public class GetWeather {
    @JsonPropertyDescription("城市名称，例如：北京、上海")
    public String city;
    
    @JsonPropertyDescription("温度单位，celsius（摄氏度）或 fahrenheit（华氏度）")
    public String unit = "celsius";
    
    public WeatherInfo execute() {
        // 实际业务逻辑：查询天气 API 或数据库
        return new WeatherInfo(city, "晴天", 22.5, "2025-01-15");
    }
}

// 工具类 2: 计算数学表达式
@JsonClassDescription("计算数学表达式的结果")
public class CalculateMath {
    @JsonPropertyDescription("数学表达式，例如：2+3*4、sqrt(16)")
    public String expression;
    
    public CalculationResult execute() {
        try {
            // 使用表达式解析器计算
            double result = evaluateExpression(expression);
            return new CalculationResult(expression, result);
        } catch (Exception e) {
            return new CalculationResult(expression, "计算错误：" + e.getMessage());
        }
    }
}

// 工具类 3: 查询数据库
@JsonClassDescription("查询用户信息数据库")
public class QueryDatabase {
    @JsonPropertyDescription("用户ID或用户名")
    public String userId;
    
    @JsonPropertyDescription("查询字段，可选值：profile、orders、settings")
    public String field = "profile";
    
    public UserInfo execute() {
        // 数据库查询逻辑
        return new UserInfo(userId, "张三", "zhangsan@example.com");
    }
}

// 响应数据类
@Data
class WeatherInfo {
    private String city;
    private String condition;
    private Double temperature;
    private String date;
    
    public WeatherInfo(String city, String condition, Double temperature, String date) {
        this.city = city;
        this.condition = condition;
        this.temperature = temperature;
        this.date = date;
    }
}

@Data
class CalculationResult {
    private String expression;
    private Object result;
    
    public CalculationResult(String expression, Object result) {
        this.expression = expression;
        this.result = result;
    }
}

@Data
class UserInfo {
    private String userId;
    private String name;
    private String email;
    
    public UserInfo(String userId, String name, String email) {
        this.userId = userId;
        this.name = name;
        this.email = email;
    }
}
```

#### 完整的工具调用流程
```java
@Service
public class ToolCallingService {
    
    @Autowired
    private OpenAIClient client;
    
    /**
     * 执行带工具调用的聊天对话
     */
    public String executeWithTools(String userPrompt, List<Class<?>> toolClasses) {
        // 1. 构建初始参数（添加工具）
        ChatCompletionCreateParams.Builder builder = ChatCompletionCreateParams.builder()
            .model(ChatModel.GPT_4_1)
            .addSystemMessage("你可以使用提供的工具来获取信息。")
            .addUserMessage(userPrompt)
            .maxCompletionTokens(2048)
            .parallelToolCalls(true); // 启用并行工具调用
        
        /**/// 2. 添加所有工具定义（可选择是否启用本地验证）
        toolClasses.forEach(toolClass -> 
            builder.addTool(toolClass, JsonSchemaLocalValidation.YES)
        );
        
        // 3. 创建初始对话
        ChatCompletionCreateParams initialParams = builder.build();
        
        // 4. 执行第一次调用
        ChatCompletion initialCompletion = client.chat().completions().create(initialParams);
        
        // 5. 处理工具调用并构建后续对话
        ChatCompletionCreateParams.Builder conversationBuilder = ChatCompletionCreateParams.builder()
            .model(ChatModel.GPT_4_1)
            .maxCompletionTokens(2048);
        
        // 添加初始消息
        conversationBuilder.addMessage(initialCompletion.choices().get(0).message());
        
        // 处理工具调用
        boolean hasToolCalls = processToolCalls(initialCompletion, conversationBuilder);
        
        if (hasToolCalls) {
            // 执行带工具结果的后续调用
            ChatCompletion finalCompletion = client.chat().completions()
                .create(conversationBuilder.build());
            
            return finalCompletion.choices().stream()
                .flatMap(choice -> choice.message().content().stream())
                .collect(Collectors.joining());
        } else {
            // 没有工具调用，直接返回结果
            return initialCompletion.choices().stream()
                .flatMap(choice -> choice.message().content().stream())
                .collect(Collectors.joining());
        }
    }
    
    /**
     * 处理工具调用，添加工具结果到对话
     */
    private boolean processToolCalls(ChatCompletion completion, 
                                     ChatCompletionCreateParams.Builder builder) {
        ChatCompletionMessage assistantMessage = completion.choices().get(0).message();
        List<ChatCompletionMessageToolCall> toolCalls = assistantMessage.toolCalls()
            .map(List::stream)
            .orElse(Stream.empty())
            .collect(Collectors.toList());
        
        if (toolCalls.isEmpty()) {
            return false;
        }
        
        // 执行每个工具调用并添加结果
        toolCalls.forEach(toolCall -> {
            Object result = executeToolFunction(toolCall.function());
            
            // 添加工具消息到对话
            builder.addMessage(ChatCompletionMessageParam.builder()
                .role(ChatCompletionMessageRole.TOOL)
                .toolCallId(toolCall.id())
                .contentAsJson(result) // 以JSON格式添加结果
                .build());
        });
        
        return true;
    }
    
    /**
     * 执行具体的工具函数
     */
    private Object executeToolFunction(ChatCompletionMessageToolCall.Function function) {
        switch (function.name()) {
            case "GetWeather":
                GetWeather weatherTool = function.arguments(GetWeather.class);
                return weatherTool.execute();
                
            case "CalculateMath":
                CalculateMath mathTool = function.arguments(CalculateMath.class);
                return mathTool.execute();
                
            case "QueryDatabase":
                QueryDatabase dbTool = function.arguments(QueryDatabase.class);
                return dbTool.execute();
                
            default:
                throw new IllegalArgumentException("未知的工具函数：" + function.name());
        }
    }
}
```

### 3. 流式响应与消息处理

#### 同步流式响应
```java
public SseEmitter streamChatCompletion(String prompt, String sessionId) {
    SseEmitter emitter = new SseEmitter(30000L); // 30秒超时
    
    ChatCompletionCreateParams params = ChatCompletionCreateParams.builder()
        .model(ChatModel.GPT_4_1)
        .addSystemMessage("你是一个流式响应的AI助手。")
        .addUserMessage(prompt)
        .maxCompletionTokens(2048)
        .temperature(0.7)
        .stream(true)
        .build();
    
    // 在单独的线程中处理流式响应
    executorService.execute(() -> {
        try (StreamResponse<ChatCompletionChunk> streamResponse = 
                client.chat().completions().createStreaming(params)) {
            
            // 使用 ChatCompletionAccumulator 积累完整响应
            ChatCompletionAccumulator accumulator = ChatCompletionAccumulator.create();
            
            streamResponse.stream()
                .peek(accumulator::accumulate) // 积累响应
                .flatMap(chunk -> chunk.choices().stream())
                .flatMap(choice -> choice.delta().content().stream())
                .forEach(content -> {
                    try {
                        // 发送流式数据给客户端
                        emitter.send(SseEmitter.event()
                            .data(content)
                            .id(sessionId));
                    } catch (IOException e) {
                        emitter.completeWithError(e);
                    }
                });
            
            // 流式处理完成，发送完整响应
            ChatCompletion finalCompletion = accumulator.chatCompletion();
            emitter.send(SseEmitter.event()
                .data("\n\n[完整响应完成]")
                .id(sessionId));
            
            // 可选：保存完整响应到数据库
            saveCompletionToDatabase(sessionId, finalCompletion);
            
            emitter.complete();
        } catch (Exception e) {
            emitter.completeWithError(e);
        }
    });
    
    return emitter;
}
```

#### 异步流式响应
```java
public CompletableFuture<String> asyncStreamChatCompletion(String prompt) {
    OpenAIClientAsync asyncClient = OpenAIOkHttpClientAsync.fromEnv();
    
    ChatCompletionCreateParams params = ChatCompletionCreateParams.builder()
        .model(ChatModel.GPT_4_1)
        .addUserMessage(prompt)
        .maxCompletionTokens(2048)
        .stream(true)
        .build();
    
    // 异步流式响应处理
    ChatCompletionAccumulator accumulator = ChatCompletionAccumulator.create();
    StringBuilder streamingContent = new StringBuilder();
    
    CompletableFuture<Void> future = asyncClient.chat()
        .completions()
        .createStreaming(params)
        .subscribe(chunk -> {
            accumulator.accumulate(chunk);
            
            // 提取并拼接流式内容
            chunk.choices().stream()
                .flatMap(choice -> choice.delta().content().stream())
                .forEach(streamingContent::append);
        })
        .onCompleteFuture();
    
    return future.thenApply(unused -> {
        // 流式处理完成，返回完整内容
        ChatCompletion finalCompletion = accumulator.chatCompletion();
        return streamingContent.toString();
    });
}
```

#### 带工具调用的流式响应
```java
public void streamWithTools(String prompt) {
    // 构建带工具的请求
    ChatCompletionCreateParams.Builder builder = ChatCompletionCreateParams.builder()
        .model(ChatModel.GPT_4_1)
        .addUserMessage(prompt)
        .maxCompletionTokens(2048)
        .addTool(GetWeather.class)
        .addTool(CalculateMath.class)
        .stream(true);
    
    try (StreamResponse<ChatCompletionChunk> streamResponse = 
            client.chat().completions().createStreaming(builder.build())) {
        
        List<ChatCompletionMessageToolCall> toolCalls = new ArrayList<>();
        StringBuilder contentBuilder = new StringBuilder();
        
        streamResponse.stream().forEach(chunk -> {
            // 处理内容
            chunk.choices().stream()
                .flatMap(choice -> choice.delta().content().stream())
                .forEach(contentBuilder::append);
            
            // 收集工具调用（可能在多个chunk中）
            chunk.choices().stream()
                .flatMap(choice -> choice.delta().toolCalls().stream())
                .flatMap(List::stream)
                .forEach(toolCalls::add);
        });
        
        // 如果有工具调用，执行并继续对话
        if (!toolCalls.isEmpty()) {
            executeToolCallsAndContinue(toolCalls, contentBuilder.toString());
        }
    }
}
```

### 4. 多条消息对话管理

完整的对话系统需要管理多轮对话历史，以下是实现方案：

```java
@Service
public class ConversationManager {
    
    @Autowired
    private OpenAIClient client;
    
    // 内存中的对话历史（生产环境应使用 Redis 或数据库）
    private final Map<String, List<ChatCompletionMessageParam>> conversationHistory = new ConcurrentHashMap<>();
    
    /**
     * 添加消息到对话历史
     */
    public void addMessage(String conversationId, ChatCompletionMessageRole role, String content) {
        conversationHistory.computeIfAbsent(conversationId, k -> new ArrayList<>())
            .add(ChatCompletionMessageParam.builder()
                .role(role)
                .content(content)
                .build());
    }
    
    /**
     * 添加工具调用结果到对话历史
     */
    public void addToolResult(String conversationId, String toolCallId, Object result) {
        conversationHistory.computeIfAbsent(conversationId, k -> new ArrayList<>())
            .add(ChatCompletionMessageParam.builder()
                .role(ChatCompletionMessageRole.TOOL)
                .toolCallId(toolCallId)
                .contentAsJson(result)
                .build());
    }
    
    /**
     * 执行对话（支持历史上下文）
     */
    public ChatResponse executeConversation(String conversationId, String userMessage, 
                                            List<Class<?>> availableTools) {
        // 1. 添加用户消息到历史
        addMessage(conversationId, ChatCompletionMessageRole.USER, userMessage);
        
        // 2. 获取对话历史
        List<ChatCompletionMessageParam> history = conversationHistory.get(conversationId);
        
        // 3. 构建请求参数
        ChatCompletionCreateParams.Builder builder = ChatCompletionCreateParams.builder()
            .model(ChatModel.GPT_4_1)
            .messages(history)
            .maxCompletionTokens(2048)
            .temperature(0.7);
        
        // 4. 添加可用工具
        if (availableTools != null && !availableTools.isEmpty()) {
            availableTools.forEach(toolClass -> 
                builder.addTool(toolClass, JsonSchemaLocalValidation.YES)
            );
            builder.parallelToolCalls(true);
        }
        
        // 5. 执行请求
        ChatCompletionCreateParams params = builder.build();
        ChatCompletion completion = client.chat().completions().create(params);
        
        // 6. 获取助手响应
        ChatCompletionMessage assistantMessage = completion.choices().get(0).message();
        String content = assistantMessage.content()
            .map(List::stream)
            .orElse(Stream.empty())
            .collect(Collectors.joining());
        
        // 7. 处理工具调用
        List<ToolCallResult> toolResults = new ArrayList<>();
        if (assistantMessage.toolCalls().isPresent()) {
            List<ChatCompletionMessageToolCall> toolCalls = assistantMessage.toolCalls().get();
            
            for (ChatCompletionMessageToolCall toolCall : toolCalls) {
                // 执行工具
                Object result = executeTool(toolCall.function());
                
                // 添加到对话历史
                addToolResult(conversationId, toolCall.id(), result);
                
                toolResults.add(new ToolCallResult(
                    toolCall.function().name(), 
                    result, 
                    toolCall.id()
                ));
            }
            
            // 如果有工具调用，递归执行（带上工具结果）
            if (!toolResults.isEmpty()) {
                return executeConversation(conversationId, "请基于工具结果继续回答。", availableTools);
            }
        }
        
        // 8. 添加助手响应到历史
        addMessage(conversationId, ChatCompletionMessageRole.ASSISTANT, content);
        
        // 9. 返回响应
        return ChatResponse.builder()
            .content(content)
            .toolCalls(toolResults)
            .conversationId(conversationId)
            .messageId(UUID.randomUUID().toString())
            .timestamp(LocalDateTime.now())
            .build();
    }
    
    /**
     * 获取对话摘要（用于长对话压缩）
     */
    public String summarizeConversation(String conversationId) {
        List<ChatCompletionMessageParam> history = conversationHistory.get(conversationId);
        if (history == null || history.isEmpty()) {
            return "无对话历史";
        }
        
        // 构建摘要请求
        List<ChatCompletionMessageParam> summaryMessages = Arrays.asList(
            ChatCompletionMessageParam.builder()
                .role(ChatCompletionMessageRole.SYSTEM)
                .content("请为以下对话生成一个简洁的摘要。")
                .build(),
            ChatCompletionMessageParam.builder()
                .role(ChatCompletionMessageRole.USER)
                .content("对话历史：\n" + formatConversationHistory(history))
                .build()
        );
        
        ChatCompletionCreateParams params = ChatCompletionCreateParams.builder()
            .model(ChatModel.GPT_4_1)
            .messages(summaryMessages)
            .maxCompletionTokens(500)
            .build();
        
        ChatCompletion completion = client.chat().completions().create(params);
        
        return completion.choices().stream()
            .flatMap(choice -> choice.message().content().stream())
            .collect(Collectors.joining());
    }
    
    /**
     * 清理旧的历史记录（防止 token 超限）
     */
    public void pruneHistory(String conversationId, int maxMessages) {
        List<ChatCompletionMessageParam> history = conversationHistory.get(conversationId);
        if (history != null && history.size() > maxMessages) {
            // 保留最新的 N 条消息
            List<ChatCompletionMessageParam> prunedHistory = history.subList(
                Math.max(0, history.size() - maxMessages), 
                history.size()
            );
            conversationHistory.put(conversationId, prunedHistory);
        }
    }
}

@Data
@Builder
class ChatResponse {
    private String content;
    private List<ToolCallResult> toolCalls;
    private String conversationId;
    private String messageId;
    private LocalDateTime timestamp;
    private Integer tokenUsage;
}

@Data
@AllArgsConstructor
class ToolCallResult {
    private String toolName;
    private Object result;
    private String toolCallId;
}
```

### 5. 完整的 API 支持

#### Embeddings（向量嵌入）
```java
@Service
public class EmbeddingService {
    
    @Autowired
    private OpenAIClient client;
    
    /**
     * 创建文本嵌入
     */
    public EmbeddingResponse createEmbedding(String text, String model) {
        EmbeddingCreateParams params = EmbeddingCreateParams.builder()
            .input(text)
            .model(EmbeddingModel.fromString(model))
            .encodingFormat(EmbeddingEncodingFormat.FLOAT)
            .dimensions(1536) // 可选：指定维度
            .user("system-user") // 可选：用户标识
            .build();
        
        EmbeddingCreateResponse response = client.embeddings().create(params);
        
        List<Double> embedding = response.data().stream()
            .findFirst()
            .map(Embedding::embedding)
            .orElse(Collections.emptyList());
        
        return EmbeddingResponse.builder()
            .vector(embedding)
            .dimensions(embedding.size())
            .model(model)
            .objectType("embedding")
            .usage(response.usage())
            .build();
    }
    
    /**
     * 批量创建嵌入
     */
    public List<EmbeddingResponse> batchCreateEmbeddings(List<String> texts, String model) {
        EmbeddingCreateParams params = EmbeddingCreateParams.builder()
            .input(texts)
            .model(EmbeddingModel.fromString(model))
            .build();
        
        EmbeddingCreateResponse response = client.embeddings().create(params);
        
        return response.data().stream()
            .map(embedding -> EmbeddingResponse.builder()
                .vector(embedding.embedding())
                .dimensions(embedding.embedding().size())
                .model(model)
                .objectType("embedding")
                .index(embedding.index())
                .build())
            .collect(Collectors.toList());
    }
}

@Data
@Builder
class EmbeddingResponse {
    private List<Double> vector;
    private Integer dimensions;
    private String model;
    private String objectType;
    private Integer index;
    private Object usage; // Token 使用情况
}
```

#### Moderation（内容审核）
```java
@Service
public class ModerationService {
    
    @Autowired
    private OpenAIClient client;
    
    /**
     * 内容审核
     */
    public ModerationResponse moderateContent(String text) {
        ModerationCreateParams params = ModerationCreateParams.builder()
            .input(text)
            .model(ModerationModel.OMNI_MODERATION_LATEST)
            .build();
        
        ModerationCreateResponse response = client.moderations().create(params);
        
        ModerationResult result = response.results().get(0);
        
        return ModerationResponse.builder()
            .flagged(result.flagged())
            .categories(result.categories().orElse(Collections.emptyMap()))
            .categoryScores(result.categoryScores().orElse(Collections.emptyMap()))
            .model(params.model().toString())
            .build();
    }
    
    /**
     * 批量内容审核
     */
    public List<ModerationResponse> batchModerateContent(List<String> texts) {
        ModerationCreateParams params = ModerationCreateParams.builder()
            .input(texts)
            .model(ModerationModel.OMNI_MODERATION_LATEST)
            .build();
        
        ModerationCreateResponse response = client.moderations().create(params);
        
        return IntStream.range(0, response.results().size())
            .mapToObj(i -> {
                ModerationResult result = response.results().get(i);
                return ModerationResponse.builder()
                    .flagged(result.flagged())
                    .categories(result.categories().orElse(Collections.emptyMap()))
                    .categoryScores(result.categoryScores().orElse(Collections.emptyMap()))
                    .model(params.model().toString())
                    .inputIndex(i)
                    .build();
            })
            .collect(Collectors.toList());
    }
}

@Data
@Builder
class ModerationResponse {
    private boolean flagged;
    private Map<String, Boolean> categories;
    private Map<String, Double> categoryScores;
    private String model;
    private Integer inputIndex;
}
```

### 6. 批量处理与文件上传

```java
@Service
public class BatchProcessingService {
    
    @Autowired
    private OpenAIClient client;
    
    /**
     * 创建批处理任务
     */
    public Batch createBatchJob(List<BatchRequest> requests, BatchEndpoint endpoint) {
        // 1. 创建JSONL格式的请求文件
        Path tempFile = createJsonlFile(requests);
        
        try {
            // 2. 上传文件到OpenAI
            FileCreateParams fileParams = FileCreateParams.builder()
                .purpose(FilePurpose.BATCH)
                .file(tempFile)
                .build();
            
            FileObject uploadedFile = client.files().create(fileParams);
            
            // 3. 创建批处理任务
            BatchCreateParams batchParams = BatchCreateParams.builder()
                .inputFileId(uploadedFile.id())
                .endpoint(Endpoint.fromString(endpoint.getValue()))
                .completionWindow(CompletionWindow._24H)
                .metadata(Map.of("created_by", "llmGateway"))
                .build();
            
            Batch batch = client.batches().create(batchParams);
            
            // 4. 启动轮询监控
            monitorBatchJob(batch.id());
            
            return batch;
        } finally {
            // 清理临时文件
            Files.deleteIfExists(tempFile);
        }
    }
    
    /**
     * 监控批处理任务状态
     */
    public void monitorBatchJob(String batchId) {
        executorService.scheduleWithFixedDelay(() -> {
            Batch batch = client.batches().retrieve(batchId);
            
            switch (batch.status()) {
                case VALIDATING:
                    log.info("批处理任务 {} 验证中", batchId);
                    break;
                case IN_PROGRESS:
                    log.info("批处理任务 {} 处理中，进度: {}%", 
                        batchId, batch.progress().orElse(0));
                    break;
                case COMPLETED:
                    log.info("批处理任务 {} 完成，结果文件: {}", 
                        batchId, batch.outputFileId().orElse(""));
                    // 下载结果
                    downloadBatchResults(batch);
                    break;
                case FAILED:
                    log.error("批处理任务 {} 失败，错误: {}", 
                        batchId, batch.error().orElse("未知错误"));
                    break;
                case EXPIRED:
                    log.warn("批处理任务 {} 已过期", batchId);
                    break;
            }
        }, 0, 60, TimeUnit.SECONDS); // 每分钟检查一次
    }
    
    /**
     * 下载批处理结果
     */
    private void downloadBatchResults(Batch batch) {
        if (batch.outputFileId().isEmpty()) {
            return;
        }
        
        try (HttpResponse response = client.files().content(batch.outputFileId().get())) {
            // 处理结果数据
            String results = response.body().string();
            processBatchResults(results);
        } catch (IOException e) {
            log.error("下载批处理结果失败", e);
        }
    }
}

@Data
class BatchRequest {
    private String model;
    private List<ChatCompletionMessageParam> messages;
    private Integer maxTokens;
    private Double temperature;
    // 其他参数...
}

public enum BatchEndpoint {
    CHAT_COMPLETIONS("/v1/chat/completions"),
    EMBEDDINGS("/v1/embeddings"),
    MODERATIONS("/v1/moderations");
    
    private final String value;
    
    BatchEndpoint(String value) {
        this.value = value;
    }
    
    public String getValue() {
        return value;
    }
}
```

### 7. 异步调用与响应处理

```java
@Service
public class AsyncProcessingService {
    
    private final ExecutorService executorService = Executors.newFixedThreadPool(10);
    
    /**
     * 异步聊天完成
     */
    public CompletableFuture<ChatResponse> asyncChatCompletion(AsyncChatRequest request) {
        OpenAIClientAsync asyncClient = OpenAIOkHttpClientAsync.fromEnv();
        
        // 构建消息
        List<ChatCompletionMessageParam> messages = new ArrayList<>();
        messages.add(ChatCompletionMessageParam.builder()
            .role(ChatCompletionMessageRole.SYSTEM)
            .content(request.getSystemPrompt())
            .build());
        messages.add(ChatCompletionMessageParam.builder()
            .role(ChatCompletionMessageRole.USER)
            .content(request.getUserPrompt())
            .build());
        
        ChatCompletionCreateParams params = ChatCompletionCreateParams.builder()
            .model(ChatModel.fromString(request.getModel()))
            .messages(messages)
            .maxCompletionTokens(request.getMaxTokens())
            .temperature(request.getTemperature())
            .build();
        
        return asyncClient.chat().completions().create(params)
            .thenApply(completion -> {
                String content = completion.choices().stream()
                    .flatMap(choice -> choice.message().content().stream())
                    .collect(Collectors.joining());
                
                // 处理工具调用（异步）
                if (completion.choices().get(0).message().toolCalls().isPresent()) {
                    return handleAsyncToolCalls(completion, request);
                }
                
                return ChatResponse.builder()
                    .content(content)
                    .messageId(UUID.randomUUID().toString())
                    .model(request.getModel())
                    .usage(completion.usage())
                    .build();
            })
            .exceptionally(throwable -> {
                log.error("异步处理失败", throwable);
                return ChatResponse.builder()
                    .content("抱歉，处理请求时发生错误。")
                    .error(throwable.getMessage())
                    .build();
            });
    }
    
    /**
     * 异步流式响应
     */
    public SseEmitter asyncStreamChatCompletion(AsyncChatRequest request) {
        SseEmitter emitter = new SseEmitter(60000L);
        
        OpenAIClientAsync asyncClient = OpenAIOkHttpClientAsync.fromEnv();
        
        ChatCompletionCreateParams params = ChatCompletionCreateParams.builder()
            .model(ChatModel.fromString(request.getModel()))
            .addUserMessage(request.getUserPrompt())
            .maxCompletionTokens(request.getMaxTokens())
            .stream(true)
            .build();
        
        // 异步处理流式响应
        asyncClient.chat()
            .completions()
            .createStreaming(params)
            .subscribe(new AsyncStreamResponse.Handler<ChatCompletionChunk>() {
                @Override
                public void onNext(ChatCompletionChunk chunk) {
                    try {
                        // 发送流式数据
                        chunk.choices().stream()
                            .flatMap(choice -> choice.delta().content().stream())
                            .forEach(content -> {
                                try {
                                    emitter.send(SseEmitter.event()
                                        .data(content)
                                        .id(UUID.randomUUID().toString()));
                                } catch (IOException e) {
                                    log.error("发送流式数据失败", e);
                                }
                            });
                    } catch (Exception e) {
                        log.error("处理流式响应失败", e);
                    }
                }
                
                @Override
                public void onComplete(Optional<Throwable> error) {
                    if (error.isPresent()) {
                        log.error("流式处理完成但有错误", error.get());
                        emitter.completeWithError(error.get());
                    } else {
                        emitter.send(SseEmitter.event()
                            .data("[DONE]")
                            .id("complete"));
                        emitter.complete();
                    }
                }
            });
        
        return emitter;
    }
}

@Data
class AsyncChatRequest {
    @NotBlank
    private String userPrompt;
    private String systemPrompt = "你是一个有帮助的AI助手。";
    private String model = "gpt-4.1";
    private Integer maxTokens = 2048;
    private Double temperature = 0.7;
    private List<Class<?>> tools; // 可用的工具类
    private String conversationId;
    private String userId;
}
```

## Web 接口设计

### REST API 端点 - 完整实现

以下是一个完整的 OpenAPI 接口实现，支持所有功能：

#### 1. Chat Completions 接口
```java
@RestController
@RequestMapping("/api/v1/openai")
public class OpenAIController {
    
    @Autowired
    private ChatService chatService;
    
    @Autowired
    private ToolCallingService toolCallingService;
    
    @Autowired
    private ConversationManager conversationManager;
    
    /**
     * 基础聊天接口
     */
    @PostMapping("/chat/completions")
    @Operation(summary = "聊天完成", description = "调用 OpenAI Chat Completions API")
    public ResponseEntity<ChatCompletionResponse> chatCompletions(
            @Valid @RequestBody ChatCompletionRequest request) {
        ChatCompletionResponse response = chatService.createChatCompletion(request);
        return ResponseEntity.ok(response);
    }
    
    /**
     * 流式聊天接口
     */
    @PostMapping("/chat/completions/stream")
    @Operation(summary = "流式聊天", description = "流式调用 OpenAI Chat Completions API")
    public SseEmitter streamChatCompletions(
            @Valid @RequestBody ChatCompletionRequest request) {
        SseEmitter emitter = new SseEmitter(30000L);
        
        executorService.execute(() -> {
            try {
                chatService.streamChatCompletion(request, emitter);
                emitter.complete();
            } catch (Exception e) {
                emitter.completeWithError(e);
            }
        });
        
        return emitter;
    }
    
    /**
     * 带工具调用的聊天接口
     */
    @PostMapping("/chat/completions/with-tools")
    @Operation(summary = "带工具调用的聊天", description = "支持函数调用的聊天完成")
    public ResponseEntity<ToolChatResponse> chatWithTools(
            @Valid @RequestBody ToolChatRequest request) {
        ToolChatResponse response = toolCallingService.executeWithTools(
            request.getPrompt(), 
            request.getTools()
        );
        return ResponseEntity.ok(response);
    }
    
    /**
     * 多轮对话接口
     */
    @PostMapping("/conversations/{conversationId}/messages")
    @Operation(summary = "发送消息到对话", description = "在指定对话中发送消息")
    public ResponseEntity<ConversationMessageResponse> sendMessage(
            @PathVariable String conversationId,
            @Valid @RequestBody SendMessageRequest request) {
        
        ConversationMessageResponse response = conversationManager.sendMessage(
            conversationId, 
            request.getMessage(),
            request.getTools()
        );
        
        return ResponseEntity.ok(response);
    }
    
    /**
     * 获取对话历史
     */
    @GetMapping("/conversations/{conversationId}/messages")
    @Operation(summary = "获取对话历史", description = "获取指定对话的所有消息")
    public ResponseEntity<List<MessageHistory>> getConversationHistory(
            @PathVariable String conversationId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        
        List<MessageHistory> history = conversationManager.getHistory(
            conversationId, page, size
        );
        
        return ResponseEntity.ok(history);
    }
    
    /**
     * 清除对话历史
     */
    @DeleteMapping("/conversations/{conversationId}/messages")
    @Operation(summary = "清除对话历史", description = "清除指定对话的所有消息")
    public ResponseEntity<Void> clearConversationHistory(
            @PathVariable String conversationId) {
        conversationManager.clearHistory(conversationId);
        return ResponseEntity.noContent().build();
    }
}

// 完整的请求/响应 DTO

@Data
@Builder
class ChatCompletionRequest {
    @NotBlank
    private String model;
    
    @NotEmpty
    private List<ChatMessage> messages;
    
    @Min(1)
    @Max(4096)
    private Integer maxTokens = 2048;
    
    @DecimalMin("0.0")
    @DecimalMax("2.0")
    private Double temperature = 0.7;
    
    @DecimalMin("0.0")
    @DecimalMax("1.0")
    private Double topP = 1.0;
    
    @Min(1)
    @Max(4)
    private Integer n = 1;
    
    private Boolean stream = false;
    
    private List<String> stop;
    
    @DecimalMin("-2.0")
    @DecimalMax("2.0")
    private Double presencePenalty = 0.0;
    
    @DecimalMin("-2.0")
    @DecimalMax("2.0")
    private Double frequencyPenalty = 0.0;
    
    private Integer seed;
    
    private Map<String, Integer> logitBias;
    
    private List<ToolDefinition> tools;
    
    private String toolChoice = "auto";
    
    private Boolean parallelToolCalls = true;
    
    private ResponseFormat responseFormat;
    
    private String user;
}

@Data
class ChatMessage {
    @NotBlank
    private String role; // system, user, assistant, tool
    
    private String content;
    
    private String name;
    
    private String toolCallId; // 仅当 role=tool 时使用
    
    private List<ToolCall> toolCalls; // 仅当 role=assistant 时使用
}

@Data
class ToolDefinition {
    @NotBlank
    private String type = "function";
    
    private FunctionDefinition function;
}

@Data
class FunctionDefinition {
    @NotBlank
    private String name;
    
    private String description;
    
    private JsonNode parameters; // JSON Schema
}

@Data
class ToolCall {
    @NotBlank
    private String id;
    
    @NotBlank
    private String type = "function";
    
    private FunctionCall function;
}

@Data
class FunctionCall {
    @NotBlank
    private String name;
    
    @NotBlank
    private String arguments; // JSON 字符串
}

@Data
class ResponseFormat {
    private String type = "text";
    
    private JsonNode jsonSchema; // 当 type="json_object" 时使用
}

@Data
@Builder
class ChatCompletionResponse {
    private String id;
    private String object = "chat.completion";
    private Long created;
    private String model;
    private List<Choice> choices;
    private Usage usage;
    private String systemFingerprint;
}

@Data
class Choice {
    private Integer index;
    private ChatMessage message;
    private String finishReason;
    private Double logprobs;
}

@Data
class Usage {
    private Integer promptTokens;
    private Integer completionTokens;
    private Integer totalTokens;
    private Map<String, Integer> extra; // 额外使用情况
}

@Data
@Builder
class ToolChatResponse {
    private ChatMessage message;
    private List<ToolCallResult> toolCalls;
    private Usage usage;
    private Boolean requiresFollowUp;
}

@Data
class SendMessageRequest {
    @NotBlank
    private String message;
    
    private List<String> tools; // 工具类名列表
    
    private String userId;
}

@Data
@Builder
class ConversationMessageResponse {
    private String messageId;
    private ChatMessage message;
    private List<ToolCallResult> toolCalls;
    private String conversationId;
    private Long timestamp;
}

@Data
class MessageHistory {
    private String messageId;
    private String role;
    private String content;
    private List<ToolCall> toolCalls;
    private Long timestamp;
    private Boolean isUserMessage;
}
```

## 错误处理

### 自定义异常处理器
```java
@ControllerAdvice
public class OpenAIExceptionHandler {
    
    @ExceptionHandler(OpenAIException.class)
    public ResponseEntity<ErrorResponse> handleOpenAIException(OpenAIException ex) {
        ErrorResponse error = new ErrorResponse(
            "OPENAI_API_ERROR",
            ex.getMessage(),
            ex.getStatusCode(),
            LocalDateTime.now()
        );
        return ResponseEntity.status(ex.getStatusCode()).body(error);
    }
}

@Data
class ErrorResponse {
    private String errorCode;
    private String message;
    private Integer statusCode;
    private LocalDateTime timestamp;
}
```

## 配置优化

### 连接池配置
```java
@Configuration
public class HttpClientConfig {
    
    @Bean
    public OkHttpClient okHttpClient() {
        return new OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .connectionPool(new ConnectionPool(10, 5, TimeUnit.MINUTES))
            .build();
    }
}
```

### 重试策略
```java
@Configuration
public class OpenAIClientConfig {
    
    @Bean
    public OpenAIClient openAIClient(OkHttpClient httpClient) {
        return OpenAIOkHttpClient.builder()
            .apiKey(apiKey)
            .baseUrl(baseUrl)
            .httpClient(httpClient)
            .maxRetries(3) // 自动重试
            .build();
    }
}
```

## 测试指南

### 单元测试
```java
@SpringBootTest
class ChatServiceTest {
    
    @MockBean
    private OpenAIClient openAIClient;
    
    @Autowired
    private ChatService chatService;
    
    @Test
    void testChatCompletion_Success() {
        // 模拟 OpenAI 响应
        ChatCompletion mockCompletion = new ChatCompletion(
            "chatcmpl-123", 
            List.of(new ChatCompletionChoice(
                new ChatCompletionMessage("你好，我是AI助手", Role.ASSISTANT),
                0.9, 
                null, 
                null
            ))
        );
        
        when(openAIClient.chat().completions().create(any()))
            .thenReturn(mockCompletion);
        
        String response = chatService.chatCompletion("你好");
        assertNotNull(response);
        assertEquals("你好，我是AI助手", response);
    }
}
```

### 集成测试
```java
@Testcontainers
@SpringBootTest
class OpenAIIntegrationTest {
    
    @Container
    static WireMockContainer wireMock = new WireMockContainer("wiremock/wiremock:latest")
        .withMapping("openai", "/v1/chat/completions", 
            "{\"choices\": [{\"message\": {\"content\": \"Test response\"}}]}");
    
    @Test
    void testRealApiCall() {
        // 使用 WireMock 模拟 OpenAI API
        // 验证完整的集成流程
    }
}
```

## 性能监控

### 指标收集
```java
@Aspect
@Component
public class OpenAIMonitoringAspect {
    
    private final MeterRegistry meterRegistry;
    
    @Around("execution(* com.openai.client..*(..))")
    public Object monitorOpenAICalls(ProceedingJoinPoint pjp) throws Throwable {
        String methodName = pjp.getSignature().getName();
        Timer.Sample sample = Timer.start(meterRegistry);
        
        try {
            Object result = pjp.proceed();
            sample.stop(Timer.builder("openai.api.calls")
                .tag("method", methodName)
                .tag("status", "success")
                .register(meterRegistry));
            return result;
        } catch (Exception e) {
            sample.stop(Timer.builder("openai.api.calls")
                .tag("method", methodName)
                .tag("status", "error")
                .tag("error", e.getClass().getSimpleName())
                .register(meterRegistry));
            throw e;
        }
    }
}
```

## 安全注意事项

1. **API密钥安全**：不要在代码中硬编码密钥，使用环境变量或密钥管理服务
2. **请求限制**：实施速率限制防止滥用
3. **内容过滤**：敏感内容应进行审核
4. **数据隐私**：用户输入数据需加密传输
5. **访问控制**：API端点需要认证授权

## 最佳实践

1. **连接复用**：使用连接池减少连接开销
2. **超时设置**：合理设置超时时间避免阻塞
3. **错误重试**：实现指数退避重试策略
4. **监控告警**：监控API调用成功率、延迟等指标
5. **成本控制**：监控Token使用量，设置预算告警
6. **缓存策略**：对频繁请求的结果进行缓存

## 版本兼容性

- **JDK 版本**: 支持 Java 21+（基于项目配置）
- **Spring Boot**: 3.5.8+ 兼容
- **OpenAI API**: 支持最新 API 版本
- **向后兼容**: 注意 API 版本变更可能带来的破坏性变化

## 故障排除

### 常见问题
1. **API密钥无效**：检查环境变量是否正确设置
2. **网络连接失败**：检查代理设置和网络连通性
3. **速率限制**：实现速率限制和重试机制
4. **Token超限**：优化提示词减少Token使用
5. **内存泄漏**：及时关闭流式响应连接

### 调试日志
```yaml
logging:
  level:
    com.openai: DEBUG
    okhttp3: DEBUG
```

---

*文档版本：1.0.0*  
*更新日期：2025年*  
*适用版本：OpenAI Java SDK v4.11.0*