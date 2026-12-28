<%@ page contentType="text/html;charset=UTF-8" %>
<%@ page import="java.util.*, com.mejapintar.model.*, com.mejapintar.model.enums.*" %>
<%!
  private String getInitials(String name) {
    if (name == null || name.trim().isEmpty()) return "WD";
    String[] parts = name.trim().split("\\s+");
    if (parts.length == 1) return parts[0].substring(0, Math.min(2, parts[0].length())).toUpperCase();
    return ("" + parts[0].charAt(0) + parts[1].charAt(0)).toUpperCase();
  }
%>
<%
  String ctx = request.getContextPath();
  Integer tableNumber = (Integer) session.getAttribute("tableNumber");
  if (tableNumber == null) tableNumber = 1;

  List<MenuItem> menus = (List<MenuItem>) request.getAttribute("menus");
  if (menus == null) menus = new ArrayList<>();
  List<DiningTable> tables = (List<DiningTable>) request.getAttribute("tables");
  if (tables == null) tables = new ArrayList<>();
  List<QueueTicket> queues = (List<QueueTicket>) request.getAttribute("queues");
  if (queues == null) queues = new ArrayList<>();

  int availableTables = 0;
  DiningTable currentTable = null;
  for (DiningTable t : tables) {
      if (t.getStatus() == TableStatus.AVAILABLE) availableTables++;
      if (t.getTableNumber() == tableNumber) currentTable = t;
  }
  boolean isTableAvailable = (currentTable == null || currentTable.getStatus() == TableStatus.AVAILABLE);
  String currentTableStatus = (currentTable != null) ? currentTable.getStatus().name() : "AVAILABLE";
  String statusDotClass = "AVAILABLE".equals(currentTableStatus) ? "dot-available" : "dot-reserved";
  int waitingQueues = 0;
  QueueTicket callingNow = null;
  Integer myQueueId = (Integer) session.getAttribute("myQueueId");
  QueueTicket myTicket = null;
  java.time.LocalDate today = java.time.LocalDate.now();
  Set<Integer> activeTableNumbers = new HashSet<>();
  for (QueueTicket q : queues) {
      boolean isToday = (q.getCreatedAt() == null || q.getCreatedAt().toLocalDate().equals(today));
      if (q.getStatus() == QueueStatus.WAITING) waitingQueues++;
      if (q.getStatus() == QueueStatus.CALLED && callingNow == null) callingNow = q;
      if (myQueueId != null && q.getId() == myQueueId && isToday) myTicket = q;
      if (isToday && q.getTableNumber() != null && (q.getStatus() == QueueStatus.WAITING || q.getStatus() == QueueStatus.CALLED)) {
          activeTableNumbers.add(q.getTableNumber());
      }
  }
  Set<Integer> myTables = (Set<Integer>) session.getAttribute("myTables");
  boolean ownsCurrentTable = (myTables != null && myTables.contains(tableNumber))
          || (myTicket != null && myTicket.getTableNumber() != null && myTicket.getTableNumber() == tableNumber
              && (myTicket.getStatus() == QueueStatus.WAITING || myTicket.getStatus() == QueueStatus.CALLED || myTicket.getStatus() == QueueStatus.SEATED));
  boolean isMyReservedTable = (!isTableAvailable && ownsCurrentTable);
  boolean canOrder = isTableAvailable || isMyReservedTable;
  boolean hasActiveTicket = (myTicket != null && (myTicket.getStatus() == QueueStatus.WAITING || myTicket.getStatus() == QueueStatus.CALLED));
  boolean tableHasActiveTicket = activeTableNumbers.contains(tableNumber);
  boolean canTakeTicket = isTableAvailable && !hasActiveTicket && !tableHasActiveTicket;
  String queueToken = UUID.randomUUID().toString();
  session.setAttribute("queueToken", queueToken);

  Map<Integer, Integer> cart = (Map<Integer, Integer>) session.getAttribute("cart");
  if (cart == null) cart = new HashMap<>();
  int cartCount = 0;
  double cartTotal = 0;
  Map<Integer, MenuItem> menuMap = new HashMap<>();
  for (MenuItem m : menus) {
      menuMap.put(m.getId(), m);
      int q = cart.getOrDefault(m.getId(), 0);
      cartCount += q;
      cartTotal += q * m.getPrice();
  }
  User user = (User) session.getAttribute("user");
  Order pendingPaymentOrder = (Order) request.getAttribute("pendingPaymentOrder");
  Order lastReceiptOrder = (Order) request.getAttribute("lastReceiptOrder");
  String lastReceiptMethod = (String) request.getAttribute("lastReceiptMethod");
  String lastReceiptMethodName = (String) request.getAttribute("lastReceiptMethodName");
  String lastReceiptRef = (String) request.getAttribute("lastReceiptRef");
  String lastReceiptStatus = (String) request.getAttribute("lastReceiptStatus");
  Double lastReceiptAmountObj = (Double) request.getAttribute("lastReceiptAmount");
  java.time.format.DateTimeFormatter isoFmt = java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
  java.time.format.DateTimeFormatter displayFmt = java.time.format.DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm");
