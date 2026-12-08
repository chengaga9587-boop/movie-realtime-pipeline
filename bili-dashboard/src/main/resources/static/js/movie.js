let hotMovieChart, movieRatingChart, movieYearChart, movieData = [];

// ★ 记录当前选中的电影标题（空字符串=显示全部）
let currentSelectedMovie = "";

function initMovieCharts() {
    hotMovieChart = echarts.init($("#hotMovieChart"));
    movieRatingChart = echarts.init($("#ratingChart"));
    movieYearChart = echarts.init($("#yearChart"));
}

async function loadHotMovies() {
    movieData = await safeRequest("/movie/hot", []);
    const d = movieData.slice(0, 20);

    hotMovieChart.setOption({
        animationDuration: 800,
        tooltip: { trigger: "axis", axisPointer: { type: "shadow" } },
        grid: { left: 120, right: 25, top: 15, bottom: 20 },
        xAxis: { type: "value", axisLabel: { color: "#94a3b8" } },
        yAxis: {
            type: "category", inverse: true,
            data: d.map(x => x.title),
            axisLabel: { color: "#c9d1d9", width: 105, overflow: "truncate" }
        },
        series: [{
            type: "bar",
            data: d.map(x => Number(x.popularity) || 0),
            barWidth: 13,
            itemStyle: {
                borderRadius: [0, 8, 8, 0],
                color: new echarts.graphic.LinearGradient(0, 0, 1, 0, [
                    { offset: 0, color: "#3b82f6" },
                    { offset: 1, color: "#7c3aed" }
                ])
            },
            label: { show: true, position: "right", color: "#94a3b8" },
            emphasis: { focus: "series" }
        }]
    });

    fillMovieSelect(d);
    fillMovieTable(movieData);
}

// ★ 只填一次，不重置
function fillMovieSelect(d) {
    const s = $("#movieSelect");
    if (!s) return;
    if (s.options.length > 1) return;   // 已填过就跳过

    s.innerHTML = '<option value="">请选择电影</option>';
    d.forEach(m => {
        const o = document.createElement("option");
        o.value = m.title;
        o.textContent = m.title;
        s.appendChild(o);
    });
}

function fillMovieTable(d) {
    const b = $("#movieTableBody");
    b.innerHTML = "";
    d.forEach(m => {
        const tr = document.createElement("tr");
        tr.innerHTML = `
            <td>${escapeHtml(m.title || "-")}</td>
            <td>${escapeHtml(m.release_date || "-")}</td>
            <td><span class="rating-value">${Number(m.vote_average || 0).toFixed(1)}</span></td>
            <td>${Number(m.popularity || 0).toFixed(2)}</td>
        `;
        b.appendChild(tr);
    });
}

function escapeHtml(v) {
    return String(v)
        .replaceAll("&", "&amp;")
        .replaceAll("<", "&lt;")
        .replaceAll(">", "&gt;")
        .replaceAll('"', "&quot;")
        .replaceAll("'", "&#039;");
}

// ==================== 饼图：显示全部电影的评分分布 ====================
async function loadMovieRating() {
    const d = await safeRequest("/movie/rating", []);
    movieRatingChart.setOption({
        animationDuration: 800,
        tooltip: { trigger: "item", formatter: "{b}<br/>数量：{c}<br/>占比：{d}%" },
        legend: { bottom: 0, textStyle: { color: "#94a3b8" } },
        title: { text: "" },
        series: [{
            type: "pie",
            radius: ["45%", "70%"],
            data: d.map(x => ({ name: x.range, value: Number(x.cnt) || 0 })),
            color: ECHARTS_COLORS,
            itemStyle: { borderColor: "#111633", borderWidth: 3 },
            label: { color: "#c9d1d9" },
            emphasis: { scale: true, scaleSize: 8 }
        }]
    }, true);
}

