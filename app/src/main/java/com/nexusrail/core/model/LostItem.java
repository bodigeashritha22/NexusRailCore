package com.nexusrail.core.model;

import com.google.gson.annotations.SerializedName;
import java.io.Serializable;

public class LostItem implements Serializable {
    @SerializedName("_id")          private String id;
    @SerializedName("reporterId")   private String reporterId;
    @SerializedName("reporterName") private String reporterName;
    @SerializedName("reporterEmail")private String reporterEmail;
    @SerializedName("reporterPhone")private String reporterPhone;
    @SerializedName("itemName")     private String itemName;
    @SerializedName("category")     private String category;
    @SerializedName("description")  private String description;
    @SerializedName("trainNumber")  private String trainNumber;
    @SerializedName("coachNumber")  private String coachNumber;
    @SerializedName("seatNumber")   private String seatNumber;
    @SerializedName("stationName")  private String stationName;
    @SerializedName("dateOfLoss")   private String dateOfLoss;
    @SerializedName("photoUrls")    private java.util.List<String> photoUrls;
    @SerializedName("status")       private String status;
    // "OPEN","INVESTIGATING","MATCHED","CLOSED","RETURNED"
    @SerializedName("assignedStaffId") private String assignedStaffId;
    @SerializedName("matchedItemId")   private String matchedItemId;
    @SerializedName("type")         private String type; // "LOST" | "FOUND"
    @SerializedName("createdAt")    private String createdAt;

    public LostItem() {}

    public String getId()           { return id; }
    public String getItemName()     { return itemName; }
    public String getDescription()  { return description; }
    public String getTrainNumber()  { return trainNumber; }
    public String getStatus()       { return status; }
    public String getType()         { return type; }
    public String getCategory()     { return category; }
    public java.util.List<String> getPhotoUrls() { return photoUrls; }
    public String getReporterName() { return reporterName; }
    public String getReporterEmail() { return reporterEmail; }
    public String getCoachNumber()  { return coachNumber; }
    public String getSeatNumber()   { return seatNumber; }
    public String getDateOfIncident() { return dateOfLoss; }
    public String getStationName()  { return stationName; }
    public String getCreatedAt()    { return createdAt; }
    public String getReporterId() { return reporterId; }
    public String getReporterPhone() { return reporterPhone; }
    public String getMatchedItemId() { return matchedItemId; }

    public String getTitle() {
        return itemName != null ? itemName : "Unknown Item";
    }
}