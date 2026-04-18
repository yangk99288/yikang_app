package com.yikanglife.app.util;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;

import java.util.concurrent.TimeUnit;

/**
 * 网络请求工具类
 * 封装OkHttp，统一管理服务器地址
 */
public class HttpUtil {

    public static final String BASE_URL = "http://3833fb14.r21.cpolar.top";

    private static final OkHttpClient CLIENT = new OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)   // 连接超时10秒
            .readTimeout(15, TimeUnit.SECONDS)      // 读取超时15秒
            .build();

    private static final MediaType JSON = MediaType.parse("application/json; charset=utf-8");

    /**
     * POST请求（发送JSON数据）
     * @param url      接口地址（相对路径，会自动加上BASE_URL）
     * @param jsonBody JSON格式的请求体
     * @param callback 回调
     */
    public static void post(String url, String jsonBody, Callback callback) {
        RequestBody body = RequestBody.create(jsonBody, JSON);
        Request request = new Request.Builder()
                .url(BASE_URL + url)
                .post(body)
                .build();
        CLIENT.newCall(request).enqueue(callback);
    }

    /**
     * GET请求
     * @param url      接口地址（相对路径）
     * @param callback 回调
     */
    public static void get(String url, Callback callback) {
        Request request = new Request.Builder()
                .url(BASE_URL + url)
                .get()
                .build();
        CLIENT.newCall(request).enqueue(callback);
    }
}
