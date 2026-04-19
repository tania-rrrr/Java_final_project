package org.example;

import java.util.Arrays;
import java.util.List;

public class Main {
    public static void main(String[] args) throws Exception {

        List<DataRecord> records = CSVLoader.load("data.csv");

        DBHandler.connect();
        DBHandler.createTables();

        for (DataRecord r : records) {
            Region region = r.getRegion();
            Country country = r.getCountry();
            HappinessData data = r.getData();

            int regionId = DBHandler.getOrCreateRegion(region.name);
            int countryId = DBHandler.insertCountry(country.name, regionId);
            DBHandler.insertHappinessData(countryId, data.rank, data.score, data.standardError, data.gdp,
                    data.family, data.health, data.freedom, data.trust, data.generosity,
                    data.dystopiaResidual);
        }

        DBHandler.printMaxGDPByRegions(Arrays.asList("Latin America and Caribbean", "Eastern Asia"));

        DBHandler.printMostAverageCountryByRegions(Arrays.asList("Western Europe", "North America"));

        DBHandler.showGDPDistributionChart();

        DBHandler.disconnect();
    }
}

