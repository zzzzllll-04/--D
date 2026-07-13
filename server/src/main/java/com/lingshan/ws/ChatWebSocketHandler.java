/**
 * 聊天WebSocket处理器
 * 提供实时双向通信通道，支持数字人实时对话和语音交互
 * 替代HTTP轮询，大幅降低交互延迟
 */
package com.lingshan.ws;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lingshan.service.AIChatService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.*;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.util.*;
import java.util.concurrent.*;

@Slf4j
@Component
public class ChatWebSocketHandler extends TextWebSocketHandler {

    private final AIChatService aiChatService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    /** 维护所有活跃的WebSocket会话 */
    private final ConcurrentMap<String, WebSocketSession> sessions = new ConcurrentHashMap<>();

    public ChatWebSocketHandler(AIChatService aiChatService) {
        this.aiChatService = aiChatService;
    }

    /** 连接建立时注册会话 */
    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        sessions.put(session.getId(), session);
        log.info("WebSocket连接建立: {}", session.getId());
    }

    /**
     * 处理收到的文本消息
     * 接收JSON格式的用户消息，调用AI对话服务并返回结果
     */
    @Override
    @SuppressWarnings("unchecked")
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        try {
            Map<String, Object> payload = objectMapper.readValue(message.getPayload(), Map.class);
            String userMessage = (String) payload.get("message");
            String sessionId = (String) payload.getOrDefault("sessionId", session.getId());

            Map<String, Object> result = aiChatService.chat(sessionId, userMessage);
            String responseJson = objectMapper.writeValueAsString(result);

            session.sendMessage(new TextMessage(responseJson));
        } catch (Exception e) {
            log.error("WebSocket消息处理异常: {}", e.getMessage());
            Map<String, String> error = Map.of("error", "处理请求时出现错误，请稍后重试");
            session.sendMessage(new TextMessage(objectMapper.writeValueAsString(error)));
        }
    }

    /** 连接关闭时清理会话 */
    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        sessions.remove(session.getId());
        log.info("WebSocket连接关闭: {}, 状态: {}", session.getId(), status);
    }
}
