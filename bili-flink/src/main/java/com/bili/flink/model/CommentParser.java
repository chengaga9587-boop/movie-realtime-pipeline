package com.bili.flink.model;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.flink.api.common.functions.MapFunction;

/**
 * 把 Kafka 里的 JSON 字符串转成 Comment 对象
 */
public class CommentParser implements MapFunction<String, Comment> {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    @Override
    public Comment map(String json) throws Exception {
        try {
            JsonNode node = MAPPER.readTree(json);

            Comment c = new Comment();
            c.rpid = node.path("rpid").asLong();
            c.videoId = node.path("video_id").asLong();
            c.userId = node.path("user_id").asLong();
            c.userName = node.path("user_name").asText();
            c.content = node.path("content").asText();
            c.likeCount = node.path("like").asInt();
            c.ctime = node.path("ctime").asLong();
            c.rcount = node.path("rcount").asInt();
            c.ts = node.path("ts").asLong();

            return c;
        } catch (Exception e) {
            System.err.println("[PARSER][ERROR] 解析失败: " + json);
            return null;
        }
    }
}