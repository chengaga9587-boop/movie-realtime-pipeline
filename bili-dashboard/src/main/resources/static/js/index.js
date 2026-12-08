let ratingChart, commentTrendChart, videoChart, yearChart;

function initCharts() {
    ratingChart = echarts.init($("#ratingChart"));
    commentTrendChart = echarts.init($("#commentTrendChart"));
    videoChart = echarts.init($("#videoChart"));
    yearChart = echarts.init($("#yearChart"));
}

async function loadOverview() {
    const d = await safeRequest("/overview", {
        commentCount: 0, movieCount: 0, userCount: 0, videoCount: 0
    });
    animateNumber($("#commentCount"), d.commentCount);
    animateNumber($("#movieCount"), d.movieCount);
    animateNumber($("#userCount"), d.userCount);
    animateNumber($("#videoCount"), d.videoCount);
}

async function loadRating() {
    const d = await safeRequest("/movie/rating", []);
    ratingChart.setOption({
        animationDuration: 800,
        tooltip: { trigger: "item", formatter: "{b}<br/>数量：{c}<br/>占比：{d}%" },
        legend: { bottom: 0, textStyle: { color: "#94a3b8" } },
        series: [{
            type: "pie",
            radius: ["48%", "72%"],
            data: d.map(x => ({ name: x.range, value: Number(x.cnt) || 0 })),
            color: ECHARTS_COLORS,
            itemStyle: { borderColor: "#111633", borderWidth: 3 },
            label: { color: "#c9d1d9" },
            emphasis: { scale: true, scaleSize: 8 }
        }]
    });
}

async function loadCommentTrend() {
    const d = await safeRequest("/comment/hour", []);
    commentTrendChart.setOption({
        animationDuration: 800,
        tooltip: commonTooltip(),
        grid: { left: 45, right: 20, top: 25, bottom: 35 },
        xAxis: {
            type: "category", boundaryGap: false,
            data: d.map(x => `${x.h}:00`),
            axisLabel: { color: "#94a3b8" }
        },
        yAxis: {
            type: "value", axisLabel: { color: "#94a3b8" },
            splitLine: { lineStyle: { color: "rgba(148,163,184,.08)" } }
        },
        series: [{
            type: "line", smooth: true,
            data: d.map(x => Number(x.cnt) || 0),
            lineStyle: { width: 3, color: "#3b82f6" },
            itemStyle: { color: "#3b82f6" },
            areaStyle: {
                color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
                    { offset: 0, color: "rgba(59,130,246,.45)" },
                    { offset: 1, color: "rgba(59,130,246,.02)" }
                ])
            },
            emphasis: { focus: "series" }
        }]
    });
}

// ★ 改这里：优先显示 title
async function loadVideos() {
    const d = (await safeRequest("/video/top", [])).slice(0, 10);

    videoChart.setOption({
        animationDuration: 800,
        tooltip: {
            trigger: "axis",
            axisPointer: { type: "shadow" },
            formatter: function (params) {
                const p = params[0];
                const item = d[p.dataIndex];
                return `${item.title || item.video}<br/>评论数：${item.cnt}`;
            }
        },
        grid: { left: 130, right: 25, top: 15, bottom: 20 },
        xAxis: { type: "value", axisLabel: { color: "#94a3b8" } },
        yAxis: {
            type: "category",
            inverse: true,
            data: d.map(x => x.title || x.video),      // ★ 优先 title
            axisLabel: { color: "#c9d1d9", width: 120, overflow: "truncate" }
        },
        series: [{
            type: "bar",
            data: d.map(x => Number(x.cnt) || 0),
            barWidth: 14,
            itemStyle: {
                borderRadius: [0, 8, 8, 0],
                color: new echarts.graphic.LinearGradient(0, 0, 1, 0, [
                    { offset: 0, color: "#3b82f6" },
                    { offset: 1, color: "#7c3aed" }
                ])
            },
            emphasis: { focus: "series" }
        }]
    });
}

async function loadYears() {
    const d = await safeRequest("/movie/year", []);
    yearChart.setOption({
        animationDuration: 800,
        tooltip: { trigger: "axis" },
        grid: { left: 45, right: 20, top: 25, bottom: 35 },
        xAxis: {
            type: "category",
            data: d.map(x => String(x.year)),
            axisLabel: { color: "#94a3b8" }
        },
        yAxis: { type: "value", axisLabel: { color: "#94a3b8" } },
        series: [{
            type: "bar",
            data: d.map(x => Number(x.cnt) || 0),
            itemStyle: {
                borderRadius: [5, 5, 0, 0],
                color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
                    { offset: 0, color: "#f59e0b" },
                    { offset: 1, color: "rgba(245,158,11,.2)" }
                ])
            },
            emphasis: {
                itemStyle: { shadowBlur: 15, shadowColor: "rgba(245,158,11,.6)" }
            }
        }]
    });
}

async function loadTicker() {
    const c = await safeRequest("/comment/top-like", []);
    const m = await safeRequest("/movie/hot", []);

    const a = [];
    for (let i = 0; i < Math.min(8, c.length); i++) {
        a.push(`最新消息：${c[i].user_name || "匿名用户"} 用户评论了 ${m[i % Math.max(m.length, 1)]?.title || "热门电影"}`);
    }
    $("#tickerTrack").innerHTML = (a.length ? a : ["最新消息：电影实时数据正在持续接入..."])
        .map(x => `<span>${x}</span>`)
        .join("");
}

async function loadAllData() {
    await Promise.all([
        loadOverview(), loadRating(), loadCommentTrend(),
        loadVideos(), loadYears(), loadTicker()
    ]);
    updateTime();
}

window.addEventListener("resize", () =>
    [ratingChart, commentTrendChart, videoChart, yearChart].forEach(c => c && c.resize())
);

document.addEventListener("DOMContentLoaded", async () => {
    showLoading();
    initCharts();
    await loadAllData();
    hideLoading();
    startAutoRefresh(loadAllData);
});