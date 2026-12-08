package com.bili.tmdb.config;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

public class AppConfig {

    private final Properties properties;

    private AppConfig(Properties properties) {
        this.properties = properties;
    }

    public static AppConfig load() {
        Properties p = new Properties();

        try (InputStream in = AppConfig.class.getClassLoader()
                .getResourceAsStream("application.properties")) {
            if (in == null) {
                throw new IllegalStateException("找不到 application.properties");
            }
            p.load(in);
        } catch (IOException e) {
            throw new IllegalStateException("读取 application.properties 失败", e);
        }

        return new AppConfig(p);
    }

    public String getApiKey() {
        return get("tmdb.api-key", "");
    }

    public String getBaseUrl() {
        return get("tmdb.base-url", "https://api.themoviedb.org/3");
    }

    public String getImagePrefix() {
        return get("tmdb.image-prefix", "https://image.tmdb.org/t/p/w500");
    }

    public String getLanguage() {
        return get("tmdb.language", "zh-CN");
    }

    public String getRegion() {
        return get("tmdb.region", "");
    }

    public int getPages() {
        return getInt("crawler.pages", 5);
    }

    public long getIntervalMs() {
        return getLong("crawler.interval-ms", 0L);
    }

    public int getRetryTimes() {
        return getInt("crawler.retry-times", 3);
    }

    public long getRequestDelayMs() {
        return getLong("crawler.request-delay-ms", 300L);
    }

    public String getKafkaBootstrapServers() {
        return get("kafka.bootstrap-servers", "192.168.152.166:9092");
    }

    public String getKafkaTopic() {
        return get("kafka.topic", "tmdb_movie");
    }

    public String getKafkaAcks() {
        return get("kafka.acks", "all");
    }

    public int getKafkaRetries() {
        return getInt("kafka.retries", 3);
    }

    public int getKafkaLingerMs() {
        return getInt("kafka.linger-ms", 10);
    }

    public String getKafkaCompressionType() {
        return get("kafka.compression-type", "snappy");
    }

    private String get(String key, String defaultValue) {
        String value = properties.getProperty(key);
        return value == null ? defaultValue : value.trim();
    }

    private int getInt(String key, int defaultValue) {
        try {
            return Integer.parseInt(get(key, String.valueOf(defaultValue)));
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    private long getLong(String key, long defaultValue) {
        try {
            return Long.parseLong(get(key, String.valueOf(defaultValue)));
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }
}
