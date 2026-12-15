package com.nexusrail.core.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.nexusrail.core.model.ApiResponse;
import com.nexusrail.core.model.Ticket;
import com.nexusrail.core.network.ApiClient;
import com.nexusrail.core.network.ApiService;

import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class BookingViewModel extends ViewModel {

    private final MutableLiveData<ApiResponse<Ticket>> bookingData = new MutableLiveData<>();
    private final MutableLiveData<Boolean> loading = new MutableLiveData<>(false);
    private final MutableLiveData<String> error = new MutableLiveData<>();

    private final ApiService apiService = ApiClient.getService();

    public LiveData<ApiResponse<Ticket>> getBookingData() {
        return bookingData;
    }

    public LiveData<Boolean> getLoading() {
        return loading;
    }

    public LiveData<String> getError() {
        return error;
    }

    public void bookTicket(Map<String, Object> bookingDetails) {
        loading.setValue(true);
        error.setValue(null);

        apiService.createBooking(bookingDetails).enqueue(new Callback<ApiResponse<Ticket>>() {
            @Override
            public void onResponse(Call<ApiResponse<Ticket>> call, Response<ApiResponse<Ticket>> response) {
                loading.setValue(false);
                if (response.isSuccessful() && response.body() != null) {
                    bookingData.setValue(response.body());
                } else {
                    error.setValue("Booking failed. Please try again.");
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<Ticket>> call, Throwable t) {
                loading.setValue(false);
                error.setValue("Network error: " + t.getMessage());
            }
        });
    }
}