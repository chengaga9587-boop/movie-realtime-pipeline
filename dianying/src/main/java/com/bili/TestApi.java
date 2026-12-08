package com.bili;

import com.bili.api.BiliApi;
import com.fasterxml.jackson.databind.JsonNode;

public class TestApi {
    public static void main(String[] args) {
        // 1. 视频详情
        JsonNode video = BiliApi.videoInfo("BV1GJ411x7h7");
        if (video != null) {
            System.out.println("code = " + video.path("code").asInt());
            System.out.println("title = " + video.path("data").path("title").asText());
            System.out.println("aid = " + video.path("data").path("aid").asLong());
        }

        // 2. 搜索
        JsonNode search = BiliApi.search("电影解说", 1);
        if (search != null) {
            System.out.println("search code = " + search.path("code").asInt());
            JsonNode results = search.path("data").path("result");
            System.out.println("结果条数 = " + results.size());
            if (results.size() > 0) {
                System.out.println("第一个: " + results.get(0).path("title").asText());
            }
        }
    }
}