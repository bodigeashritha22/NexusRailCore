package com.nexusrail.core.network;

import android.content.Context;
import com.nexusrail.core.utils.SessionManager;
import okhttp3.Interceptor;
import okhttp3.Request;
import okhttp3.Response;
import java.io.IOException;

public class AuthInterceptor implements Interceptor {

    private final Context context;

    public AuthInterceptor(Context context) {
        this.context = context;
    }

    @Override
    public Response intercept(Chain chain) throws IOException {
        String token = SessionManager.getInstance(context).getToken();
        Request original = chain.request();
        Request.Builder builder = original.newBuilder()
                .header("Content-Type", "application/json");

        // ONLY add Authorization header if token is actually valid
        if (token != null && !token.trim().isEmpty() && !token.equalsIgnoreCase("null")) {
            builder.header("Authorization", "Bearer " + token);
        }

        Request request = builder.method(original.method(), original.body()).build();
        return chain.proceed(request);
    }
}