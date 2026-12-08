package com.bili.util;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;

/**
 * B站 wbi 签名工具
 * 搜索、部分 web 接口需要签名，否则返回 -412
 */
public class WbiUtil {

    // wbi 混淆表（B站固定算法）
    private static final int[] MIXIN_KEY_ENC_TAB = {
            46, 47, 18, 2, 53, 8, 23, 32, 15, 50, 10, 31, 58, 3, 45, 35,
            27, 43, 5, 49, 33, 9, 42, 19, 29, 28, 14, 39, 12, 38, 41, 13,
            37, 48, 7, 16, 24, 55, 40, 61, 26, 17, 0, 1, 60, 51, 30, 4,
            22, 25, 54, 21, 56, 59, 6, 63, 57, 62, 11, 36, 20, 34, 44, 52
    };

    private static final ObjectMapper MAPPER = new ObjectMapper();

    // 缓存 img_key + sub_key，避免每次都请求 nav 接口
    private static String cachedImgKey = null;
    private static String cachedSubKey = null;
    private static long cachedTime = 0;
    // 缓存有效期：1 小时
    private static final long CACHE_TTL = 3600_000L;

    /**
     * 从 nav 接口拿 img_key 和 sub_key
     */
    private static void fetchKeys() {
        long now = System.currentTimeMillis();
        if (cachedImgKey != null && (now - cachedTime) < CACHE_TTL) {
            return;
        }
        try {
            String body = HttpUtil.get("https://api.bilibili.com/x/web-interface/nav");
            JsonNode root = MAPPER.readTree(body);
            JsonNode wbiImg = root.path("data").path("wbi_img");
            String imgUrl = wbiImg.path("img_url").asText();
            String subUrl = wbiImg.path("sub_url").asText();

            cachedImgKey = extractKey(imgUrl);
            cachedSubKey = extractKey(subUrl);
            cachedTime = now;

            System.out.println("[WBI] imgKey=" + cachedImgKey + " subKey=" + cachedSubKey);
        } catch (Exception e) {
            System.err.println("[WBI][ERROR] 获取 key 失败: " + e.getMessage());
        }
    }

    /**
     * 从 URL 中提取文件名（去掉路径和扩展名）
     * 例：https://i0.hdslb.com/bfs/wbi/abc123.png → abc123
     */
    private static String extractKey(String url) {
        int lastSlash = url.lastIndexOf('/');
        String fileName = url.substring(lastSlash + 1);
        int dot = fileName.lastIndexOf('.');
        if (dot > 0) {
            fileName = fileName.substring(0, dot);
        }
        return fileName;
    }

    /**
     * 生成 mixinKey（64 位）
     */
    private static String getMixinKey(String imgKey, String subKey) {
        String raw = imgKey + subKey;
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < MIXIN_KEY_ENC_TAB.length; i++) {
            sb.append(raw.charAt(MIXIN_KEY_ENC_TAB[i]));
        }
        return sb.substring(0, 32);
    }

    /**
     * MD5 加密
     */
    private static String md5(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            byte[] bytes = md.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : bytes) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    /**
     * 对参数进行 wbi 签名
     *
     * @param params 原始参数
     * @return 加上了 w_rid 和 wts 的参数
     */
    public static Map<String, String> sign(Map<String, String> params) {
        fetchKeys();
        if (cachedImgKey == null || cachedSubKey == null) {
            System.err.println("[WBI][WARN] key 为空，无法签名");
            return params;
        }

        String mixinKey = getMixinKey(cachedImgKey, cachedSubKey);
        long wts = System.currentTimeMillis() / 1000;

        // 合并参数 + wts
        Map<String, String> all = new TreeMap<>(params);
        all.put("wts", String.valueOf(wts));

        // 拼接 key=value&key=value（value 过滤特殊字符）
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, String> e : all.entrySet()) {
            if (sb.length() > 0) sb.append("&");
            sb.append(e.getKey()).append("=")
                    .append(e.getValue().replaceAll("[!'()*]", ""));
        }

        // 计算 w_rid
        String wRid = md5(sb.toString() + mixinKey);

        Map<String, String> result = new HashMap<>(params);
        result.put("wts", String.valueOf(wts));
        result.put("w_rid", wRid);
        return result;
    }

    /**
     * 把参数 Map 拼成 URL 的 query string
     */
    public static String buildQuery(Map<String, String> params) {
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, String> e : params.entrySet()) {
            if (sb.length() > 0) sb.append("&");
            try {
                sb.append(e.getKey())
                        .append("=")
                        .append(java.net.URLEncoder.encode(e.getValue(), "UTF-8"));
            } catch (Exception ex) {
                sb.append(e.getKey()).append("=").append(e.getValue());
            }
        }
        return sb.toString();
    }
}