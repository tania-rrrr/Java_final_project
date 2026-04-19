package org.example;

import org.jfree.chart.ChartFactory;
import org.jfree.chart.ChartPanel;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.plot.CategoryPlot;
import org.jfree.chart.plot.PlotOrientation;
import org.jfree.chart.renderer.category.StackedBarRenderer;
import org.jfree.data.category.DefaultCategoryDataset;

import javax.swing.*;
import java.sql.*;
import java.util.Collections;
import java.util.List;

public class DBHandler {
    public static Connection conn;

    public static void connect() throws SQLException {
        conn = DriverManager.getConnection("jdbc:sqlite:countries_db.s3db");
        System.out.println("База Подключена!");
    }

    public static void createTables() throws SQLException {

        try (Statement statmt = conn.createStatement()) {

            statmt.execute("PRAGMA foreign_keys = OFF;");

            statmt.executeUpdate("DELETE FROM happiness_data");
            statmt.executeUpdate("DELETE FROM countries");
            statmt.executeUpdate("DELETE FROM regions");

            statmt.executeUpdate("DELETE FROM sqlite_sequence WHERE name='happiness_data'");
            statmt.executeUpdate("DELETE FROM sqlite_sequence WHERE name='countries'");
            statmt.executeUpdate("DELETE FROM sqlite_sequence WHERE name='regions'");

            statmt.execute("PRAGMA foreign_keys = ON;");

            statmt.execute(
                    "CREATE TABLE IF NOT EXISTS regions (" +
                            "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                            "name TEXT UNIQUE)"
            );

            statmt.execute(
                    "CREATE TABLE IF NOT EXISTS countries (" +
                            "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                            "name TEXT UNIQUE, " +
                            "region_id INTEGER NOT NULL, " +
                            "FOREIGN KEY (region_id) REFERENCES regions(id))"
            );

            statmt.execute(
                    "CREATE TABLE IF NOT EXISTS happiness_data (" +
                            "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                            "country_id INTEGER NOT NULL, " +
                            "rank INTEGER NOT NULL, " +
                            "score REAL NOT NULL, " +
                            "standard_error REAL, " +
                            "gdp REAL, " +
                            "family REAL, " +
                            "health REAL, " +
                            "freedom REAL, " +
                            "trust REAL, " +
                            "generosity REAL, " +
                            "dystopia_residual REAL, " +
                            "FOREIGN KEY (country_id) REFERENCES countries(id))"
            );
        }

