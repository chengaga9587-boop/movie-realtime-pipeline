# tmdb-crawler

Java 8 + Maven + OkHttp + Jackson + Kafka 的 TMDB 电影数据采集程序。

## 1. 项目功能

采集：

- `now_playing`：正在上映
- `popular`：热门电影
- 每类默认 5 页
- 每页 TMDB API 返回约 20 条
- 每条数据发送到 Kafka Topic：`tmdb_movie`

Kafka JSON 字段：

```json
{
  "tmdb_id": 123,
  "title": "电影名称",
  "original_title": "Original Title",
  "overview": "简介",
  "release_date": "2026-01-01",
  "vote_average": 8.2,
  "vote_count": 1000,
  "popularity": 120.5,
  "poster_path": "/xxxxx.jpg",
  "poster_url": "https://image.tmdb.org/t/p/w500/xxxxx.jpg",
  "adult": false,
  "original_language": "en",
  "source_type": "popular",
  "ts": 1760000000000
}
```

## 2. 修改配置

打开：

```text
src/main/resources/application.properties
```

至少修改：

```properties
tmdb.api-key=你的TMDB_API_KEY
```

Kafka：

```properties
kafka.bootstrap-servers=192.168.152.166:9092
kafka.topic=tmdb_movie
```

当前配置默认每 10 分钟完整采集一次：

```properties
crawler.interval-ms=600000
```

如果只想运行一次：

```properties
crawler.interval-ms=0
```

## 3. TMDB API Key

TMDB v3 支持把 API Key 放在 `api_key` 查询参数中，也支持 Bearer Token。
本项目按照你的项目配置使用：

```text
?api_key=你的Key
```

## 4. IDEA 启动

1. IDEA -> 打开项目
2. 等 Maven 下载依赖
3. 打开：

```text
src/main/java/com/bili/tmdb/TmdbCrawlerApplication.java
```

4. 右键 `TmdbCrawlerApplication`
5. 点击“运行 TmdbCrawlerApplication.main()”

启动后可以看到：

```text
开始新一轮 TMDB 电影采集
请求 source_type=now_playing, page=1
...
请求 source_type=popular, page=5
本轮采集完成
```

## 5. Maven 打包

在项目根目录打开 CMD：

```bat
cd /d D:\huanjin\daima\tmdb-crawler
mvn clean package
```

成功后：

```text
target/tmdb-crawler-1.0.0-jar-with-dependencies.jar
```

运行：

```bat
java -jar target/tmdb-crawler-1.0.0-jar-with-dependencies.jar
```

## 6. Kafka 检查

确保 Kafka 地址：

```text
192.168.152.166:9092
```

从 Kafka 消费：

```bat
kafka-console-consumer.bat --bootstrap-server 192.168.152.166:9092 --topic tmdb_movie --from-beginning
```

Linux：

```bash
kafka-console-consumer.sh --bootstrap-server 192.168.152.166:9092 --topic tmdb_movie --from-beginning
```

如果 Topic 不存在，Kafka 根据 broker 配置可能自动创建；更推荐提前创建：

```bash
kafka-topics.sh --create \
  --bootstrap-server 192.168.152.166:9092 \
  --topic tmdb_movie \
  --partitions 3 \
  --replication-factor 1
```

## 7. 采集量

一轮理论请求：

```text
now_playing：5页 × 约20条 = 约100条
popular：     5页 × 约20条 = 约100条
--------------------------------
总计：        约200条
```

注意：`now_playing` 和 `popular` 可能包含相同电影，因此 Kafka 中允许同一个 `tmdb_id` 出现两次，
但 `source_type` 不同，可以用于后续实时流处理。

## 8. 后续实时数仓

Kafka 中的数据可以继续接：

```text
TMDB API
   ↓
Java Crawler
   ↓
Kafka: tmdb_movie
   ↓
Flink / Kafka Streams
   ↓
实时清洗 / 聚合
   ↓
MySQL / ClickHouse / Doris
   ↓
ECharts 可视化大屏
```

## 9. 常见问题

### 401

检查：

```properties
tmdb.api-key=...
```

是否填写正确。

### Kafka 连接失败

先检查：

```text
192.168.152.166:9092
```

是否能从运行 Java 程序的电脑访问。

Windows 可测试：

```powershell
Test-NetConnection 192.168.152.166 -Port 9092
```

如果 `TcpTestSucceeded : False`，优先检查 Kafka `advertised.listeners`、虚拟机网络和防火墙。

### Kafka 能连接但发送失败

重点检查 Kafka Broker 的：

```properties
advertised.listeners
```

不能只保证 Java 客户端能连到 bootstrap 地址；Kafka 返回给客户端的 broker 地址也必须能被你的电脑访问。

### 中文电影名

当前：

```properties
tmdb.language=zh-CN
```

如果某些字段仍然没有中文，这是 TMDB 数据本身没有对应翻译，不代表程序解析失败。
