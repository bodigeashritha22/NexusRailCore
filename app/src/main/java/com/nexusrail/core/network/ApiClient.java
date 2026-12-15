package com.nexusrail.core.network;

import com.nexusrail.core.BuildConfig;
import com.nexusrail.core.NexusRailApp;
import okhttp3.OkHttpClient;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;
import java.net.Proxy;
import java.util.concurrent.TimeUnit;

public class ApiClient {
    private static Retrofit retrofit;
    private static String currentBaseUrl = BuildConfig.BASE_URL;

    public static Retrofit getClient() {
        if (retrofit == null) {
            HttpLoggingInterceptor logging = new HttpLoggingInterceptor();
            logging.setLevel(HttpLoggingInterceptor.Level.BODY);

            OkHttpClient client = new OkHttpClient.Builder()
                    .addInterceptor(new AuthInterceptor(NexusRailApp.getInstance()))
                    .addInterceptor(logging)
                    .connectTimeout(15, TimeUnit.SECONDS)
                    .readTimeout(15, TimeUnit.SECONDS)
                    .writeTimeout(15, TimeUnit.SECONDS)
                    .proxy(Proxy.NO_PROXY)
                    .retryOnConnectionFailure(true)
                    .build();

            retrofit = new Retrofit.Builder()
                    .baseUrl(currentBaseUrl)
                    .client(client)
                    .addConverterFactory(GsonConverterFactory.create())
                    .build();
        }
        return retrofit;
    }

    public static void updateBaseUrl(String newUrl) {
        currentBaseUrl = newUrl;
        retrofit = null;
    }

    public static String getBaseUrl() {
        return currentBaseUrl;
    }

    public static ApiService getService() {
        return getClient().create(ApiService.class);
    }
}
