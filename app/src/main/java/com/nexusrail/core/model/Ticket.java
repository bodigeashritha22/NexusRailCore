package com.nexusrail.core.model;

import com.google.gson.annotations.SerializedName;

public class Ticket {

    @SerializedName("id")               private String id;
    @SerializedName("userId")           private String userId;
    @SerializedName("trainId")          private String trainId;
    @SerializedName("trainName")        private String trainName;
    @SerializedName("trainNumber")      private String trainNumber;
    @SerializedName("fromStation")      private String fromStation;
    @SerializedName("toStation")        private String toStation;
    @SerializedName("journeyDate")      private String journeyDate;
    @SerializedName("pnrNumber")        private String pnrNumber;
    @SerializedName("seatNumber")       private String seatNumber;
    @SerializedName("coachNumber")      private String coachNumber;
    @SerializedName("coachClass")       private String coachClass;
    @SerializedName("fare")             private double fare;
    @SerializedName("passengerName")    private String passengerName;
    @SerializedName("passengerAge")     private int passengerAge;
    @SerializedName("passengerGender")  private String passengerGender;
    @SerializedName("paymentStatus")    private String paymentStatus;
    @SerializedName("bookingStatus")    private String bookingStatus;
    @SerializedName("razorpayPaymentId")private String razorpayPaymentId;
    @SerializedName("bookedAt")         private String bookedAt;
    @SerializedName("departure")        private String departure;
    @SerializedName("arrival")          private String arrival;
    @SerializedName("duration")         private String duration;
    @SerializedName("seatType")         private String seatType;
    @SerializedName("quota")            private String quota;
    @SerializedName("boardingStation")  private String boardingStation;
    @SerializedName("fromStationCode")  private String fromStationCode;
    @SerializedName("toStationCode")    private String toStationCode;

    public Ticket() {}

    public String getId()               { return id; }
    public String getUserId()           { return userId; }
    public String getTrainId()          { return trainId; }
    public String getTrainName()        { return trainName; }
    public String getTrainNumber()      { return trainNumber; }
    public String getFromStation()      { return fromStation; }
    public String getToStation()        { return toStation; }
    public String getJourneyDate()      { return journeyDate; }
    public String getPnrNumber()        { return pnrNumber; }
    public String getSeatNumber()       { return seatNumber; }
    public String getCoachNumber()      { return coachNumber; }
    public String getCoachClass()       { return coachClass; }
    public double getFare()             { return fare; }
    public String getPassengerName()    { return passengerName; }
    public int getPassengerAge()        { return passengerAge; }
    public String getPassengerGender()  { return passengerGender; }
    public String getPaymentStatus()    { return paymentStatus; }
    public String getBookingStatus()    { return bookingStatus; }
    public String getRazorpayPaymentId(){ return razorpayPaymentId; }
    public String getBookedAt()         { return bookedAt; }
    public String getDeparture()        { return departure; }
    public String getArrival()          { return arrival; }
    public String getDuration()         { return duration; }
    public String getSeatType()         { return seatType; }
    public String getQuota()            { return quota; }
    public String getBoardingStation()  { return boardingStation; }

    public void setId(String id)                       { this.id = id; }
    public void setPnrNumber(String pnr)               { this.pnrNumber = pnr; }
    public void setBookingStatus(String s)             { this.bookingStatus = s; }
    public void setTrainName(String n)                 { this.trainName = n; }
    public void setTrainNumber(String n)               { this.trainNumber = n; }
    public void setFromStation(String f)               { this.fromStation = f; }
    public void setToStation(String t)                 { this.toStation = t; }
    public void setJourneyDate(String d)               { this.journeyDate = d; }
    public void setSeatNumber(String s)                { this.seatNumber = s; }
    public void setCoachNumber(String c)               { this.coachNumber = c; }
    public void setCoachClass(String c)                { this.coachClass = c; }
    public void setFare(double f)                      { this.fare = f; }
    public void setPassengerName(String n)             { this.passengerName = n; }
    public void setPassengerGender(String g)           { this.passengerGender = g; }
    public void setPaymentStatus(String p)             { this.paymentStatus = p; }
    public void setSeatType(String s)                  { this.seatType = s; }
    public void setDeparture(String d)                 { this.departure = d; }
    public void setArrival(String a)                   { this.arrival = a; }
    public void setDuration(String d)                  { this.duration = d; }
    public void setQuota(String q)                     { this.quota = q; }
    public void setBoardingStation(String b)           { this.boardingStation = b; }
    
    public String getFromStationCode() { return fromStationCode; }
    public void setFromStationCode(String c) { this.fromStationCode = c; }
    
    public String getToStationCode() { return toStationCode; }
    public void setToStationCode(String c) { this.toStationCode = c; }

    public boolean isConfirmed() {
        return "CONFIRMED".equalsIgnoreCase(bookingStatus)
                && "PAID".equalsIgnoreCase(paymentStatus);
    }
}