%>
<!DOCTYPE html>
<html lang="id">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>Waroeng Si Doel — MejaPintar</title>
  <link rel="icon" type="image/png" href="<%= ctx %>/assets/img/logo-sidoel.png">
  <link rel="stylesheet" href="<%= ctx %>/assets/css/style.css?v=11">
</head>
<body>
<header class="topbar" id="top">
  <div class="topbar-inner">
    <a href="<%= ctx %>/menu" class="brand-group">
      <img src="<%= ctx %>/assets/img/logo-sidoel.png" alt="Logo Waroeng Si Doel" class="brand-logo">
      <div class="brand">
        <h1>Waroeng Si Doel</h1>
        <small>MejaPintar Self-Order</small>
      </div>
    </a>
    <nav class="nav-links" aria-label="Navigasi utama">
      <a class="nav-link active" href="<%= ctx %>/menu">Menu</a>
      <% if (user != null && user.getRole() == UserRole.ADMIN) { %>
        <a class="nav-link" href="<%= ctx %>/queue">Antrean <span class="nav-count"><%= waitingQueues %></span></a>
        <a class="nav-link" href="<%= ctx %>/order?view=history">Riwayat</a>
      <% } %>
      <span class="nav-divider" aria-hidden="true"></span>
      <% if (user != null && user.getRole() == UserRole.ADMIN) { %>
        <a class="btn btn-outline btn-sm" href="<%= ctx %>/admin">Dashboard Admin</a>
        <a class="nav-link" href="<%= ctx %>/logout">Logout</a>
      <% } else { %>
        <a class="btn btn-outline btn-sm" href="<%= ctx %>/login">Admin</a>
      <% } %>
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

  <% if (pendingPaymentOrder != null) { %>
    <div class="pending-pay-banner">
      <div class="pending-pay-banner-info">
        <strong>Pesanan <%= pendingPaymentOrder.getOrderCode() %> (Meja <%= pendingPaymentOrder.getTableNumber() %>) menunggu pembayaran</strong>
        <span>Total <strong class="num">Rp <%= String.format("%,.0f", pendingPaymentOrder.getTotalAmount()).replace(',', '.') %></strong>
          <% if (pendingPaymentOrder.getPaymentDeadline() != null) { %>
            &middot; Batas waktu <span class="num" data-deadline="<%= pendingPaymentOrder.getPaymentDeadline().format(isoFmt) %>">Menghitung...</span>
          <% } %>
        </span>
      </div>
      <button type="button" class="btn btn-primary btn-sm" onclick="openModal('paymentModal')">Pilih Metode Pembayaran</button>
    </div>
  <% } %>

  <!-- Clean Restaurant Profile Header -->
  <section class="store-header">
    <div class="store-identity">
      <div class="store-logo-frame">
        <img src="<%= ctx %>/assets/img/logo-sidoel.png" alt="Waroeng Si Doel — Khas Betawi &amp; Nusantara">
      </div>
      <div class="store-info">
        <h2>Waroeng Si Doel</h2>
        <p class="store-tagline">Masakan Khas Betawi &amp; Nusantara &middot; Pesan langsung dari meja</p>
        <div class="store-meta">
          <span class="store-meta-item">
            <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M3 10h18"/><path d="M5 10v9"/><path d="M19 10v9"/><path d="M8 10V6a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v4"/></svg>
            Meja kosong: <strong><%= tables.isEmpty() ? 6 : availableTables %>/<%= tables.isEmpty() ? 6 : tables.size() %></strong>
          </span>
          <span class="store-meta-item">
            <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="9"/><path d="M12 7v5l3 2"/></svg>
            Antrean: <strong><%= waitingQueues %></strong>
          </span>
          <span class="store-meta-item">
            <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M4 6h16"/><path d="M4 12h16"/><path d="M4 18h10"/></svg>
            Menu: <strong><%= menus.size() %></strong>
          </span>
        </div>
      </div>
    </div>

    <div class="store-actions">
      <div class="table-selector">
        <label for="tableSelect" style="margin:0; font-weight:500;">Meja:</label>
        <select id="tableSelect" data-base="<%= ctx %>" onchange="changeTable(this)">
          <% if (tables.isEmpty()) { %>
            <option value="<%= tableNumber %>" selected>Meja <%= tableNumber %></option>
          <% } else {
               for (DiningTable t : tables) { %>
            <option value="<%= t.getTableNumber() %>" <%= t.getTableNumber() == tableNumber ? "selected" : "" %>>
              Meja <%= t.getTableNumber() %> (<%= t.getStatus() %>)
            </option>
          <%   }
             } %>
        </select>
      </div>
      <span class="pill-status status-<%= currentTableStatus.toLowerCase() %>"><span class="dot <%= statusDotClass %>"></span> Meja <%= tableNumber %> &middot; <%= currentTableStatus %></span>
    </div>
  </section>

  <% if (!canOrder) { %>
    <div class="alert alert-err">
      <strong>Meja <%= tableNumber %> berstatus <%= currentTableStatus %>.</strong>
      Pemesanan makanan sementara dinonaktifkan untuk meja ini. Silakan pilih meja lain yang berstatus <strong>AVAILABLE</strong>.
    </div>
  <% } else if (isMyReservedTable) { %>
    <div class="alert">
      <strong>Anda sedang menggunakan Meja <%= tableNumber %> (RESERVED).</strong>
      Silakan tambah pesanan makanan langsung tanpa perlu mengambil tiket antrean baru.
    </div>
  <% } %>

  <div class="layout">
    <section>
      <%
        int nextQueueNum = 1;
        for (QueueTicket q : queues) {
            boolean isTodayQ = (q.getCreatedAt() == null || q.getCreatedAt().toLocalDate().equals(today));
            if (isTodayQ && q.getQueueNumber() >= nextQueueNum) {
                nextQueueNum = q.getQueueNumber() + 1;
            }
        }
      %>
      <!-- Queue Control Strip -->
      <div class="queue-bar">
        <div class="queue-strip-info">
          <span class="queue-strip-label">Antrean Meja <%= tableNumber %></span>
          <form method="post" action="<%= ctx %>/queue" class="queue-form" onsubmit="return lockQueueSubmit(this);">
            <input type="hidden" name="action" value="take">
            <input type="hidden" name="redirect" value="/menu">
            <input type="hidden" name="tableNumber" value="<%= tableNumber %>">
            <input type="hidden" name="queueToken" value="<%= queueToken %>">
            <% if (canTakeTicket) { %>
              <span class="q-badge q-waiting num">Otomatis: #<%= String.format("%02d", nextQueueNum) %></span>
            <% } %>
            <button type="submit" class="btn btn-accent btn-sm" <%= !canTakeTicket ? "disabled" : "" %>
                    title="<%= !isTableAvailable ? ("Meja " + tableNumber + " berstatus " + currentTableStatus) : (hasActiveTicket ? "Anda sudah memiliki tiket aktif" : (tableHasActiveTicket ? "Meja ini sudah memiliki tiket aktif" : "Ambil tiket otomatis")) %>">
              <%= isMyReservedTable ? "Meja Anda" : (!isTableAvailable ? ("Meja " + currentTableStatus) : (hasActiveTicket ? "Tiket Aktif" : (tableHasActiveTicket ? "Sudah Ada Tiket" : "Ambil Tiket"))) %>
            </button>
          </form>
          <% if (!canOrder) { %>
            <span class="q-badge q-cancelled">Tidak bisa ambil tiket (<%= currentTableStatus %>)</span>
          <% } else if (isMyReservedTable) { %>
            <span class="q-badge q-seated">Bisa tambah pesanan</span>
          <% } else if (tableHasActiveTicket && !hasActiveTicket) { %>
            <span class="q-badge q-cancelled">Meja <%= tableNumber %> sudah ada tiket</span>
          <% } %>
          <% if (callingNow != null) { %>
            <span class="q-badge q-called num">Dipanggil #<%= String.format("%02d", callingNow.getQueueNumber()) %></span>
          <% } %>
          <% if (hasActiveTicket) { %>
            <% if (user != null && user.getRole() == UserRole.ADMIN) { %>
              <a href="<%= ctx %>/queue" class="q-badge q-<%= myTicket.getStatus().name().toLowerCase() %> num">Tiket Anda #<%= String.format("%02d", myTicket.getQueueNumber()) %></a>
            <% } else { %>
              <span class="q-badge q-<%= myTicket.getStatus().name().toLowerCase() %> num">Tiket Anda #<%= String.format("%02d", myTicket.getQueueNumber()) %></span>
            <% } %>
          <% } %>
        </div>
        <% if (user != null && user.getRole() == UserRole.ADMIN) { %>
          <a href="<%= ctx %>/queue" class="btn btn-outline btn-sm">Lihat Papan Antrean</a>
        <% } %>
      </div>

      <!-- Category Filter & Search -->
      <div class="menu-toolbar">
        <div class="filter-bar">
          <button type="button" class="filter-pill active" data-cat="ALL" onclick="filterCategory('ALL', this)">Semua</button>
          <button type="button" class="filter-pill" data-cat="Menu Utama" onclick="filterCategory('Menu Utama', this)">Menu Utama</button>
          <button type="button" class="filter-pill" data-cat="Gorengan & Camilan" onclick="filterCategory('Gorengan & Camilan', this)">Gorengan &amp; Camilan</button>
          <button type="button" class="filter-pill" data-cat="Minuman" onclick="filterCategory('Minuman', this)">Minuman</button>
          <button type="button" class="filter-pill" data-cat="Paket Hemat" onclick="filterCategory('Paket Hemat', this)">Paket Hemat</button>
        </div>
        <div class="search-wrap">
            <svg width="14" height="14" viewBox="0 0 24 24" fill="none"
                 stroke="currentColor" stroke-width="2"
                 stroke-linecap="round" stroke-linejoin="round">
                <circle cx="11" cy="11" r="8"/>
                <path d="m21 21-4.3-4.3"/>
            </svg>

            <label for="menuSearchInput"
                   style="position:absolute; width:1px; height:1px; overflow:hidden; clip:rect(0,0,0,0);">
                Cari Menu:
            </label>

            <input type="text" id="menuSearchInput"
                   placeholder="Cari menu..."
                   oninput="applyMenuFilters()">
        </div>
      </div>

      <!-- 3-Column Menu Grid -->
      <div class="menu-grid">
        <% for (MenuItem m : menus) {
             int qty = cart.getOrDefault(m.getId(), 0);
             boolean oos = m.getStock() <= 0;
             boolean lowStock = !oos && m.getStock() <= 5;
             String imgUrl = m.getImageUrl();
             String imgSrc = "";
             if (imgUrl != null && !imgUrl.trim().isEmpty()) {
                 imgUrl = imgUrl.trim();
                 imgSrc = (imgUrl.startsWith("http://") || imgUrl.startsWith("https://"))
                         ? imgUrl
                         : (ctx + (imgUrl.startsWith("/") ? imgUrl : "/" + imgUrl));
             }
             String initials = getInitials(m.getName());
             String priceText = "Rp " + String.format("%,.0f", m.getPrice()).replace(',', '.');
        %>
          <article class="card menu-card <%= qty > 0 ? "in-cart" : "" %> <%= oos ? "oos" : "" %>"
                   data-category="<%= m.getCategory() %>"
                   data-name="<%= m.getName() != null ? m.getName().toLowerCase() : "" %>"
                   data-desc="<%= m.getDescription() != null ? m.getDescription().toLowerCase() : "" %>">
            <div class="menu-img-wrap">
              <% if (!imgSrc.isEmpty()) { %>
                <img src="<%= imgSrc %>" alt="<%= m.getName() %>" class="menu-img" loading="lazy" onerror="handleImgError(this)">
                <span class="menu-img-fallback" style="display:none;"><%= initials %></span>
              <% } else { %>
                <span class="menu-img-fallback"><%= initials %></span>
              <% } %>
              <% if (m.getBadge() != null && !m.getBadge().trim().isEmpty()) { %>
                <span class="pill-promo menu-img-badge"><%= m.getBadge() %></span>
              <% } %>
            </div>

            <div class="menu-card-body">
              <div>
                <div class="menu-meta-row">
                  <span><%= m.getCategory() %></span>
                  <span class="num <%= lowStock ? "stock-low" : "" %>">Stok <%= m.getStock() %></span>
                </div>
                <h3><%= m.getName() %></h3>
                <p><%= m.getDescription() %></p>
              </div>

              <div class="menu-footer">
                <span class="price"><%= priceText %></span>
                <% if (oos) { %>
                  <span class="pill-status">Habis</span>
                <% } else if (!canOrder && qty == 0) { %>
                  <button type="button" class="btn btn-outline btn-sm" disabled title="Hanya meja AVAILABLE yang dapat memesan">Tidak Tersedia</button>
                <% } else if (qty == 0) { %>
                  <form method="post" action="<%= ctx %>/order">
                    <input type="hidden" name="action" value="add">
                    <input type="hidden" name="menuId" value="<%= m.getId() %>">
                    <button type="submit" class="btn btn-primary btn-sm">+ Tambah</button>
                  </form>
                <% } else { %>
                  <div class="qty-group">
                    <form method="post" action="<%= ctx %>/order">
                      <input type="hidden" name="action" value="dec">
                      <input type="hidden" name="menuId" value="<%= m.getId() %>">
                      <button type="submit" class="btn btn-outline btn-sm" aria-label="Kurangi">&minus;</button>
                    </form>
                    <span class="qty-val"><%= qty %></span>
                    <form method="post" action="<%= ctx %>/order">
                      <input type="hidden" name="action" value="add">
                      <input type="hidden" name="menuId" value="<%= m.getId() %>">
                      <button type="submit" class="btn btn-primary btn-sm" aria-label="Tambah" <%= !canOrder ? "disabled" : "" %>>+</button>
                    </form>
                  </div>
                <% } %>
              </div>
            </div>
          </article>
        <% } %>
      </div>
    </section>

    <!-- Sticky Cart Sidebar -->
    <aside class="sidebar" id="cart-panel">
      <div class="card cart-card">
        <div class="cart-head">
          <div>
            <h2>Pesanan Anda</h2>
            <span class="cart-head-sub">Meja <%= tableNumber %> &middot; Dine In</span>
          </div>
          <span class="bubble"><%= cartCount %></span>
        </div>
        <div class="cart-body">
          <% if (cartCount == 0) { %>
            <div class="cart-empty">
              <svg width="28" height="28" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round"><path d="M6 2 3 6v14a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2V6l-3-4Z"/><path d="M3 6h18"/><path d="M16 10a4 4 0 0 1-8 0"/></svg>
              <span>Belum ada menu dipilih.<br>Tambahkan hidangan untuk memesan.</span>
            </div>
          <% } else { %>
            <div class="cart-items">
              <% for (Map.Entry<Integer, Integer> e : cart.entrySet()) {
                   MenuItem mi = menuMap.get(e.getKey()); if (mi == null) continue;
                   String lineTotal = "Rp " + String.format("%,.0f", mi.getPrice() * e.getValue()).replace(',', '.');
                   String unitPrice = "Rp " + String.format("%,.0f", mi.getPrice()).replace(',', '.');
              %>
                <div class="cart-item-row">
                  <div>
                    <div class="cart-item-name"><%= mi.getName() %></div>
                    <div class="cart-item-meta"><%= e.getValue() %> &times; <%= unitPrice %></div>
                  </div>
                  <strong class="num"><%= lineTotal %></strong>
                </div>
              <% } %>
            </div>
            <div class="cart-total-row">
              <span>Total</span>
              <span class="cart-total-price">Rp <%= String.format("%,.0f", cartTotal).replace(',', '.') %></span>
            </div>
            <form method="post" action="<%= ctx %>/order" style="margin-top:12px;">
              <input type="hidden" name="action" value="checkout">
              <input type="hidden" name="tableNumber" value="<%= tableNumber %>">
              <label for="note">Catatan pesanan</label>
              <textarea id="note" name="note" rows="2" placeholder="Contoh: sambal dipisah, es sedikit..." <%= !canOrder ? "disabled" : "" %>></textarea>
              <button type="submit" class="btn btn-primary" style="width:100%; margin-top:12px;" <%= !canOrder ? "disabled" : "" %>>
                <%= isMyReservedTable ? ("Tambah Pesanan (Meja " + tableNumber + ")") : (canOrder ? ("Buat Pesanan (Meja " + tableNumber + ")") : ("Meja " + tableNumber + " Tidak Tersedia")) %>
              </button>
              <% if (!canOrder) { %>
                <p style="font-size:11.5px; color:var(--red); margin-top:8px; text-align:center;">
                  Pilih meja dengan status AVAILABLE untuk mengirim pesanan.
                </p>
              <% } %>
            </form>
          <% } %>
        </div>
      </div>
    </aside>
  </div>
