-- phpMyAdmin SQL Dump
-- version 5.2.1
-- https://www.phpmyadmin.net/
--
-- Host: 127.0.0.1
-- Generation Time: Dec 28, 2026 at 04:24 PM
-- Server version: 10.4.32-MariaDB
-- PHP Version: 8.2.12

SET SQL_MODE = "NO_AUTO_VALUE_ON_ZERO";
START TRANSACTION;
SET time_zone = "+00:00";


/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!40101 SET NAMES utf8mb4 */;

CREATE DATABASE IF NOT EXISTS `mejapintar_sidoel`;
USE `mejapintar_sidoel`;

-- --------------------------------------------------------

--
-- Table structure for table `dining_tables`
--

CREATE TABLE `dining_tables` (
  `table_number` int(11) NOT NULL,
  `capacity` int(11) NOT NULL DEFAULT 4,
  `status` enum('AVAILABLE','RESERVED') NOT NULL DEFAULT 'AVAILABLE'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

--
-- Dumping data for table `dining_tables`
--

INSERT INTO `dining_tables` (`table_number`, `capacity`, `status`) VALUES
(1, 2, 'AVAILABLE'),
(2, 4, 'AVAILABLE'),
(3, 4, 'AVAILABLE'),
(4, 6, 'AVAILABLE'),
(5, 4, 'AVAILABLE'),
(6, 2, 'AVAILABLE');

-- --------------------------------------------------------

--
-- Table structure for table `menu_items`
--

CREATE TABLE `menu_items` (
  `id` int(11) NOT NULL,
  `name` varchar(120) NOT NULL,
  `category` varchar(60) NOT NULL DEFAULT 'Menu Utama',
  `description` varchar(255) DEFAULT '',
  `price` double NOT NULL,
  `stock` int(11) NOT NULL DEFAULT 0,
  `badge` varchar(30) DEFAULT NULL,
  `image_url` varchar(255) DEFAULT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

--
-- Dumping data for table `menu_items`
--

INSERT INTO `menu_items` (`id`, `name`, `category`, `description`, `price`, `stock`, `badge`, `image_url`) VALUES
(1, 'Nasi Uduk Betawi Spesial', 'Menu Utama', 'Nasi uduk gurih dengan semur jengkol, telur balado, dan emping.', 28000, 24, 'Best Seller', 'https://i.ibb.co.com/bMgkn4nr/nasi-uduk-betawi.jpg'),
(2, 'Soto Betawi Daging', 'Menu Utama', 'Kuah santan susu gurih dengan potongan daging sapi dan tomat.', 35000, 20, 'Best Seller', 'https://i.ibb.co.com/QFFbJDSk/soto-betawi.jpg'),
(3, 'Ketoprak Si Doel', 'Menu Utama', 'Ketupat, bihun, tahu, tauge, disiram bumbu kacang ulek dadakan.', 22000, 30, NULL, 'https://i.ibb.co.com/x88Bq7rd/ketoprak.jpg'),
(4, 'Gado-Gado Siram', 'Menu Utama', 'Sayuran segar dengan lontong dan bumbu kacang khas Betawi.', 24000, 18, NULL, 'https://i.ibb.co.com/fGzcrwSM/gado-gado.jpg'),
(5, 'Kerak Telor Mini', 'Gorengan & Camilan', 'Ketan panggang gurih dengan ebi dan serundeng kelapa.', 20000, 10, 'Baru', 'https://i.ibb.co.com/JjPs7LhQ/kerak-telor.jpg'),
(6, 'Bakwan Udang (Isi 3)', 'Gorengan & Camilan', 'Bakwan renyah hangat dengan udang utuh dan sambal kacang.', 15000, 40, NULL, 'https://i.ibb.co.com/FkZZmhfs/bakwan-udang.jpg'),
(7, 'Es Selendang Mayang', 'Minuman', 'Minuman tradisional segar dengan santan dan gula aren asli.', 14000, 30, 'Best Seller', 'https://i.ibb.co.com/s9L8Cg9w/es-selendang-mayang.jpg'),
(8, 'Es Teh Manis Kampung', 'Minuman', 'Teh melati wangi dingin menyegarkan.', 6000, 50, NULL, 'https://i.ibb.co.com/p83K1NJ/es-teh-manis-kampung.jpg'),
(9, 'Bir Pletok Dingin', 'Minuman', 'Minuman rempah jahe secang non-alkohol khas Betawi.', 12000, 25, 'Baru', 'https://i.ibb.co.com/twdvMfpd/bir-pletok-dingin.jpg'),
(10, 'Paket Kenyang Si Doel', 'Paket Hemat', 'Nasi Uduk Spesial + Bakwan Udang + Es Teh Manis.', 42000, 15, 'Best Seller', 'https://i.ibb.co.com/FkkbfFBF/Paket-kenyang-si-doel.jpg');

-- --------------------------------------------------------

--
-- Table structure for table `orders`
--

CREATE TABLE `orders` (
  `id` int(11) NOT NULL,
  `order_code` varchar(30) NOT NULL,
  `customer_id` int(11) DEFAULT NULL,
  `table_number` int(11) NOT NULL,
  `status` enum('UNPAID','PAID','CLOSED','CANCELLED') NOT NULL DEFAULT 'UNPAID',
  `total_amount` double NOT NULL DEFAULT 0,
  `note` varchar(255) DEFAULT NULL,
  `created_at` datetime NOT NULL DEFAULT current_timestamp(),
  `payment_deadline` datetime NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- --------------------------------------------------------

--
-- Table structure for table `order_items`
--

CREATE TABLE `order_items` (
  `id` int(11) NOT NULL,
  `order_id` int(11) NOT NULL,
  `menu_item_id` int(11) NOT NULL,
  `quantity` int(11) NOT NULL,
  `unit_price` double NOT NULL,
  `note` varchar(150) DEFAULT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- --------------------------------------------------------

--
-- Table structure for table `payments`
--

CREATE TABLE `payments` (
  `id` int(11) NOT NULL,
  `order_id` int(11) NOT NULL,
  `method` enum('CASH','QRIS') NOT NULL,
  `amount` double NOT NULL,
  `status` enum('PENDING','COMPLETED','REFUNDED','FAILED') NOT NULL DEFAULT 'PENDING',
  `reference_code` varchar(60) DEFAULT NULL,
  `paid_at` datetime DEFAULT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- --------------------------------------------------------

--
-- Table structure for table `queue_tickets`
--

CREATE TABLE `queue_tickets` (
  `id` int(11) NOT NULL,
  `queue_date` date NOT NULL,
  `queue_number` int(11) NOT NULL,
  `customer_id` int(11) DEFAULT NULL,
  `guest_count` int(11) NOT NULL DEFAULT 1,
  `status` enum('WAITING','CALLED','SEATED','CANCELLED') NOT NULL DEFAULT 'WAITING',
  `table_number` int(11) DEFAULT NULL,
  `created_at` timestamp NOT NULL DEFAULT current_timestamp()
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- --------------------------------------------------------

--
-- Table structure for table `users`
--

CREATE TABLE `users` (
  `id` int(11) NOT NULL,
  `name` varchar(100) NOT NULL,
  `email` varchar(120) NOT NULL,
  `password_hash` varchar(255) NOT NULL,
  `role` enum('ADMIN','CUSTOMER') NOT NULL,
  `phone` varchar(25) DEFAULT NULL,
  `created_at` timestamp NOT NULL DEFAULT current_timestamp()
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

--
-- Dumping data for table `users`
--

INSERT INTO `users` (`id`, `name`, `email`, `password_hash`, `role`, `phone`, `created_at`) VALUES
(1, 'Bang Doel (Admin)', 'admin@sidoel.com', '240be518fabd2724ddb6f04eeb1da5967448d7e831c08c8fa822809f74c720a9', 'ADMIN', '081200000001', '2026-12-18 21:28:08'),
(2, 'Budi Santoso', 'budi@mail.com', '280316521b5c085784c353402138e63a9742388662535c690e77442950a033c2', 'CUSTOMER', '081234567890', '2026-12-18 21:28:08');

--
-- Indexes for dumped tables
--

--
-- Indexes for table `dining_tables`
--
ALTER TABLE `dining_tables`
  ADD PRIMARY KEY (`table_number`);

--
-- Indexes for table `menu_items`
--
ALTER TABLE `menu_items`
  ADD PRIMARY KEY (`id`);

--
-- Indexes for table `orders`
--
ALTER TABLE `orders`
  ADD PRIMARY KEY (`id`),
  ADD UNIQUE KEY `order_code` (`order_code`),
  ADD KEY `customer_id` (`customer_id`),
  ADD KEY `table_number` (`table_number`);

--
-- Indexes for table `order_items`
--
ALTER TABLE `order_items`
  ADD PRIMARY KEY (`id`),
  ADD KEY `order_id` (`order_id`),
  ADD KEY `menu_item_id` (`menu_item_id`);

--
-- Indexes for table `payments`
--
ALTER TABLE `payments`
  ADD PRIMARY KEY (`id`),
  ADD KEY `order_id` (`order_id`);

--
-- Indexes for table `queue_tickets`
--
ALTER TABLE `queue_tickets`
  ADD PRIMARY KEY (`id`),
  ADD UNIQUE KEY `uq_queue_date_number` (`queue_date`,`queue_number`),
  ADD KEY `customer_id` (`customer_id`),
  ADD KEY `table_number` (`table_number`);

--
-- Indexes for table `users`
--
ALTER TABLE `users`
  ADD PRIMARY KEY (`id`),
  ADD UNIQUE KEY `email` (`email`);

--
-- AUTO_INCREMENT for dumped tables
--

--
-- AUTO_INCREMENT for table `menu_items`
--
ALTER TABLE `menu_items`
  MODIFY `id` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=12;

--
-- AUTO_INCREMENT for table `orders`
--
ALTER TABLE `orders`
  MODIFY `id` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=6;

--
-- AUTO_INCREMENT for table `order_items`
--
ALTER TABLE `order_items`
  MODIFY `id` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=7;

--
-- AUTO_INCREMENT for table `payments`
--
ALTER TABLE `payments`
  MODIFY `id` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=5;

--
-- AUTO_INCREMENT for table `queue_tickets`
--
ALTER TABLE `queue_tickets`
  MODIFY `id` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=6;

--
-- AUTO_INCREMENT for table `users`
--
ALTER TABLE `users`
  MODIFY `id` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=3;

--
-- Constraints for dumped tables
--

--
-- Constraints for table `orders`
--
ALTER TABLE `orders`
  ADD CONSTRAINT `orders_ibfk_1` FOREIGN KEY (`customer_id`) REFERENCES `users` (`id`) ON DELETE SET NULL,
  ADD CONSTRAINT `orders_ibfk_2` FOREIGN KEY (`table_number`) REFERENCES `dining_tables` (`table_number`);

--
-- Constraints for table `order_items`
--
ALTER TABLE `order_items`
  ADD CONSTRAINT `order_items_ibfk_1` FOREIGN KEY (`order_id`) REFERENCES `orders` (`id`) ON DELETE CASCADE,
  ADD CONSTRAINT `order_items_ibfk_2` FOREIGN KEY (`menu_item_id`) REFERENCES `menu_items` (`id`);

--
-- Constraints for table `payments`
--
ALTER TABLE `payments`
  ADD CONSTRAINT `payments_ibfk_1` FOREIGN KEY (`order_id`) REFERENCES `orders` (`id`) ON DELETE CASCADE;

--
-- Constraints for table `queue_tickets`
--
ALTER TABLE `queue_tickets`
  ADD CONSTRAINT `queue_tickets_ibfk_1` FOREIGN KEY (`customer_id`) REFERENCES `users` (`id`) ON DELETE SET NULL,
  ADD CONSTRAINT `queue_tickets_ibfk_2` FOREIGN KEY (`table_number`) REFERENCES `dining_tables` (`table_number`) ON DELETE SET NULL;
COMMIT;

/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
