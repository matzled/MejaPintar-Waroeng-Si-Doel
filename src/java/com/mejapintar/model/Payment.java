package com.mejapintar.model;
import com.mejapintar.model.enums.PaymentStatus;
import java.time.LocalDateTime;
public class Payment {
    private int id;
    private int orderId;
    private double amount;
    private PaymentStatus status;
    private PaymentMethod paymentMethod;
    private String referenceCode;
    private LocalDateTime paidAt;
    public Payment() { this.status = PaymentStatus.PENDING; }
    public Receipt execute(Order order) {
        this.amount = order.getTotalAmount();
        this.referenceCode = paymentMethod.process(this.amount);
        this.status = PaymentStatus.COMPLETED;
        this.paidAt = LocalDateTime.now();
        return new Receipt(order, this);
    }
    public void refund() {
        if (this.status == PaymentStatus.COMPLETED) this.status = PaymentStatus.REFUNDED;
    }
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public int getOrderId() { return orderId; }
    public void setOrderId(int orderId) { this.orderId = orderId; }
    public double getAmount() { return amount; }
    public void setAmount(double amount) { this.amount = amount; }
    public PaymentStatus getStatus() { return status; }
    public void setStatus(PaymentStatus status) { this.status = status; }
    public PaymentMethod getPaymentMethod() { return paymentMethod; }
    public void setPaymentMethod(PaymentMethod paymentMethod) { this.paymentMethod = paymentMethod; }
    public String getReferenceCode() { return referenceCode; }
    public void setReferenceCode(String referenceCode) { this.referenceCode = referenceCode; }
    public LocalDateTime getPaidAt() { return paidAt; }
    public void setPaidAt(LocalDateTime paidAt) { this.paidAt = paidAt; }
}