</main>

<footer class="site-footer">
  <div class="footer-brand">
    <img src="<%= ctx %>/assets/img/logo-sidoel.png" alt="Waroeng Si Doel" class="footer-logo">
    <span><strong>Waroeng Si Doel</strong> &middot; Sajian Tradisional Indonesia</span>
  </div>
  <span>MejaPintar Self-Order</span>
</footer>

<% if (cartCount > 0) { %>
  <a href="#cart-panel" class="cart-sticky-mobile">
    <div style="display:flex; align-items:center; gap:8px;">
      <span class="bubble"><%= cartCount %></span>
      <strong>Lihat Pesanan</strong>
    </div>
    <strong class="num">Rp <%= String.format("%,.0f", cartTotal).replace(',', '.') %></strong>
  </a>
<% } %>

<% if (pendingPaymentOrder != null) { %>
  <div class="modal-overlay is-open" id="paymentModal" role="dialog" aria-modal="true" aria-labelledby="paymentModalTitle">
    <div class="modal-dialog">
      <div class="modal-header">
        <div>
          <h3 id="paymentModalTitle">Pilih Metode Pembayaran</h3>
          <p>Pesanan <strong><%= pendingPaymentOrder.getOrderCode() %></strong> &middot; Meja <%= pendingPaymentOrder.getTableNumber() %></p>
        </div>
        <button type="button" class="modal-close" onclick="closeModal('paymentModal')" aria-label="Tutup">&times;</button>
      </div>

      <div class="modal-body">
        <div class="pay-order-summary">
          <div class="pay-order-meta">
            <span>Kode Order: <strong class="num"><%= pendingPaymentOrder.getOrderCode() %></strong></span>
            <% if (pendingPaymentOrder.getPaymentDeadline() != null) { %>
              <span class="pay-deadline-pill">
                <svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="9"/><path d="M12 7v5l3 2"/></svg>
                <span data-deadline="<%= pendingPaymentOrder.getPaymentDeadline().format(isoFmt) %>">Menghitung...</span>
              </span>
            <% } %>
          </div>
          <div class="pay-item-list">
            <% for (OrderItem oi : pendingPaymentOrder.getItems()) { %>
              <div class="pay-item-row">
                <span><%= oi.getQuantity() %>&times; <%= oi.getMenuName() %></span>
                <strong class="num">Rp <%= String.format("%,.0f", oi.getSubtotal()).replace(',', '.') %></strong>
              </div>
            <% } %>
          </div>
          <div class="pay-total-row">
            <span>Total Pembayaran</span>
            <strong>Rp <%= String.format("%,.0f", pendingPaymentOrder.getTotalAmount()).replace(',', '.') %></strong>
          </div>
        </div>

        <div class="pay-methods-label">Metode Pembayaran</div>
        <div class="pay-methods-grid">
          <button type="button" class="pay-method-card active" data-method="QRIS" onclick="selectPaymentMethod('QRIS')">
            <span class="pay-method-badge">Instan</span>
            <span class="pay-method-icon">
              <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><rect x="3" y="3" width="7" height="7" rx="1"/><rect x="14" y="3" width="7" height="7" rx="1"/><rect x="3" y="14" width="7" height="7" rx="1"/><path d="M14 14h3v3h-3z"/><path d="M17 17h4v4h-4z"/><path d="M14 20h1"/></svg>
            </span>
            <span class="pay-method-title">QRIS</span>
            <span class="pay-method-sub">Scan via e-wallet / m-banking</span>
          </button>

          <button type="button" class="pay-method-card" data-method="CASH" onclick="selectPaymentMethod('CASH')">
            <span class="pay-method-icon">
              <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><rect x="2" y="6" width="20" height="12" rx="2"/><circle cx="12" cy="12" r="2.5"/><path d="M6 12h.01M18 12h.01"/></svg>
            </span>
            <span class="pay-method-title">Cash di Kasir</span>
            <span class="pay-method-sub">Bayar tunai langsung di kasir</span>
          </button>
        </div>

        <!-- Panel QRIS -->
        <div class="pay-panel active" id="payPanelQris">
          <div class="qris-card">
            <div class="qris-head">
              <span class="qris-wordmark">QRIS</span>
              <span class="qris-nmid">NMID: ID1026001234567</span>
            </div>
            <div class="qris-merchant">Waroeng Si Doel — Meja <%= pendingPaymentOrder.getTableNumber() %></div>
            <div class="qris-svg-box" aria-label="Kode QRIS Waroeng Si Doel">
              <svg width="148" height="148" viewBox="0 0 148 148" xmlns="http://www.w3.org/2000/svg" role="img">
                <rect width="148" height="148" fill="#FFFFFF"/>
                <rect x="8" y="8" width="38" height="38" fill="none" stroke="#1C1917" stroke-width="6"/>
                <rect x="18" y="18" width="18" height="18" fill="#1C1917"/>
                <rect x="102" y="8" width="38" height="38" fill="none" stroke="#1C1917" stroke-width="6"/>
                <rect x="112" y="18" width="18" height="18" fill="#1C1917"/>
                <rect x="8" y="102" width="38" height="38" fill="none" stroke="#1C1917" stroke-width="6"/>
                <rect x="18" y="112" width="18" height="18" fill="#1C1917"/>
                <rect x="56" y="10" width="8" height="8" fill="#1C1917"/>
                <rect x="72" y="10" width="8" height="8" fill="#1C1917"/>
                <rect x="86" y="10" width="8" height="8" fill="#1C1917"/>
                <rect x="56" y="24" width="16" height="8" fill="#1C1917"/>
                <rect x="80" y="24" width="12" height="8" fill="#1C1917"/>
                <rect x="64" y="38" width="10" height="10" fill="#1C1917"/>
                <rect x="84" y="38" width="8" height="8" fill="#1C1917"/>
                <rect x="10" y="56" width="10" height="8" fill="#1C1917"/>
                <rect x="28" y="56" width="8" height="16" fill="#1C1917"/>
                <rect x="44" y="56" width="12" height="8" fill="#1C1917"/>
                <rect x="10" y="72" width="10" height="10" fill="#1C1917"/>
                <rect x="38" y="72" width="8" height="12" fill="#1C1917"/>
                <rect x="10" y="88" width="20" height="6" fill="#1C1917"/>
                <rect x="58" y="58" width="32" height="32" rx="5" fill="#8E271E"/>
                <text x="74" y="78" text-anchor="middle" font-family="Plus Jakarta Sans, sans-serif" font-size="10" font-weight="800" fill="#FFFFFF">QR</text>
                <rect x="98" y="56" width="10" height="10" fill="#1C1917"/>
                <rect x="116" y="56" width="22" height="8" fill="#1C1917"/>
                <rect x="104" y="72" width="14" height="8" fill="#1C1917"/>
                <rect x="126" y="72" width="12" height="16" fill="#1C1917"/>
                <rect x="98" y="86" width="20" height="8" fill="#1C1917"/>
                <rect x="56" y="100" width="10" height="10" fill="#1C1917"/>
                <rect x="74" y="100" width="14" height="8" fill="#1C1917"/>
                <rect x="96" y="102" width="10" height="10" fill="#1C1917"/>
                <rect x="114" y="100" width="24" height="8" fill="#1C1917"/>
                <rect x="56" y="118" width="18" height="8" fill="#1C1917"/>
                <rect x="82" y="116" width="8" height="16" fill="#1C1917"/>
                <rect x="98" y="120" width="16" height="8" fill="#1C1917"/>
                <rect x="122" y="116" width="16" height="16" fill="#1C1917"/>
                <rect x="56" y="132" width="10" height="8" fill="#1C1917"/>
                <rect x="72" y="132" width="20" height="8" fill="#1C1917"/>
                <rect x="100" y="134" width="14" height="6" fill="#1C1917"/>
              </svg>
            </div>
            <div class="qris-amount">Rp <%= String.format("%,.0f", pendingPaymentOrder.getTotalAmount()).replace(',', '.') %></div>
            <div class="qris-hint">Scan menggunakan GoPay, OVO, DANA, ShopeePay, atau Mobile Banking.</div>
          </div>
          <form method="post" action="<%= ctx %>/order">
            <input type="hidden" name="action" value="pay">
            <input type="hidden" name="orderId" value="<%= pendingPaymentOrder.getId() %>">
            <input type="hidden" name="method" value="QRIS">
            <input type="hidden" name="redirect" value="/menu">
            <button type="submit" class="btn btn-primary" style="width:100%;">Saya Sudah Bayar (QRIS)</button>
          </form>
        </div>

        <!-- Panel Cash di Kasir -->
        <div class="pay-panel" id="payPanelCash">
          <div class="cash-info-box">
            <strong style="font-size:13.5px;">Bayar Tunai di Meja Kasir</strong>
            <div class="cash-code-highlight">
              <span>Tunjukkan Kode Order</span>
              <strong><%= pendingPaymentOrder.getOrderCode() %></strong>
            </div>
            <ol class="cash-steps">
              <li>Klik tombol di bawah untuk mengonfirmasi metode <strong>Bayar Cash</strong> dan menampilkan receipt.</li>
              <li>Datang ke meja kasir Waroeng Si Doel dengan membawa receipt Anda.</li>
              <li>Bayar tunai sebesar <strong class="num">Rp <%= String.format("%,.0f", pendingPaymentOrder.getTotalAmount()).replace(',', '.') %></strong> untuk Meja <%= pendingPaymentOrder.getTableNumber() %>.</li>
            </ol>
          </div>
          <form method="post" action="<%= ctx %>/order">
            <input type="hidden" name="action" value="pay">
            <input type="hidden" name="orderId" value="<%= pendingPaymentOrder.getId() %>">
            <input type="hidden" name="method" value="CASH">
            <input type="hidden" name="redirect" value="/menu">
            <button type="submit" class="btn btn-accent" style="width:100%;">Bayar Cash di Kasir &amp; Lihat Receipt</button>
          </form>
        </div>
      </div>

      <div class="modal-footer">
        <form method="post" action="<%= ctx %>/order" onsubmit="return confirmCancelOrder();">
          <input type="hidden" name="action" value="cancel">
          <input type="hidden" name="orderId" value="<%= pendingPaymentOrder.getId() %>">
          <input type="hidden" name="redirect" value="/menu">
          <button type="submit" class="btn btn-outline btn-sm">Batalkan Pesanan</button>
        </form>
        <button type="button" class="btn btn-outline btn-sm" onclick="closeModal('paymentModal')">Nanti Saja</button>
      </div>
    </div>
  </div>
<% } %>

