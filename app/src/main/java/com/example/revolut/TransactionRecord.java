package com.example.revolut;

public class TransactionRecord {
    public String user;
    public double amount;
    public String from;
    public String to;
    public long timestamp;

    public TransactionRecord() {}

    public TransactionRecord(String user, double amount, String from, String to, long timestamp) {
        this.user = user;
        this.amount = amount;
        this.from = from;
        this.to = to;
        this.timestamp = timestamp;
    }
}