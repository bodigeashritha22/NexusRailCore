package com.nexusrail.core.model;

import com.google.gson.annotations.SerializedName;
import java.util.List;

public class Train {

    @SerializedName("id")          private String id;
    @SerializedName("name")        private String name;
    @SerializedName("trainNumber") private String trainNumber;
    @SerializedName("fromStation") private String fromStation;
    @SerializedName("toStation")   private String toStation;
    @SerializedName("departure")   private String departure;
    @SerializedName("arrival")     private String arrival;
    @SerializedName("duration")    private String duration;
    @SerializedName("distanceKm")  private int distanceKm;
    @SerializedName("daysRun")     private String daysRun;
    @SerializedName("trainType")   private String trainType;
    @SerializedName("status")      private String status;
    @SerializedName("classes")     private List<CoachClass> classes;
    @SerializedName("totalSeats")  private int totalSeats;
    @SerializedName("availableSeats") private int availableSeats;
    @SerializedName("baseFare")       private double baseFare;

    private LiveStatus liveStatus;

    public LiveStatus getLiveStatus() {
        return liveStatus;
    }

    public void setLiveStatus(LiveStatus liveStatus) {
        this.liveStatus = liveStatus;
    }

    public static class LiveStatus {
        @SerializedName("station")     private String station;
        @SerializedName("nextStation") private String nextStation;
        @SerializedName("delay")       private String delay;

        public LiveStatus() {}
        public String getStation()     { return station; }
        public String getNextStation() { return nextStation; }
        public String getDelay()       { return delay; }

        public void setStation(String s)     { this.station = s; }
        public void setNextStation(String n) { this.nextStation = n; }
        public void setDelay(String d)       { this.delay = d; }
    }

    public static class CoachClass {
        @SerializedName("type")          private String type;
        @SerializedName("fare")          private double fare;
        @SerializedName("totalSeats")    private int totalSeats;
        @SerializedName("availableSeats")private int availableSeats;

        public CoachClass() {}
        public String getType()           { return type; }
        public double getFare()           { return fare; }
        public int getTotalSeats()        { return totalSeats; }
        public int getAvailableSeats()    { return availableSeats; }
    }

    public Train() {}

    public String getId()           { return id; }
    public String getName()         { return name; }
    public String getTrainNumber()  { return trainNumber; }
    public String getFromStation()  { return fromStation; }
    public String getToStation()    { return toStation; }
    public String getDeparture()    { return departure; }
    public String getArrival()      { return arrival; }
    public String getDuration()     { return duration; }
    public int getDistanceKm()      { return distanceKm; }
    public String getDaysRun()      { return daysRun; }
    public String getTrainType()    { return trainType; }
    public String getStatus()       { return status; }
    public List<CoachClass> getClasses()  { return classes; }
    public int getTotalSeats()      { return totalSeats; }
    public int getAvailableSeats()  { return availableSeats; }
    public double getBaseFare()     { return baseFare; }

    public void setId(String id)                    { this.id = id; }
    public void setName(String name)                { this.name = name; }
    public void setTrainNumber(String trainNumber)  { this.trainNumber = trainNumber; }
    public void setFromStation(String fromStation)  { this.fromStation = fromStation; }
    public void setToStation(String toStation)      { this.toStation = toStation; }
    public void setDeparture(String departure)      { this.departure = departure; }
    public void setArrival(String arrival)          { this.arrival = arrival; }
    public void setDuration(String duration)        { this.duration = duration; }
    public void setStatus(String status)            { this.status = status; }
    public void setClasses(List<CoachClass> c)      { this.classes = c; }
    public void setAvailableSeats(int a)            { this.availableSeats = a; }
    public void setBaseFare(double baseFare)        { this.baseFare = baseFare; }
}