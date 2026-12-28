-- =====================================================================
-- Script Reset Data Transaksi — MejaPintar (Waroeng Si Doel)
-- Menghapus data pesanan, item pesanan, pembayaran, dan tiket antrean,
-- lalu mengembalikan status semua meja ke AVAILABLE serta stok menu awal.
-- Data users (admin & customer) dan daftar menu (10 menu) tetap aman.
-- =====================================================================

USE `mejapintar_sidoel`;

SET FOREIGN_KEY_CHECKS = 0;

TRUNCATE TABLE `payments`;
TRUNCATE TABLE `order_items`;
TRUNCATE TABLE `orders`;
TRUNCATE TABLE `queue_tickets`;

SET FOREIGN_KEY_CHECKS = 1;

-- Kembalikan semua meja ke AVAILABLE
UPDATE `dining_tables` SET `status` = 'AVAILABLE';

-- (Opsional) Kembalikan stok awal menu sesuai mejapintar_sidoel.sql
UPDATE `menu_items` SET `stock` = CASE `id`
  WHEN 1 THEN 24
  WHEN 2 THEN 20
  WHEN 3 THEN 30
  WHEN 4 THEN 18
  WHEN 5 THEN 10
  WHEN 6 THEN 40
  WHEN 7 THEN 30
  WHEN 8 THEN 50
  WHEN 9 THEN 25
  WHEN 10 THEN 15
  ELSE `stock`
END;
