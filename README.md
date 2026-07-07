# HelpDesk-Agent 智能客服工单 Agent 系统

Java 17 + Spring Boot 3.4.5 + Spring AI 1.0.x(GA)| 当前进度:Phase 1(流式对话 + Redis 多轮记忆 + LLM Token 审计)

## 本机启动步骤(约 15 分钟)

```bash
# 1. 准备:确认已装 JDK17、Maven、Docker Desktop
java -version && mvn -version && docker compose version

# 2. 起中间件(MySQL + Redis)
docker compose up -d

# 3. 建表
docker exec -i helpdesk-mysql mysql -uroot -phelpdesk123 < docs/ddl/phase1_mysql.sql

# 4. 配置百炼 API Key(阿里云百炼控制台获取)
export DASHSCOPE_API_KEY=sk-你的Key
# Windows PowerShell: $env:DASHSCOPE_API_KEY="sk-你的Key"

# 5. 启动
mvn spring-boot:run

# 6. 验证:浏览器打开 http://localhost:8080 输入问题看流式回答
#    或跑完整自测: bash scripts/verify.sh
```

## 目录说明
- `docs/WORKFLOW.md`   开发工作流(每个任务怎么与 AI 协作)
- `docs/AI_HANDOFF.md` 当前进度与下一步(给 Codex 等编码 AI 读)
- `docs/LEARNINGS.md`  踩坑与面试素材记录
- `AGENTS.md`          编码 AI 必读的项目规则(Codex 原生读取此文件)
