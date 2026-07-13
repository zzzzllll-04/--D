/**
 * AI智能对话服务 - 景区数字人核心交互引擎
 * 
 * 实现基于RAG（检索增强生成）的智能问答，工作流程：
 * 1. 本地知识库检索：从MySQL查询匹配的问答和景点数据
 * 2. 缓存命中判断：高频问题直接从缓存返回
 * 3. DeepSeek AI生成：未命中时调用DeepSeek大模型生成回答
 * 4. 答案缓存：将AI生成的结果缓存以加速后续查询
 * 5. 对话记录：持久化存储所有交互数据用于分析
 */
package com.lingshan.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lingshan.config.AppConfig;
import com.lingshan.entity.ChatRecord;
import com.lingshan.entity.CommonQA;
import com.lingshan.entity.ScenicSpot;
import com.lingshan.repository.ChatRecordRepository;
import com.lingshan.repository.CommonQARepository;
import com.lingshan.repository.ScenicSpotRepository;
import lombok.extern.slf4j.Slf4j;
import okhttp3.*;
import org.springframework.stereotype.Service;

import jakarta.annotation.PostConstruct;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Slf4j
@Service
public class AIChatService {

    /** 系统角色提示词 - 定义数字人的身份和回答风格（兼容DeepSeek-R1） */
    private static final String SYSTEM_PROMPT_TEMPLATE = """
        你是灵山圣境智慧景区的AI数字导游"小灵"。
        你是一位知识渊博、热情亲切的景区导游，精通灵山圣境和拈花湾的历史文化、景点特色和游览信息。

        回答原则：
        1. 使用礼貌的佛教文化用语开头，如"阿弥陀佛"、"施主"等
        2. 回答准确专业，有理有据，优先使用提供的知识库内容
        3. 对于游览路线推荐，要结合游客的兴趣偏好给出个性化建议
        4. 回答风格温暖亲切，引导游客深入探索景区文化
        5. 如遇到不确定的问题，诚实告知并建议咨询人工服务
        6. 回答简洁明了，控制在300字以内，适合语音播报

        以下是从知识库中检索到的相关信息：
        %s
        """;

    private final AppConfig appConfig;
    private final CommonQARepository commonQARepository;
    private final ScenicSpotRepository scenicSpotRepository;
    private final ChatRecordRepository chatRecordRepository;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final OkHttpClient client;

    /** 高频问题缓存，减少重复API调用 */
    private final Map<String, CachedAnswer> answerCache = new ConcurrentHashMap<>();
    private static final int CACHE_MAX_SIZE = 500;
    private static final long CACHE_TTL_MS = TimeUnit.HOURS.toMillis(2);

    public AIChatService(AppConfig appConfig, CommonQARepository commonQARepository,
                         ScenicSpotRepository scenicSpotRepository, ChatRecordRepository chatRecordRepository) {
        this.appConfig = appConfig;
        this.commonQARepository = commonQARepository;
        this.scenicSpotRepository = scenicSpotRepository;
        this.chatRecordRepository = chatRecordRepository;
        // 配置HTTP客户端，设置合理的超时时间以确保5秒内响应
        this.client = new OkHttpClient.Builder()
                .connectTimeout(3, TimeUnit.SECONDS)
                .readTimeout(5, TimeUnit.SECONDS)
                .writeTimeout(5, TimeUnit.SECONDS)
                .connectionPool(new ConnectionPool(10, 5, TimeUnit.MINUTES))
                .build();
    }

    /**
     * 系统启动时预热缓存
     * 将所有常见问答预加载到内存缓存中，提升响应速度
     */
    @PostConstruct
    public void warmUpCache() {
        List<CommonQA> allQas = commonQARepository.findAll();
        for (CommonQA qa : allQas) {
            answerCache.put(normalizeKey(qa.getQuestion()), new CachedAnswer(qa.getAnswer(), "知识库精准匹配"));
        }
        log.info("知识库缓存预热完成，共 {} 条", allQas.size());
    }

