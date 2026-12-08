package com.bili;

import com.bili.discover.Discover;

import java.util.List;
import java.util.Map;

public class TestDiscover {
    public static void main(String[] args) {
        List<Map<String, Object>> videos = Discover.discoverAll();

        System.out.println("\n===== 前 10 个视频 =====");
        int count = 0;
        for (Map<String, Object> v : videos) {
            System.out.println("BV: " + v.get("bvid")
                    + " | aid: " + v.get("aid")
                    + " | 来源: " + v.get("source")
                    + " | 标题: " + v.get("title"));
            count++;
            if (count >= 10) break;
        }
    }
}