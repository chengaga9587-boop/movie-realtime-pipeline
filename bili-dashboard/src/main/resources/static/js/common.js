/*
 * 公共 JS：API、导航、Loading、Toast、数字动画、自动刷新
 */

const DEFAULT_LOCAL_API = "http://192.168.152.166:8080/api";
const API_BASE = window.location.protocol === "file:" ? DEFAULT_LOCAL_API : "/api";

const APP_CONFIG = {
    refreshInterval: 1000,
    colors: {
        blue: "#3b82f6",
        purple: "#7c3aed",
        orange: "#f59e0b",
        green: "#10b981"
    }
};

function $(selector) {
    return document.querySelector(selector);
}

function $all(selector) {
    return document.querySelectorAll(selector);
}

function showLoading() {
    const mask = $("#loadingMask");
    if (mask) mask.classList.remove("hidden");
}

function hideLoading() {
    const mask = $("#loadingMask");
    if (mask) mask.classList.add("hidden");
}

let toastTimer = null;

function showToast(message) {
    let toast = $("#toast");
    if (!toast) {
        toast = document.createElement("div");
        toast.id = "toast";
        toast.className = "toast";
        document.body.appendChild(toast);
    }
    toast.textContent = message;
    toast.classList.add("show");
    clearTimeout(toastTimer);
    toastTimer = setTimeout(() => toast.classList.remove("show"), 2500);
}

function formatTime(date = new Date()) {
    const h = String(date.getHours()).padStart(2, "0");
    const m = String(date.getMinutes()).padStart(2, "0");
    const s = String(date.getSeconds()).padStart(2, "0");
    return `${h}:${m}:${s}`;
}

function updateTime() {
    const el = $("#updateTime");
    if (el) el.textContent = `最后更新：${formatTime()}`;
}

/*
 * ★ 关键：request 统一处理 URL
 * - 如果 url 以 http 开头 → 直接用
 * - 如果 url 已带 /api → 拼 API_BASE 时去掉 /api 避免重复
 * - 否则 → API_BASE + url
 */
async function request(url, options = {}) {
    let fullUrl;

    if (url.startsWith("http")) {
        fullUrl = url;
    } else {
        // 去掉 url 开头的 /api，避免和 API_BASE 里的 /api 重复
        let cleanUrl = url;
        if (cleanUrl.startsWith("/api")) {
            cleanUrl = cleanUrl.substring(4); // 去掉 "/api"
        }
        fullUrl = `${API_BASE}${cleanUrl}`;
    }

    const response = await fetch(fullUrl, {
        method: options.method || "GET",
        headers: {
            "Content-Type": "application/json",
            ...(options.headers || {})
        },
        ...options
    });

    if (!response.ok) {
        throw new Error(`HTTP ${response.status}: ${response.statusText}`);
    }
    return await response.json();
}

/*
 * ★ safeRequest：自动加 /api 前缀（防止调用方忘记）
 * 这样 index.js 里 safeRequest("/movie/hot") 就能正确请求 /api/movie/hot
 */
async function safeRequest(url, fallback = []) {
    try {
        // 如果 url 已带 /api，直接传；否则补上
        const apiUrl = url.startsWith("/api") ? url : "/api" + url;
        return await request(apiUrl);
    } catch (error) {
        console.error("API 请求失败：", url, error);
        showToast(`数据接口请求失败：${url}`);
        return fallback;
    }
}

function initNavigation() {
    const currentPage = location.pathname.split("/").pop() || "index.html";
    $all(".nav-item").forEach(item => {
        const target = item.getAttribute("data-page");
        if (target === currentPage) item.classList.add("active");
        item.addEventListener("click", () => {
            if (target) location.href = target;
        });
    });
}

function animateNumber(element, target, duration = 800) {
    if (!element) return;
    const finalValue = Number(target) || 0;
    const startValue = Number(element.dataset.value || 0);
    const startTime = performance.now();

    function update(currentTime) {
        const progress = Math.min((currentTime - startTime) / duration, 1);
        const ease = 1 - Math.pow(1 - progress, 3);
        const value = Math.floor(startValue + (finalValue - startValue) * ease);
        element.textContent = value.toLocaleString();
        if (progress < 1) {
            requestAnimationFrame(update);
        } else {
            element.textContent = finalValue.toLocaleString();
            element.dataset.value = finalValue;
        }
    }
    requestAnimationFrame(update);
}

const ECHARTS_COLORS = [
    "#3b82f6", "#7c3aed", "#f59e0b", "#10b981", "#06b6d4",
    "#ec4899", "#8b5cf6", "#f97316", "#22c55e", "#eab308"
];

function commonTooltip() {
    return {
        trigger: "axis",
        backgroundColor: "rgba(10,14,39,0.95)",
        borderColor: "#334155",
        textStyle: { color: "#e2e8f0", fontSize: 13 }
    };
}

function startAutoRefresh(callback) {
    return setInterval(callback, APP_CONFIG.refreshInterval);
}

document.addEventListener("DOMContentLoaded", () => {
    initNavigation();
    updateTime();
});