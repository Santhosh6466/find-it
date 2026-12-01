package com.lostfound.backend.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.*;
import org.springframework.data.mongodb.core.geo.GeoJsonPoint;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@JsonIgnoreProperties(ignoreUnknown = true)
public class Location {

    private String address;

    private Double latitude;

    private Double longitude;

    private GeoJsonPoint geoPoint;

    public Location(String address) {
        this.address = address;
    }

    public Location(String address, Double latitude, Double longitude) {
        this.address = address;
        this.latitude = latitude;
        this.longitude = longitude;
        syncGeoPoint();
    }

    public Double getLatitude() {
        if (latitude != null) {
            return latitude;
        }
        if (geoPoint != null) {
            return geoPoint.getY();
        }
        return null;
    }

    public Double getLongitude() {
        if (longitude != null) {
            return longitude;
        }
        if (geoPoint != null) {
            return geoPoint.getX();
        }
        return null;
    }

    public void setLatitude(Double latitude) {
        this.latitude = latitude;
        syncGeoPoint();
    }

    public void setLongitude(Double longitude) {
        this.longitude = longitude;
        syncGeoPoint();
    }

    public void syncGeoPoint() {
        if (isValidCoordinate(this.latitude, this.longitude)) {
            // IMPORTANT: GeoJSON Point coordinates are [longitude, latitude]
            this.geoPoint = new GeoJsonPoint(this.longitude, this.latitude);
        }
    }

    public static boolean isValidCoordinate(Double latitude, Double longitude) {
        if (latitude == null || longitude == null) {
            return false;
        }
        return latitude >= -90.0 && latitude <= 90.0 && longitude >= -180.0 && longitude <= 180.0;
    }
}
