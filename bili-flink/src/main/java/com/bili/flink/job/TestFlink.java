package com.bili.flink.job;

import org.apache.flink.streaming.api.environment.StreamExecutionEnvironment;

public class TestFlink {
    public static void main(String[] args) throws Exception {
        System.out.println("===== TestFlink 开始 =====");

        StreamExecutionEnvironment env = StreamExecutionEnvironment.getExecutionEnvironment();

        env.fromElements("hello", "flink", "world")
                .print("TEST");

        System.out.println("===== 准备 execute =====");
        env.execute("Test Flink");
        System.out.println("===== 执行完成 =====");
    }
}