    /**
     * 核心对话处理方法
     * 接收用户消息，通过RAG检索+DeepSeek AI生成回答，返回完整结果
     *
     * @param sessionId 会话标识，用于追踪完整对话上下文
     * @param message   用户输入的消息内容
     * @return 包含AI回答、情感标签、引用来源等信息的Map
     */
    public Map<String, Object> chat(String sessionId, String message) {
        long startTime = System.currentTimeMillis();

        // 步骤1：RAG检索 - 从本地知识库检索相关内容
        RagResult ragResult = retrieveKnowledge(message);

        // 步骤2：判断是直接返回知识库答案还是调用AI
        String aiResponse;
        String source;

        // 优先使用知识库答案：匹配度 >= 0.7 时认为足够相似，直接返回
        if (ragResult.bestAnswer != null && ragResult.maxScore >= 0.7f) {
            aiResponse = ragResult.bestAnswer;
            source = "知识库匹配";
        } else if (ragResult.maxScore >= 0.5f) {
            // 匹配度中等：用知识库上下文增强AI回答
            String systemPrompt = buildSystemPrompt(ragResult);
            aiResponse = callDeepSeek(systemPrompt, message);
            source = "AI增强生成";
            // 缓存AI增强结果
            if (!aiResponse.contains("一时繁忙")) {
                answerCache.put(normalizeKey(message), new CachedAnswer(aiResponse, source));
                if (answerCache.size() > CACHE_MAX_SIZE) pruneCache();
            }
        } else {
            // 无匹配：纯AI生成
            aiResponse = callDeepSeek(buildSystemPrompt(ragResult), message);
            source = "AI生成";
        }

        long latency = System.currentTimeMillis() - startTime;
        log.info("对话响应完成 [延迟: {}ms, 来源: {}, 匹配度: {}]", latency, source, ragResult.maxScore);

        // 步骤6：持久化对话记录
        ChatRecord record = new ChatRecord();
        record.setSessionId(sessionId);
        record.setUserMessage(message);
        record.setAiMessage(aiResponse);
        record.setMessageType("text");
        record.setSentiment(detectSentiment(aiResponse));
        record.setTopics(extractTopics(message));
        record.setLatencyMs(latency);
        record.setCreateTime(java.time.LocalDateTime.now());
        chatRecordRepository.save(record);

        // 组装返回结果
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("sessionId", sessionId);
        result.put("message", aiResponse);
        result.put("sentiment", detectSentiment(aiResponse));
        result.put("source", source);
        result.put("latency", latency);
        result.put("references", ragResult.references);
        return result;
    }

    /**
     * RAG知识检索
     * 从常见问答表和景点数据表中检索与用户问题最匹配的内容
     * 采用Jaccard相似度+关键词加权的混合检索策略
     */
    private RagResult retrieveKnowledge(String query) {
        RagResult result = new RagResult();
        StringBuilder ctx = new StringBuilder();

        // 检索常见问答 - 将查询拆分为多个关键词搜索
        List<CommonQA> allQas = searchQAByKeywords(query);
        if (!allQas.isEmpty()) {
            List<ScoredQA> scored = allQas.stream()
                    .map(qa -> new ScoredQA(qa, matchScore(query, qa.getQuestion())))
                    .sorted(Comparator.comparingDouble(ScoredQA::score).reversed())
                    .toList();

            ctx.append("--- 知识库匹配问答 ---\n");
            for (int i = 0; i < Math.min(3, scored.size()); i++) {
                ScoredQA sq = scored.get(i);
                result.maxScore = Math.max(result.maxScore, sq.score);
                ctx.append("Q: ").append(sq.qa.getQuestion()).append("\n");
                ctx.append("A: ").append(sq.qa.getAnswer()).append("\n\n");
                if (sq.score >= 0.8f) result.references.add("精准问答");
            }

            if (scored.get(0).score >= 0.7f) {
                result.bestAnswer = scored.get(0).qa.getAnswer();
                result.maxScore = scored.get(0).score;
            }
        }

        // 检索景点数据
        List<ScenicSpot> spotMatches = scenicSpotRepository.search(query);
        if (!spotMatches.isEmpty()) {
            ctx.append("--- 景点数据 ---\n");
            for (int i = 0; i < Math.min(3, spotMatches.size()); i++) {
                ScenicSpot s = spotMatches.get(i);
                ctx.append("【").append(s.getName()).append("】").append(s.getFeature()).append("\n");
                ctx.append(s.getDescription()).append("\n\n");
            }
            result.references.add("景点数据(" + Math.min(3, spotMatches.size()) + "条)");
        }

        result.context = ctx.toString();
        return result;
    }

