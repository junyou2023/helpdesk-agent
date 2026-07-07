#!/usr/bin/env bash
set -e
echo "== 1. 编译 ==" && mvn -q compile
echo "== 2. 容器状态 ==" && docker compose ps
echo "== 3. 健康检查 ==" && curl -sf http://localhost:8080/actuator/health && echo ""
echo "== 4. SSE 冒烟(观察是否逐字输出) =="
curl -N --max-time 30 "http://localhost:8080/api/chat/stream?conversationId=verify&message=%E4%BD%A0%E5%A5%BD" | head -20
echo ""
echo "== 5. 审计表 ==" && docker exec helpdesk-mysql mysql -uroot -phelpdesk123 \
  -e "SELECT COUNT(*) AS log_count FROM helpdesk.t_llm_call_log;"
echo "ALL CHECKS DONE"
