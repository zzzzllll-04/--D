/**
 * 游客交互侧 - 聊天控制器
 * 提供游客与数字人对话的所有REST API接口
 * 支持文本聊天、语音交互、TTS语音合成、景点查询、问答查询等功能
 */
package com.lingshan.controller;

import com.lingshan.entity.CommonQA;
import com.lingshan.entity.ScenicSpot;
import com.lingshan.repository.CommonQARepository;
import com.lingshan.repository.ScenicSpotRepository;
import com.lingshan.service.AIChatService;
import com.lingshan.service.VoiceService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.*;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ChatController {

    private final AIChatService aiChatService;
    private final VoiceService voiceService;
    private final CommonQARepository commonQARepository;
    private final ScenicSpotRepository scenicSpotRepository;

    /**
     * 文本对话接口
     * 游客发送文字消息，数字人返回AI生成的回答
     */
    @PostMapping("/chat")
    public Map<String, Object> chat(@RequestBody Map<String, String> body) {
        String message = body.get("message");
        String sessionId = body.getOrDefault("sessionId", UUID.randomUUID().toString());
        String voiceModel = body.getOrDefault("voiceModel", "default");

        Map<String, Object> result = aiChatService.chat(sessionId, message);

        // 如果请求中需要语音合成，同步生成TTS音频
        if (Boolean.parseBoolean(body.getOrDefault("withVoice", "false"))) {
            String aiMessage = (String) result.get("message");
            Map<String, Object> tts = voiceService.textToSpeechAsync(aiMessage, voiceModel);
            result.put("audio", tts);
        }

        return result;
    }

    /**
     * 语音对话接口
     * 接收游客上传的语音文件，返回AI回答和TTS语音
     */
    @PostMapping("/chat/voice")
    public Map<String, Object> voiceChat(@RequestParam("audio") MultipartFile audio,
                                          @RequestParam(value = "sessionId", defaultValue = "") String sessionId) {
        if (sessionId.isEmpty()) sessionId = UUID.randomUUID().toString();
        // TODO: 接入ASR语音识别服务，这里先用占位文本
        String text = "你好，请问有什么需要帮助的？";
        Map<String, Object> result = aiChatService.chat(sessionId, text);
        String aiMessage = (String) result.get("message");
        Map<String, Object> tts = voiceService.textToSpeechAsync(aiMessage, "female_warm");
        result.put("audio", tts);
        return result;
    }

    /**
     * 文本转语音接口
     * 将任意文本合成为语音并返回音频文件信息
     */
    @PostMapping("/tts")
    public Map<String, Object> textToSpeech(@RequestBody Map<String, String> body) {
        String text = body.getOrDefault("text", "");
        String voice = body.getOrDefault("voice", "female_warm");
        return voiceService.textToSpeechAsync(text, voice);
    }

    /**
     * 获取常见问答列表
     * 支持按分类和关键词筛选
     */
    @GetMapping("/qa")
    public List<CommonQA> getQA(@RequestParam(required = false) String category,
                                 @RequestParam(required = false) String keyword) {
        if (keyword != null && !keyword.isEmpty()) {
            String k = keyword.replaceAll("[^\\u4e00-\\u9fa5a-zA-Z0-9]", "");
            String k1 = k.length() > 2 ? k.substring(0, Math.min(3, k.length())) : k;
            String k2 = k.length() > 4 ? k.substring(Math.min(3, k.length()), Math.min(6, k.length())) : "";
            String k3 = k.length() > 7 ? k.substring(Math.min(6, k.length())) : "";
            return commonQARepository.search(k1, k2, k3);
        }
        if (category != null && !category.isEmpty()) return commonQARepository.findByCategory(category);
        return commonQARepository.findAll();
    }

    /** 获取问答分类列表 */
    @GetMapping("/qa/categories")
    public List<String> getQACategories() {
        return commonQARepository.findCategories();
    }

    /**
     * 获取景区景点列表
     * 支持关键词搜索、分类筛选和兴趣偏好过滤
     */
    @GetMapping("/spots")
    public List<ScenicSpot> getSpots(@RequestParam(required = false) String keyword,
                                      @RequestParam(required = false) String category,
                                      @RequestParam(required = false) String interest) {
        if (keyword != null && !keyword.isEmpty()) return scenicSpotRepository.search(keyword);
        if (category != null && !category.isEmpty()) return scenicSpotRepository.findByCategory(category);

        List<ScenicSpot> all = scenicSpotRepository.findAll();

        // 根据游客兴趣偏好过滤景点
        if (interest != null) {
            return switch (interest) {
                case "history" -> all.stream().filter(s ->
                        (s.getDescription() != null && s.getDescription().contains("历史")) ||
                        (s.getCulture() != null && s.getCulture().contains("千年"))).toList();
                case "nature" -> all.stream().filter(s ->
                        (s.getDescription() != null && (s.getDescription().contains("自然") ||
                                s.getDescription().contains("花") || s.getDescription().contains("湖")))).toList();
                case "culture" -> all.stream().filter(s ->
                        (s.getDescription() != null && (s.getDescription().contains("佛教") ||
                                s.getDescription().contains("禅")))).toList();
                case "photo" -> all.stream().filter(s ->
                        (s.getDescription() != null && (s.getDescription().contains("打卡") ||
                                s.getDescription().contains("拍摄")))).toList();
                default -> all;
            };
        }
        return all;
    }

    /** 获取单个景点详情 */
    @GetMapping("/spots/{id}")
    public ScenicSpot getSpotDetail(@PathVariable Long id) {
        return scenicSpotRepository.findById(id).orElse(null);
    }

    /** 获取景点区域列表 */
    @GetMapping("/spots/areas")
    public List<String> getAreas() {
        return List.of("灵山胜境", "拈花湾");
    }

    /** 获取景点分类列表 */
    @GetMapping("/spots/categories")
    public List<String> getCategories() {
        return scenicSpotRepository.findCategories();
    }
}
