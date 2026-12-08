package com.bili;

import com.bili.util.HttpUtil;
import com.bili.util.WbiUtil;

import java.util.HashMap;
import java.util.Map;

public class TestWbi {
    public static void main(String[] args) {
        Map<String, String> params = new HashMap<>();
        params.put("search_type", "video");
        params.put("keyword", "电影解说");
        params.put("page", "1");

        Map<String, String> signed = WbiUtil.sign(params);
        String query = WbiUtil.buildQuery(signed);
        String url = "https://api.bilibili.com/x/web-interface/wbi/search/type?" + query;

        System.out.println("请求URL: " + url);
        String result = HttpUtil.get(url);
        System.out.println("返回: " + result);
    }
}