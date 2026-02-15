-- V4__add_supports_responses_api.sql
-- 为providers表添加supportsResponsesApi字段
-- 用于标识提供商是否支持OpenAI Responses API

ALTER TABLE providers ADD COLUMN supports_responses_api BOOLEAN NOT NULL DEFAULT FALSE;

-- 为现有的OpenAI提供商更新supports_responses_api状态
-- 注意：需要根据实际情况手动更新哪些提供商支持Responses API
-- UPDATE providers SET supports_responses_api = TRUE WHERE provider_type = 'openai' AND name LIKE '%gpt-4%';
