<%@ page contentType="text/html;charset=UTF-8" %>
<%@ page import="java.util.*, java.time.format.DateTimeFormatter, com.mejapintar.model.*, com.mejapintar.model.enums.*" %>
<%
  String ctx = request.getContextPath();
  List<MenuItem> menus = (List<MenuItem>) request.getAttribute("menus");
  List<DiningTable> tables = (List<DiningTable>) request.getAttribute("tables");
  List<QueueTicket> queues = (List<QueueTicket>) request.getAttribute("queues");
  List<Order> orders = (List<Order>) request.getAttribute("orders");
  TransactionReport report = (TransactionReport) request.getAttribute("report");
  DateTimeFormatter tf = DateTimeFormatter.ofPattern("dd/MM HH:mm");
%>
<!DOCTYPE html>
<html lang="id">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>Dashboard Admin — Waroeng Si Doel</title>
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
        <small>Dashboard Admin</small>
      </div>
    </a>
    <nav class="nav-links" aria-label="Navigasi admin">
      <a class="nav-link" href="<%= ctx %>/queue">Papan Antrean</a>
      <a class="nav-link" href="<%= ctx %>/menu">Halaman Customer</a>
      <span class="nav-divider" aria-hidden="true"></span>
      <a class="btn btn-outline btn-sm" href="<%= ctx %>/logout">Logout</a>
    </nav>
  </div>
