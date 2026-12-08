package com.bili.discover;

import com.bili.api.BiliApi;
import com.bili.util.HttpUtil;
import com.fasterxml.jackson.databind.JsonNode;

import java.util.*;

/**
 * 视频发现器
 * 从「搜索」「排行榜」自动发现电影相关视频
 */
public class Discover {

    // 去重：已发现的 bvid
    private static final Set<String> SEEN = new HashSet<>();

    /**
     * 通过关键词搜索视频
     *
     * @param keyword 关键词，如"电影解说"
     * @param pages   搜多少页（每页 20 条）
     * @return 视频列表，每个元素：bvid, aid, title, mid, author
     */
    public static List<Map<String, Object>> searchVideos(String keyword, int pages) {
        List<Map<String, Object>> list = new ArrayList<>();

        for (int page = 1; page <= pages; page++) {
            System.out.println("[DISCOVER][搜索] keyword=" + keyword + " page=" + page);
            JsonNode resp = BiliApi.search(keyword, page);
            if (resp == null || resp.path("code").asInt() != 0) {
                System.err.println("[DISCOVER][WARN] 搜索返回异常");
                break;
            }

            JsonNode results = resp.path("data").path("result");
            if (results.isMissingNode() || results.size() == 0) {
                System.out.println("[DISCOVER] 第 " + page + " 页无结果");
                break;
            }

            for (JsonNode item : results) {
                String bvid = item.path("bvid").asText();
                long aid = item.path("aid").asLong();
                String title = item.path("title").asText();
                String author = item.path("author").asText();
                long mid = item.path("mid").asLong();

                if (bvid.isEmpty() || aid == 0) continue;
                if (SEEN.contains(bvid)) continue;
                SEEN.add(bvid);

                Map<String, Object> v = new HashMap<>();
                v.put("bvid", bvid);
                v.put("aid", aid);
                v.put("title", title);
                v.put("author", author);
                v.put("mid", mid);
                v.put("source", "search:" + keyword);
                list.add(v);
            }

            // 页间延迟，防风控
            HttpUtil.randomSleep();
        }
        System.out.println("[DISCOVER][搜索] " + keyword + " 共发现 " + list.size() + " 个新视频");
        return list;
    }

    /**
     * 通过影视区排行榜发现视频
     *
     * @param rid 影视区 id：181=影视，182=影视杂谈
     * @return 视频列表
     */
    public static List<Map<String, Object>> rankVideos(int rid) {
        List<Map<String, Object>> list = new ArrayList<>();

        System.out.println("[DISCOVER][榜单] rid=" + rid);
        JsonNode resp = BiliApi.ranking(rid);
        if (resp == null || resp.path("code").asInt() != 0) {
            System.err.println("[DISCOVER][WARN] 榜单返回异常");
            return list;
        }

        JsonNode items = resp.path("data").path("list");
        for (JsonNode item : items) {
            String bvid = item.path("bvid").asText();
            long aid = item.path("aid").asLong();
            String title = item.path("title").asText();
            JsonNode owner = item.path("owner");
            String author = owner.path("name").asText();
            long mid = owner.path("mid").asLong();

            if (bvid.isEmpty() || aid == 0) continue;
            if (SEEN.contains(bvid)) continue;
            SEEN.add(bvid);

            Map<String, Object> v = new HashMap<>();
            v.put("bvid", bvid);
            v.put("aid", aid);
            v.put("title", title);
            v.put("author", author);
            v.put("mid", mid);
            v.put("source", "rank:" + rid);
            list.add(v);
        }
        System.out.println("[DISCOVER][榜单] rid=" + rid + " 发现 " + list.size() + " 个新视频");
        return list;
    }

    /**
     * 综合发现：多关键词 + 多榜单
     */
    public static List<Map<String, Object>> discoverAll() {
        List<Map<String, Object>> all = new ArrayList<>();

        // 1. 关键词搜索
        String[] keywords = {
                "电影解说", "影评", "新片预告", "电影推荐", "影视剪辑"
        };
        for (String kw : keywords) {
            all.addAll(searchVideos(kw, 3));   // 每个词搜 3 页
        }

        // 2. 影视区榜单
        all.addAll(rankVideos(181));   // 影视
        all.addAll(rankVideos(182));   // 影视杂谈

        System.out.println("========== 共发现 " + all.size() + " 个视频 ==========");
        return all;
    }

    /**
     * 清空去重记录
     */
    public static void reset() {
        SEEN.clear();
    }
}