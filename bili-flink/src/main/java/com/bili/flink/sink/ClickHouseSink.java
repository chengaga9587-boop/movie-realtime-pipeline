package com.bili.flink.sink;

import com.bili.flink.model.Comment;
import org.apache.flink.configuration.Configuration;
import org.apache.flink.streaming.api.functions.sink.RichSinkFunction;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.Date;
import java.text.SimpleDateFormat;

/**
 * ClickHouse Sink：把 Comment 写入 ClickHouse 的 dwd_comment 表
 *
 * 工作流程：
 *   1. open() 时建立 JDBC 连接，预编译 INSERT 语句
 *   2. invoke() 时每来一条 Comment，设置参数、加入批次
 *   3. 每攒够 100 条，批量执行一次 INSERT，提交事务
 *   4. close() 时把剩余未提交的批次写入，关闭连接
 *
 * 为什么用批量写入：
 *   单条 INSERT 频繁提交很慢，批量写入可以大幅提升吞吐量
 *   缺点是有少量延迟（等攒够 100 条才写），但本场景可接受
 */
public class ClickHouseSink extends RichSinkFunction<Comment> {

    // ============ JDBC 连接和预编译语句 ============
    private Connection conn;
    private PreparedStatement ps;

    // ============ ClickHouse 连接信息 ============
    // URL 格式：jdbc:ch://主机:端口/数据库?参数
    // 8123 是 HTTP 端口，compress=0 表示不压缩（本地传输不压缩更快）
    private static final String URL =
            "jdbc:ch://192.168.152.166:8123/bili?compress=0";
    // ClickHouse 默认用户
    private static final String USER = "default";
    // 默认用户密码为空
    private static final String PASSWORD = "";

    // ============ 批量计数器 ============
    // 记录当前批次攒了多少条，每 100 条提交一次
    private int batchCount = 1;

    /**
     * open()：Sink 初始化时调用一次
     * 作用：加载驱动、建立连接、预编译 INSERT 语句
     */
    @Override
    public void open(Configuration parameters) throws Exception {
        super.open(parameters);

        // 加载 ClickHouse JDBC 驱动
        // 注意：pom.xml 里 clickhouse-jdbc 依赖加了 provided，运行时从 Flink lib 加载
        Class.forName("com.clickhouse.jdbc.ClickHouseDriver");

        // 建立 JDBC 连接
        conn = DriverManager.getConnection(URL, USER, PASSWORD);

        // 关闭自动提交，改为手动 commit，配合批量写入
        conn.setAutoCommit(false);

        // 预编译 INSERT 语句，对应 dwd_comment 表的 10 个字段
        String sql = "INSERT INTO dwd_comment " +
                "(rpid, video_id, user_id, user_name, content, like_count, ctime, rcount, ts, dt) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        ps = conn.prepareStatement(sql);
    }

    /**
     * invoke()：每来一条数据调用一次
     * 作用：把 Comment 对象的字段设置到 PreparedStatement，加入批次
     */
    @Override
    public void invoke(Comment c, Context context) throws Exception {

        // 空数据跳过
        if (c == null) return;

        // 设置 PreparedStatement 的 10 个参数，对应 SQL 里的 10 个问号
        ps.setLong(1, c.rpid);          // 评论 ID
        ps.setLong(2, c.videoId);       // 视频 ID
        ps.setLong(3, c.userId);        // 用户 ID
        ps.setString(4, c.userName);    // 用户名
        ps.setString(5, c.content);     // 评论内容
        ps.setInt(6, c.likeCount);      // 点赞数
        ps.setLong(7, c.ctime);         // 评论时间（秒级时间戳）
        ps.setInt(8, c.rcount);         // 回复数
        ps.setLong(9, c.ts);            // 采集时间（毫秒级时间戳）

        // dt 用当天日期，用于 ClickHouse 分区
        String today = new SimpleDateFormat("yyyy-MM-dd").format(new java.util.Date());
        ps.setDate(10, Date.valueOf(today));

        // 加入批次，不立即执行
        ps.addBatch();

        // 每攒够 100 条，批量执行一次 INSERT，提交事务
        // batchCount++ % 100 == 0：batchCount 是 100 的整数倍时触发
        if (batchCount++ % 100 == 0) {
            ps.executeBatch();      // 批量执行
            conn.commit();          // 提交事务
            System.out.println("[SINK] 批量写入 " + batchCount + " 条");
        }
    }

    /**
     * close()：Sink 关闭时调用一次
     * 作用：把剩余未提交的批次写入，关闭连接和语句
     */
    @Override
    public void close() throws Exception {

        // 把最后一批不足 100 条的数据写入
        if (ps != null) {
            ps.executeBatch();
            conn.commit();
            ps.close();
        }

        // 关闭 JDBC 连接
        if (conn != null) {
            conn.close();
        }

        super.close();
    }
}