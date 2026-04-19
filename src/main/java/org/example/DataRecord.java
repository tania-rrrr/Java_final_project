package org.example;

public class DataRecord {
    private Country country;
    private Region region;
    private HappinessData data;

    public DataRecord(Country country, Region region, HappinessData data) {
        this.country = country;
        this.region = region;
        this.data = data;
    }

    public Country getCountry() {
        return country;
    }

    public Region getRegion() {
        return region;
    }

    public HappinessData getData() {
        return data;
    }
}
