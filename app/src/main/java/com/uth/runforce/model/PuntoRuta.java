package com.uth.runforce.model;

public class PuntoRuta {
    private double lat;
    private double lng;
    private String timestamp;

    public PuntoRuta() {
    }

    public PuntoRuta(double lat, double lng, String timestamp) {
        this.lat = lat;
        this.lng = lng;
        this.timestamp = timestamp;
    }

    public double getLat() {
        return lat;
    }

    public double getLng() {
        return lng;
    }

    public String getTimestamp() {
        return timestamp;
    }
}
