# MejaPintar — Waroeng Si Doel (Java with Ant | Tomcat 8.5 | NetBeans)

Proyek Java Web menggunakan **Java with Ant** yang disesuaikan untuk **Apache Tomcat 8.5** (Java EE 7 / Servlet 3.1 / `javax.servlet.*`, Java 8+).

## Akun Demo (Per Role)
- **Admin:** `admin@sidoel.id` / `admin123` (`Bang Doel (Admin)`)
- **Customer:** Belum tersedia akun bawaan di `mejapintar_sidoel.sql` (silakan registrasi akun baru melalui aplikasi).

## Langkah Setup & Konfigurasi di Apache NetBeans
1. Jalankan **XAMPP** (Apache & MySQL).
2. Buka **phpMyAdmin** (`http://localhost/phpmyadmin`), buat database **`mejapintar_sidoel`**, lalu pilih database tersebut dan import file **`mejapintar_sidoel.sql`** dari root folder proyek.
3. Pastikan file **`mysql-connector-j-8.4.0.jar`** (atau versi 8.0.x) tersedia di folder `lib/`.
4. Buka **Apache NetBeans** → **File** → **Open Project** → pilih folder `MejaPintar-Waroeng Si Doel`.
5. Klik kanan project → **Properties** → **Libraries** → **Add JAR/Folder** → pilih `lib/mysql-connector-j-*.jar`.
6. Klik kanan project → **Properties** → **Run** → pastikan **Server** terpilih **Apache Tomcat 8.5**.
7. Klik kanan project → **Clean and Build** → **Run**.
8. Akses aplikasi:
   - Laptop: `http://localhost:8080/MejaPintar/?table=1`
   - Perangkat lain (Wi-Fi/LAN sama): `http://<IP-LAPTOP>:8080/MejaPintar/?table=1`

<!-- Trigger SonarQube reanalysis -->
