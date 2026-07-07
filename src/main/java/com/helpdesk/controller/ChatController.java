package com.helpdesk.controller;

import com.helpdesk.service.ChatService;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

@RestController
@RequestMapping("/api/chat")
public class ChatController {

    private final ChatService chatService;

    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    /**
     * SSE 流式对话入口。
     * 面试点:SSE 走普通 HTTP、单向推送、EventSource 自带断线重连,AI 打字机场景不需要 WebSocket 的双向能力;
     * event:done 终止帧让前端显式关闭连接(否则 EventSource 自动重连造成重复请求);
     * onErrorResume 把模型超时等异常转成错误事件而非直接断流。
     */
    @GetMapping(value = "/stream", produces = "text/event-stream;charset=UTF-8")
    public Flux<ServerSentEvent<String>> stream(
            @RequestParam("message") String message,
            @RequestParam(value = "conversationId", defaultValue = "default") String conversationId) {

        return chatService.streamChat(conversationId, message)
                .map(token -> ServerSentEvent.<String>builder()
                        .event("message")
                        .data(token)
                        .build())
                .concatWith(Flux.just(ServerSentEvent.<String>builder()
                        .event("done")
                        .data("[DONE]")
                        .build()))
                .onErrorResume(e -> Flux.just(ServerSentEvent.<String>builder()
                        .event("error")
                        .data("抱歉,服务暂时不可用: " + e.getMessage())
                        .build()));
    }
}
