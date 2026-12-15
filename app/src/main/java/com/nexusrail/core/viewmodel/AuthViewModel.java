package com.nexusrail.core.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.nexusrail.core.model.ApiResponse;
import com.nexusrail.core.model.LoginResponse;
import com.nexusrail.core.network.ApiClient;
import com.nexusrail.core.network.ApiService;

import java.util.HashMap;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class AuthViewModel extends ViewModel {

    private final MutableLiveData<ApiResponse<LoginResponse>> authData = new MutableLiveData<>();
    private final MutableLiveData<Boolean> loading = new MutableLiveData<>(false);
    private final MutableLiveData<String> error = new MutableLiveData<>();

    private final ApiService apiService = ApiClient.getService();

    public LiveData<ApiResponse<LoginResponse>> getAuthData() {
        return authData;
    }

    public LiveData<Boolean> getLoading() {
        return loading;
    }

    public LiveData<String> getError() {
        return error;
    }

    public void login(String email, String password) {
        loading.setValue(true);
        error.setValue(null);

        Map<String, String> body = new HashMap<>();
        body.put("email", email);
        body.put("password", password);

        apiService.login(body).enqueue(new Callback<ApiResponse<LoginResponse>>() {
            @Override
            public void onResponse(Call<ApiResponse<LoginResponse>> call, Response<ApiResponse<LoginResponse>> response) {
                loading.setValue(false);
                if (response.isSuccessful() && response.body() != null) {
                    authData.setValue(response.body());
                } else {
                    error.setValue("Login failed. Please check your credentials.");
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<LoginResponse>> call, Throwable t) {
                loading.setValue(false);
                error.setValue("Network error: " + t.getMessage());
            }
        });
    }
}