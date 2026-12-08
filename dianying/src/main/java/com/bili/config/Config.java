package com.bili.config;

import java.util.HashMap;
import java.util.Map;

/**
 * 全局配置类
 * 所有常量、配置都集中在这里
 */
public class Config {

    // ========== B站 认证 ==========
    // SESSDATA 是账号登录凭证，不要写死在代码里，也不要提交到仓库。
    // 运行前先设置环境变量：BILI_SESSDATA=<你的 SESSDATA>
    // 获取方式：登录 bilibili.com -> F12 -> Application -> Cookies -> SESSDATA
    public static final String SESSDATA = System.getenv("BILI_SESSDATA") == null
            ? ""
            : System.getenv("BILI_SESSDATA");

    // ========== Kafka 配置 ==========
    // Kafka 地址（Linux 虚拟机的 IP + 端口）
    public static final String KAFKA_BOOTSTRAP = "192.168.152.166:9092";

    // ========== Kafka Topic 名称 ==========
    public static final String TOPIC_VIDEO          = "bili_video";
    public static final String TOPIC_VIDEO_STAT     = "bili_video_stat";
    public static final String TOPIC_COMMENT        = "bili_comment";
    public static final String TOPIC_COMMENT_REPLY  = "bili_comment_reply";
    public static final String TOPIC_DANMAKU        = "bili_danmaku";
    public static final String TOPIC_USER           = "bili_user";
    public static final String TOPIC_SEARCH         = "bili_search";
    public static final String TOPIC_RANK           = "bili_rank";
    public static final String TOPIC_DYNAMIC        = "bili_dynamic";
    public static final String TOPIC_ONLINE         = "bili_online";

    // ========== 请求头 ==========
    public static Map<String, String> getHeaders() {
        Map<String, String> headers = new HashMap<>();
        headers.put("User-Agent",
                "Mozilla/5.0 (Windows NT 10.0; Win64; x64) " +
                        "AppleWebKit/537.36 (KHTML, like Gecko) " +
                        "Chrome/120.0.0.0 Safari/537.36");
        headers.put("Referer", "https://www.bilibili.com/");
        headers.put("Cookie", "SESSDATA=" + SESSDATA);
        return headers;
    }

    // ========== 爬虫参数 ==========
    public static final int SLEEP_MIN_MS = 1000;
    public static final int SLEEP_MAX_MS = 3000;
    public static final int MAX_RETRY = 3;
}