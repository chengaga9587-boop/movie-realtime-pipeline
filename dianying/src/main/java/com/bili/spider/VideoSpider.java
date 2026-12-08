package com.bili.spider;

import com.bili.api.BiliApi;
import com.bili.config.Config;
import com.bili.util.HttpUtil;
import com.bili.util.KafkaUtil;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

/**
 * 爬视频详情（标题、UP主）
 */
public class VideoSpider {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    public static void crawl(long aid) {
        try {
            JsonNode resp = BiliApi.videoInfoByAid(aid);
            if (resp == null || resp.path("code").asInt() != 0) {
                System.err.println("[VIDEO][WARN] aid=" + aid + " 返回异常");
                return;
            }

            JsonNode data = resp.path("data");
            JsonNode owner = data.path("owner");

            ObjectNode doc = MAPPER.createObjectNode();
            doc.put("video_id", aid);
            doc.put("bvid", data.path("bvid").asText());
            doc.put("title", data.path("title").asText());
            doc.put("up_name", owner.path("name").asText());
            doc.put("up_mid", owner.path("mid").asLong());
            doc.put("pubdate", data.path("pubdate").asLong());
            doc.put("ts", System.currentTimeMillis());

            KafkaUtil.send(Config.TOPIC_VIDEO, String.valueOf(aid), doc.toString());

            System.out.println("[VIDEO] aid=" + aid + " | " + data.path("title").asText());

            HttpUtil.randomSleep();

        } catch (Exception e) {
            System.err.println("[VIDEO][ERROR] aid=" + aid + " : " + e.getMessage());
        }
    }
}