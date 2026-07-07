# 踩坑与面试素材记录

## 记录格式(每条五要素)
- 现象:
- 根因:
- 修法:
- 验证:
- 面试怎么讲(一句话版):

## 示例(Phase 1 预置知识点,验证时逐条核实体会)
- 现象:调用模型接口报 404
- 根因:Spring AI 的 OpenAI 客户端会自动在 base-url 后拼 /v1/chat/completions,若 base-url 自带 /v1 就变成 /v1/v1
- 修法:base-url 只写到 https://dashscope.aliyuncs.com/compatible-mode
- 验证:改后 curl 流式接口返回正常
- 面试怎么讲:"接百炼 OpenAI 兼容端点时踩过路径拼接坑,定位方法是开 DEBUG 日志看实际请求 URL"
