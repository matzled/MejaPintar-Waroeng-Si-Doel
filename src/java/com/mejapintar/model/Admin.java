package com.mejapintar.model;
import com.mejapintar.model.enums.UserRole;
public class Admin extends User {
    private static final long serialVersionUID = 1L;
    public Admin() { setRole(UserRole.ADMIN); }
    public Admin(int id, String name, String email, String passwordHash) {
        super(id, name, email, passwordHash, UserRole.ADMIN);
    }
    @Override
    public String showMenu() {
        return "Dashboard Admin: Kelola Menu, Stok, Meja, Antrean, Pembayaran & Laporan";
    }
}
