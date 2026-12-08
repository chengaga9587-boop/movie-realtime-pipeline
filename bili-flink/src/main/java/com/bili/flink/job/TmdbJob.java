package com.bili.flink.job;

import com.bili.flink.model.TmdbMovie;
import com.bili.flink.model.TmdbMovieParser;
import com.bili.flink.sink.TmdbClickHouseSink;
import org.apache.flink.api.common.eventtime.WatermarkStrategy;
import org.apache.flink.api.common.serialization.SimpleStringSchema;
import org.apache.flink.connector.kafka.source.KafkaSource;
import org.apache.flink.connector.kafka.source.enumerator.initializer.OffsetsInitializer;
import org.apache.flink.streaming.api.datastream.DataStream;
import org.apache.flink.streaming.api.environment.StreamExecutionEnvironment;

public class TmdbJob {
    public static void main(String[] args) throws Exception {
        System.out.println("===== TMDB Flink Job 启动 =====");

        StreamExecutionEnvironment env = StreamExecutionEnvironment.getExecutionEnvironment();
        env.setParallelism(1);
        env.enableCheckpointing(60000);

        KafkaSource<String> source = KafkaSource.<String>builder()
                .setBootstrapServers("192.168.152.166:9092")
                .setTopics("tmdb_movie")
                .setGroupId("flink-tmdb-group-" + System.currentTimeMillis())
                .setStartingOffsets(OffsetsInitializer.earliest())
                .setValueOnlyDeserializer(new SimpleStringSchema())
                .build();

        DataStream<String> stream = env.fromSource(
                source,
                WatermarkStrategy.noWatermarks(),
                "kafka-tmdb-source"
        );

        DataStream<TmdbMovie> movies = stream
                .map(new TmdbMovieParser())
                .filter(m -> m != null);

        movies.print("TMDB");
        movies.addSink(new TmdbClickHouseSink()).name("clickhouse-tmdb-sink");

        env.execute("TMDB Movie Job");
    }
}