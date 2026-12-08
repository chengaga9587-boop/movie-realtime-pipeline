-- ============================================================
-- 应用层（ADS）数据刷新脚本
--
-- 说明：mv_movie_hot_rank 和 ads_user_active_rank 是给大屏直接读的汇总表，
-- 不参与实时流写入，需要用下面的语句定期刷新（或采集一批数据后手动跑一次）。
--
-- 手动执行：
--   docker exec -i bili-clickhouse clickhouse-client --multiquery < sql/02_ads_refresh.sql
--
-- 想看大屏有数据，先跑爬虫 + Flink 作业，等 dwd 层有数据后再执行本脚本。
-- ============================================================

-- 热门电影榜：从明细层按 tmdb_id 去重，取最新一次采集的字段
INSERT INTO bili.mv_movie_hot_rank
SELECT
    tmdb_id,
    argMax(title, ts)        AS title,
    argMax(release_date, ts) AS release_date,
    argMax(vote_average, ts) AS vote_average,
    argMax(vote_count, ts)   AS vote_count,
    argMax(popularity, ts)   AS popularity,
    max(ts)                  AS ts
FROM bili.dwd_tmdb_movie
GROUP BY tmdb_id;

-- 活跃用户排行：按用户名统计评论条数
INSERT INTO bili.ads_user_active_rank
SELECT
    user_name,
    count()                  AS comment_cnt,
    toUnixTimestamp(now())   AS ts
FROM bili.dwd_comment
GROUP BY user_name;
