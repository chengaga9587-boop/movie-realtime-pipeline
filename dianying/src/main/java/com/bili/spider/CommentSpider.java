package com.bili.spider;

import com.bili.api.BiliApi;
import com.bili.config.Config;
import com.bili.util.HttpUtil;
import com.bili.util.KafkaUtil;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

/**
 * 评论爬虫
 * 爬指定视频的评论，发到 Kafka
 */
public class CommentSpider {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    /**
     * 爬一个视频的评论
     *
     * @param aid     视频 aid
     * @param maxPage 最多爬几页
     * @return 成功发送的评论数
     */
    public static int crawl(long aid, int maxPage) {
        System.out.println("[COMMENT] 开始爬 aid=" + aid);
        VideoSpider.crawl(aid);

        int sentCount = 0;

        for (int page = 1; page <= maxPage; page++) {
            JsonNode resp = BiliApi.comments(aid, page, 20);
            if (resp == null) {
                System.err.println("[COMMENT][WARN] 第 " + page + " 页返回 null");
                break;
            }

            int code = resp.path("code").asInt();
            if (code != 0) {
                System.err.println("[COMMENT][WARN] 第 " + page + " 页 code=" + code
                        + " msg=" + resp.path("message").asText());
                break;
            }

            JsonNode replies = resp.path("data").path("replies");
            if (replies.isMissingNode() || replies.size() == 0) {
                System.out.println("[COMMENT] 第 " + page + " 页无评论，停止");
                break;
            }

            for (JsonNode r : replies) {
                try {
                    ObjectNode doc = MAPPER.createObjectNode();
                    long rpid = r.path("rpid").asLong();
                    JsonNode member = r.path("member");
                    JsonNode content = r.path("content");

                    String message = content.path("message").asText();
                    if (message.isEmpty()) continue;

                    doc.put("rpid", rpid);
                    doc.put("video_id", aid);
                    doc.put("user_id", member.path("mid").asLong());
                    doc.put("user_name", member.path("uname").asText());
                    doc.put("content", message);
                    doc.put("like", r.path("like").asInt());
                    doc.put("ctime", r.path("ctime").asLong());
                    doc.put("rcount", r.path("rcount").asInt());
                    doc.put("ts", System.currentTimeMillis());

                    // 发到 Kafka
                    KafkaUtil.send(Config.TOPIC_COMMENT, String.valueOf(rpid), doc.toString());
                    sentCount++;

                } catch (Exception e) {
                    System.err.println("[COMMENT][ERROR] 解析异常: " + e.getMessage());
                }
            }

            System.out.println("[COMMENT] aid=" + aid + " 第 " + page + " 页完成，"
                    + replies.size() + " 条");

            // 页间延迟
            HttpUtil.randomSleep();
        }

        KafkaUtil.flush();
        System.out.println("[COMMENT] aid=" + aid + " 共发送 " + sentCount + " 条");
        return sentCount;
    }
}