# OpenAI 模型列表 API 使用指南

## 概述

本文档介绍如何使用 llmGateway 项目中的 OpenAI 模型列表查询功能。

## API 端点

### 1. 获取模型列表

**端点**: `GET /v1/models`

**功能**: 列出所有可用的 OpenAI 模型

**请求示例**:
```bash
curl http://localhost:8080/v1/models
```

**响应示例**:
```json
{
  "success": true,
  "data": [
    {
      "id": "gpt-4",
      "object": "model",
      "created": 1687882410,
      "owned_by": "openai"
    }
  ]
}
```

### 2. 获取模型详情

**端点**: `GET /v1/models/{model}`

**功能**: 获取指定模型的详细信息

**请求示例**:
```bash
curl http://localhost:8080/v1/models/gpt-4
```

### 3. 删除微调模型

**端点**: `DELETE /v1/models/{model}`

**功能**: 删除指定的微调模型（仅适用于微调模型）

### 4. 健康检查

**端点**: `GET /v1/models/health`

**功能**: 检查模型服务健康状态

## 实现组件

### 服务层 - ModelService

提供模型列表查询、模型详情获取和模型删除功能

### 控制器层 - ModelController

提供 REST API 端点，处理 HTTP 请求和响应

## 使用场景

1. 动态模型选择
2. 模型信息查询
3. 模型管理
4. 系统监控

## 配置要求

确保在 application.yaml 中配置了 OpenAI API Key

## 相关文档

- [Chat Completions API 文档](./openai-chat-completions-api.md)
