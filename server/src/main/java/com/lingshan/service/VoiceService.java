/**
 * 语音合成服务
 * 通过调用外部Python TTS脚本实现文本到语音的转换
 * 采用异步线程池执行，避免阻塞主线程
 */
package com.lingshan.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.*;

@Slf4j
@Service
public class VoiceService {

    private final ObjectMapper objectMapper = new ObjectMapper();
    /** TTS专用线程池，最大4个并发 */
    private final ExecutorService executor = Executors.newFixedThreadPool(4);

    /**
     * 同步文本转语音
     * 通过命令行调用Python脚本完成语音合成
     */
    public Map<String, Object> textToSpeech(String text, String voiceModel) {
        Map<String, Object> result = new LinkedHashMap<>();
        try {
            String pythonPath = findPython();
            ProcessBuilder pb = new ProcessBuilder(
                    pythonPath, "voice_service.py", "tts", text,
                    voiceModel != null ? voiceModel : "default"
            );
            pb.redirectErrorStream(true);

            Process process = pb.start();
            String output = new String(process.getInputStream().readAllBytes());
            boolean finished = process.waitFor(10, TimeUnit.SECONDS);

            if (finished && process.exitValue() == 0 && !output.isEmpty()) {
                try {
                    @SuppressWarnings("unchecked")
                    Map<String, Object> ttsResult = objectMapper.readValue(output, Map.class);
                    return ttsResult;
                } catch (Exception e) {
                    log.warn("TTS JSON解析失败: {}", e.getMessage());
                }
            }

            if (!output.isEmpty()) {
                try {
                    @SuppressWarnings("unchecked")
                    Map<String, Object> ttsResult = objectMapper.readValue(output, Map.class);
                    return ttsResult;
                } catch (Exception ignored) {}
            }
        } catch (Exception e) {
            log.error("TTS调用失败: {}", e.getMessage());
        }

        // 降级方案：仅返回文本
        result.put("text_only", true);
        result.put("text", text);
        return result;
    }

    /**
     * 异步文本转语音
     * 采用CompletableFuture异步执行，超时时间15秒
     */
    public Map<String, Object> textToSpeechAsync(String text, String voiceModel) {
        CompletableFuture<Map<String, Object>> future = CompletableFuture.supplyAsync(
                () -> textToSpeech(text, voiceModel), executor);
        try {
            return future.get(15, TimeUnit.SECONDS);
        } catch (Exception e) {
            log.error("异步TTS超时: {}", e.getMessage());
            Map<String, Object> fallback = new LinkedHashMap<>();
            fallback.put("text_only", true);
            fallback.put("text", text);
            return fallback;
        }
    }

    /** 查找系统中的Python解释器 */
    private String findPython() {
        for (String cmd : new String[]{"python", "python3", "py"}) {
            try {
                Process p = new ProcessBuilder(cmd, "--version").start();
                if (p.waitFor(3, TimeUnit.SECONDS) && p.exitValue() == 0) return cmd;
            } catch (Exception ignored) {}
        }
        return "python";
    }
}
