package com.mejapintar.model;
import com.mejapintar.model.enums.OrderStatus;
import java.util.List;
public class TransactionReport implements Printable {
    private final List<Order> orders;
    public TransactionReport(List<Order> orders) { this.orders = orders; }
    public int getTotalOrders() { return orders == null ? 0 : orders.size(); }
    public double getTotalRevenue() {
        if (orders == null) return 0;
        double total = 0;
        for (Order o : orders) {
            if (o.getStatus() == OrderStatus.PAID) total += o.getTotalAmount();
        }
        return total;
    }
    @Override
    public String toText() {
        return "Laporan Transaksi MejaPintar\n"
                + "Total Pesanan    : " + getTotalOrders() + "\n"
                + "Total Pendapatan : Rp " + String.format("%,.0f", getTotalRevenue());
    }
}
