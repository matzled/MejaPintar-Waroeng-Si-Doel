package com.mejapintar.model;
import com.mejapintar.model.enums.UserRole;
public class Customer extends User {
    private static final long serialVersionUID = 1L;
    private String phone;
    public Customer() { setRole(UserRole.CUSTOMER); }
    public Customer(int id, String name, String email, String passwordHash, String phone) {
        super(id, name, email, passwordHash, UserRole.CUSTOMER);
        this.phone = phone;
    }
    @Override
    public String showMenu() {
        return "Menu Pelanggan: Pilih Meja, Ambil Antrean, Pesan Makanan & Riwayat";
    }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
}
