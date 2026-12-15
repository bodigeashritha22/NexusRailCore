package com.nexusrail.core.model;

import com.google.gson.annotations.SerializedName;

public class RazorpayOrder {
    @SerializedName("internalOrderId")  private String internalOrderId;
    @SerializedName("razorpayOrderId")  private String razorpayOrderId;
    @SerializedName("amount")           private long amount;
    @SerializedName("currency")         private String currency;
    @SerializedName("trainName")        private String trainName;
    @SerializedName("seatDetails")      private String seatDetails;

    public String getInternalOrderId()  { return internalOrderId; }
    public String getRazorpayOrderId()  { return razorpayOrderId; }
    public long getAmount()             { return amount; }
    public String getCurrency()         { return currency; }
    public String getTrainName()        { return trainName; }
    public String getSeatDetails()      { return seatDetails; }
}