    /**
     * 计算问题与目标文字的匹配度
     * 采用混合策略：字符串包含匹配 + Jaccard相似度 + 关键词加权
     */
    private float matchScore(String query, String target) {
        if (target == null || target.isEmpty()) return 0;
        String q = query.toLowerCase();
        String t = target.toLowerCase();

        if (q.equals(t)) return 1.0f;
        if (t.contains(q) || q.contains(t)) return 0.9f;

        // Jaccard相似度计算
        Set<String> qWords = tokenize(q);
        Set<String> tWords = tokenize(t);
        if (qWords.isEmpty() || tWords.isEmpty()) return 0;

        Set<String> intersection = new HashSet<>(qWords);
        intersection.retainAll(tWords);
        float jaccard = (float) intersection.size() / (qWords.size() + tWords.size() - intersection.size());

        // 关键词加权：如果命中景区核心关键词，提升匹配度
        float keywordBoost = 0;
        String[] keywords = {"门票", "价格", "时间", "表演", "大佛", "路线", "梵宫", "九龙", "历史", "文化",
                "开放", "交通", "美食", "餐饮", "票务", "游览", "讲解", "介绍", "特色", "拈花湾",
                "多少", "多高", "多大", "哪里", "怎么去", "好吃", "住宿", "购物", "老", "小孩"};
        for (String kw : keywords) {
            if (q.contains(kw) && t.contains(kw)) keywordBoost += 0.15f;
        }
        keywordBoost = Math.min(keywordBoost, 0.5f);

        return Math.min(jaccard + keywordBoost, 1.0f);
    }

    /** 中文分词（简易实现，按中文字符和字母数字进行切分） */
    private Set<String> tokenize(String text) {
        Set<String> tokens = new HashSet<>();
        StringBuilder sb = new StringBuilder();
        for (char c : text.toCharArray()) {
            if (Character.isLetterOrDigit(c) || Character.UnicodeScript.of(c) == Character.UnicodeScript.HAN) {
                sb.append(c);
            } else {
                if (sb.length() >= 1) { tokens.add(sb.toString()); sb.setLength(0); }
            }
        }
        if (sb.length() >= 1) tokens.add(sb.toString());
        return tokens;
    }

    /** 将查询拆分为多个关键词进行数据库搜索 */
    private List<String> splitKeywords(String query) {
        List<String> keywords = new ArrayList<>();
        if (query == null || query.length() < 2) {
            keywords.add(query != null ? query : "");
            return keywords;
        }
        String cleaned = query.replaceAll("[^\\u4e00-\\u9fa5a-zA-Z0-9]", "");
        int step = Math.max(1, cleaned.length() / 3);
        for (int i = 0; i < cleaned.length() - 1; i += step) {
            int end = Math.min(i + 3, cleaned.length());
            keywords.add(cleaned.substring(i, end));
        }
        return keywords.stream().distinct().limit(3).collect(Collectors.toList());
    }

    private List<CommonQA> searchQAByKeywords(String query) {
        List<String> kws = splitKeywords(query);
        String kw1 = kws.size() > 0 ? kws.get(0) : "";
        String kw2 = kws.size() > 1 ? kws.get(1) : "";
        String kw3 = kws.size() > 2 ? kws.get(2) : "";
        return commonQARepository.search(kw1, kw2, kw3);
    }

    /** 从缓存中查找答案 */
    private String lookupCache(String query, RagResult ragResult) {
        String key = normalizeKey(query);
        CachedAnswer cached = answerCache.get(key);
        if (cached != null && !cached.isExpired()) return cached.answer;
        if (ragResult.bestAnswer != null) return ragResult.bestAnswer;
        return null;
    }

    /** 规范化键名（去空格、标点、转小写） */
    private String normalizeKey(String text) {
        return text.replaceAll("[\\s\\p{Punct}]+", "").toLowerCase();
    }

    /** 清理过期缓存项 */
    private void pruneCache() {
        answerCache.entrySet().removeIf(e -> e.getValue().isExpired());
        if (answerCache.size() > CACHE_MAX_SIZE) {
            List<String> keys = new ArrayList<>(answerCache.keySet());
            keys.sort(Comparator.comparingLong(k -> answerCache.get(k).createdAt));
            for (int i = 0; i < keys.size() / 4; i++) {
                answerCache.remove(keys.get(i));
            }
        }
    }

    /** 构建带上下文的系统提示词 */
    private String buildSystemPrompt(RagResult ragResult) {
        return String.format(SYSTEM_PROMPT_TEMPLATE,
                ragResult.context.isEmpty() ? "（暂无特定上下文，请根据已有知识回答）" : ragResult.context);
    }

