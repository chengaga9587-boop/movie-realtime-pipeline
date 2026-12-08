# 电影 / B站 实时数据流水线

一套从数据采集到可视化大屏的完整实时数据管道：**爬虫采集 → Kafka 消息队列 → Flink 流处理 → ClickHouse 存储 → Spring Boot 接口 → ECharts 大屏**。

```
┌──────────────┐   ┌────────┐   ┌─────────────┐   ┌────────────┐   ┌──────────────┐
│  数据采集     │──▶│ Kafka  │──▶│    Flink    │──▶│ ClickHouse │──▶│  REST + 大屏 │
│ crawler/job  │   │  Topic │   │  流式作业    │   │   存储      │   │  dashboard   │
└──────────────┘   └────────┘   └─────────────┘   └────────────┘   └──────────────┘
```

## 目录结构

| 模块 | 说明 | 技术栈 |
| --- | --- | --- |
| `tmdb-crawler` | 采集 TMDB 电影数据（正在上映 / 热门），写入 Kafka | Java 8、Maven、OkHttp、Jackson、Kafka |
| `dianying` | 采集 B 站影视相关数据，写入 Kafka（`bili-movie-crawler`） | Java、Maven、Kafka |
| `bili-flink` | Flink 流处理作业，消费 Kafka 写入 ClickHouse | Flink、Kafka、ClickHouse |
| `bili-dashboard` | 数据可视化大屏，提供 REST 接口 + 前端页面 | Spring Boot、原生 HTML/CSS/JS、ECharts 5.4.3 |

## 各模块说明

### tmdb-crawler

采集 `now_playing`、`popular` 两类榜单，每类默认 5 页（每页约 20 条），逐条发送到 Kafka Topic `tmdb_movie`。

### dianying

采集 B 站影视榜单/搜索等数据，按类型分别推送至 Kafka Topic（`bili_video`、`bili_comment`、`bili_danmaku` 等）。

### bili-flink

包含 `VideoJob`、`CommentJob`、`TmdbJob` 等流式作业，负责反序列化 Kafka 消息、解析模型并 Sink 到 ClickHouse。

### bili-dashboard

大屏页面：`index.html`（总览）、`movie.html`（电影分析）、`comment.html`（评论舆情）、`type.html`（类型对比），每 5 秒自动刷新。

## 环境要求

- JDK 8+
- Maven 3.6+
- Kafka、ClickHouse、Flink（需自行部署，或本地 Docker 起）

## 本地配置

出于安全考虑，含密钥的配置文件不纳入版本控制。

**tmdb-crawler**：复制 `src/main/resources/application.properties.example` 为 `application.properties`，填入自己的 TMDB API Key（[免费申请](https://www.themoviedb.org/settings/api)）。

**dianying**：把 `src/main/resources/application.properties.example` 复制为同目录下的 `application.properties`，在 `bili.sessdata=` 后面填入自己的 SESSDATA 即可，不用改代码。

```properties
bili.sessdata=你的SESSDATA
```

也支持环境变量，优先级更高（适合 CI 或运行 jar 时外挂配置）。代码里的读取顺序是：

1. 环境变量 `BILI_SESSDATA`
2. JVM 参数 `-Dbili.sessdata=xxx`
3. 工作目录下的 `application.properties`
4. classpath 下的 `application.properties`

```bash
# Windows PowerShell
$env:BILI_SESSDATA="你的SESSDATA"
```

```bash
# macOS / Linux
export BILI_SESSDATA="你的SESSDATA"
```

获取方式：登录 bilibili.com → F12 → Application → Cookies → 复制 `SESSDATA` 的值（原样复制，不要做 URL 解码）。

未配置时程序不会报错，只会以游客身份请求，并在控制台打印一条提示——部分需要登录的接口会返回未登录。

## 构建与运行

```bash
# 编译全部模块
mvn clean package -DskipTests

# 运行采集程序
java -jar tmdb-crawler/target/tmdb-crawler.jar
java -jar dianying/target/bili-movie-crawler.jar

# 提交 Flink 作业
flink run bili-flink/target/bili-flink.jar

# 启动大屏服务
java -jar bili-dashboard/target/bili-dashboard.jar
```

浏览器访问 `http://localhost:8080`。

## 学习要点

- Kafka Producer 的批量、压缩与重试参数调优
- Flink 的 Source / 反序列化 / 自定义 Sink 链路
- ClickHouse 作为实时分析存储的建表与写入策略
- 前后端分离的大屏实现与定时轮询刷新
