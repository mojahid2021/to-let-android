package com.mojahid.to_let.data.remote.dto;

import com.google.gson.annotations.SerializedName;

import java.util.LinkedHashMap;
import java.util.Map;

/** A saved search. Criteria keep only the filters the app's search screen supports; other keys are ignored. */
public class SavedSearchDto {
    @SerializedName("id")
    private String id;

    @SerializedName("name")
    private String name;

    @SerializedName("criteria")
    private Criteria criteria;

    @SerializedName("createdAt")
    private String createdAt;

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public Criteria getCriteria() {
        return criteria != null ? criteria : new Criteria();
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public static class Criteria {
        @SerializedName("city")
        public String city;
        @SerializedName("propertyType")
        public String propertyType;
        @SerializedName("minRent")
        public Double minRent;
        @SerializedName("maxRent")
        public Double maxRent;
        @SerializedName("bedrooms")
        public Integer bedrooms;
        @SerializedName("division")
        public String division;
        @SerializedName("district")
        public String district;
        @SerializedName("area")
        public String area;
        @SerializedName("furnishing")
        public String furnishing;
        @SerializedName("occupancy")
        public String occupancy;
        @SerializedName("petsAllowed")
        public Boolean petsAllowed;
        @SerializedName("availableBy")
        public String availableBy;
        @SerializedName("sort")
        public String sort;
        /** Comma list of amenity codes, as in the search query. */
        @SerializedName("amenities")
        public String amenities;

        /** The filters beyond the five basics, keyed like the search query parameters. */
        public Map<String, String> extras() {
            Map<String, String> map = new LinkedHashMap<>();
            put(map, "division", division);
            put(map, "district", district);
            put(map, "area", area);
            put(map, "furnishing", furnishing);
            put(map, "occupancy", occupancy);
            put(map, "petsAllowed", petsAllowed != null ? String.valueOf(petsAllowed) : null);
            put(map, "availableBy", availableBy);
            put(map, "sort", sort);
            put(map, "amenities", amenities);
            return map;
        }

        public void setExtras(Map<String, String> map) {
            division = map.get("division");
            district = map.get("district");
            area = map.get("area");
            furnishing = map.get("furnishing");
            occupancy = map.get("occupancy");
            petsAllowed = map.containsKey("petsAllowed") ? Boolean.valueOf(map.get("petsAllowed")) : null;
            availableBy = map.get("availableBy");
            sort = map.get("sort");
            amenities = map.get("amenities");
        }

        private static void put(Map<String, String> map, String key, String value) {
            if (value != null && !value.isEmpty()) map.put(key, value);
        }
    }

    /** POST body. */
    public static class CreateRequest {
        private final String name;
        private final Criteria criteria;

        public CreateRequest(String name, Criteria criteria) {
            this.name = name;
            this.criteria = criteria;
        }
    }
}
