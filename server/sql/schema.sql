-- ==========================================
-- 灵山圣境智慧景区数字人系统 - 数据库初始化脚本
-- 数据库: ai_01  (MySQL, 端口 3306)
-- ==========================================

CREATE DATABASE IF NOT EXISTS ai_01 DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

USE ai_01;

-- 景点数据表：存储景区所有景点的结构化信息
CREATE TABLE IF NOT EXISTS scenic_spot (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID',
    area VARCHAR(50) COMMENT '所属区域（灵山胜境/拈花湾）',
    code VARCHAR(20) COMMENT '景点编号',
    name VARCHAR(100) COMMENT '景点名称',
    location VARCHAR(500) COMMENT '具体位置描述',
    feature VARCHAR(500) COMMENT '建筑/景观参数',
    function_desc VARCHAR(500) COMMENT '核心功能',
    culture VARCHAR(1000) COMMENT '文化内涵',
    description TEXT COMMENT '详细介绍',
    experience TEXT COMMENT '游玩亮点',
    notice TEXT COMMENT '演艺/开放信息',
    policy VARCHAR(500) COMMENT '备注信息',
    image_url VARCHAR(500) COMMENT '景点图片URL',
    category VARCHAR(100) COMMENT '景点分类',
    sort_order INT DEFAULT 0 COMMENT '排序序号',
    create_time DATETIME COMMENT '创建时间',
    update_time DATETIME COMMENT '更新时间'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='景区景点信息表';

-- 常见问答表：存储预设的常见问题及标准答案
CREATE TABLE IF NOT EXISTS common_qa (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID',
    question VARCHAR(500) COMMENT '常见问题',
    answer TEXT COMMENT '标准答案',
    category VARCHAR(50) COMMENT '问题分类（票务/交通/景点等）',
    keywords VARCHAR(200) COMMENT '关键词，用于检索匹配',
    view_count INT DEFAULT 0 COMMENT '查看次数',
    helpful_count INT DEFAULT 0 COMMENT '有帮助次数',
    create_time DATETIME COMMENT '创建时间',
    update_time DATETIME COMMENT '更新时间'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='常见问答知识库';

-- 知识文档表：存储上传的景区讲解词、文史资料等知识文档
CREATE TABLE IF NOT EXISTS knowledge_doc (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID',
    title VARCHAR(200) COMMENT '文档标题',
    content TEXT COMMENT '文档内容',
    category VARCHAR(50) COMMENT '文档分类',
    file_name VARCHAR(200) COMMENT '原始文件名',
    file_path VARCHAR(500) COMMENT '文件存储路径',
    file_size BIGINT COMMENT '文件大小（字节）',
    file_type VARCHAR(20) COMMENT '文件类型（docx/pdf/txt等）',
    reviewed BOOLEAN DEFAULT FALSE COMMENT '审核状态',
    create_time DATETIME COMMENT '创建时间',
    update_time DATETIME COMMENT '更新时间'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='知识文档管理表';

-- 对话记录表：记录游客与数字人的所有交互数据
CREATE TABLE IF NOT EXISTS chat_record (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID',
    session_id VARCHAR(100) COMMENT '会话标识',
    user_message TEXT COMMENT '用户消息内容',
    ai_message TEXT COMMENT 'AI回复内容',
    message_type VARCHAR(10) COMMENT '消息类型（text/voice）',
    audio_url VARCHAR(500) COMMENT '语音文件URL',
    sentiment VARCHAR(20) COMMENT '情感标签（positive/neutral/negative）',
    topics VARCHAR(200) COMMENT '话题标签',
    latency_ms BIGINT DEFAULT 0 COMMENT '响应延迟（毫秒）',
    create_time DATETIME COMMENT '创建时间',
    INDEX idx_session (session_id),
    INDEX idx_time (create_time),
    INDEX idx_sentiment (sentiment)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='游客交互记录表';

-- 数字人形象配置表：管理数字人外观、声音等参数
CREATE TABLE IF NOT EXISTS avatar_config (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID',
    name VARCHAR(100) COMMENT '形象名称',
    vrm_path VARCHAR(500) COMMENT 'VRM模型文件路径',
    preview_image VARCHAR(500) COMMENT '预览图片路径',
    voice_model VARCHAR(100) COMMENT '语音模型类型',
    voice_speed DOUBLE DEFAULT 1.0 COMMENT '语速（0.5-2.0）',
    voice_pitch DOUBLE DEFAULT 1.0 COMMENT '语调（0.5-2.0）',
    background_image VARCHAR(500) COMMENT '背景图片路径',
    welcome_message VARCHAR(500) COMMENT '欢迎语',
    active BOOLEAN DEFAULT TRUE COMMENT '是否激活为当前使用形象',
    create_time DATETIME COMMENT '创建时间',
    update_time DATETIME COMMENT '更新时间'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='数字人形象配置表';

-- 服务统计表：每日服务数据汇总，用于数据大屏和分析
CREATE TABLE IF NOT EXISTS service_stat (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID',
    stat_date DATE COMMENT '统计日期',
    total_visits INT DEFAULT 0 COMMENT '总访问量',
    chat_count INT DEFAULT 0 COMMENT '文本对话次数',
    voice_count INT DEFAULT 0 COMMENT '语音对话次数',
    avg_response_time DOUBLE DEFAULT 0 COMMENT '平均响应时间（秒）',
    satisfied_count INT DEFAULT 0 COMMENT '满意评价数',
    neutral_count INT DEFAULT 0 COMMENT '中性评价数',
    unsatisfied_count INT DEFAULT 0 COMMENT '不满意评价数',
    hot_questions VARCHAR(1000) COMMENT '热门问题JSON',
    sentiment_trend VARCHAR(500) COMMENT '情感趋势JSON',
    create_time DATETIME COMMENT '创建时间',
    UNIQUE KEY uk_date (stat_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='服务统计数据表';
