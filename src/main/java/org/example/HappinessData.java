package org.example;

public class HappinessData {
    public int rank;
    public double score;
    public double standardError;
    public double gdp;
    public double family;
    public double health;
    public double freedom;
    public double trust;
    public double generosity;
    public double dystopiaResidual;

    public HappinessData(int rank, double score,
                         double standardError, double gdp, double family,
                         double health, double freedom, double trust,
                         double generosity, double dystopiaResidual) {
        this.rank = rank;
        this.score = score;
        this.standardError = standardError;
        this.gdp = gdp;
        this.family = family;
        this.health = health;
        this.freedom = freedom;
        this.trust = trust;
        this.generosity = generosity;
        this.dystopiaResidual = dystopiaResidual;
    }
}

