package com.bili.api;

import com.bili.util.HttpUtil;
import com.bili.util.WbiUtil;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.HashMap;
import java.util.Map;

/**
 * B站接口封装
 * 所有 B站 API 调用都走这里
 */
public class BiliApi {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    /**
     * 通用请求（带 wbi 签名）
     */
    public static JsonNode request(String baseUrl, Map<String, String> params, boolean needSign) {
        try {
            if (needSign) {
                params = WbiUtil.sign(params);
            }
            String query = WbiUtil.buildQuery(params);
            String url = baseUrl + "?" + query;
            String body = HttpUtil.get(url);
            if (body == null) return null;
            return MAPPER.readTree(body);
        } catch (Exception e) {
            System.err.println("[API][ERROR] " + e.getMessage());
            return null;
        }
    }

    /**
     * 通用请求（不带签名）
     */
    public static JsonNode request(String baseUrl, Map<String, String> params) {
        return request(baseUrl, params, false);
    }

    // =====================================================
    // 1. 视频详情
    // =====================================================
    public static JsonNode videoInfo(String bvid) {
        Map<String, String> p = new HashMap<>();
        p.put("bvid", bvid);
        return request("https://api.bilibili.com/x/web-interface/view", p);
    }

    // =====================================================
    // 2. 视频实时统计（播放/点赞/投币等）
    // =====================================================
    public static JsonNode videoStat(long aid) {
        Map<String, String> p = new HashMap<>();
        p.put("aid", String.valueOf(aid));
        return request("https://api.bilibili.com/x/web-interface/stat", p);
    }

    // =====================================================
    // 3. 评论（一级）
    // =====================================================
    public static JsonNode comments(long aid, int page, int pageSize) {
        Map<String, String> p = new HashMap<>();
        p.put("type", "1");
        p.put("oid", String.valueOf(aid));
        p.put("mode", "3");
        p.put("next", String.valueOf(page));
        p.put("ps", String.valueOf(pageSize));
        return request("https://api.bilibili.com/x/v2/reply/main", p);
    }

    // =====================================================
    // 4. 评论的二级回复
    // =====================================================
    public static JsonNode commentReplies(long aid, long root, int page, int pageSize) {
        Map<String, String> p = new HashMap<>();
        p.put("type", "1");
        p.put("oid", String.valueOf(aid));
        p.put("root", String.valueOf(root));
        p.put("pn", String.valueOf(page));
        p.put("ps", String.valueOf(pageSize));
        return request("https://api.bilibili.com/x/v2/reply/reply", p);
    }

    // =====================================================
    // 5. 搜索（需要 wbi 签名）
    // =====================================================
    public static JsonNode search(String keyword, int page) {
        Map<String, String> p = new HashMap<>();
        p.put("search_type", "video");
        p.put("keyword", keyword);
        p.put("page", String.valueOf(page));
        return request("https://api.bilibili.com/x/web-interface/wbi/search/type", p, true);
    }

    // =====================================================
    // 6. 影视区排行榜
    // =====================================================
    public static JsonNode ranking(int rid) {
        Map<String, String> p = new HashMap<>();
        p.put("rid", String.valueOf(rid));
        p.put("type", "all");
        return request("https://api.bilibili.com/x/web-interface/ranking/v2", p);
    }

    // =====================================================
    // 7. UP主信息
    // =====================================================
    public static JsonNode userInfo(long mid) {
        Map<String, String> p = new HashMap<>();
        p.put("mid", String.valueOf(mid));
        return request("https://api.bilibili.com/x/space/acc/info", p);
    }
    // 8.用 aid 查视频详情
    public static JsonNode videoInfoByAid(long aid) {
        Map<String, String> p = new HashMap<>();
        p.put("aid", String.valueOf(aid));
        return request("https://api.bilibili.com/x/web-interface/view", p);
    }
}