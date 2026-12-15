package com.nexusrail.core.repository;

import android.content.Context;
import androidx.lifecycle.MutableLiveData;
import com.nexusrail.core.model.ApiResponse;
import com.nexusrail.core.model.LostItem;
import com.nexusrail.core.network.ApiClient;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class LostFoundRepository {

    private Context context;
    public LostFoundRepository(Context context) {
        this.context = context;
    }

    public void reportLostItem(String itemName, String category, String description,
                               String trainNumber, String coachNumber, String seatNumber,
                               String stationName, String dateOfIncident,
                               List<String> photoUrls,
                               MutableLiveData<LostItem> successLive,
                               MutableLiveData<String> errorLive) {
        Map<String, Object> body = new HashMap<>();
        body.put("itemName",       itemName);
        body.put("category",       category);
        body.put("description",    description);
        body.put("trainNumber",    trainNumber);
        body.put("coachNumber",    coachNumber);
        body.put("seatNumber",     seatNumber);
        body.put("stationName",    stationName);
        body.put("dateOfIncident", dateOfIncident);
        body.put("photoUrls",      photoUrls);

        ApiClient.getService().reportLost(body)
                .enqueue(new Callback<ApiResponse<LostItem>>() {
                    @Override
                    public void onResponse(Call<ApiResponse<LostItem>> call,
                                           Response<ApiResponse<LostItem>> resp) {
                        if (resp.isSuccessful() && resp.body() != null
                                && resp.body().isSuccess()) {
                            successLive.postValue(resp.body().getData());
                        } else {
                            String error = "Failed to report lost item";
                            if (resp.body() != null && resp.body().getMessage() != null) {
                                error = resp.body().getMessage();
                            } else if (resp.errorBody() != null) {
                                try { error = resp.errorBody().string(); } catch (Exception ignored) {}
                            }
                            errorLive.postValue(error);
                        }
                    }
                    @Override
                    public void onFailure(Call<ApiResponse<LostItem>> c, Throwable t) {
                        errorLive.postValue(t.getMessage());
                    }
                });
    }

    public void reportFoundItem(String itemName, String category, String description,
                                String trainNumber, String coachNumber, String stationName,
                                String dateOfIncident, List<String> photoUrls,
                                MutableLiveData<LostItem> successLive,
                                MutableLiveData<String> errorLive) {
        Map<String, Object> body = new HashMap<>();
        body.put("itemName",       itemName);
        body.put("category",       category);
        body.put("description",    description);
        body.put("trainNumber",    trainNumber);
        body.put("coachNumber",    coachNumber);
        body.put("stationName",    stationName);
        body.put("dateOfIncident", dateOfIncident);
        body.put("photoUrls",      photoUrls);

        ApiClient.getService().reportFound(body)
                .enqueue(new Callback<ApiResponse<LostItem>>() {
                    @Override
                    public void onResponse(Call<ApiResponse<LostItem>> call,
                                           Response<ApiResponse<LostItem>> resp) {
                        if (resp.isSuccessful() && resp.body() != null
                                && resp.body().isSuccess()) {
                            successLive.postValue(resp.body().getData());
                        } else {
                            String error = "Failed to report found item";
                            if (resp.body() != null && resp.body().getMessage() != null) {
                                error = resp.body().getMessage();
                            } else if (resp.errorBody() != null) {
                                try { error = resp.errorBody().string(); } catch (Exception ignored) {}
                            }
                            errorLive.postValue(error);
                        }
                    }
                    @Override
                    public void onFailure(Call<ApiResponse<LostItem>> c, Throwable t) {
                        errorLive.postValue(t.getMessage());
                    }
                });
    }

    public void getMyReports(MutableLiveData<List<LostItem>> successLive,
                             MutableLiveData<String> errorLive) {
        ApiClient.getService().getMyReports()
                .enqueue(new Callback<ApiResponse<List<LostItem>>>() {
                    @Override
                    public void onResponse(Call<ApiResponse<List<LostItem>>> call,
                                           Response<ApiResponse<List<LostItem>>> resp) {
                        if (resp.isSuccessful() && resp.body() != null
                                && resp.body().isSuccess()) {
                            successLive.postValue(resp.body().getData());
                        } else {
                            String error = "Failed to load reports";
                            if (resp.body() != null && resp.body().getMessage() != null) {
                                error = resp.body().getMessage();
                            } else if (resp.errorBody() != null) {
                                try { error = resp.errorBody().string(); } catch (Exception ignored) {}
                            }
                            errorLive.postValue(error);
                        }
                    }
                    @Override
                    public void onFailure(Call<ApiResponse<List<LostItem>>> c, Throwable t) {
                        errorLive.postValue(t.getMessage());
                    }
                });
    }

    public void getMatches(String itemId,
                           MutableLiveData<List<LostItem>> successLive,
                           MutableLiveData<String> errorLive) {
        ApiClient.getService().getMatches(itemId)
                .enqueue(new Callback<ApiResponse<List<LostItem>>>() {
                    @Override
                    public void onResponse(Call<ApiResponse<List<LostItem>>> call,
                                           Response<ApiResponse<List<LostItem>>> resp) {
                        if (resp.isSuccessful() && resp.body() != null
                                && resp.body().isSuccess()) {
                            successLive.postValue(resp.body().getData());
                        } else {
                            errorLive.postValue("No matches found");
                        }
                    }
                    @Override
                    public void onFailure(Call<ApiResponse<List<LostItem>>> c, Throwable t) {
                        errorLive.postValue(t.getMessage());
                    }
                });
    }

    public void getAllReports(MutableLiveData<List<LostItem>> successLive,
                              MutableLiveData<String> errorLive) {
        getAllReports(null, null, successLive, errorLive);
    }

    public void getAllReports(String type, String status,
                              MutableLiveData<List<LostItem>> successLive,
                              MutableLiveData<String> errorLive) {
        // Updated: Call getAllPublicReports for regular users to avoid "Access Denied" from all-reports (admin/staff only)
        ApiClient.getService().getAllPublicReports()
                .enqueue(new Callback<ApiResponse<List<LostItem>>>() {
                    @Override
                    public void onResponse(Call<ApiResponse<List<LostItem>>> call,
                                           Response<ApiResponse<List<LostItem>>> resp) {
                        if (resp.isSuccessful() && resp.body() != null
                                && resp.body().isSuccess()) {
                            successLive.postValue(resp.body().getData());
                        } else {
                            String error = "Failed to load reports";
                            if (resp.body() != null && resp.body().getMessage() != null) {
                                error = resp.body().getMessage();
                            } else if (resp.errorBody() != null) {
                                try { error = resp.errorBody().string(); } catch (Exception ignored) {}
                            }
                            errorLive.postValue(error);
                        }
                    }
                    @Override
                    public void onFailure(Call<ApiResponse<List<LostItem>>> c, Throwable t) {
                        errorLive.postValue(t.getMessage());
                    }
                });
    }

    public void getReport(String itemId,
                          MutableLiveData<LostItem> successLive,
                          MutableLiveData<String> errorLive) {
        ApiClient.getService().getReport(itemId)
                .enqueue(new Callback<ApiResponse<LostItem>>() {
                    @Override
                    public void onResponse(Call<ApiResponse<LostItem>> call,
                                           Response<ApiResponse<LostItem>> resp) {
                        if (resp.isSuccessful() && resp.body() != null
                                && resp.body().isSuccess()) {
                            successLive.postValue(resp.body().getData());
                        } else {
                            errorLive.postValue("Report not found");
                        }
                    }
                    @Override
                    public void onFailure(Call<ApiResponse<LostItem>> c, Throwable t) {
                        errorLive.postValue(t.getMessage());
                    }
                });
    }

    public void updateStatus(String itemId, String status,
                             MutableLiveData<LostItem> successLive,
                             MutableLiveData<String> errorLive) {
        Map<String, String> body = new HashMap<>();
        body.put("status", status);
        ApiClient.getService().updateLostFoundStatus(itemId, body)
                .enqueue(new Callback<ApiResponse<LostItem>>() {
                    @Override
                    public void onResponse(Call<ApiResponse<LostItem>> call,
                                           Response<ApiResponse<LostItem>> resp) {
                        if (resp.isSuccessful() && resp.body() != null
                                && resp.body().isSuccess()) {
                            successLive.postValue(resp.body().getData());
                        } else {
                            errorLive.postValue("Failed to update status");
                        }
                    }
                    @Override
                    public void onFailure(Call<ApiResponse<LostItem>> c, Throwable t) {
                        errorLive.postValue(t.getMessage());
                    }
                });
    }
}