    /**
     * 调用DeepSeek API生成AI回答
     * 采用chat/completions接口（OpenAI兼容格式）
     */
    private String callDeepSeek(String systemPrompt, String userMessage) {
        String apiKey = appConfig.getDeepseek().getApiKey();
        if (apiKey == null || apiKey.isEmpty()) {
            log.warn("DeepSeek API Key 未配置，使用本地知识库兜底回答");
            return "阿弥陀佛！小僧目前正在休息中，请稍后再来询问。如需帮助，可拨打景区服务热线。";
        }

        try {
            String apiUrl = appConfig.getDeepseek().getApiUrl() + "/chat/completions";
            String model = appConfig.getDeepseek().getModel();

            Map<String, Object> requestBody = new LinkedHashMap<>();
            requestBody.put("model", model);
            requestBody.put("temperature", 0.7);
            requestBody.put("max_tokens", 1024);
            requestBody.put("stream", false);

            List<Map<String, String>> messages = new ArrayList<>();
            messages.add(Map.of("role", "system", "content", systemPrompt));
            messages.add(Map.of("role", "user", "content", userMessage));
            requestBody.put("messages", messages);

            String jsonBody = objectMapper.writeValueAsString(requestBody);

            Request request = new Request.Builder()
                    .url(apiUrl)
                    .post(RequestBody.create(jsonBody, MediaType.parse("application/json")))
                    .header("Authorization", "Bearer " + apiKey)
                    .header("Content-Type", "application/json")
                    .build();

            try (Response response = client.newCall(request).execute()) {
                if (response.isSuccessful() && response.body() != null) {
                    String responseBody = response.body().string();
                    JsonNode root = objectMapper.readTree(responseBody);
                    JsonNode choices = root.get("choices");
                    if (choices != null && choices.isArray() && choices.size() > 0) {
                        JsonNode message = choices.get(0).get("message");
                        if (message != null) {
                            JsonNode contentNode = message.get("content");
                            if (contentNode != null && !contentNode.isNull()) {
                                String content = contentNode.asText().trim();
                                if (!content.isEmpty()) return content;
                            }
                            return "阿弥陀佛，小僧明白了，但一时间不知如何回答。";
                        }
                    }
                }
                log.error("DeepSeek API 返回异常: status={}", response.code());
            }
        } catch (Exception e) {
            log.error("DeepSeek API 调用失败: {}", e.getMessage());
        }

        return "阿弥陀佛！网络一时繁忙，小僧稍作休息。施主可换个方式提问，或前往游客中心寻求帮助。";
    }

    /**
     * 简单情感检测
     * 根据AI回复内容和关键词判断情感倾向
     */
    private String detectSentiment(String text) {
        String[] positive = {"欢迎", "感谢", "很高兴", "推荐", "精彩", "美丽", "庄严"};
        String[] negative = {"抱歉", "遗憾", "无法", "不能", "暂不", "误"};
        int score = 0;
        for (String w : positive) { if (text != null && text.contains(w)) score++; }
        for (String w : negative) { if (text != null && text.contains(w)) score--; }
        if (score > 0) return "positive";
        if (score < 0) return "negative";
        return "neutral";
    }

    /**
     * 从用户消息中提取话题标签
     * 用于后续的热门话题统计和数据分析
     */
    private String extractTopics(String message) {
        if (message == null || message.isEmpty()) return "";
        Map<String, String> topicMap = new LinkedHashMap<>();
        topicMap.put("门票", "票务");
        topicMap.put("价格", "票务");
        topicMap.put("票", "票务");
        topicMap.put("路线", "路线");
        topicMap.put("怎么去", "交通");
        topicMap.put("交通", "交通");
        topicMap.put("历史", "历史文化");
        topicMap.put("文化", "历史文化");
        topicMap.put("佛教", "佛教文化");
        topicMap.put("大佛", "景点");
        topicMap.put("多高", "景点");
        topicMap.put("多少", "景点");
        topicMap.put("梵宫", "景点");
        topicMap.put("九龙", "景点");
        topicMap.put("拈花湾", "景点");
        topicMap.put("表演", "演出");
        topicMap.put("演出", "演出");
        topicMap.put("开放", "开放时间");
        topicMap.put("时间", "开放时间");
        topicMap.put("美食", "餐饮");
        topicMap.put("吃", "餐饮");
        topicMap.put("自然", "自然风光");

        Set<String> found = new LinkedHashSet<>();
        for (Map.Entry<String, String> entry : topicMap.entrySet()) {
            if (message.contains(entry.getKey())) found.add(entry.getValue());
        }
        return found.isEmpty() ? "其他" : String.join(",", found);
    }

    // ==================== 内部类 ====================

    /** RAG检索结果 */
    static class RagResult {
        String context = "";
        String bestAnswer;
        float maxScore;
        List<String> references = new ArrayList<>();
    }

    /** 带评分的问答对 */
    record ScoredQA(CommonQA qa, float score) {}

    /** 缓存的答案条目，含创建时间和过期机制 */
    static class CachedAnswer {
        String answer;
        String source;
        long createdAt;

        CachedAnswer(String answer, String source) {
            this.answer = answer;
            this.source = source;
            this.createdAt = System.currentTimeMillis();
        }

        boolean isExpired() {
            return System.currentTimeMillis() - createdAt > CACHE_TTL_MS;
        }
    }
}