</header>
<main class="container" style="display:grid; gap:18px;">
  <% String flashMsg = (String) session.getAttribute("flashMsg"); if (flashMsg != null) { session.removeAttribute("flashMsg"); %>
    <div class="alert" style="margin-bottom:0;"><%= flashMsg %></div>
  <% } %>
  <% String flashErr = (String) session.getAttribute("flashErr"); if (flashErr != null) { session.removeAttribute("flashErr"); %>
    <div class="alert alert-err" style="margin-bottom:0;"><%= flashErr %></div>
  <% } %>

  <div class="kpi-grid">
    <div class="kpi-card">
      <div class="kpi-label">Total Pesanan</div>
      <div class="kpi-value"><%= report != null ? report.getTotalOrders() : 0 %></div>
    </div>
    <div class="kpi-card">
      <div class="kpi-label">Total Pendapatan (PAID)</div>
      <div class="kpi-value">Rp <%= report != null ? String.format("%,.0f", report.getTotalRevenue()).replace(',', '.') : "0" %></div>
    </div>
    <div class="kpi-card">
      <div class="kpi-label">Total Antrean</div>
      <div class="kpi-value"><%= queues != null ? queues.size() : 0 %></div>
    </div>
    <div class="kpi-card">
      <div class="kpi-label">Jumlah Menu</div>
      <div class="kpi-value"><%= menus != null ? menus.size() : 0 %></div>
    </div>
  </div>

  <!-- Kelola Antrean Pengunjung -->
  <div class="card" style="padding:0; overflow-x:auto;">
    <div style="padding:16px 18px 12px; border-bottom:1px solid var(--border);">
      <h2 class="section-heading" style="margin-bottom:0;">Kelola Antrean Pengunjung</h2>
    </div>
    <% if (queues == null || queues.isEmpty()) { %>
      <p style="font-size:13px; color:var(--text-muted); padding:20px 18px;">Belum ada tiket antrean saat ini.</p>
    <% } else { %>
      <table>
        <thead><tr><th>Tiket</th><th>Tamu</th><th>Waktu</th><th>Meja</th><th>Status</th><th>Aksi</th></tr></thead>
        <tbody>
        <% for (QueueTicket q : queues) {
             String qs = q.getStatus().name().toLowerCase();
        %>
          <tr>
            <td class="num"><strong>#<%= String.format("%02d", q.getQueueNumber()) %></strong></td>
            <td class="num"><%= q.getGuestCount() %> org</td>
            <td class="num"><%= q.getCreatedAt() != null ? q.getCreatedAt().format(tf) : "&mdash;" %></td>
            <td><%= q.getTableNumber() != null ? ("Meja " + q.getTableNumber()) : "&mdash;" %></td>
            <td><span class="q-badge q-<%= qs %>"><%= q.getStatus() %></span></td>
            <td>
              <div class="action-row">
                <% if (q.getStatus() == QueueStatus.WAITING) { %>
                  <form method="post" action="<%= ctx %>/admin" style="display:flex; gap:6px; align-items:center;">
                    <input type="hidden" name="action" value="queueStatus">
                    <input type="hidden" name="queueId" value="<%= q.getId() %>">
                    <input type="hidden" name="status" value="CALLED">
                    <label for="tableNumber">Pilih Meja:</label>
                    <select id="tableNumber" name="tableNumber"
                        style="width:auto; padding:5px 8px; font-size:12px;">
                        <option value="">Pilih meja</option>
                         <% if (tables != null) for (DiningTable t : tables) { %>
                            <option value="<%= t.getTableNumber() %>">
                                    Meja <%= t.getTableNumber() %>
                            </option>
                        <% } %>
                    </select>
                    <button class="btn btn-accent btn-sm">Panggil</button>
                  </form>
                <% } %>
                <% if (q.getStatus() == QueueStatus.WAITING || q.getStatus() == QueueStatus.CALLED) { %>
                  <form method="post" action="<%= ctx %>/admin">
                    <input type="hidden" name="action" value="queueStatus">
                    <input type="hidden" name="queueId" value="<%= q.getId() %>">
                    <input type="hidden" name="status" value="SEATED">
                    <button class="btn btn-primary btn-sm">Duduk</button>
                  </form>
                  <form method="post" action="<%= ctx %>/admin">
                    <input type="hidden" name="action" value="queueStatus">
                    <input type="hidden" name="queueId" value="<%= q.getId() %>">
                    <input type="hidden" name="status" value="CANCELLED">
                    <button class="btn btn-outline btn-sm">Batal</button>
                  </form>
                <% } %>
              </div>
            </td>
          </tr>
        <% } %>
        </tbody>
      </table>
    <% } %>
  </div>

  <div class="card" style="padding:0; overflow-x:auto;">
    <div style="padding:16px 18px 12px; border-bottom:1px solid var(--border);">
      <h2 class="section-heading" style="margin-bottom:0;">Kelola Pesanan &amp; Refund</h2>
    </div>
    <table>
      <thead><tr><th>Kode</th><th>Meja</th><th>Total</th><th>Status</th><th>Aksi</th></tr></thead>
      <tbody>
      <% if (orders != null) for (Order o : orders) { %>
        <tr>
          <td><strong><%= o.getOrderCode() %></strong></td>
          <td>Meja <%= o.getTableNumber() %></td>
          <td class="num"><strong>Rp <%= String.format("%,.0f", o.getTotalAmount()).replace(',', '.') %></strong></td>
          <td><span class="pill-status"><%= o.getStatus() %></span></td>
          <td>
            <div class="action-row">
              <% if (o.getStatus() == OrderStatus.UNPAID) { %>
                <form method="post" action="<%= ctx %>/admin">
                  <input type="hidden" name="action" value="confirmPay">
                  <input type="hidden" name="orderId" value="<%= o.getId() %>">
                  <input type="hidden" name="method" value="CASH">
                  <button class="btn btn-primary btn-sm">Konfirmasi Cash</button>
                </form>
                <form method="post" action="<%= ctx %>/admin">
                  <input type="hidden" name="action" value="cancelOrder">
                  <input type="hidden" name="orderId" value="<%= o.getId() %>">
                  <button class="btn btn-outline btn-sm">Batalkan</button>
                </form>
              <% } else if (o.getStatus() == OrderStatus.PAID) { %>
                <form method="post" action="<%= ctx %>/admin">
                  <input type="hidden" name="action" value="refund">
                  <input type="hidden" name="orderId" value="<%= o.getId() %>">
                  <button class="btn btn-outline btn-sm">Refund</button>
                </form>
              <% } %>
            </div>
          </td>
        </tr>
      <% } %>
      </tbody>
    </table>
  </div>

  <div class="card" style="padding:0; overflow-x:auto;">
    <div style="padding:16px 18px 14px; border-bottom:1px solid var(--border);">
      <h2 class="section-heading">Kelola Menu, Stok &amp; Foto</h2>
      <form method="post" action="<%= ctx %>/admin" enctype="multipart/form-data" style="display:grid; gap:10px;">
        <input type="hidden" name="action" value="addMenu">
        <div style="display:grid; grid-template-columns:repeat(auto-fit, minmax(220px,1fr)); gap:12px;">
          <div style="display:flex; flex-direction:column; gap:4px;">
            <label for="menuName" style="margin:0; font-size:12px; font-weight:600; color:var(--text);">Nama Menu</label>
            <input id="menuName" name="name" type="text" placeholder="Nama menu" required style="width:100%; box-sizing:border-box;">
          </div>
          <div style="display:flex; flex-direction:column; gap:4px;">
            <label for="menuCategory" style="margin:0; font-size:12px; font-weight:600; color:var(--text);">Kategori Menu</label>
            <select id="menuCategory" name="category" style="width:100%; box-sizing:border-box;">
              <option>Menu Utama</option>
              <option>Gorengan &amp; Camilan</option>
              <option>Minuman</option>
              <option>Paket Hemat</option>
            </select>
          </div>
          <div style="display:flex; flex-direction:column; gap:4px;">
            <label for="menuPrice" style="margin:0; font-size:12px; font-weight:600; color:var(--text);">Harga Menu</label>
            <input id="menuPrice" name="price" type="number" min="0" placeholder="Harga" required style="width:100%; box-sizing:border-box;">
          </div>
          <div style="display:flex; flex-direction:column; gap:4px;">
            <label for="menuStock" style="margin:0; font-size:12px; font-weight:600; color:var(--text);">Stok Menu</label>
            <input id="menuStock" name="stock" type="number" min="0" placeholder="Stok" required style="width:100%; box-sizing:border-box;">
          </div>
          <div style="display:flex; flex-direction:column; gap:4px;">
            <label for="menuBadge" style="margin:0; font-size:12px; font-weight:600; color:var(--text);">Badge Menu</label>
            <input id="menuBadge" name="badge" placeholder="Badge (opsional)" style="width:100%; box-sizing:border-box;">
          </div>
          <div style="display:flex; flex-direction:column; gap:4px;">
            <label for="menuDescription" style="margin:0; font-size:12px; font-weight:600; color:var(--text);">Deskripsi Menu</label>
            <input id="menuDescription" name="description" placeholder="Deskripsi singkat" style="width:100%; box-sizing:border-box;">
          </div>
        </div>
        <div style="display:flex; flex-wrap:wrap; align-items:center; justify-content:space-between; gap:10px; padding:10px 12px; border:1px dashed var(--border); border-radius:var(--radius-sm); background:var(--surface-subtle);">
          <div style="display:flex; align-items:center; gap:10px; flex-wrap:wrap;">
            <img id="menuPhotoPreview" src="" alt="Preview foto menu"
                 style="display:none; width:44px; height:44px; object-fit:cover; border-radius:8px; border:1px solid var(--border); background:#fff;">
            <div>
              <label for="menuImageInput" style="display:block; margin:0 0 2px; font-size:12px; font-weight:600; color:var(--text);">
                Upload Foto Menu <span style="font-weight:400; color:var(--text-muted);">(opsional &middot; JPG, PNG, WEBP, GIF &middot; maks. 5 MB)</span>
              </label>
              <input id="menuImageInput" name="imageFile" type="file" accept=".jpg,.jpeg,.png,.webp,.gif,image/*"
                     onchange="previewMenuImage(this)" style="font-size:12px; padding:2px 0; border:none; background:transparent;">
            </div>
          </div>
          <button class="btn btn-primary btn-sm" type="submit">+ Tambah Menu</button>
        </div>
      </form>
    </div>
    <table>
      <thead><tr><th>Menu</th><th>Kategori</th><th>Harga</th><th>Stok</th><th>Aksi</th></tr></thead>
      <tbody>
      <% if (menus != null) for (MenuItem m : menus) {
           String imgUrl = m.getImageUrl();
           String thumbSrc = "";
           if (imgUrl != null && !imgUrl.trim().isEmpty()) {
               imgUrl = imgUrl.trim();
               thumbSrc = (imgUrl.startsWith("http://") || imgUrl.startsWith("https://"))
                       ? imgUrl
                       : (ctx + (imgUrl.startsWith("/") ? imgUrl : "/" + imgUrl));
           }
      %>
        <tr>
          <td>
            <div style="display:flex; align-items:center; gap:10px;">
              <% if (!thumbSrc.isEmpty()) { %>
                <img src="<%= thumbSrc %>" alt="<%= m.getName() %>"
                     style="width:38px; height:38px; object-fit:cover; border-radius:6px; border:1px solid var(--border); flex-shrink:0;"
                     onerror="this.style.display='none';">
              <% } %>
              <strong><%= m.getName() %></strong>
            </div>
          </td>
          <td><%= m.getCategory() %></td>
          <td class="num">Rp <%= String.format("%,.0f", m.getPrice()).replace(',', '.') %></td>
          <td class="num"><strong><%= m.getStock() %></strong></td>
          <td>
            <div class="action-row">
              <form method="post" action="<%= ctx %>/admin">
                <input type="hidden" name="action" value="stock">
                <input type="hidden" name="id" value="<%= m.getId() %>">
                <input type="hidden" name="delta" value="5">
                <button class="btn btn-accent btn-sm">+5</button>
              </form>
              <form method="post" action="<%= ctx %>/admin">
                <input type="hidden" name="action" value="stock">
                <input type="hidden" name="id" value="<%= m.getId() %>">
                <input type="hidden" name="delta" value="-1">
                <button class="btn btn-outline btn-sm">-1</button>
              </form>
              <form method="post" action="<%= ctx %>/admin">
                <input type="hidden" name="action" value="delMenu">
                <input type="hidden" name="id" value="<%= m.getId() %>">
                <button class="btn btn-outline btn-sm">Hapus</button>
              </form>
            </div>
          </td>
        </tr>
      <% } %>
      </tbody>
    </table>
  </div>

  <div class="card">
    <h2 class="section-heading">Kelola Meja</h2>
    <div style="display:grid; grid-template-columns:repeat(auto-fit, minmax(175px,1fr)); gap:12px;">
      <% if (tables != null) for (DiningTable t : tables) { %>
        <form method="post" action="<%= ctx %>/admin" style="padding:14px; border:1px solid var(--border); border-radius:var(--radius-sm); background:var(--surface-subtle);">
          <input type="hidden" name="action" value="tableStatus">
          <input type="hidden" name="tableNumber" value="<%= t.getTableNumber() %>">
          <strong>Meja <%= t.getTableNumber() %></strong> <span style="font-size:12px; color:var(--text-muted);">(Kap. <%= t.getCapacity() %>)</span>
          <label for="tableStatus<%= t.getTableNumber() %>">
            Status Meja:
          </label>
          <select id="tableStatus<%= t.getTableNumber() %>"
                name="status" style="margin:8px 0;">
            <option <%= t.getStatus()==TableStatus.AVAILABLE?"selected":"" %>>AVAILABLE</option>
            <option <%= t.getStatus()==TableStatus.RESERVED?"selected":"" %>>RESERVED</option>
          </select>
          <button class="btn btn-primary btn-sm" style="width:100%;">Simpan</button>
        </form>
      <% } %>
    </div>
  </div>
</main>
<script src="<%= ctx %>/assets/js/app.js?v=11"></script>
</body>
</html>
