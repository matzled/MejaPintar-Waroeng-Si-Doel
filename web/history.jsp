<%@ page contentType="text/html;charset=UTF-8" %>
<%@ page import="java.util.*, java.time.format.DateTimeFormatter, com.mejapintar.model.*, com.mejapintar.model.enums.*" %>
<%
  String ctx = request.getContextPath();
  List<Order> orders = (List<Order>) request.getAttribute("orders");
  if (orders == null) orders = new ArrayList<>();
  String lastReceipt = (String) session.getAttribute("lastReceipt");
  if (lastReceipt != null) session.removeAttribute("lastReceipt");
  DateTimeFormatter iso = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
  User user = (User) session.getAttribute("user");
%>
<!DOCTYPE html>
<html lang="id">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>Riwayat Pesanan — Waroeng Si Doel</title>
  <link rel="icon" type="image/png" href="<%= ctx %>/assets/img/logo-sidoel.png">
  <link rel="stylesheet" href="<%= ctx %>/assets/css/style.css?v=9">
</head>
<body>
<header class="topbar">
  <div class="topbar-inner">
    <a href="<%= ctx %>/menu" class="brand-group">
      <img src="<%= ctx %>/assets/img/logo-sidoel.png" alt="Logo Waroeng Si Doel" class="brand-logo">
      <div class="brand">
        <h1>Waroeng Si Doel</h1>
        <small>Riwayat Pesanan</small>
      </div>
    </a>
    <nav class="nav-links" aria-label="Navigasi utama">
      <a class="nav-link" href="<%= ctx %>/menu">Menu</a>
      <% if (user != null && user.getRole() == UserRole.ADMIN) { %>
        <a class="nav-link" href="<%= ctx %>/queue">Antrean</a>
      <% } %>
      <a class="nav-link active" href="<%= ctx %>/order?view=history">Riwayat</a>
    </nav>
  </div>
</header>
<main class="container">
  <% String msg = (String) session.getAttribute("flashMsg"); if (msg != null) { session.removeAttribute("flashMsg"); %>
    <div class="alert"><%= msg %></div>
  <% } %>
  <% String err = (String) session.getAttribute("flashErr"); if (err != null) { session.removeAttribute("flashErr"); %>
    <div class="alert alert-err"><%= err %></div>
  <% } %>

  <div class="page-header">
    <div>
      <h2>Riwayat Pesanan</h2>
      <p>Pantau status transaksi dan selesaikan pembayaran pesanan Anda.</p>
    </div>
    <a href="<%= ctx %>/menu" class="btn btn-outline btn-sm">&larr; Kembali ke Menu</a>
  </div>

  <% if (lastReceipt != null) { %>
    <div class="card" style="margin-bottom:16px;">
      <h3 class="section-heading">Bukti Pembayaran (Receipt)</h3>
      <pre class="receipt"><%= lastReceipt %></pre>
    </div>
  <% } %>
  <div class="card" style="padding:0; overflow-x:auto;">
    <div style="padding:16px 18px 12px; border-bottom:1px solid var(--border);">
      <h3 class="section-heading" style="margin-bottom:0;">Daftar Transaksi</h3>
    </div>
    <table>
      <thead>
        <tr>
          <th>Kode</th><th>Meja</th><th>Total</th><th>Status</th><th>Batas Waktu (30 mnt)</th><th>Aksi</th>
        </tr>
      </thead>
      <tbody>
        <% for (Order o : orders) { %>
          <tr>
            <td><strong><%= o.getOrderCode() %></strong></td>
            <td>Meja <%= o.getTableNumber() %></td>
            <td class="num"><strong>Rp <%= String.format("%,.0f", o.getTotalAmount()).replace(',', '.') %></strong></td>
            <td><span class="pill-status"><%= o.getStatus() %></span></td>
            <td class="num">
              <% if (o.getStatus() == OrderStatus.UNPAID && o.getPaymentDeadline() != null) { %>
                <span data-deadline="<%= o.getPaymentDeadline().format(iso) %>">Menghitung...</span>
              <% } else { %> &mdash; <% } %>
            </td>
            <td>
              <% if (o.getStatus() == OrderStatus.UNPAID) { %>
                <div class="action-row">
                  <form method="post" action="<%= ctx %>/order">
                    <input type="hidden" name="action" value="pay">
                    <input type="hidden" name="orderId" value="<%= o.getId() %>">
                    <input type="hidden" name="method" value="CASH">
                    <button class="btn btn-primary btn-sm">Bayar Cash</button>
                  </form>
                  <form method="post" action="<%= ctx %>/order">
                    <input type="hidden" name="action" value="pay">
                    <input type="hidden" name="orderId" value="<%= o.getId() %>">
                    <input type="hidden" name="method" value="QRIS">
                    <button class="btn btn-accent btn-sm">Bayar QRIS</button>
                  </form>
                  <form method="post" action="<%= ctx %>/order">
                    <input type="hidden" name="action" value="cancel">
                    <input type="hidden" name="orderId" value="<%= o.getId() %>">
                    <button class="btn btn-outline btn-sm">Batal</button>
                  </form>
                </div>
              <% } else { %> &mdash; <% } %>
            </td>
          </tr>
        <% } %>
      </tbody>
    </table>
  </div>
</main>
<script src="<%= ctx %>/assets/js/app.js?v=9"></script>
</body>
</html>
