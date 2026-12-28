package com.mejapintar.model;
public class Receipt implements Printable {
    private final Order order;
    private final Payment payment;
    public Receipt(Order order, Payment payment) {
        this.order = order;
        this.payment = payment;
    }
    public Order getOrder() { return order; }
    public Payment getPayment() { return payment; }
    @Override
    public String toText() {
        StringBuilder sb = new StringBuilder();
        sb.append("=== MEJAPINTAR - WAROENG SI DOEL ===\n");
        sb.append("Kode Order : ").append(order.getOrderCode()).append("\n");
        sb.append("Meja       : ").append(order.getTableNumber()).append("\n");
        sb.append("Metode     : ").append(payment.getPaymentMethod() != null ? payment.getPaymentMethod().getMethodName() : "-").append("\n");
        sb.append("Referensi  : ").append(payment.getReferenceCode()).append("\n");
        sb.append("Status     : ").append(payment.getStatus()).append("\n");
        sb.append("------------------------------------\n");
        for (OrderItem item : order.getItems()) {
            sb.append(item.getMenuName()).append(" x").append(item.getQuantity())
              .append(" = Rp ").append(String.format("%,.0f", item.getSubtotal())).append("\n");
        }
        sb.append("------------------------------------\n");
        sb.append("TOTAL      : Rp ").append(String.format("%,.0f", payment.getAmount())).append("\n");
        return sb.toString();
    }
}
