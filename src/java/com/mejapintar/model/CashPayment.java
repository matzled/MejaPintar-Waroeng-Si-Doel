package com.mejapintar.model;
public class CashPayment extends PaymentMethod {
    @Override public String process(double amount) { return "CASH-" + System.currentTimeMillis(); }
    @Override public String getMethodName() { return "CASH"; }
}
