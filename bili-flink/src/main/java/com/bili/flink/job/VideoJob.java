package com.bili.flink.job;

import com.bili.flink.model.Video;
import com.bili.flink.model.VideoParser;
import com.bili.flink.sink.VideoClickHouseSink;
import org.apache.flink.api.common.eventtime.WatermarkStrategy;
import org.apache.flink.api.common.serialization.SimpleStringSchema;
import org.apache.flink.connector.kafka.source.KafkaSource;
import org.apache.flink.connector.kafka.source.enumerator.initializer.OffsetsInitializer;
import org.apache.flink.streaming.api.datastream.DataStream;
import org.apache.flink.streaming.api.environment.StreamExecutionEnvironment;

public class VideoJob {
    public static void main(String[] args) throws Exception {
        System.out.println("===== Video Flink Job 启动 =====");

        StreamExecutionEnvironment env = StreamExecutionEnvironment.getExecutionEnvironment();
        env.setParallelism(1);
        env.enableCheckpointing(60000);

        KafkaSource<String> source = KafkaSource.<String>builder()
                .setBootstrapServers("192.168.152.166:9092")
                .setTopics("bili_video")
                .setGroupId("flink-video-group-" + System.currentTimeMillis())
                .setStartingOffsets(OffsetsInitializer.latest())
                .setValueOnlyDeserializer(new SimpleStringSchema())
                .build();

        DataStream<String> stream = env.fromSource(
                source, WatermarkStrategy.noWatermarks(), "kafka-video-source");

        DataStream<Video> videos = stream
                .map(new VideoParser())
                .filter(v -> v != null);

        videos.print("VIDEO");
        videos.addSink(new VideoClickHouseSink()).name("clickhouse-video-sink");

        env.execute("Bili Video Job");
    }
}