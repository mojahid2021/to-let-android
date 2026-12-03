package com.mojahid.to_let.data.remote.dto;

import com.google.gson.annotations.SerializedName;

/** An approved, active rental a landlord can bill against. */
public class BillRentalDto {

    @SerializedName("bookingId")
    private String bookingId;
    @SerializedName("propertyId")
    private String propertyId;
    @SerializedName("startDate")
    private String startDate;
    @SerializedName("property")
    private Property property;
    @SerializedName("flat")
    private Flat flat;
    @SerializedName("tenant")
    private Tenant tenant;

    public String getBookingId() { return bookingId; }
    public String getPropertyId() { return propertyId; }
    public String getStartDate() { return startDate; }
    public Property getProperty() { return property; }
    public Flat getFlat() { return flat; }
    public Tenant getTenant() { return tenant; }

    public static class Property {
        @SerializedName("id")
        private String id;
        @SerializedName("title")
        private String title;
        @SerializedName("address")
        private String address;
        @SerializedName("city")
        private String city;

        public String getId() { return id; }
        public String getTitle() { return title; }
        public String getAddress() { return address; }
        public String getCity() { return city; }
    }

    public static class Flat {
        @SerializedName("id")
        private String id;
        @SerializedName("flatNumber")
        private String flatNumber;
        @SerializedName("floorNumber")
        private int floorNumber;
        @SerializedName("rentAmount")
        private double rentAmount;

        public String getId() { return id; }
        public String getFlatNumber() { return flatNumber; }
        public int getFloorNumber() { return floorNumber; }
        public double getRentAmount() { return rentAmount; }
    }

    public static class Tenant {
        @SerializedName("id")
        private String id;
        @SerializedName("firstName")
        private String firstName;
        @SerializedName("lastName")
        private String lastName;
        @SerializedName("phone")
        private String phone;

        public String getId() { return id; }
        public String getFirstName() { return firstName; }
        public String getLastName() { return lastName; }
        public String getPhone() { return phone; }
    }
}
