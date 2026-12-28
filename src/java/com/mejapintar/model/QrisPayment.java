package com.mejapintar.model;
public class QrisPayment extends PaymentMethod {
    @Override public String process(double amount) { return "QRIS-" + System.currentTimeMillis(); }
    @Override public String getMethodName() { return "QRIS"; }
}
