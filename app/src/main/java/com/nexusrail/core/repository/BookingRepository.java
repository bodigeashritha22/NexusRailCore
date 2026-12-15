package com.nexusrail.core.repository;

import android.content.Context;
import androidx.lifecycle.MutableLiveData;
import com.nexusrail.core.model.ApiResponse;
import com.nexusrail.core.model.RazorpayOrder;
import com.nexusrail.core.model.Seat;
import com.nexusrail.core.model.Ticket;
import com.nexusrail.core.model.Train;
import com.nexusrail.core.network.ApiClient;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class BookingRepository {

    public BookingRepository(Context context) {
    }

    public void searchTrains(String from, String to, String date, String travelClass,
                             MutableLiveData<List<Train>> successLive,
                             MutableLiveData<String> errorLive) {
        ApiClient.getService().searchTrains(from, to, date, travelClass)
                .enqueue(new Callback<ApiResponse<List<Train>>>() {
                    @Override
                    public void onResponse(Call<ApiResponse<List<Train>>> call,
                                           Response<ApiResponse<List<Train>>> resp) {
                        if (resp.isSuccessful() && resp.body() != null
                                && resp.body().isSuccess()) {
                            successLive.postValue(resp.body().getData());
                        } else {
                            String error = "No trains found";
                            if (resp.body() != null && resp.body().getMessage() != null) {
                                error = resp.body().getMessage();
                            } else if (resp.errorBody() != null) {
                                try {
                                    error = resp.errorBody().string();
                                } catch (Exception e) {}
                            }
                            errorLive.postValue(error);
                        }
                    }

                    @Override
                    public void onFailure(Call<ApiResponse<List<Train>>> c, Throwable t) {
                        errorLive.postValue(t.getMessage());
                    }
                });
    }

    public void getSeats(String trainId, String date, String coachClass,
                         boolean preferWomen,
                         MutableLiveData<List<Seat>> successLive,
                         MutableLiveData<String> errorLive) {
        ApiClient.getService().getSeats(trainId, date, coachClass, preferWomen)
                .enqueue(new Callback<ApiResponse<List<Seat>>>() {
                    @Override
                    public void onResponse(Call<ApiResponse<List<Seat>>> call,
                                           Response<ApiResponse<List<Seat>>> resp) {
                        if (resp.isSuccessful() && resp.body() != null
                                && resp.body().isSuccess()) {
                            successLive.postValue(resp.body().getData());
                        } else {
                            errorLive.postValue("Failed to load seats");
                        }
                    }

                    @Override
                    public void onFailure(Call<ApiResponse<List<Seat>>> c, Throwable t) {
                        errorLive.postValue(t.getMessage());
                    }
                });
    }

    public void lockSeat(List<String> seatIds, String trainId, String date,
                         MutableLiveData<Boolean> successLive,
                         MutableLiveData<String> errorLive) {
        Map<String, Object> body = new HashMap<>();
        body.put("seatIds", seatIds);
        body.put("trainId", trainId);
        body.put("date",    date);
        ApiClient.getService().lockSeat(body)
                .enqueue(new Callback<ApiResponse<String>>() {
                    @Override
                    public void onResponse(Call<ApiResponse<String>> call,
                                           Response<ApiResponse<String>> resp) {
                        if (resp.isSuccessful() && resp.body() != null
                                && resp.body().isSuccess()) {
                            successLive.postValue(true);
                        } else {
                            errorLive.postValue("Seat lock failed");
                        }
                    }

                    @Override
                    public void onFailure(Call<ApiResponse<String>> c, Throwable t) {
                        errorLive.postValue(t.getMessage());
                    }
                });
    }

    public void createPaymentOrder(String trainId, List<String> seatIds,
                                   String date, String coachClass,
                                   String from, String to,
                                   boolean isWomenCentric,
                                   MutableLiveData<RazorpayOrder> successLive,
                                   MutableLiveData<String> errorLive) {
        Map<String, Object> body = new HashMap<>();
        body.put("trainId", trainId);
        body.put("seatIds", seatIds); 
        body.put("date",    date);
        body.put("class",   coachClass);
        body.put("from",    from);
        body.put("to",      to);
        body.put("isWomenCentric", isWomenCentric);
        body.put("allocationType", "FCFS"); 

        ApiClient.getService().createPaymentOrder(body)
                .enqueue(new Callback<ApiResponse<RazorpayOrder>>() {
                    @Override
                    public void onResponse(Call<ApiResponse<RazorpayOrder>> call,
                                           Response<ApiResponse<RazorpayOrder>> resp) {
                        if (resp.isSuccessful() && resp.body() != null
                                && resp.body().isSuccess()) {
                            successLive.postValue(resp.body().getData());
                        } else {
                            String error = "Order creation failed";
                            if (resp.body() != null && resp.body().getMessage() != null) {
                                error = resp.body().getMessage();
                            } else if (resp.errorBody() != null) {
                                try { error = resp.errorBody().string(); } catch (Exception ignored) {}
                            }
                            errorLive.postValue(error);
                        }
                    }

                    @Override
                    public void onFailure(Call<ApiResponse<RazorpayOrder>> c, Throwable t) {
                        errorLive.postValue(t.getMessage());
                    }
                });
    }

    public void verifyPayment(String razorpayPaymentId, String razorpayOrderId,
                              String internalOrderId,
                              String trainId, String seatId, String date,
                              double fare, String name, String gender,
                              String coachClass,
                              String age,
                              String from, String to,
                              boolean isWomenCentric,
                              MutableLiveData<String> pnrLive,
                              MutableLiveData<String> errorLive) {
        Map<String, String> body = new HashMap<>();
        body.put("razorpayPaymentId", razorpayPaymentId);
        body.put("razorpayOrderId",   razorpayOrderId);
        body.put("internalOrderId",   internalOrderId);
        body.put("trainId",           trainId);
        body.put("seatId",            seatId);
        body.put("journeyDate",       date);
        body.put("fare",              String.valueOf(fare));
        body.put("passengerName",     name);
        body.put("passengerGender",   gender);
        body.put("passengerAge",      age);
        body.put("coachClass",        coachClass);
        body.put("from",              from);
        body.put("to",                to);
        body.put("isWomenCentric",    String.valueOf(isWomenCentric));

        ApiClient.getService().verifyPayment(body)
                .enqueue(new Callback<ApiResponse<String>>() {
                    @Override
                    public void onResponse(Call<ApiResponse<String>> call,
                                           Response<ApiResponse<String>> resp) {
                        if (resp.isSuccessful() && resp.body() != null && resp.body().isSuccess()) {
                            pnrLive.postValue(resp.body().getData());
                        } else {
                            pnrLive.postValue(null);
                        }
                    }

                    @Override
                    public void onFailure(Call<ApiResponse<String>> c, Throwable t) {
                        errorLive.postValue(t.getMessage());
                    }
                });
    }

    public void getMyTickets(MutableLiveData<List<Ticket>> successLive,
                             MutableLiveData<String> errorLive) {
        ApiClient.getService().getMyTickets()
                .enqueue(new Callback<ApiResponse<List<Ticket>>>() {
                    @Override
                    public void onResponse(Call<ApiResponse<List<Ticket>>> call,
                                           Response<ApiResponse<List<Ticket>>> resp) {
                        if (resp.isSuccessful() && resp.body() != null
                                && resp.body().isSuccess()) {
                            successLive.postValue(resp.body().getData());
                        } else {
                            String msg = "Failed to load tickets";
                            if (resp.body() != null && resp.body().getMessage() != null) {
                                msg = resp.body().getMessage();
                            }
                            errorLive.postValue(msg);
                        }
                    }

                    @Override
                    public void onFailure(Call<ApiResponse<List<Ticket>>> c, Throwable t) {
                        errorLive.postValue(t.getMessage());
                    }
                });
    }

    public void cancelTicket(String pnr,
                             MutableLiveData<Boolean> successLive,
                             MutableLiveData<String> errorLive) {
        ApiClient.getService().cancelTicket(pnr)
                .enqueue(new Callback<ApiResponse<String>>() {
                    @Override
                    public void onResponse(Call<ApiResponse<String>> call,
                                           Response<ApiResponse<String>> resp) {
                        if (resp.isSuccessful() && resp.body() != null && resp.body().isSuccess()) {
                            successLive.postValue(true);
                        } else {
                            String error = "Cancel failed";
                            if (resp.body() != null && resp.body().getMessage() != null) {
                                error = resp.body().getMessage();
                            }
                            errorLive.postValue(error);
                            successLive.postValue(false);
                        }
                    }

                    @Override
                    public void onFailure(Call<ApiResponse<String>> c, Throwable t) {
                        errorLive.postValue(t.getMessage());
                        successLive.postValue(false);
                    }
                });
    }

    public void updateTicketStatus(String pnr, String status,
                                   MutableLiveData<Boolean> successLive,
                                   MutableLiveData<String> errorLive) {
        Map<String, String> body = new HashMap<>();
        body.put("status", status);
        ApiClient.getService().updateTicketStatus(pnr, body)
                .enqueue(new Callback<ApiResponse<String>>() {
                    @Override
                    public void onResponse(Call<ApiResponse<String>> call,
                                           Response<ApiResponse<String>> resp) {
                        if (resp.isSuccessful() && resp.body() != null && resp.body().isSuccess()) {
                            successLive.postValue(true);
                        } else {
                            String error = "Update failed";
                            if (resp.body() != null && resp.body().getMessage() != null) {
                                error = resp.body().getMessage();
                            }
                            errorLive.postValue(error);
                            successLive.postValue(false);
                        }
                    }

                    @Override
                    public void onFailure(Call<ApiResponse<String>> c, Throwable t) {
                        errorLive.postValue(t.getMessage());
                        successLive.postValue(false);
                    }
                });
    }

    public void verifyTicketByPnr(String pnr,
                                 MutableLiveData<Ticket> successLive,
                                 MutableLiveData<String> errorLive) {
        java.util.Map<String, String> body = new java.util.HashMap<>();
        body.put("pnrNumber", pnr);
        ApiClient.getService().verifyTicketByPnr(body)
                .enqueue(new Callback<ApiResponse<Ticket>>() {
                    @Override
                    public void onResponse(Call<ApiResponse<Ticket>> call,
                                           Response<ApiResponse<Ticket>> resp) {
                        if (resp.isSuccessful() && resp.body() != null
                                && resp.body().isSuccess()) {
                            successLive.postValue(resp.body().getData());
                        } else {
                            errorLive.postValue(resp.body() != null ?
                                    resp.body().getMessage() : "Invalid PNR");
                        }
                    }

                    @Override
                    public void onFailure(Call<ApiResponse<Ticket>> c, Throwable t) {
                        errorLive.postValue(t.getMessage());
                    }
                });
    }

    public void getAssignedTrain(MutableLiveData<Train> successLive, MutableLiveData<String> errorLive) {
        ApiClient.getService().getAssignedTrain().enqueue(new Callback<ApiResponse<Train>>() {
            @Override
            public void onResponse(Call<ApiResponse<Train>> call, Response<ApiResponse<Train>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    successLive.postValue(response.body().getData());
                } else {
                    errorLive.postValue("No assigned train found");
                }
            }
            @Override
            public void onFailure(Call<ApiResponse<Train>> call, Throwable t) {
                errorLive.postValue(t.getMessage());
            }
        });
    }

    public void getLiveStatus(String trainId, MutableLiveData<Train.LiveStatus> successLive, MutableLiveData<String> errorLive) {
        ApiClient.getService().getLiveStatus(trainId).enqueue(new Callback<ApiResponse<Train.LiveStatus>>() {
            @Override
            public void onResponse(Call<ApiResponse<Train.LiveStatus>> call, Response<ApiResponse<Train.LiveStatus>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    successLive.postValue(response.body().getData());
                } else {
                    errorLive.postValue("Live status not available");
                }
            }
            @Override
            public void onFailure(Call<ApiResponse<Train.LiveStatus>> call, Throwable t) {
                errorLive.postValue(t.getMessage());
            }
        });
    }
}
