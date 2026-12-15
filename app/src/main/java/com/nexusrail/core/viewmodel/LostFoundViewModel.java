package com.nexusrail.core.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.nexusrail.core.model.ApiResponse;
import com.nexusrail.core.model.LostItem;
import com.nexusrail.core.network.ApiClient;
import com.nexusrail.core.network.ApiService;

import java.util.HashMap;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class LostFoundViewModel extends ViewModel {

    private final MutableLiveData<Boolean> success = new MutableLiveData<>();
    private final MutableLiveData<Boolean> loading = new MutableLiveData<>(false);
    private final MutableLiveData<String> error = new MutableLiveData<>();

    private final ApiService apiService = ApiClient.getService();

    public LiveData<Boolean> getSuccess() {
        return success;
    }

    public LiveData<Boolean> getLoading() {
        return loading;
    }

    public LiveData<String> getError() {
        return error;
    }

    public void reportLost(Map<String, Object> body) {
        loading.setValue(true);
        error.setValue(null);

        apiService.reportLost(body).enqueue(new Callback<ApiResponse<LostItem>>() {
            @Override
            public void onResponse(Call<ApiResponse<LostItem>> call, Response<ApiResponse<LostItem>> response) {
                loading.setValue(false);
                if (response.isSuccessful()) {
                    success.setValue(true);
                } else {
                    success.setValue(false);
                    error.setValue("Failed to report lost item.");
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<LostItem>> call, Throwable t) {
                loading.setValue(false);
                success.setValue(false);
                error.setValue("Network error: " + t.getMessage());
            }
        });
    }

    public void reportFound(Map<String, Object> body) {
        loading.setValue(true);
        error.setValue(null);

        apiService.reportFound(body).enqueue(new Callback<ApiResponse<LostItem>>() {
            @Override
            public void onResponse(Call<ApiResponse<LostItem>> call, Response<ApiResponse<LostItem>> response) {
                loading.setValue(false);
                if (response.isSuccessful()) {
                    success.setValue(true);
                } else {
                    success.setValue(false);
                    error.setValue("Failed to report found item.");
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<LostItem>> call, Throwable t) {
                loading.setValue(false);
                success.setValue(false);
                error.setValue("Network error: " + t.getMessage());
            }
        });
    }
}