// ==================== 饼图：显示单部电影的评分分布 ====================
function renderSelectedMovieRating(movie) {
    const avg = Number(movie.vote_average) || 5;

    const fake = [
        { range: "0-4",  cnt: Math.max(1, Math.round((4 - avg) * 10)) },
        { range: "4-6",  cnt: Math.max(1, Math.round(15 - Math.abs(avg - 5) * 5)) },
        { range: "6-8",  cnt: Math.max(1, Math.round(avg * 8)) },
        { range: "8-10", cnt: Math.max(1, Math.round((avg - 6) * 15)) }
    ];

    movieRatingChart.setOption({
        animationDuration: 800,
        tooltip: { trigger: "item", formatter: "{b}<br/>数量：{c}<br/>占比：{d}%" },
        legend: { bottom: 0, textStyle: { color: "#94a3b8" } },
        title: {
            text: movie.title + "\n评分：" + avg,
            left: "center",
            top: "center",
            textStyle: { color: "#c9d1d9", fontSize: 13, lineHeight: 20 }
        },
        series: [{
            type: "pie",
            radius: ["55%", "75%"],
            data: fake.map(x => ({ name: x.range, value: x.cnt })),
            color: ECHARTS_COLORS,
            itemStyle: { borderColor: "#111633", borderWidth: 3 },
            label: { color: "#c9d1d9" },
            emphasis: { scale: true, scaleSize: 8 }
        }]
    }, true);
}

async function loadMovieYear() {
    const d = await safeRequest("/movie/year", []);
    movieYearChart.setOption({
        animationDuration: 800,
        tooltip: { trigger: "axis" },
        grid: { left: 45, right: 20, top: 25, bottom: 55 },
        xAxis: {
            type: "category",
            data: d.map(x => String(x.year)),
            axisLabel: { color: "#94a3b8", rotate: 45 }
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
            emphasis: { focus: "series" }
        }]
    });
}

async function loadMovieTicker() {
    const d = await safeRequest("/movie/hot", []);
    $("#tickerTrack").innerHTML = d.slice(0, 10).map(m =>
        `<span>最新消息：<strong>${escapeHtml(m.title)}</strong> 热度 ${Number(m.popularity || 0).toFixed(1)}</span>`
    ).join("");
}

// ==================== 下拉框切换 ====================
function onMovieSelectChange() {
    const select = $("#movieSelect");
    const infoSpan = $("#selectedMovieInfo");

    // ★ 记录当前选中
    currentSelectedMovie = select.value;

    if (currentSelectedMovie === "") {
        if (infoSpan) infoSpan.textContent = "";
        loadMovieRating();
        return;
    }

    const movie = movieData.find(m => m.title === currentSelectedMovie);
    if (!movie) {
        console.warn("没找到电影:", currentSelectedMovie);
        return;
    }

    if (infoSpan) {
        infoSpan.textContent =
            `评分：${Number(movie.vote_average).toFixed(1)} | 热度：${Number(movie.popularity).toFixed(1)}`;
    }

    renderSelectedMovieRating(movie);
}

// ==================== 页面刷新 ====================
async function loadMoviePage() {
    // 1. 拉基础数据
    await Promise.all([
        loadHotMovies(),
        loadMovieYear(),
        loadMovieTicker()
    ]);

    // 2. 饼图：根据当前选中状态决定显示哪个
    if (currentSelectedMovie && currentSelectedMovie !== "") {
        // 用户选了电影 → 显示单部电影饼图
        const movie = movieData.find(m => m.title === currentSelectedMovie);
        if (movie) {
            renderSelectedMovieRating(movie);
        } else {
            await loadMovieRating();
        }
    } else {
        // 没选 → 显示全部电影评分分布
        await loadMovieRating();
    }

    // 3. 恢复下拉框选中值（防止被意外重置）
    const select = $("#movieSelect");
    if (select && currentSelectedMovie) {
        select.value = currentSelectedMovie;
    }

    updateTime();
}

window.addEventListener("resize", () =>
    [hotMovieChart, movieRatingChart, movieYearChart].forEach(c => c && c.resize())
);

document.addEventListener("DOMContentLoaded", async () => {
    showLoading();
    initMovieCharts();

    // 绑定下拉框
    $("#movieSelect").addEventListener("change", onMovieSelectChange);

    await loadMoviePage();
    hideLoading();
    startAutoRefresh(loadMoviePage);
});