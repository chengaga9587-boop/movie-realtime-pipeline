package com.bili;

import com.bili.discover.Discover;
import com.bili.spider.CommentSpider;
import com.bili.util.KafkaUtil;

import java.util.List;
import java.util.Map;

public class Main {

    private static final long INTERVAL_MS = 5 * 60 * 1000;   // 5 分钟
    private static final int VIDEO_LIMIT = 20;
    private static final int MAX_PAGE = 3;

    public static void main(String[] args) {

        System.out.println("===== B站爬虫常驻启动 =====");

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            System.out.println("正在关闭 B站爬虫...");
            KafkaUtil.close();
        }));

        int round = 0;

        while (!Thread.currentThread().isInterrupted()) {
            round++;
            System.out.println("\n========== 第 " + round + " 轮采集开始 ==========");

            try {
                List<Map<String, Object>> videos = Discover.discoverAll();
                System.out.println("发现 " + videos.size() + " 个视频");

                if (!videos.isEmpty()) {
                    int limit = Math.min(VIDEO_LIMIT, videos.size());
                    for (int i = 0; i < limit; i++) {
                        Map<String, Object> v = videos.get(i);
                        long aid = ((Number) v.get("aid")).longValue();
                        String title = String.valueOf(v.get("title"));

                        System.out.println("\n>>> [" + (i + 1) + "/" + limit + "] " + title);

                        try {
                            CommentSpider.crawl(aid, MAX_PAGE);
                        } catch (Exception e) {
                            System.err.println("爬取失败 aid=" + aid + ": " + e.getMessage());
                        }

                        Thread.sleep(2000);
                    }
                }

                KafkaUtil.flush();

                System.out.println("\n========== 第 " + round + " 轮结束，"
                        + (INTERVAL_MS / 1000) + " 秒后继续 ==========");
                Thread.sleep(INTERVAL_MS);

            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            } catch (Exception e) {
                System.err.println("本轮异常: " + e.getMessage());
                e.printStackTrace();
                try {
                    Thread.sleep(60 * 1000);
                } catch (InterruptedException ignored) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        }

        System.out.println("===== B站爬虫退出 =====");
    }
}