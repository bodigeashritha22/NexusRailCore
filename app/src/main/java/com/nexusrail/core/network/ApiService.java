package com.nexusrail.core.network;

import com.nexusrail.core.model.*;
import retrofit2.Call;
import retrofit2.http.*;
import java.util.List;
import java.util.Map;

public interface ApiService {

    // Auth
    @POST("auth/register")
    Call<ApiResponse<User>> register(@Body Map<String, String> body);

    @POST("auth/login")
    Call<ApiResponse<LoginResponse>> login(@Body Map<String, String> body);

    @POST("auth/send-otp")
    Call<ApiResponse<String>> sendOtp(@Body Map<String, String> body);

    @POST("auth/verify-otp")
    Call<ApiResponse<LoginResponse>> verifyOtp(@Body Map<String, String> body);

    @PUT("auth/fcm-token")
    Call<ApiResponse<String>> updateFcmToken(@Body Map<String, String> body);

    @PUT("user/update")
    Call<ApiResponse<User>> updateProfile(@Body Map<String, String> body);

    // Trains
    @GET("trains/search")
    Call<ApiResponse<List<Train>>> searchTrains(
            @Query("from") String from,
            @Query("to") String to,
            @Query("date") String date,
            @Query("class") String travelClass
    );

    @GET("trains/assigned")
    Call<ApiResponse<Train>> getAssignedTrain();

    // Seats
    @GET("seats/{trainId}/{date}/{coachClass}")
    Call<ApiResponse<List<Seat>>> getSeats(
            @Path("trainId") String trainId,
            @Path("date") String date,
            @Path("coachClass") String coachClass,
            @Query("preferWomen") boolean preferWomen
    );

    @POST("seats/lock")
    Call<ApiResponse<String>> lockSeat(@Body Map<String, Object> body);

    // Bookings
    @POST("bookings/create")
    Call<ApiResponse<Ticket>> createBooking(@Body Map<String, Object> body);

    @GET("bookings/my-tickets")
    Call<ApiResponse<List<Ticket>>> getMyTickets();

    @POST("bookings/cancel/{ticketId}")
    Call<ApiResponse<String>> cancelTicket(@Path("ticketId") String ticketId);

    @PUT("bookings/update-status/{ticketId}")
    Call<ApiResponse<String>> updateTicketStatus(@Path("ticketId") String ticketId, @Body Map<String, String> body);

    @POST("bookings/verify-pnr")
    Call<ApiResponse<Ticket>> verifyTicketByPnr(@Body Map<String, String> body);

    @GET("trains/{trainId}/live")
    Call<ApiResponse<Train.LiveStatus>> getLiveStatus(@Path("trainId") String trainId);

    // Payment
    @POST("payment/create-order")
    Call<ApiResponse<RazorpayOrder>> createPaymentOrder(@Body Map<String, Object> body);

    @POST("payment/verify")
    Call<ApiResponse<String>> verifyPayment(@Body Map<String, String> body);

    // Lost & Found
    @POST("lostandfound/report-lost")
    Call<ApiResponse<LostItem>> reportLost(@Body Map<String, Object> body);

    @POST("lostandfound/report-found")
    Call<ApiResponse<LostItem>> reportFound(@Body Map<String, Object> body);

    @GET("lostandfound/my-reports")
    Call<ApiResponse<List<LostItem>>> getMyReports();

    @GET("lostandfound/matches/{itemId}")
    Call<ApiResponse<List<LostItem>>> getMatches(@Path("itemId") String itemId);

    @GET("lostandfound/all")
    Call<ApiResponse<List<LostItem>>> getAllPublicReports();

    @GET("lostandfound/all-reports")
    Call<ApiResponse<List<LostItem>>> getAllReports(
            @Query("type") String type,
            @Query("status") String status
    );

    @GET("lostandfound/report/{itemId}")
    Call<ApiResponse<LostItem>> getReport(@Path("itemId") String itemId);

    @PUT("lostandfound/staff/update/{itemId}")
    Call<ApiResponse<LostItem>> updateLostFoundStatus(@Path("itemId") String itemId, @Body Map<String, String> body);

    // ─── ADMIN ─────────────────────────────────────────

    // Stats
    @GET("admin/stats")
    Call<ApiResponse<Map<String, Integer>>> getAdminStats();


    // STAFF
    @GET("admin/staff")
    Call<ApiResponse<List<User>>> getAllStaff();

    @POST("admin/staff/add")
    Call<ApiResponse<User>> addStaff(@Body Map<String, String> body);

    @DELETE("admin/staff/{userId}")
    Call<ApiResponse<String>> removeStaff(@Path("userId") String userId);


    // USERS
    @POST("admin/staff/assign-train")
    Call<ApiResponse<User>> assignStaffToTrain(@Body Map<String, String> body);

    @GET("admin/users")
    Call<ApiResponse<List<User>>> getAllUsers();

    @DELETE("admin/users/{userId}")
    Call<ApiResponse<String>> removeUser(@Path("userId") String userId);


    // BOOKINGS
    @GET("admin/bookings")
    Call<ApiResponse<List<Ticket>>> getAllBookings();


    // TRAINS
    @GET("admin/trains/all")
    Call<ApiResponse<List<Train>>> getAllTrains();

    @POST("admin/trains/add")
    Call<ApiResponse<Train>> addTrain(@Body Map<String, Object> body);

    @DELETE("admin/trains/{trainId}")
    Call<ApiResponse<String>> removeTrain(@Path("trainId") String trainId);
    @GET("admin/lost-found")
    Call<ApiResponse<List<LostItem>>> getAdminLostFound(
            @Query("status") String status,
            @Query("page") int page,
            @Query("limit") int limit
    );

    @PUT("admin/lost-found/{itemId}")
    Call<ApiResponse<LostItem>> updateAdminLostFound(
            @Path("itemId") String itemId,
            @Body Map<String, String> body
    );

    @DELETE("admin/lost-found/{itemId}")
    Call<ApiResponse<String>> deleteAdminLostFound(
            @Path("itemId") String itemId
    );
}