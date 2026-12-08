// ==================== 评论舆情页 ====================
let trendChart, hourChart, commentVideoChart;

let commentPool = [];
let commentIndex = 0;
let commentTimer = null;

function initCommentCharts() {
    trendChart = echarts.init($("#trendChart"));
    hourChart = echarts.init($("#hourChart"));
    commentVideoChart = echarts.init($("#videoChart"));
}

async function loadTrend() {
    const d = await safeRequest("/comment/trend", []);
    trendChart.setOption({
        animationDuration: 800,
        tooltip: commonTooltip(),
        grid: { left: 45, right: 20, top: 25, bottom: 35 },
        xAxis: {
            type: "category", boundaryGap: false,
            data: d.map(x => x.t),
            axisLabel: { color: "#94a3b8" }
        },
        yAxis: { type: "value", axisLabel: { color: "#94a3b8" } },
        series: [{
            type: "line", smooth: true,
            data: d.map(x => Number(x.cnt) || 0),
            lineStyle: { width: 3, color: "#7c3aed" },
            itemStyle: { color: "#7c3aed" },
            areaStyle: {
                color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
                    { offset: 0, color: "rgba(124,58,237,.4)" },
                    { offset: 1, color: "rgba(124,58,237,.02)" }
                ])
            },
            emphasis: { focus: "series" }
        }]
    });
}

async function loadHour() {
    const d = await safeRequest("/comment/hour", []);
    hourChart.setOption({
        animationDuration: 800,
        tooltip: { trigger: "axis" },
        grid: { left: 45, right: 20, top: 25, bottom: 35 },
        xAxis: {
            type: "category",
            data: d.map(x => `${x.h}:00`),
            axisLabel: { color: "#94a3b8" }
        },
        yAxis: { type: "value", axisLabel: { color: "#94a3b8" } },
        series: [{
            type: "bar",
            data: d.map(x => Number(x.cnt) || 0),
            barMaxWidth: 18,
            itemStyle: {
                borderRadius: [5, 5, 0, 0],
                color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
                    { offset: 0, color: "#3b82f6" },
                    { offset: 1, color: "rgba(59,130,246,.2)" }
                ])
            },
            emphasis: { focus: "series" }
        }]
    });
}

async function loadCommentVideos() {
    const d = (await safeRequest("/video/top", [])).slice(0, 10);
    commentVideoChart.setOption({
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
        grid: { left: 140, right: 25, top: 15, bottom: 20 },
        xAxis: { type: "value", axisLabel: { color: "#94a3b8" } },
        yAxis: {
            type: "category",
            inverse: true,
            data: d.map(x => x.title || x.video),
            axisLabel: { color: "#c9d1d9", width: 130, overflow: "truncate" }
        },
        series: [{
            type: "bar",
            data: d.map(x => Number(x.cnt) || 0),
            barWidth: 13,
            itemStyle: {
                borderRadius: [0, 8, 8, 0],
                color: new echarts.graphic.LinearGradient(0, 0, 1, 0, [
                    { offset: 0, color: "#7c3aed" },
                    { offset: 1, color: "#f59e0b" }
                ])
            },
            emphasis: { focus: "series" }
        }]
    });
}

function esc(v) {
    return String(v)
        .replaceAll("&", "&amp;")
        .replaceAll("<", "&lt;")
        .replaceAll(">", "&gt;")
        .replaceAll('"', "&quot;")
        .replaceAll("'", "&#039;");
}

async function loadTopLikes() {
    const d = await safeRequest("/comment/top-like", []);

    // 填高赞表
    const b = $("#likeTable");
    b.innerHTML = "";
    d.slice(0, 20).forEach(x => {
        const tr = document.createElement("tr");
        tr.innerHTML = `
            <td>${esc(x.user_name || "匿名用户")}</td>
            <td>${esc(x.content || "")}</td>
            <td><span class="rating-value">${Number(x.like_count || 0).toLocaleString()}</span></td>
        `;
        b.appendChild(tr);
    });

    // ★ 每次都用最新数据刷新评论池
    if (d && d.length > 0) {
        commentPool = d;

        // 只启动一次定时器
        if (!commentTimer) {
            initCommentStream(d);
        }
    }
}

function initCommentStream(d) {
    if (!d || d.length === 0) return;

    commentPool = d;
    commentIndex = 0;

    const c = $("#commentStream");
    if (!c) return;

    c.innerHTML = "";
    const initCount = Math.min(6, d.length);
    for (let i = 0; i < initCount; i++) {
        c.insertAdjacentHTML("beforeend", commentItemHtml(d[i]));
    }
    commentIndex = initCount;

    if (commentTimer) clearInterval(commentTimer);
    commentTimer = setInterval(pushComment, 2000);
}

function pushComment() {
    const c = $("#commentStream");
    if (!c || commentPool.length === 0) return;

    const item = commentPool[commentIndex % commentPool.length];
    commentIndex++;

    const div = document.createElement("div");
    div.className = "comment-item";
    div.innerHTML = commentItemHtml(item);
    div.style.opacity = "0";
    div.style.transform = "translateY(-10px)";

    c.insertBefore(div, c.firstChild);

    requestAnimationFrame(() => {
        div.style.transition = "all 0.4s ease";
        div.style.opacity = "1";
        div.style.transform = "translateY(0)";
    });

    while (c.children.length > 6) {
        c.removeChild(c.lastChild);
    }
}

function commentItemHtml(x) {
    const content = x.content || "";
    const shortContent = content.length > 80 ? content.substring(0, 80) + "..." : content;
    return `
        <span class="comment-user">${esc(x.user_name || "匿名用户")}</span>
        <span> 评论了 </span>
        <span class="comment-movie">热门视频</span>
        <span class="comment-content">${esc(shortContent)}</span>
    `;
}

async function loadAllComments() {
    await Promise.all([
        loadTrend(),
        loadHour(),
        loadCommentVideos(),
        loadTopLikes()
    ]);
    updateTime();
}

window.addEventListener("resize", () =>
    [trendChart, hourChart, commentVideoChart].forEach(c => c && c.resize())
);

document.addEventListener("DOMContentLoaded", async () => {
    showLoading();
    initCommentCharts();
    await loadAllComments();
    hideLoading();
    startAutoRefresh(loadAllComments);
});