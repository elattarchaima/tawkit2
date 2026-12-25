package com.tawkit.model;

public class Mosque {

    private int id;
    private String name;
    private String city;
    private String address;
    private String country;
    private double latitude;
    private double longitude;
    private String timezone;

    public Mosque() {
    }

    public Mosque(int id, String name, String city, String address, String country,
                  double latitude, double longitude, String timezone) {
        this.id = id;
        this.name = name;
        this.city = city;
        this.address = address;
        this.country = country;
        this.latitude = latitude;
        this.longitude = longitude;
        this.timezone = timezone;
    }

    /** Met à jour toutes les informations de la mosquée en une seule fois. */
    public void updateInfo(String name, String city, String address, String country,
                           double latitude, double longitude, String timezone) {
        this.name = name;
        this.city = city;
        this.address = address;
        this.country = country;
        this.latitude = latitude;
        this.longitude = longitude;
        this.timezone = timezone;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }

    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }

    public String getCountry() { return country; }
    public void setCountry(String country) { this.country = country; }

    public double getLatitude() { return latitude; }
    public void setLatitude(double latitude) { this.latitude = latitude; }

    public double getLongitude() { return longitude; }
    public void setLongitude(double longitude) { this.longitude = longitude; }

    public String getTimezone() { return timezone; }
    public void setTimezone(String timezone) { this.timezone = timezone; }

    @Override
    public String toString() {
        return "Mosque [id=" + id + ", name=" + name + ", city=" + city
                + ", address=" + address + ", country=" + country
                + ", lat=" + latitude + ", lon=" + longitude
                + ", timezone=" + timezone + "]";
    }
}
