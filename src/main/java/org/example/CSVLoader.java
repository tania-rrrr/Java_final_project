package org.example;

import com.opencsv.CSVReader;

import java.io.FileReader;
import java.util.ArrayList;
import java.util.List;

public class CSVLoader {

    public static List<DataRecord> load(String file) throws Exception {
        CSVReader reader = new CSVReader(new FileReader(file));
        String[] values;
        List<DataRecord> records = new ArrayList<>();

        reader.readNext();

        while ((values = reader.readNext()) != null) {
            Country country = new Country(values[0]);
            Region region = new Region(values[1]);

            HappinessData data = new HappinessData(
                    Integer.parseInt(values[2]),
                    Double.parseDouble(values[3]),
                    Double.parseDouble(values[4]),
                    Double.parseDouble(values[5]),
                    Double.parseDouble(values[6]),
                    Double.parseDouble(values[7]),
                    Double.parseDouble(values[8]),
                    Double.parseDouble(values[9]),
                    Double.parseDouble(values[10]),
                    Double.parseDouble(values[11])
            );

            DataRecord record = new DataRecord(country, region, data);
            records.add(record);
        }

        reader.close();

        return records;
    }
}
