package com.bili.tmdb;

import com.bili.tmdb.config.AppConfig;
import com.bili.tmdb.spider.TmdbMovieCrawler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class TmdbCrawlerApplication {

    private static final Logger log = LoggerFactory.getLogger(TmdbCrawlerApplication.class);

    // ============ 代理配置（按你的工具改端口） ============
    private static final String PROXY_HOST = "192.168.13.122";
    private static final String PROXY_PORT = "7899";   // ← 你的混合代理端口

    public static void main(String[] args) {

        // ============ 启动自检 ============
        System.out.println("============================================");
        System.out.println(">>> [1] TMDB 爬虫启动 <<<");
        System.out.println(">>> [2] 当前时间: " + new java.util.Date());
        System.out.println(">>> [3] JVM 内存: " +
                (Runtime.getRuntime().maxMemory() / 1024 / 1024) + " MB");

        // ============ 代理设置 ============
        System.out.println(">>> [4] 设置代理 " + PROXY_HOST + ":" + PROXY_PORT);
        System.setProperty("http.proxyHost", PROXY_HOST);
        System.setProperty("http.proxyPort", PROXY_PORT);

        System.setProperty("https.proxyHost", PROXY_HOST);
        System.setProperty("https.proxyPort", PROXY_PORT);

        System.out.println(">>> [5] 代理设置成功");
        System.out.println("============================================");

        // ============ 加载配置 ============
        System.out.println(">>> [6] 开始加载配置...");
        AppConfig config = AppConfig.load();
        System.out.println(">>> [7] 配置加载完成");
        System.out.println("      API Key: " +
                (config.getApiKey() != null && config.getApiKey().length() > 8
                        ? config.getApiKey().substring(0, 8) + "..." : "无效"));
        System.out.println("      Kafka: " + config.getKafkaBootstrapServers());
        System.out.println("      Topic: " + config.getKafkaTopic());
        System.out.println("      Pages: " + config.getPages());
        System.out.println("      Interval: " + config.getIntervalMs() + " ms");

        // ============ 日志输出（走 log4j2）============
        log.info("==============================================");
        log.info(" TMDB Movie Crawler");
        log.info(" TMDB: {}", config.getBaseUrl());
        log.info(" Kafka: {}", config.getKafkaBootstrapServers());
        log.info(" Topic: {}", config.getKafkaTopic());
        log.info(" Pages: {}", config.getPages());
        log.info(" Interval(ms): {}", config.getIntervalMs());
        log.info(" Proxy: {}:{}", PROXY_HOST, PROXY_PORT);
        log.info("==============================================");

        // ============ 检查 API Key ============
        if (config.getApiKey() == null || config.getApiKey().trim().isEmpty()
                || config.getApiKey().contains("这里填写")) {
            throw new IllegalStateException(
                    "请先修改 src/main/resources/application.properties 中的 tmdb.api-key");
        }

        // ============ 创建爬虫 ============
        System.out.println(">>> [8] 开始创建爬虫对象...");
        TmdbMovieCrawler crawler = new TmdbMovieCrawler(config);
        System.out.println(">>> [9] 爬虫对象创建成功");

        // ============ 单次模式 ============
        if (config.getIntervalMs() <= 0) {
            System.out.println(">>> [10] 单次模式，开始执行");
            crawler.crawlOnce();
            crawler.close();
            System.out.println(">>> [11] 单次执行完成");
            return;
        }

        // ============ 注册关闭钩子 ============
        System.out.println(">>> [10] 注册关闭钩子");
        Runtime.getRuntime().addShutdownHook(new Thread(new Runnable() {
            @Override
            public void run() {
                log.info("正在关闭 TMDB Crawler...");
                crawler.close();
            }
        }));

        System.out.println(">>> [11] 进入主循环");
        System.out.println("============================================");

        int round = 0;

        while (!Thread.currentThread().isInterrupted()) {
            round++;
            System.out.println("\n============================================");
            System.out.println(">>> 第 " + round + " 轮采集开始 <<<");
            System.out.println(">>> 时间: " + new java.util.Date());
            System.out.println("============================================");

            try {
                long t1 = System.currentTimeMillis();
                crawler.crawlOnce();
                long t2 = System.currentTimeMillis();

                System.out.println(">>> 第 " + round + " 轮耗时: " + (t2 - t1) + " ms");
                log.info("本轮采集结束，{} ms 后开始下一轮", config.getIntervalMs());

                Thread.sleep(config.getIntervalMs());

            } catch (InterruptedException e) {
                System.out.println(">>> 主循环被中断");
                Thread.currentThread().interrupt();
                break;
            } catch (Exception e) {
                System.err.println(">>> 本轮异常: " + e.getMessage());
                e.printStackTrace();
                log.error("本轮采集发生异常，下一轮继续执行", e);
                try {
                    Thread.sleep(config.getIntervalMs());
                } catch (InterruptedException interruptedException) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        }

        System.out.println(">>> TMDB 爬虫退出");
    }
}