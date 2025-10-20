package app.models;

public class OvertimeDetail {
    private final String date;
    private final String type; // "Normal Overtime" or "Friday Double"
    private final double hours;
    private final double rate;
    private final double amount;

    public OvertimeDetail(String date, String type, double hours, double rate, double amount) {
        this.date = date;
        this.type = type;
        this.hours = hours;
        this.rate = rate;
        this.amount = amount;
    }

    // Getters
    public String getDate() { return date; }
    public String getType() { return type; }
    public double getHours() { return hours; }
    public double getRate() { return rate; }
    public double getAmount() { return amount; }
}