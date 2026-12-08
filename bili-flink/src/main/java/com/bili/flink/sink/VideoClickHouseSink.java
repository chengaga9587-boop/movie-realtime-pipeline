package com.bili.flink.sink;

import com.bili.flink.model.Video;
import org.apache.flink.configuration.Configuration;
import org.apache.flink.streaming.api.functions.sink.RichSinkFunction;

import java.sql.*;
import java.text.SimpleDateFormat;

public class VideoClickHouseSink extends RichSinkFunction<Video> {

    private Connection conn;
    private PreparedStatement ps;

    private static final String URL = "jdbc:ch://192.168.152.166:8123/bili?compress=0";
    private static final String USER = "default";
    private static final String PASSWORD = "";

    @Override
    public void open(Configuration parameters) throws Exception {
        super.open(parameters);
        Class.forName("com.clickhouse.jdbc.ClickHouseDriver");
        conn = DriverManager.getConnection(URL, USER, PASSWORD);
        conn.setAutoCommit(false);

        String sql = "INSERT INTO dwd_video " +
                "(video_id, bvid, title, up_name, up_mid, pubdate, ts, dt) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        ps = conn.prepareStatement(sql);
    }

    @Override
    public void invoke(Video v, Context context) throws Exception {
        if (v == null) return;

        ps.setLong(1, v.videoId);
        ps.setString(2, v.bvid);
        ps.setString(3, v.title);
        ps.setString(4, v.upName);
        ps.setLong(5, v.upMid);
        ps.setLong(6, v.pubdate);
        ps.setLong(7, v.ts);

        String today = new SimpleDateFormat("yyyy-MM-dd").format(new java.util.Date());
        ps.setDate(8, Date.valueOf(today));

        ps.addBatch();

        // ★ 每条立刻写（数据量小，不怕）
        ps.executeBatch();
        conn.commit();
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