package com.bili.tmdb.spider;

import com.bili.tmdb.config.AppConfig;
import com.bili.tmdb.util.HttpUtil;
import com.bili.tmdb.util.KafkaProducerUtil;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;

public class TmdbMovieCrawler implements AutoCloseable {

    private static final Logger log = LoggerFactory.getLogger(TmdbMovieCrawler.class);

    private final AppConfig config;
    private final ObjectMapper mapper;
    private final HttpUtil http;
    private final KafkaProducerUtil kafkaProducer;

    private final List<String> sourceTypes = Arrays.asList(
            "now_playing",
            "popular"
    );

    public TmdbMovieCrawler(AppConfig config) {
        this.config = config;
        this.mapper = new ObjectMapper();
        this.http = new HttpUtil();
        this.kafkaProducer = new KafkaProducerUtil(
                config.getKafkaBootstrapServers(),
                config.getKafkaTopic(),
                config.getKafkaAcks(),
                config.getKafkaRetries(),
                config.getKafkaLingerMs(),
                config.getKafkaCompressionType()
        );
    }

    public void crawlOnce() {
        long start = System.currentTimeMillis();
        int total = 0;

        log.info("========== 开始新一轮 TMDB 电影采集 ==========");

        for (String sourceType : sourceTypes) {
            int count = crawlType(sourceType);
            total += count;
            log.info("类型 {} 本轮发送 {} 条", sourceType, count);
        }

        kafkaProducer.flush();

        long cost = System.currentTimeMillis() - start;
        log.info("========== 本轮采集完成：{} 条，耗时 {} ms ==========", total, cost);
    }

    private int crawlType(String sourceType) {
        int sent = 0;

        for (int page = 1; page <= config.getPages(); page++) {
            try {
                String url = buildUrl(sourceType, page);
                log.info("请求 source_type={}, page={}, url={}", sourceType, page, url);

                String json = getWithRetry(url);
                JsonNode root = mapper.readTree(json);
                JsonNode results = root.path("results");

                if (!results.isArray()) {
                    log.warn("source_type={}, page={} 没有 results 数组", sourceType, page);
                    continue;
                }

                int pageCount = 0;

                for (JsonNode movie : results) {
                    ObjectNode record = buildKafkaRecord(movie, sourceType);

                    String key = record.path("tmdb_id").asText();
                    String value = mapper.writeValueAsString(record);

                    kafkaProducer.send(key, value);

                    pageCount++;
                    sent++;
                }

                log.info("source_type={}, page={}，采集 {} 条", sourceType, page, pageCount);

                sleep(config.getRequestDelayMs());

            } catch (Exception e) {
                log.error("采集失败 source_type={}, page={}", sourceType, page, e);
            }
        }

        return sent;
    }

    private String buildUrl(String sourceType, int page) {
        StringBuilder url = new StringBuilder();
        url.append(config.getBaseUrl())
                .append("/movie/")
                .append(sourceType)
                .append("?api_key=")
                .append(config.getApiKey())
                .append("&language=")
                .append(config.getLanguage())
                .append("&page=")
                .append(page);

        if (config.getRegion() != null && !config.getRegion().isEmpty()) {
            url.append("&region=").append(config.getRegion());
        }

        return url.toString();
    }

    private ObjectNode buildKafkaRecord(JsonNode movie, String sourceType) {
        ObjectNode out = mapper.createObjectNode();

        out.put("tmdb_id", movie.path("id").asInt());
        out.put("title", movie.path("title").asText(""));
        out.put("original_title", movie.path("original_title").asText(""));
        out.put("overview", movie.path("overview").asText(""));
        out.put("release_date", movie.path("release_date").asText(""));
        out.put("vote_average", movie.path("vote_average").asDouble(0.0));
        out.put("vote_count", movie.path("vote_count").asInt(0));
        out.put("popularity", movie.path("popularity").asDouble(0.0));

        String posterPath = movie.path("poster_path").isNull()
                ? ""
                : movie.path("poster_path").asText("");
        out.put("poster_path", posterPath);
        out.put("poster_url",
                posterPath.isEmpty() ? "" : config.getImagePrefix() + posterPath);

        out.put("adult", movie.path("adult").asBoolean(false));
        out.put("original_language", movie.path("original_language").asText(""));
        out.put("source_type", sourceType);
        out.put("ts", System.currentTimeMillis());

        return out;
    }

    private String getWithRetry(String url) throws IOException {
        IOException last = null;

        for (int i = 1; i <= config.getRetryTimes(); i++) {
            try {
                return http.get(url);
            } catch (IOException e) {
                last = e;
                log.warn("HTTP 请求失败，第 {}/{} 次重试：{}",
                        i, config.getRetryTimes(), e.getMessage());

                if (i < config.getRetryTimes()) {
                    sleep(1000L * i);
                }
            }
        }

        throw last;
    }

    private void sleep(long millis) {
        if (millis <= 0) {
            return;
        }

        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    @Override
    public void close() {
        kafkaProducer.close();
        http.close();
    }
}
