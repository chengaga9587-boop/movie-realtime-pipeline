package com.bili.flink.sink;

import com.bili.flink.model.TmdbMovie;
import org.apache.flink.configuration.Configuration;
import org.apache.flink.streaming.api.functions.sink.RichSinkFunction;

import java.sql.Connection;
import java.sql.Date;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.text.SimpleDateFormat;

public class TmdbClickHouseSink extends RichSinkFunction<TmdbMovie> {

    private Connection conn;
    private PreparedStatement ps;
    private int batchCount = 1;

    private static final String URL = "jdbc:ch://192.168.152.166:8123/bili?compress=0";
    private static final String USER = "default";
    private static final String PASSWORD = "";

    @Override
    public void open(Configuration parameters) throws Exception {
        super.open(parameters);
        Class.forName("com.clickhouse.jdbc.ClickHouseDriver");
        conn = DriverManager.getConnection(URL, USER, PASSWORD);
        conn.setAutoCommit(false);

        String sql = "INSERT INTO dwd_tmdb_movie " +
                "(tmdb_id, title, original_title, overview, release_date, " +
                "vote_average, vote_count, popularity, poster_path, adult, " +
                "original_language, source_type, ts, dt) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        ps = conn.prepareStatement(sql);
    }

    @Override
    public void invoke(TmdbMovie m, Context context) throws Exception {
        if (m == null) return;

        ps.setLong(1, m.tmdbId);
        ps.setString(2, m.title);
        ps.setString(3, m.originalTitle);
        ps.setString(4, m.overview);
        ps.setString(5, m.releaseDate);
        ps.setDouble(6, m.voteAverage);
        ps.setInt(7, m.voteCount);
        ps.setDouble(8, m.popularity);
        ps.setString(9, m.posterPath);
        ps.setInt(10, m.adult);
        ps.setString(11, m.originalLanguage);
        ps.setString(12, m.sourceType);
        ps.setLong(13, m.ts);

        String today = new SimpleDateFormat("yyyy-MM-dd").format(new java.util.Date());
        ps.setDate(14, Date.valueOf(today));

        ps.addBatch();

        if (batchCount++ % 100 == 0) {
            ps.executeBatch();
            conn.commit();
            System.out.println("[TMDB-SINK] 批量写入 " + batchCount + " 条");
        }
    }

    @Override
    public void close() throws Exception {
        if (ps != null) {
            ps.executeBatch();
            conn.commit();
            ps.close();
        }
        if (conn != null) conn.close();
        super.close();
    }
}