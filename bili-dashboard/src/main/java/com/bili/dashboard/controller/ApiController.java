package com.bili.dashboard.controller;

import com.bili.dashboard.config.ClickHouseUtil;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.*;

@RestController
@RequestMapping("/api")
public class ApiController {

    @GetMapping("/overview")
    public Map<String, Object> overview() {
        Map<String, Object> r = new HashMap<>();
        r.put("commentCount", getCount("dwd_comment"));
        r.put("movieCount", getCount("dwd_tmdb_movie"));
        r.put("userCount", getCount("dim_user"));
        r.put("videoCount", getCount("dim_video"));
        return r;
    }

    private Object getCount(String table) {
        List<Map<String, Object>> r = ClickHouseUtil.query("SELECT count() AS c FROM bili." + table);
        return r.isEmpty() ? 0 : r.get(0).get("c");
    }

    @GetMapping("/comment/trend")
    public List<Map<String, Object>> commentTrend() {
        return ClickHouseUtil.query(
                "SELECT " +
                        "  toStartOfMinute(toDateTime(ctime)) AS t, " +
                        "  count() AS cnt " +
                        "FROM bili.dwd_comment " +
                        "WHERE ctime > toUnixTimestamp(now() - INTERVAL 1 HOUR) " +
                        "GROUP BY t ORDER BY t"
        );
    }

    @GetMapping("/comment/hour")
    public List<Map<String, Object>> commentByHour() {
        return ClickHouseUtil.query(
                "SELECT toHour(toDateTime(ctime)) AS h, count() AS cnt " +
                        "FROM bili.dwd_comment GROUP BY h ORDER BY h"
        );
    }

    @GetMapping("/comment/top-like")
    public List<Map<String, Object>> topLike() {
        return ClickHouseUtil.query(
                "SELECT user_name, content, like_count FROM bili.dwd_comment " +
                        "ORDER BY like_count DESC LIMIT 20"
        );
    }

    @GetMapping("/video/top")
    public List<Map<String, Object>> topVideos() {
        return ClickHouseUtil.query(
                "SELECT " +
                        "  toString(c.video_id) AS video, " +
                        "  any(v.title) AS title, " +
                        "  count() AS cnt " +
                        "FROM bili.dwd_comment c " +
                        "LEFT JOIN bili.dwd_video v ON c.video_id = v.video_id " +
                        "GROUP BY c.video_id " +
                        "ORDER BY cnt DESC LIMIT 10"
        );
    }

    // ★ 修改：加 FINAL，去掉 WHERE update_time 条件
    @GetMapping("/movie/hot")
    public List<Map<String, Object>> hotMovies() {
        return ClickHouseUtil.query(
                "SELECT title, release_date, vote_average, popularity " +
                        "FROM bili.mv_movie_hot_rank FINAL " +
                        "ORDER BY popularity DESC LIMIT 20"
        );
    }

    @GetMapping("/movie/rating")
    public List<Map<String, Object>> ratingDist() {
        return ClickHouseUtil.query(
                "SELECT multiIf(" +
                        " vote_average >= 8, '8-10'," +
                        " vote_average >= 6, '6-8'," +
                        " vote_average >= 4, '4-6', '0-4') AS range, count() AS cnt " +
                        "FROM bili.dwd_tmdb_movie GROUP BY range ORDER BY range"
        );

    }

    @GetMapping("/movie/year")
    public List<Map<String, Object>> movieYear() {
        return ClickHouseUtil.query(
                "SELECT substring(release_date, 1, 4) AS year, count() AS cnt " +
                        "FROM bili.dwd_tmdb_movie WHERE release_date != '' " +
                        "GROUP BY year ORDER BY year DESC LIMIT 20"
        );
    }

    @GetMapping("/user/active")
    public List<Map<String, Object>> activeUsers() {
        return ClickHouseUtil.query(
                "SELECT user_name, count() AS cnt FROM bili.dwd_comment " +
                        "GROUP BY user_name ORDER BY cnt DESC LIMIT 15"
        );
    }

    @GetMapping("/user/comments")
    public List<Map<String, Object>> userComments() {
        return ClickHouseUtil.query(
                "SELECT user_name, comment_cnt FROM bili.ads_user_active_rank " +
                        "ORDER BY comment_cnt DESC LIMIT 20"
        );
    }

    // ★ 修改：加 FINAL，去掉 WHERE update_time 条件
    @GetMapping("/movie/list")
    public List<Map<String, Object>> movieList() {
        return ClickHouseUtil.query(
                "SELECT tmdb_id, title, vote_average, popularity " +
                        "FROM bili.mv_movie_hot_rank FINAL " +
                        "ORDER BY popularity DESC LIMIT 50"
        );
    }

    // ★ 修改：加 FINAL
    @GetMapping("/movie/detail")
    public List<Map<String, Object>> movieDetail(
            @RequestParam("title") String title) {
        return ClickHouseUtil.query(
                "SELECT title, release_date, vote_average, vote_count, popularity " +
                        "FROM bili.mv_movie_hot_rank FINAL " +
                        "WHERE title = '" + title.replace("'", "''") + "' LIMIT 1"
        );
    }

    @GetMapping("/comment/recent")
    public List<Map<String, Object>> recentComments() {
        return ClickHouseUtil.query(
                "SELECT user_name, content, like_count, video_id, ctime " +
                        "FROM bili.dwd_comment " +
                        "ORDER BY ctime DESC " +
                        "LIMIT 100"
        );
    }
}