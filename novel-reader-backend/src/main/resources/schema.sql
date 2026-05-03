-- 创建数据库
CREATE DATABASE IF NOT EXISTS novel_reader DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

USE novel_reader;

-- 用户表
CREATE TABLE IF NOT EXISTS t_user (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE COMMENT '用户名',
    password VARCHAR(255) NOT NULL COMMENT '密码',
    nickname VARCHAR(50) COMMENT '昵称',
    avatar VARCHAR(255) COMMENT '头像URL',
    email VARCHAR(100) COMMENT '邮箱',
    phone VARCHAR(20) COMMENT '手机号',
    gender TINYINT DEFAULT 0 COMMENT '性别：0未知 1男 2女',
    signature VARCHAR(255) COMMENT '个性签名',
    role TINYINT DEFAULT 1 COMMENT '角色：1普通用户 2作者 3管理员',
    status TINYINT DEFAULT 1 COMMENT '状态：0禁用 1启用',
    last_login_time DATETIME COMMENT '最后登录时间',
    last_login_ip VARCHAR(50) COMMENT '最后登录IP',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0,
    INDEX idx_username (username),
    INDEX idx_phone (phone),
    INDEX idx_email (email)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

-- 第三方登录用户表
CREATE TABLE IF NOT EXISTS t_social_user (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL COMMENT '用户ID',
    social_type VARCHAR(20) NOT NULL COMMENT '第三方类型：wechat/qq/weibo等',
    social_id VARCHAR(100) NOT NULL COMMENT '第三方用户ID',
    social_name VARCHAR(100) COMMENT '第三方昵称',
    social_avatar VARCHAR(255) COMMENT '第三方头像',
    access_token VARCHAR(255) COMMENT '访问令牌',
    refresh_token VARCHAR(255) COMMENT '刷新令牌',
    expires_in BIGINT COMMENT '过期时间',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0,
    UNIQUE KEY uk_social (social_type, social_id),
    INDEX idx_user_id (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='第三方登录用户表';

-- 分类表
CREATE TABLE IF NOT EXISTS t_category (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    category_name VARCHAR(50) NOT NULL COMMENT '分类名称',
    sort INT DEFAULT 0 COMMENT '排序',
    status TINYINT DEFAULT 1 COMMENT '状态：0禁用 1启用',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='分类表';

-- 小说表
CREATE TABLE IF NOT EXISTS t_novel (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    author_id BIGINT NOT NULL COMMENT '作者ID',
    novel_name VARCHAR(100) NOT NULL COMMENT '小说名称',
    cover VARCHAR(255) COMMENT '封面URL',
    description TEXT COMMENT '小说简介',
    category_id BIGINT COMMENT '分类ID',
    category_name VARCHAR(50) COMMENT '分类名称',
    tags VARCHAR(255) COMMENT '标签，逗号分隔',
    word_count INT DEFAULT 0 COMMENT '字数',
    chapter_count INT DEFAULT 0 COMMENT '章节数',
    status TINYINT DEFAULT 0 COMMENT '状态：0草稿 1审核中 2连载中 3已完结 4已下架',
    is_vip TINYINT DEFAULT 0 COMMENT '是否VIP：0否 1是',
    price DECIMAL(10,2) DEFAULT 0.00 COMMENT '价格',
    click_count BIGINT DEFAULT 0 COMMENT '点击量',
    collect_count BIGINT DEFAULT 0 COMMENT '收藏数',
    subscribe_count BIGINT DEFAULT 0 COMMENT '订阅数',
    comment_count BIGINT DEFAULT 0 COMMENT '评论数',
    score DOUBLE DEFAULT 0.0 COMMENT '评分',
    last_update_time DATETIME COMMENT '最后更新时间',
    last_chapter_name VARCHAR(100) COMMENT '最新章节名',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0,
    INDEX idx_author_id (author_id),
    INDEX idx_category_id (category_id),
    INDEX idx_status (status),
    INDEX idx_novel_name (novel_name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='小说表';

-- 章节表
CREATE TABLE IF NOT EXISTS t_chapter (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    novel_id BIGINT NOT NULL COMMENT '小说ID',
    chapter_num INT NOT NULL COMMENT '章节序号',
    chapter_name VARCHAR(100) NOT NULL COMMENT '章节名称',
    content LONGTEXT COMMENT '章节内容',
    word_count INT DEFAULT 0 COMMENT '字数',
    status TINYINT DEFAULT 0 COMMENT '状态：0草稿 1待发布 2已发布 3已下架',
    is_vip TINYINT DEFAULT 0 COMMENT '是否VIP章节',
    is_paid TINYINT DEFAULT 0 COMMENT '是否付费章节：0否 1是',
    price DECIMAL(10,2) DEFAULT 0.00 COMMENT '单章价格',
    preview_ratio INT DEFAULT 30 COMMENT '试读比例(%)',
    publish_time DATETIME COMMENT '发布时间',
    scheduled_time DATETIME COMMENT '定时发布时间',
    click_count BIGINT DEFAULT 0 COMMENT '点击量',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0,
    INDEX idx_novel_id (novel_id),
    INDEX idx_chapter_num (novel_id, chapter_num),
    INDEX idx_status (status),
    INDEX idx_is_paid (is_paid)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='章节表';

-- 章节购买记录表
CREATE TABLE IF NOT EXISTS t_chapter_purchase (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL COMMENT '用户ID',
    novel_id BIGINT NOT NULL COMMENT '小说ID',
    chapter_id BIGINT NOT NULL COMMENT '章节ID',
    chapter_num INT COMMENT '章节序号',
    price DECIMAL(10,2) DEFAULT 0.00 COMMENT '购买价格',
    status TINYINT DEFAULT 1 COMMENT '状态：0失败 1成功',
    transaction_id VARCHAR(100) COMMENT '交易号',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0,
    INDEX idx_user_id (user_id),
    INDEX idx_novel_id (novel_id),
    INDEX idx_chapter_id (chapter_id),
    INDEX idx_transaction_id (transaction_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='章节购买记录表';

-- 下载包表
CREATE TABLE IF NOT EXISTS t_download_package (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL COMMENT '用户ID',
    novel_id BIGINT NOT NULL COMMENT '小说ID',
    chapter_ids TEXT COMMENT '章节ID列表，逗号分隔',
    package_name VARCHAR(200) COMMENT '包名',
    file_url VARCHAR(500) COMMENT '文件URL',
    password VARCHAR(20) COMMENT '解压密码',
    expire_time DATETIME COMMENT '过期时间',
    download_count INT DEFAULT 0 COMMENT '下载次数',
    status TINYINT DEFAULT 1 COMMENT '状态：0失效 1有效',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0,
    INDEX idx_user_id (user_id),
    INDEX idx_novel_id (novel_id),
    INDEX idx_expire_time (expire_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='下载包表';

-- 截图追踪表
CREATE TABLE IF NOT EXISTS t_screenshot_trace (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL COMMENT '用户ID',
    novel_id BIGINT NOT NULL COMMENT '小说ID',
    chapter_id BIGINT NOT NULL COMMENT '章节ID',
    trace_id VARCHAR(100) COMMENT '追踪ID',
    watermark_info VARCHAR(200) COMMENT '水印信息',
    image_hash VARCHAR(100) COMMENT '图片哈希',
    report_count INT DEFAULT 0 COMMENT '被举报次数',
    status TINYINT DEFAULT 1 COMMENT '状态：0失效 1有效',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0,
    INDEX idx_user_id (user_id),
    INDEX idx_novel_id (novel_id),
    INDEX idx_chapter_id (chapter_id),
    INDEX idx_trace_id (trace_id),
    INDEX idx_image_hash (image_hash)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='截图追踪表';

-- 用户处罚表
CREATE TABLE IF NOT EXISTS t_user_penalty (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL COMMENT '用户ID',
    reason VARCHAR(500) COMMENT '处罚原因',
    penalty_type TINYINT DEFAULT 1 COMMENT '处罚类型：1降权 2限制访问',
    penalty_level TINYINT DEFAULT 1 COMMENT '处罚等级：1-5级',
    start_time DATETIME COMMENT '开始时间',
    end_time DATETIME COMMENT '结束时间',
    status TINYINT DEFAULT 1 COMMENT '状态：0撤销 1有效',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0,
    INDEX idx_user_id (user_id),
    INDEX idx_start_time (start_time),
    INDEX idx_end_time (end_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户处罚表';

-- 用户收藏表
CREATE TABLE IF NOT EXISTS t_user_collection (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL COMMENT '用户ID',
    novel_id BIGINT NOT NULL COMMENT '小说ID',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0,
    UNIQUE KEY uk_user_novel (user_id, novel_id),
    INDEX idx_user_id (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户收藏表';

-- 用户订阅表
CREATE TABLE IF NOT EXISTS t_user_subscription (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL COMMENT '用户ID',
    novel_id BIGINT NOT NULL COMMENT '小说ID',
    subscribe_time DATETIME COMMENT '订阅时间',
    amount DECIMAL(10,2) DEFAULT 0.00 COMMENT '订阅金额',
    status TINYINT DEFAULT 1 COMMENT '状态：0取消 1订阅',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0,
    UNIQUE KEY uk_user_novel (user_id, novel_id),
    INDEX idx_user_id (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户订阅表';

-- 阅读历史表
CREATE TABLE IF NOT EXISTS t_reading_history (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL COMMENT '用户ID',
    novel_id BIGINT NOT NULL COMMENT '小说ID',
    chapter_id BIGINT COMMENT '章节ID',
    chapter_num INT COMMENT '章节序号',
    scroll_position INT DEFAULT 0 COMMENT '滚动位置',
    last_read_time DATETIME COMMENT '最后阅读时间',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0,
    UNIQUE KEY uk_user_novel (user_id, novel_id),
    INDEX idx_user_id (user_id),
    INDEX idx_last_read_time (last_read_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='阅读历史表';

-- 批注表
CREATE TABLE IF NOT EXISTS t_annotation (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL COMMENT '用户ID',
    novel_id BIGINT NOT NULL COMMENT '小说ID',
    chapter_id BIGINT NOT NULL COMMENT '章节ID',
    start_index INT COMMENT '起始位置',
    end_index INT COMMENT '结束位置',
    selected_text TEXT COMMENT '选中的文本',
    content TEXT COMMENT '批注内容',
    highlight_color VARCHAR(20) DEFAULT '#FFEB3B' COMMENT '高亮颜色',
    type TINYINT DEFAULT 0 COMMENT '类型：0高亮 1批注',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0,
    INDEX idx_user_id (user_id),
    INDEX idx_novel_id (novel_id),
    INDEX idx_chapter_id (chapter_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='批注表';

-- 审核表
CREATE TABLE IF NOT EXISTS t_review (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    novel_id BIGINT NOT NULL COMMENT '小说ID',
    reviewer_id BIGINT COMMENT '审核人ID',
    review_content TEXT COMMENT '审核内容',
    status TINYINT DEFAULT 0 COMMENT '状态：0待审核 1通过 2拒绝',
    reject_reason VARCHAR(255) COMMENT '拒绝原因',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0,
    INDEX idx_novel_id (novel_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='审核表';

-- 初始化分类数据
INSERT INTO t_category (category_name, sort, status) VALUES
('玄幻奇幻', 1, 1),
('武侠仙侠', 2, 1),
('都市言情', 3, 1),
('历史军事', 4, 1),
('科幻游戏', 5, 1),
('悬疑灵异', 6, 1),
('同人衍生', 7, 1),
('轻小说', 8, 1);

-- 评论表
CREATE TABLE IF NOT EXISTS t_comment (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL COMMENT '用户ID',
    novel_id BIGINT NOT NULL COMMENT '小说ID',
    chapter_id BIGINT COMMENT '章节ID',
    parent_id BIGINT COMMENT '父评论ID',
    reply_to_user_id BIGINT COMMENT '回复的用户ID',
    content TEXT COMMENT '评论内容',
    like_count INT DEFAULT 0 COMMENT '点赞数',
    reply_count INT DEFAULT 0 COMMENT '回复数',
    status TINYINT DEFAULT 1 COMMENT '状态：0禁用 1启用',
    type TINYINT DEFAULT 0 COMMENT '类型：0小说评论 1章节评论',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0,
    INDEX idx_novel_id (novel_id),
    INDEX idx_chapter_id (chapter_id),
    INDEX idx_parent_id (parent_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='评论表';

-- 评论点赞表
CREATE TABLE IF NOT EXISTS t_comment_like (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL COMMENT '用户ID',
    comment_id BIGINT NOT NULL COMMENT '评论ID',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0,
    UNIQUE KEY uk_user_comment (user_id, comment_id),
    INDEX idx_comment_id (comment_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='评论点赞表';

-- 用户钱包表
CREATE TABLE IF NOT EXISTS t_user_wallet (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL UNIQUE COMMENT '用户ID',
    balance DECIMAL(10,2) DEFAULT 0.00 COMMENT '余额',
    total_income DECIMAL(10,2) DEFAULT 0.00 COMMENT '总收入',
    total_expense DECIMAL(10,2) DEFAULT 0.00 COMMENT '总支出',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0,
    UNIQUE KEY uk_user_id (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户钱包表';

-- 打赏记录表
CREATE TABLE IF NOT EXISTS t_reward (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL COMMENT '打赏用户ID',
    to_user_id BIGINT NOT NULL COMMENT '被打赏用户ID(作者)',
    novel_id BIGINT NOT NULL COMMENT '小说ID',
    chapter_id BIGINT COMMENT '章节ID',
    amount DECIMAL(10,2) NOT NULL COMMENT '打赏金额',
    message VARCHAR(255) COMMENT '打赏留言',
    status TINYINT DEFAULT 1 COMMENT '状态：0失败 1成功',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0,
    INDEX idx_user_id (user_id),
    INDEX idx_to_user_id (to_user_id),
    INDEX idx_novel_id (novel_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='打赏记录表';

-- 书单表
CREATE TABLE IF NOT EXISTS t_book_list (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL COMMENT '创建者ID',
    name VARCHAR(100) NOT NULL COMMENT '书单名称',
    cover VARCHAR(255) COMMENT '书单封面',
    description VARCHAR(500) COMMENT '书单描述',
    is_public TINYINT DEFAULT 0 COMMENT '是否公开：0私有 1公开',
    novel_count INT DEFAULT 0 COMMENT '小说数量',
    collect_count BIGINT DEFAULT 0 COMMENT '收藏数',
    status TINYINT DEFAULT 1 COMMENT '状态：0禁用 1启用',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0,
    INDEX idx_user_id (user_id),
    INDEX idx_is_public (is_public)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='书单表';

-- 书单条目表
CREATE TABLE IF NOT EXISTS t_book_list_item (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    book_list_id BIGINT NOT NULL COMMENT '书单ID',
    novel_id BIGINT NOT NULL COMMENT '小说ID',
    sort INT DEFAULT 0 COMMENT '排序',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0,
    UNIQUE KEY uk_book_list_novel (book_list_id, novel_id),
    INDEX idx_book_list_id (book_list_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='书单条目表';

-- 书单收藏表
CREATE TABLE IF NOT EXISTS t_book_list_collection (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL COMMENT '用户ID',
    book_list_id BIGINT NOT NULL COMMENT '书单ID',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0,
    UNIQUE KEY uk_user_book_list (user_id, book_list_id),
    INDEX idx_book_list_id (book_list_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='书单收藏表';

-- 每日统计表
CREATE TABLE IF NOT EXISTS t_daily_statistics (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    novel_id BIGINT NOT NULL COMMENT '小说ID',
    statistics_date DATE NOT NULL COMMENT '统计日期',
    click_count BIGINT DEFAULT 0 COMMENT '点击量',
    collect_count BIGINT DEFAULT 0 COMMENT '收藏数',
    subscribe_count BIGINT DEFAULT 0 COMMENT '订阅数',
    reward_amount DECIMAL(10,2) DEFAULT 0.00 COMMENT '打赏金额',
    comment_count BIGINT DEFAULT 0 COMMENT '评论数',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0,
    UNIQUE KEY uk_novel_date (novel_id, statistics_date),
    INDEX idx_statistics_date (statistics_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='每日统计表';

-- 初始化分类数据
INSERT INTO t_category (category_name, sort, status) VALUES
('玄幻奇幻', 1, 1),
('武侠仙侠', 2, 1),
('都市言情', 3, 1),
('历史军事', 4, 1),
('科幻游戏', 5, 1),
('悬疑灵异', 6, 1),
('同人衍生', 7, 1),
('轻小说', 8, 1)
ON DUPLICATE KEY UPDATE category_name = VALUES(category_name);

-- 初始化管理员账号 (密码: admin123)
INSERT INTO t_user (username, password, nickname, role, status) VALUES
('admin', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt6Z5E', '管理员', 3, 1)
ON DUPLICATE KEY UPDATE nickname = VALUES(nickname);