<% if (lastReceiptOrder != null) {
     boolean isCashReceipt = "CASH".equalsIgnoreCase(lastReceiptMethod);
     double rAmount = (lastReceiptAmountObj != null) ? lastReceiptAmountObj : lastReceiptOrder.getTotalAmount();
     String rMethodLabel = isCashReceipt ? "Cash di Kasir" : "QRIS";
     if (lastReceiptMethodName != null && !lastReceiptMethodName.trim().isEmpty()) {
         rMethodLabel = isCashReceipt ? "Cash di Kasir" : lastReceiptMethodName;
     }
%>
  <div class="modal-overlay is-open" id="receiptModal" role="dialog" aria-modal="true" aria-labelledby="receiptModalTitle">
    <div class="modal-dialog modal-receipt">
      <div class="modal-header">
        <div>
          <h3 id="receiptModalTitle">Receipt Pesanan</h3>
          <p>Simpan atau cetak bukti pesanan Anda</p>
        </div>
        <button type="button" class="modal-close" onclick="closeModal('receiptModal')" aria-label="Tutup">&times;</button>
      </div>

      <div class="modal-body">
        <div class="receipt-status-banner <%= isCashReceipt ? "is-cash" : "" %>">
          <span class="receipt-status-icon">
            <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="3" stroke-linecap="round" stroke-linejoin="round"><polyline points="20 6 9 17 4 12"/></svg>
          </span>
          <div class="receipt-status-text">
            <strong><%= isCashReceipt ? "Metode Cash di Kasir Dipilih" : "Pembayaran QRIS Berhasil" %></strong>
            <span><%= isCashReceipt ? "Tunjukkan receipt ini saat membayar di kasir." : "Terima kasih, pesanan Anda sedang diproses." %></span>
          </div>
        </div>

        <div class="receipt-paper" id="printableReceipt">
          <div class="receipt-brand">
            <img src="<%= ctx %>/assets/img/logo-sidoel.png" alt="Waroeng Si Doel">
            <h4>Waroeng Si Doel</h4>
            <p>MejaPintar Self-Order &middot; Khas Betawi &amp; Nusantara</p>
          </div>

          <div class="receipt-meta-grid">
            <div class="receipt-kv"><span>Kode Order</span><strong><%= lastReceiptOrder.getOrderCode() %></strong></div>
            <div class="receipt-kv"><span>Meja</span><strong>Meja <%= lastReceiptOrder.getTableNumber() %> (Dine In)</strong></div>
            <div class="receipt-kv"><span>Waktu</span><strong><%= lastReceiptOrder.getCreatedAt() != null ? lastReceiptOrder.getCreatedAt().format(displayFmt) : "-" %></strong></div>
            <div class="receipt-kv"><span>Metode Bayar</span><strong><%= rMethodLabel %></strong></div>
            <div class="receipt-kv"><span>No. Referensi</span><strong><%= lastReceiptRef != null ? lastReceiptRef : "-" %></strong></div>
            <div class="receipt-kv"><span>Status</span><strong><%= lastReceiptStatus != null ? lastReceiptStatus : "COMPLETED" %></strong></div>
          </div>

          <div class="receipt-items">
            <% for (OrderItem ri : lastReceiptOrder.getItems()) { %>
              <div class="receipt-item-row">
                <div>
                  <div class="receipt-item-name"><%= ri.getMenuName() %></div>
                  <div class="receipt-item-qty"><%= ri.getQuantity() %> &times; Rp <%= String.format("%,.0f", ri.getUnitPrice()).replace(',', '.') %></div>
                </div>
                <strong class="num">Rp <%= String.format("%,.0f", ri.getSubtotal()).replace(',', '.') %></strong>
              </div>
            <% } %>
            <% if (lastReceiptOrder.getNote() != null && !lastReceiptOrder.getNote().trim().isEmpty()) { %>
              <div class="receipt-note"><strong>Catatan:</strong> <%= lastReceiptOrder.getNote() %></div>
            <% } %>
          </div>

          <div class="receipt-total-row">
            <span>TOTAL</span>
            <span class="num">Rp <%= String.format("%,.0f", rAmount).replace(',', '.') %></span>
          </div>

          <div class="receipt-foot">
            Terima kasih telah memesan di Waroeng Si Doel.<br>
            <%= isCashReceipt ? "Harap selesaikan pembayaran tunai di kasir." : "Simpan receipt ini sebagai bukti transaksi sah." %>
          </div>
        </div>
      </div>

      <div class="modal-footer">
        <button type="button" class="btn btn-outline btn-sm" onclick="printReceipt()">
          <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><polyline points="6 9 6 2 18 2 18 9"/><path d="M6 18H4a2 2 0 0 1-2-2v-5a2 2 0 0 1 2-2h16a2 2 0 0 1 2 2v5a2 2 0 0 1-2 2h-2"/><rect x="6" y="14" width="12" height="8"/></svg>
          Cetak Receipt
        </button>
        <button type="button" class="btn btn-primary btn-sm" onclick="closeModal('receiptModal')">Selesai &amp; Kembali ke Menu</button>
      </div>
    </div>
  </div>
<% } %>

<script src="<%= ctx %>/assets/js/app.js?v=11"></script>
</body>
</html>
