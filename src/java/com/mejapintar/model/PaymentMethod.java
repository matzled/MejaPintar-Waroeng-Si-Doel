package com.mejapintar.model;
public abstract class PaymentMethod {
    public abstract String process(double amount);
    public abstract String getMethodName();
}