        System.out.println("Таблицы созданы.");
    }


    public static int getOrCreateRegion(String name) throws SQLException {

        String select = "SELECT id FROM regions WHERE name = ?";
        try (PreparedStatement ps = conn.prepareStatement(select)) {
            ps.setString(1, name);
            ResultSet rs = ps.executeQuery();

            if (rs.next()) {
                return rs.getInt("id");
            }
        }

        String insert = "INSERT INTO regions (name) VALUES (?)";
        try (PreparedStatement ps = conn.prepareStatement(insert, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, name);
            ps.executeUpdate();

            ResultSet rs = ps.getGeneratedKeys();
            if (rs.next()) {
                return rs.getInt(1);
            }
        }

        throw new SQLException("Ошибка создания региона");
    }


    public static int insertCountry(String countryName, int regionId) throws SQLException {

        String sql = "INSERT INTO countries (name, region_id) VALUES (?, ?)";

        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, countryName);
            ps.setInt(2, regionId);
            ps.executeUpdate();

            ResultSet rs = ps.getGeneratedKeys();
            if (rs.next()) {
                return rs.getInt(1);
            }
        }

        throw new SQLException("Ошибка создания страны");
    }


    public static void insertHappinessData(int countryId, int rank, double score, double standardError,
                                           double gdp, double family, double health, double freedom, double trust,
                                           double generosity, double dystopiaResidual) throws SQLException {

        String sql = "INSERT INTO happiness_data " +
                "(country_id, rank, score, standard_error, gdp, family, health, " +
                "freedom, trust, generosity, dystopia_residual) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, countryId);
            ps.setInt(2, rank);
            ps.setDouble(3, score);
            ps.setDouble(4, standardError);
            ps.setDouble(5, gdp);
            ps.setDouble(6, family);
            ps.setDouble(7, health);
            ps.setDouble(8, freedom);
            ps.setDouble(9, trust);
            ps.setDouble(10, generosity);
            ps.setDouble(11, dystopiaResidual);

            ps.executeUpdate();
        }
    }

    public static void showGDPDistributionChart() throws SQLException {

        int bins = 5;

        String sql =
                "WITH stats AS ( " +
                        "    SELECT MIN(gdp) AS min_gdp, MAX(gdp) AS max_gdp FROM happiness_data " +
                        "), " +
                        "binned AS ( " +
                        "    SELECT r.name AS region, h.gdp, stats.min_gdp, stats.max_gdp, " +
                        "           CAST((h.gdp - stats.min_gdp) / ((stats.max_gdp - stats.min_gdp) / " + bins + ") AS INTEGER) AS bin " +
                        "    FROM happiness_data h " +
                        "    JOIN countries c ON h.country_id = c.id " +
                        "    JOIN regions r ON c.region_id = r.id, stats " +
                        ") " +
                        "SELECT bin, region, COUNT(*) as count " +
                        "FROM binned " +
                        "GROUP BY bin, region " +
                        "ORDER BY bin";

        DefaultCategoryDataset dataset = new DefaultCategoryDataset();

        double minGDP = 0;
        double maxGDP = 0;

        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT MIN(gdp), MAX(gdp) FROM happiness_data");
             ResultSet rs = ps.executeQuery()) {

            if (rs.next()) {
                minGDP = rs.getDouble(1);
                maxGDP = rs.getDouble(2);
            }
        }

        double binSize = (maxGDP - minGDP) / bins;

        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                int bin = rs.getInt("bin");
                String region = rs.getString("region");

                double from = minGDP + bin * binSize;
                double to = from + binSize;

                String label = String.format("%.2f - %.2f", from, to);

                dataset.addValue(
                        rs.getInt("count"),
                        region,
                        label
                );
            }
        }

        JFreeChart chart = ChartFactory.createStackedBarChart(
                "Распределение стран по GDP",
                "Диапазон GDP",
                "Количество стран",
                dataset,
                PlotOrientation.VERTICAL,
                true, true, false
        );

        CategoryPlot plot = chart.getCategoryPlot();
        plot.setRangeGridlinesVisible(true);

        StackedBarRenderer renderer = (StackedBarRenderer) plot.getRenderer();
        renderer.setMaximumBarWidth(0.15);

        JFrame frame = new JFrame("GDP Distribution");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(900, 600);
        frame.add(new ChartPanel(chart));
        frame.setVisible(true);
    }

    public static void printMaxGDPByRegions(List<String> regions) throws SQLException {

        if (regions == null || regions.isEmpty()) {
            System.out.println("Список регионов пуст");
            return;
        }

        String placeholders = String.join(",", Collections.nCopies(regions.size(), "?"));

        String sql =
                "SELECT c.name, r.name AS region, h.gdp " +
                        "FROM happiness_data h " +
                        "JOIN countries c ON h.country_id = c.id " +
                        "JOIN regions r ON c.region_id = r.id " +
                        "WHERE r.name IN (" + placeholders + ") " +
                        "ORDER BY h.gdp DESC " +
                        "LIMIT 1";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {

            for (int i = 0; i < regions.size(); i++) {
                ps.setString(i + 1, regions.get(i));
            }

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    System.out.println("Максимальный GDP по регионам:" + regions + ": " +
                            rs.getString("name") + " (" +
                                    rs.getString("region") + ") : " +
                                    rs.getDouble("gdp")
                    );
                } else {
                    System.out.println("Нет данных для заданных регионов");
                }
            }
        }
    }

    public static void printMostAverageCountryByRegions(List<String> regions) throws SQLException {

        if (regions == null || regions.isEmpty()) {
            System.out.println("Список регионов пуст");
            return;
        }

        String placeholders = String.join(",", Collections.nCopies(regions.size(), "?"));

        String sql =
                "SELECT c.name, r.name AS region " +
                        "FROM countries c " +
                        "JOIN regions r ON c.region_id = r.id " +
                        "JOIN happiness_data h ON h.country_id = c.id " +
                        "JOIN ( " +
                        "    SELECT " +
                        "           AVG(h.gdp) AS avg_gdp, " +
                        "           AVG(h.family) AS avg_family, " +
                        "           AVG(h.health) AS avg_health, " +
                        "           AVG(h.freedom) AS avg_freedom, " +
                        "           AVG(h.trust) AS avg_trust, " +
                        "           AVG(h.generosity) AS avg_generosity " +
                        "    FROM countries c " +
                        "    JOIN regions r ON c.region_id = r.id " +
                        "    JOIN happiness_data h ON h.country_id = c.id " +
                        "    WHERE r.name IN (" + placeholders + ") " +
                        ") avg_data " +
                        "WHERE r.name IN (" + placeholders + ") " +
                        "ORDER BY ( " +
                        "    ABS(h.gdp - avg_data.avg_gdp) + " +
                        "    ABS(h.family - avg_data.avg_family) + " +
                        "    ABS(h.health - avg_data.avg_health) + " +
                        "    ABS(h.freedom - avg_data.avg_freedom) + " +
                        "    ABS(h.trust - avg_data.avg_trust) + " +
                        "    ABS(h.generosity - avg_data.avg_generosity) " +
                        ") ASC " +
                        "LIMIT 1";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {

            int index = 1;

            for (String region : regions) {
                ps.setString(index++, region);
            }

            for (String region : regions) {
                ps.setString(index++, region);
            }

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    System.out.println(
                            "Самая средняя страна среди регионов " + regions + ": " +
                                    rs.getString("name") + " (" + rs.getString("region") + ")"
                    );
                } else {
                    System.out.println("Нет данных для заданных регионов");
                }
            }
        }
    }

    public static void disconnect() {
        try {
            if (conn != null && !conn.isClosed()) {
                conn.close();
            }
            System.out.println("Соединение закрыто");
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
}
