package com.bili.util;

import com.bili.config.Config;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.serialization.StringSerializer;

import java.util.Properties;

/**
 * Kafka 发送工具类
 * 单例 Producer，全项目共用
 */
public class KafkaUtil {

    private static KafkaProducer<String, String> producer;

    // 静态代码块，类加载时初始化 Producer
    static {
        Properties props = new Properties();
        // Kafka 地址
        props.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, Config.KAFKA_BOOTSTRAP);
        // key 序列化
        props.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName());
        // value 序列化
        props.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName());
        // 应答机制：all 最可靠
        props.put(ProducerConfig.ACKS_CONFIG, "all");
        // 重试次数
        props.put(ProducerConfig.RETRIES_CONFIG, 3);
        // 批量发送延迟
        props.put(ProducerConfig.LINGER_MS_CONFIG, 50);
        // 批量大小
        props.put(ProducerConfig.BATCH_SIZE_CONFIG, 16384);

        producer = new KafkaProducer<>(props);
    }

    /**
     * 发送消息
     *
     * @param topic Kafka topic
     * @param key   消息 key（用于分区，一般传唯一 ID）
     * @param value 消息内容（JSON 字符串）
     */
    public static void send(String topic, String key, String value) {
        try {
            ProducerRecord<String, String> record = new ProducerRecord<>(topic, key, value);
            producer.send(record, (metadata, exception) -> {
                if (exception != null) {
                    System.err.println("[KAFKA][ERROR] 发送失败: " + exception.getMessage());
                }
            });
        } catch (Exception e) {
            System.err.println("[KAFKA][ERROR] " + e.getMessage());
        }
    }

    /**
     * 强制刷新，把所有缓冲的消息发出去
     */
    public static void flush() {
        producer.flush();
    }

    /**
     * 关闭 Producer
     */
    public static void close() {
        if (producer != null) {
            producer.flush();
            producer.close();
        }
    }
}