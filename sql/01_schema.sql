-- ============================================================
-- ClickHouse 建表脚本
-- 由 docker-compose 挂载到 /docker-entrypoint-initdb.d，
-- 容器首次启动、数据目录为空时自动执行一次。
-- 手动执行：docker exec -i bili-clickhouse clickhouse-client --multiquery < sql/01_schema.sql
-- ============================================================

CREATE DATABASE IF NOT EXISTS bili;

-- ------------------------------------------------------------
-- DWD 明细层：视频（对应 Flink VideoClickHouseSink）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS bili.dwd_video
(
    video_id UInt64,
    bvid     String,
    title    String,
    up_name  String,
    up_mid   UInt64,
    pubdate  Int64,
    ts       Int64,
    dt       Date
)
ENGINE = MergeTree
PARTITION BY toYYYYMM(dt)
ORDER BY (video_id);

-- ------------------------------------------------------------
-- DWD 明细层：评论（对应 Flink ClickHouseSink）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS bili.dwd_comment
(
    rpid       UInt64,
    video_id   UInt64,
    user_id    UInt64,
    user_name  String,
    content    String,
    like_count Int32,
    ctime      Int64,
    rcount     Int32,
    ts         Int64,
    dt         Date
)
ENGINE = MergeTree
PARTITION BY toYYYYMM(dt)
ORDER BY (dt, ctime);

-- ------------------------------------------------------------
-- DWD 明细层：TMDB 电影（对应 Flink TmdbClickHouseSink）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS bili.dwd_tmdb_movie
(
    tmdb_id           UInt64,
    title             String,
    original_title    String,
    overview          String,
    release_date      String,
    vote_average      Float64,
    vote_count        Int32,
    popularity        Float64,
    poster_path       String,
    adult             Int32,
    original_language String,
    source_type       String,
    ts                Int64,
    dt                Date
)
ENGINE = MergeTree
PARTITION BY toYYYYMM(dt)
ORDER BY (tmdb_id);

-- ------------------------------------------------------------
-- 应用层：热门电影榜（大屏 /movie/hot、/movie/list、/movie/detail 读取）
-- ReplacingMergeTree：同一个 tmdb_id 重复写入时，保留 ts 最大的那条
-- 查询时带 FINAL 关键字即可拿到去重后的结果
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS bili.mv_movie_hot_rank
(
    tmdb_id      UInt64,
    title        String,
    release_date String,
    vote_average Float64,
    vote_count   Int32,
    popularity   Float64,
    ts           Int64
)
ENGINE = ReplacingMergeTree(ts)
ORDER BY (tmdb_id);

-- ------------------------------------------------------------
-- 应用层：活跃用户排行（大屏 /user/comments 读取）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS bili.ads_user_active_rank
(
    user_name   String,
    comment_cnt UInt32,
    ts          Int64
)
ENGINE = ReplacingMergeTree(ts)
ORDER BY (user_name);
