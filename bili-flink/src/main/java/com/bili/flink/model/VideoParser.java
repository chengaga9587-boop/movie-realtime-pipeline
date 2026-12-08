package com.bili.flink.model;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.flink.api.common.functions.MapFunction;

public class VideoParser implements MapFunction<String, Video> {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    @Override
    public Video map(String json) throws Exception {
        try {
            JsonNode node = MAPPER.readTree(json);
            Video v = new Video();
            v.videoId = node.path("video_id").asLong();
            v.bvid = node.path("bvid").asText();
            v.title = node.path("title").asText();
            v.upName = node.path("up_name").asText();
            v.upMid = node.path("up_mid").asLong();
            v.pubdate = node.path("pubdate").asLong();
            v.ts = node.path("ts").asLong();
            return v;
        } catch (Exception e) {
            System.err.println("[VIDEO-PARSER][ERROR] " + e.getMessage());
            return null;
        }
    }
}