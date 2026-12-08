# 电影实时流数据可视化大屏

## 1. 项目说明

技术栈：

- 原生 HTML
- CSS
- JavaScript
- ECharts 5.4.3
- 后端 REST API
- 每 5 秒自动刷新

页面：

- index.html：首页总览
- movie.html：电影分析
- comment.html：评论舆情
- type.html：类型对比

## 2. 后端地址

默认：

- HTTP 页面访问：`/api`
- 直接双击 HTML：`http://localhost:8080/api`

如果你的后端不是 8080 端口，请修改：

`src/main/resources/static/js/common.js`

中的：

```javascript
const DEFAULT_LOCAL_API = "http://localhost:8080/api";
```

例如后端是 192.168.13.122:8080：

```javascript
const DEFAULT_LOCAL_API = "http://192.168.13.122:8080/api";
```

## 3. 推荐启动方式

最推荐：

1. 启动 Spring Boot 后端
2. 确认 `/api/overview` 等接口可以访问
3. 将 bili-dashboard 文件夹放到后端静态资源目录，或者使用一个简单 HTTP 静态服务器
4. 浏览器打开 index.html

如果后端本身已经配置了静态资源，可以直接访问：

`http://服务器地址:端口/index.html`

## 4. API

已接入：

GET /api/overview

GET /api/movie/hot

GET /api/movie/rating

GET /api/movie/year

GET /api/comment/trend

GET /api/comment/hour

GET /api/comment/top-like

GET /api/video/top

GET /api/user/active

GET /api/user/comments

## 5. 类型页面

题目提供的 API 列表没有类型接口。

type.js 会优先尝试：

/api/type/distribution

/api/type/rating

如果接口不存在，会自动使用演示数据，因此页面仍能正常显示。

后续提供真实类型接口后，可直接替换 getTypeData()。

## 6. 注意

浏览器直接双击 HTML 时，fetch 调用后端可能受到 CORS 限制。

如果出现：

- Failed to fetch
- CORS policy
- Access-Control-Allow-Origin

请使用 HTTP 方式访问前端，或者让 Spring Boot 后端配置 CORS。

## 7. ECharts CDN

项目使用：

https://cdn.jsdelivr.net/npm/echarts@5.4.3/dist/echarts.min.js

因此首次打开需要能够访问 jsDelivr。
