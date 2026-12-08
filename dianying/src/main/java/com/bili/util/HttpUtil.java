package com.bili.util;

import com.bili.config.Config;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

import java.io.IOException;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.TimeUnit;

/**
 * HTTP 请求工具类
 * 基于 OkHttp，统一处理 header、重试、随机延迟
 */
public class HttpUtil {

    // 全局唯一的 OkHttpClient（复用连接池，性能好）
    private static final OkHttpClient CLIENT = new OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .build();

    private static final Random RANDOM = new Random();

    /**
     * 发 GET 请求，返回响应体字符串
     *
     * @param url 请求地址
     * @return 响应 JSON 字符串；失败返回 null
     */
    public static String get(String url) {
        return get(url, Config.getHeaders());
    }

    /**
     * 发 GET 请求（带自定义 header）
     */
    public static String get(String url, Map<String, String> headers) {
        for (int i = 0; i < Config.MAX_RETRY; i++) {
            try {
                Request.Builder builder = new Request.Builder().url(url).get();
                if (headers != null) {
                    for (Map.Entry<String, String> e : headers.entrySet()) {
                        builder.addHeader(e.getKey(), e.getValue());
                    }
                }
                Request request = builder.build();

                try (Response response = CLIENT.newCall(request).execute()) {
                    if (response.body() != null) {
                        String body = response.body().string();

                        // 检测风控
                        if (body.contains("\"code\":-412")) {
                            System.err.println("[HTTP][风控] -412，等待 30 秒后重试");
                            sleep(30000, 30000);
                            continue;
                        }
                        if (body.contains("\"code\":-799")) {
                            System.err.println("[HTTP][限流] -799，等待 10 秒后重试");
                            sleep(10000, 10000);
                            continue;
                        }
                        return body;
                    }
                }
            } catch (IOException e) {
                System.err.println("[HTTP][ERROR] " + url + " 异常: " + e.getMessage());
                sleep(2000, 4000);
            }
        }
        System.err.println("[HTTP][FAIL] 重试 " + Config.MAX_RETRY + " 次仍失败: " + url);
        return null;
    }

    /**
     * 随机延迟（毫秒）
     */
    public static void randomSleep() {
        sleep(Config.SLEEP_MIN_MS, Config.SLEEP_MAX_MS);
    }

    /**
     * 指定范围延迟
     */
    public static void sleep(int minMs, int maxMs) {
        try {
            int ms = minMs + RANDOM.nextInt(Math.max(1, maxMs - minMs + 1));
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}