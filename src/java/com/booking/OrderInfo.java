package com.booking;

public class OrderInfo {
    public String customerName;
    public String bookingDate;
    public double amount;

    public OrderInfo(String customerName, String bookingDate, double amount) {
        this.customerName = customerName;
        this.bookingDate = bookingDate;
        this.amount = amount;
    }
}