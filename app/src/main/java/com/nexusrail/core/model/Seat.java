
package com.nexusrail.core.model;

import com.google.gson.annotations.SerializedName;
import java.util.Objects;

public class Seat {
    @SerializedName("seatId")     private String seatId;
    @SerializedName("seatNumber") private String seatNumber;
    @SerializedName("coachNumber")private String coachNumber;
    @SerializedName("coachClass") private String coachClass; // "SL","3AC","2AC","1AC"
    @SerializedName("row")        private int row;
    @SerializedName("column")     private int column;

    // Seat type for women-centric allocation
    @SerializedName("seatType")   private String seatType;
    // "WOMEN_RESERVED" | "WOMEN_PREFERRED" | "GENERAL" | "DISABLED"

    @SerializedName("occupied") private boolean occupied;
    @SerializedName("locked")   private boolean locked;
    @SerializedName("occupantGender") private String occupantGender;
    @SerializedName("nearbyWomenCount") private int nearbyWomenCount;

    public Seat() {}

    public String getSeatId()     { return seatId; }
    public String getSeatNumber() { return seatNumber; }
    public String getSeatType()   { return seatType; }
    public boolean isOccupied()   { return occupied; }
    public boolean isLocked()     { return locked; }
    public String getOccupantGender() { return occupantGender; }
    public int getNearbyWomenCount()  { return nearbyWomenCount; }
    public String getCoachNumber()    { return coachNumber; }
    public String getCoachClass()     { return coachClass; }
    public int getRow()    { return row; }
    public int getColumn() { return column; }

    public boolean isAvailable() { return !occupied && !locked; }

    public boolean isWomenSafe() {
        return "WOMEN_RESERVED".equals(seatType) || "WOMEN_PREFERRED".equals(seatType);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Seat seat = (Seat) o;
        return Objects.equals(seatId, seat.seatId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(seatId);
    }
}