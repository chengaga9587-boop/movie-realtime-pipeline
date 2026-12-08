package com.bili.flink.job;

import com.bili.flink.model.Comment;
import com.bili.flink.model.CommentParser;
import com.bili.flink.sink.ClickHouseSink;
import org.apache.flink.api.common.eventtime.WatermarkStrategy;
import org.apache.flink.api.common.serialization.SimpleStringSchema;
import org.apache.flink.connector.kafka.source.KafkaSource;
import org.apache.flink.connector.kafka.source.enumerator.initializer.OffsetsInitializer;
import org.apache.flink.streaming.api.datastream.DataStream;
import org.apache.flink.streaming.api.environment.StreamExecutionEnvironment;

import java.util.Map;

/**
 * 评论流处理 Job
 *
 * 数据流：Kafka(bili_comment) → Flink → ClickHouse(dwd_comment)
 *
 * 处理步骤：
 *   1. KafkaSource 从 bili_comment 消费 JSON 字符串
 *   2. CommentParser 解析 JSON 为 Comment 对象
 *   3. Filter 过滤掉解析失败的脏数据
 *   4. ClickHouseSink 写入 ClickHouse 的 dwd_comment 表
 */
public class CommentJob {

    public static void main(String[] args) throws Exception {

        System.out.println("===== [1] Flink Job 启动 =====");

        // ============ 调试用：30 秒后打印所有线程栈 ============
        // 作用：如果 Job 卡住不提交，30 秒后 dump 线程栈，帮助定位问题
        // 生产环境可以去掉这段
        new Thread(() -> {
            try {
                Thread.sleep(30000);
                System.out.println("===== [DEBUG] 30 秒到，dump 线程 =====");
                for (Map.Entry<Thread, StackTraceElement[]> e : Thread.getAllStackTraces().entrySet()) {
                    Thread t = e.getKey();
                    if (t.getName().contains("flink") || t.getName().contains("kafka")
                            || t.getName().contains("pool") || t.getName().contains("main")) {
                        System.out.println("---- Thread: " + t.getName() + " state=" + t.getState());
                        for (StackTraceElement s : e.getValue()) {
                            System.out.println("      at " + s);
                        }
                    }
                }
            } catch (InterruptedException ignored) {
            }
        }, "debug-dump-thread").start();

        // ============ 创建 Flink 执行环境 ============
        StreamExecutionEnvironment env = StreamExecutionEnvironment.getExecutionEnvironment();

        // 并行度设为 1，单线程消费，避免多线程并发问题
        env.setParallelism(1);

        // 开启 checkpoint，每 60 秒一次，用于容错恢复
        // Flink 挂了重启后，从最近的 checkpoint 恢复状态，保证数据不丢
        env.enableCheckpointing(60000);

        System.out.println("===== [2] 创建 Kafka Source =====");

        // ============ 创建 Kafka Source ============
        // 从 Kafka 的 bili_comment Topic 消费数据
        KafkaSource<String> source = KafkaSource.<String>builder()
                // Kafka 集群地址
                .setBootstrapServers("192.168.152.166:9092")
                // 消费的 Topic 名（对应 ODS 层）
                .setTopics("bili_comment")
                // 消费组 ID，加时间戳保证每次都是新消费组，从最新位置开始消费
                .setGroupId("flink-comment-group-" + System.currentTimeMillis())
                // 从最新位置开始消费（latest），也可以用 earliest 从最早开始
                .setStartingOffsets(OffsetsInitializer.latest())
                // 反序列化方式：把 Kafka 消息当字符串处理
                .setValueOnlyDeserializer(new SimpleStringSchema())
                .build();

        // ============ 从 Kafka Source 创建数据流 ============
        // WatermarkStrategy.noWatermarks()：不使用水位线（本 Job 不需要事件时间窗口）
        // "kafka-source"：算子的名字，在 Flink Web UI 上显示
        DataStream<String> stream = env.fromSource(
                source,
                WatermarkStrategy.noWatermarks(),
                "kafka-source"
        );

        System.out.println("===== [3] 开始消费 =====");

        // ============ 数据转换：JSON → Java 对象 ============
        // map(new CommentParser())：把 JSON 字符串解析成 Comment 对象
        // filter(c -> c != null)：过滤掉解析失败的数据（返回 null 的）
        DataStream<Comment> comments = stream
                .map(new CommentParser())
                .filter(c -> c != null);

        // ============ 调试用：打印到控制台 ============
        // 每来一条数据打印一次，方便调试，生产环境可以去掉
        comments.print("COMMENT");

        // ============ 写入 ClickHouse ============
        // ClickHouseSink：自定义 Sink，内部用 JDBC 连接 ClickHouse
        // 每来一条数据执行一次 INSERT，写入 dwd_comment 表
        // "clickhouse-sink"：算子名字，Flink Web UI 上显示
        comments.addSink(new ClickHouseSink()).name("clickhouse-sink");

        System.out.println("===== [4] 提交 Job =====");

        // ============ 提交并执行 Job ============
        // env.execute() 是阻塞调用，Job 会一直运行直到被取消或失败
        try {
            env.execute("Bili Comment Job");
            System.out.println("===== [5] Job 正常退出 =====");
        } catch (Throwable e) {
            System.err.println("===== [ERROR] Job 执行异常 =====");
            e.printStackTrace();
            throw e;
        }
    }
}