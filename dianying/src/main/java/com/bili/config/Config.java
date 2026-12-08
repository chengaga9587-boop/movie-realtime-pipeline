package com.bili.config;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

/**
 * 全局配置类
 * 所有常量、配置都集中在这里
 */
public class Config {

    // ========== B站 认证 ==========
    // SESSDATA 是账号登录凭证，绝不要写死在代码里，也不要提交到仓库。
    // 读取顺序，前面的优先：
    //   1. 环境变量 BILI_SESSDATA
    //   2. JVM 参数 -Dbili.sessdata=xxx
    //   3. 工作目录下的 application.properties（适合运行 jar 时外挂配置）
    //   4. classpath 下的 application.properties（即 src/main/resources/application.properties）
    // 配置文件的键名是 bili.sessdata
    // 获取方式：登录 bilibili.com -> F12 -> Application -> Cookies -> SESSDATA
    public static final String SESSDATA = loadSessData();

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
        // 没有配置 SESSDATA 时不带 Cookie，避免发一个空的登录凭证出去
        if (!isBlank(SESSDATA)) {
            headers.put("Cookie", "SESSDATA=" + SESSDATA);
        }
        return headers;
    }

    /**
     * 是否已配置登录凭证
     */
    public static boolean isLoggedIn() {
        return !isBlank(SESSDATA);
    }

    // ========== 爬虫参数 ==========
    public static final int SLEEP_MIN_MS = 1000;
    public static final int SLEEP_MAX_MS = 3000;
    public static final int MAX_RETRY = 3;

    // ========== 内部实现 ==========

    private static String loadSessData() {
        String value = System.getenv("BILI_SESSDATA");
        if (isBlank(value)) {
            value = System.getProperty("bili.sessdata");
        }
        if (isBlank(value)) {
            value = readFromFile(new File("application.properties"), "bili.sessdata");
        }
        if (isBlank(value)) {
            value = readFromClasspath("application.properties", "bili.sessdata");
        }
        if (isBlank(value)) {
            System.err.println("[配置提示] 未找到 B 站 SESSDATA，将以游客身份请求（部分接口会返回未登录）。");
            System.err.println("           把 src/main/resources/application.properties.example");
            System.err.println("           复制为 application.properties，填写 bili.sessdata=你的SESSDATA 即可。");
            return "";
        }
        return value.trim();
    }

    private static String readFromFile(File file, String key) {
        if (!file.isFile()) {
            return null;
        }
        try (InputStream in = new FileInputStream(file)) {
            return loadProperty(in, key);
        } catch (IOException e) {
            return null;
        }
    }

    private static String readFromClasspath(String name, String key) {
        try (InputStream in = Config.class.getClassLoader().getResourceAsStream(name)) {
            return in == null ? null : loadProperty(in, key);
        } catch (IOException e) {
            return null;
        }
    }

    private static String loadProperty(InputStream in, String key) throws IOException {
        Properties props = new Properties();
        props.load(new InputStreamReader(in, StandardCharsets.UTF_8));
        return props.getProperty(key);
    }

    private static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }
}
