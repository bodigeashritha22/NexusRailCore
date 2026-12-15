package com.nexusrail.core.model;

import com.google.gson.annotations.SerializedName;

public class User {
    @SerializedName("_id")    private String id;
    @SerializedName("uid")    private String uid;
    @SerializedName("name")   private String name;
    @SerializedName("email")  private String email;
    @SerializedName("phone")  private String phone;
    @SerializedName("gender") private String gender; // "male","female","other"
    @SerializedName("role")   private String role;   // "user","admin","staff"
    @SerializedName("photoUrl") private String photoUrl;
    @SerializedName("isEmailVerified") private boolean emailVerified;
    @SerializedName("isPhoneVerified") private boolean phoneVerified;
    @SerializedName("totalTrips") private int totalTrips;
    @SerializedName("rating")     private double rating;
    @SerializedName("awards")     private int awards;
    @SerializedName("age")        private int age;
    @SerializedName("staffStation") private String staffStation;

    public User() {}

    // Getters
    public String getId()        { return id; }
    public String getUid()       { return uid; }
    public String getName()      { return name; }
    public String getEmail()     { return email; }
    public String getPhone()     { return phone; }
    public String getGender()    { return gender; }
    public String getRole()      { return role; }
    public String getPhotoUrl()  { return photoUrl; }
    public boolean isEmailVerified() { return emailVerified; }
    public int getTotalTrips()   { return totalTrips; }
    public double getRating()    { return rating; }
    public int getAwards()       { return awards; }
    public int getAge()          { return age; }
    public String getStaffStation() { return staffStation; }

    // Setters
    public void setId(String id)       { this.id = id; }
    public void setName(String name)   { this.name = name; }
    public void setEmail(String email) { this.email = email; }
    public void setGender(String g)    { this.gender = g; }
    public void setAge(int age)        { this.age = age; }
    public void setRole(String role)   { this.role = role; }
    public void setStaffStation(String staffStation) { this.staffStation = staffStation; }
}