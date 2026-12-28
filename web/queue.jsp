<%@ page contentType="text/html;charset=UTF-8" %>
<%@ page import="java.util.*, java.time.format.DateTimeFormatter, com.mejapintar.model.*, com.mejapintar.model.enums.*" %>
<%
  String ctx = request.getContextPath();
  List<QueueTicket> queues = (List<QueueTicket>) request.getAttribute("queues");
  if (queues == null) queues = new ArrayList<>();
  List<DiningTable> tables = (List<DiningTable>) request.getAttribute("tables");
  if (tables == null) tables = new ArrayList<>();
  java.time.LocalDate today = java.time.LocalDate.now();
  Set<Integer> activeTableNumbers = (Set<Integer>) request.getAttribute("activeTableNumbers");
  if (activeTableNumbers == null) {
      activeTableNumbers = new HashSet<>();
      for (QueueTicket q : queues) {
          boolean isToday = (q.getCreatedAt() == null || q.getCreatedAt().toLocalDate().equals(today));
          if (isToday && q.getTableNumber() != null && (q.getStatus() == QueueStatus.WAITING || q.getStatus() == QueueStatus.CALLED)) {
              activeTableNumbers.add(q.getTableNumber());
          }
      }
  }

  int availableTables = 0;
  Integer sessionTable = (Integer) session.getAttribute("tableNumber");
  int selectedTableNum = -1;
  DiningTable firstFreeAvailable = null;

  for (DiningTable t : tables) {
      if (t.getStatus() == TableStatus.AVAILABLE) {
          availableTables++;
          if (firstFreeAvailable == null && !activeTableNumbers.contains(t.getTableNumber())) {
              firstFreeAvailable = t;
          }
      }
  }
  if (sessionTable != null) {
      for (DiningTable t : tables) {
          if (t.getTableNumber() == sessionTable) {
              selectedTableNum = sessionTable;
              break;
          }
      }
  }
  if (selectedTableNum == -1 && firstFreeAvailable != null) {
      selectedTableNum = firstFreeAvailable.getTableNumber();
  } else if (selectedTableNum == -1 && !tables.isEmpty()) {
      selectedTableNum = tables.get(0).getTableNumber();
  }

  int waitingCount = 0;
  int calledCount = 0;
  int seatedTodayCount = 0;
  int totalTodayCount = 0;
  int totalGuestsToday = 0;
  QueueTicket nowCalling = null;
  QueueTicket latestTicketToday = null;
  Integer myQueueId = (Integer) session.getAttribute("myQueueId");
  QueueTicket myTicket = (QueueTicket) request.getAttribute("myActiveTicket");

  for (QueueTicket q : queues) {
      boolean isToday = (q.getCreatedAt() == null || q.getCreatedAt().toLocalDate().equals(today));
      if (isToday && q.getStatus() != QueueStatus.CANCELLED) {
          totalTodayCount++;
          totalGuestsToday += q.getGuestCount();
          if (latestTicketToday == null) latestTicketToday = q;
      }
      if (isToday && q.getStatus() == QueueStatus.WAITING) waitingCount++;
      if (isToday && q.getStatus() == QueueStatus.CALLED) {
          calledCount++;
          if (nowCalling == null) nowCalling = q;
      }
      if (isToday && q.getStatus() == QueueStatus.SEATED) seatedTodayCount++;
      if (myTicket == null && myQueueId != null && q.getId() == myQueueId && isToday) {
          myTicket = q;
      }
  }
  int activeCount = waitingCount + calledCount;
  int navBadgeCount = activeCount > 0 ? activeCount : totalTodayCount;
  int reservedTables = Math.max(0, tables.size() - availableTables);
  boolean hasActiveTicket = (myTicket != null && (myTicket.getStatus() == QueueStatus.WAITING || myTicket.getStatus() == QueueStatus.CALLED));

  String queueToken = (String) request.getAttribute("queueToken");
  if (queueToken == null) queueToken = "";

  User user = (User) session.getAttribute("user");
  DateTimeFormatter tf = DateTimeFormatter.ofPattern("dd/MM HH:mm");
%>
<!DOCTYPE html>
<html lang="id">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>Papan Antrean — Waroeng Si Doel</title>
  <link rel="icon" type="image/png" href="<%= ctx %>/assets/img/logo-sidoel.png">
  <link rel="stylesheet" href="<%= ctx %>/assets/css/style.css?v=10">
</head>
<body>
<header class="topbar">
  <div class="topbar-inner">
    <a href="<%= ctx %>/menu" class="brand-group">
      <img src="<%= ctx %>/assets/img/logo-sidoel.png" alt="Logo Waroeng Si Doel" class="brand-logo">
      <div class="brand">
        <h1>Waroeng Si Doel</h1>
        <small>Papan Antrean</small>
      </div>
    </a>
    <nav class="nav-links" aria-label="Navigasi utama">
      <a class="nav-link" href="<%= ctx %>/menu">Menu</a>
      <a class="nav-link active" href="<%= ctx %>/queue">Antrean <span class="nav-count"><%= navBadgeCount %></span></a>
      <% if (user != null && user.getRole() == UserRole.ADMIN) { %>
        <a class="nav-link" href="<%= ctx %>/order?view=history">Riwayat</a>
      <% } %>
      <span class="nav-divider" aria-hidden="true"></span>
      <% if (user != null && user.getRole() == UserRole.ADMIN) { %>
        <a class="btn btn-outline btn-sm" href="<%= ctx %>/admin">Dashboard Admin</a>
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
  <% String pageErr = (String) request.getAttribute("error"); if (pageErr != null) { %>
    <div class="alert alert-err"><%= pageErr %></div>
  <% } %>

  <div class="page-header">
    <div>
      <h2>Antrean Pengunjung</h2>
      <p>Ambil nomor antrean sesuai meja yang berstatus <strong>AVAILABLE</strong> dan pantau giliran secara langsung.</p>
    </div>
    <a href="<%= ctx %>/queue" class="btn btn-outline btn-sm">Refresh Status</a>
  </div>

  <!-- Summary Cards -->
  <div class="queue-summary-bar">
    <div class="summary-card calling">
      <% if (nowCalling != null) { %>
        <div class="summary-label">Sedang Dipanggil</div>
        <div class="summary-value">#<%= String.format("%02d", nowCalling.getQueueNumber()) %></div>
        <div class="summary-sub">
          <%= nowCalling.getGuestCount() %> tamu<%= nowCalling.getTableNumber() != null ? (" &middot; Meja " + nowCalling.getTableNumber()) : "" %>
        </div>
      <% } else if (latestTicketToday != null) { %>
        <div class="summary-label">Terakhir Masuk (Hari Ini)</div>
        <div class="summary-value">#<%= String.format("%02d", latestTicketToday.getQueueNumber()) %></div>
        <div class="summary-sub">
          <%= latestTicketToday.getTableNumber() != null ? ("Meja " + latestTicketToday.getTableNumber() + " &middot; ") : "" %><%= latestTicketToday.getGuestCount() %> tamu &middot; <%= latestTicketToday.getStatus() %>
        </div>
      <% } else { %>
        <div class="summary-label">Status Panggilan</div>
        <div class="summary-value">Standby</div>
        <div class="summary-sub">Belum ada antrean hari ini</div>
      <% } %>
    </div>
    <div class="summary-card">
      <% if (waitingCount > 0) { %>
        <div class="summary-label">Menunggu</div>
        <div class="summary-value"><%= waitingCount %></div>
        <div class="summary-sub">Estimasi ~<%= waitingCount * 10 %> mnt &middot; <%= totalTodayCount %> tiket hari ini</div>
      <% } else { %>
        <div class="summary-label">Total Tamu (Hari Ini)</div>
        <div class="summary-value"><%= totalGuestsToday %></div>
        <div class="summary-sub">Dari <%= totalTodayCount %> tiket &middot; Tanpa antrean</div>
      <% } %>
    </div>
    <div class="summary-card">
      <% if (calledCount > 0) { %>
        <div class="summary-label">Dipanggil</div>
        <div class="summary-value"><%= calledCount %></div>
        <div class="summary-sub"><%= seatedTodayCount %> sudah duduk hari ini</div>
      <% } else { %>
        <div class="summary-label">Sudah Duduk</div>
        <div class="summary-value"><%= seatedTodayCount %></div>
        <div class="summary-sub"><%= totalTodayCount > 0 ? (seatedTodayCount + " dari " + totalTodayCount + " tiket hari ini") : "Belum ada tamu duduk" %></div>
      <% } %>
    </div>
    <div class="summary-card">
      <div class="summary-label">Meja Kosong</div>
      <div class="summary-value"><%= availableTables %>/<%= tables.size() %></div>
      <div class="summary-sub"><%= reservedTables %> meja RESERVED</div>
    </div>
  </div>

  <div class="queue-workspace">
    <div style="display:grid; gap:14px;">
      <% if (myTicket != null) {
           String myClass = myTicket.getStatus().name().toLowerCase();
           int ahead = 0;
           if (myTicket.getStatus() == QueueStatus.WAITING) {
               for (QueueTicket q : queues) {
                   if (q.getStatus() == QueueStatus.WAITING && q.getId() < myTicket.getId()) ahead++;
               }
           }
      %>
        <div class="card my-ticket-card <%= myClass %>">
          <div style="display:flex; align-items:center; justify-content:space-between;">
            <span class="summary-label">Tiket Anda</span>
            <span class="q-badge q-<%= myClass %>"><%= myTicket.getStatus() %></span>
          </div>
          <div class="my-ticket-num">#<%= String.format("%02d", myTicket.getQueueNumber()) %></div>
          <div style="font-size:12.5px; color:var(--text-secondary); margin-bottom:10px;">
            <%= myTicket.getGuestCount() %> tamu
            <% if (myTicket.getTableNumber() != null) { %> &middot; <strong>Meja <%= myTicket.getTableNumber() %></strong><% } %>
            <% if (myTicket.getStatus() == QueueStatus.WAITING) { %>
              <br>Estimasi tunggu: <strong>~<%= (ahead + 1) * 10 %> menit</strong> (<%= ahead %> di depan Anda)
            <% } else if (myTicket.getStatus() == QueueStatus.CALLED) { %>
              <br><strong style="color:var(--brand);">Giliran Anda. Silakan menuju meja yang tersedia.</strong>
            <% } %>
          </div>
          <% if (myTicket.getStatus() == QueueStatus.WAITING || myTicket.getStatus() == QueueStatus.CALLED) { %>
            <form method="post" action="<%= ctx %>/queue" onsubmit="return lockQueueSubmit(this);">
              <input type="hidden" name="action" value="cancel">
              <input type="hidden" name="queueId" value="<%= myTicket.getId() %>">
              <button type="submit" class="btn btn-outline btn-sm" style="width:100%;">Batalkan Tiket</button>
            </form>
          <% } %>
        </div>
      <% } %>

      <div class="card">
        <h3 class="section-heading">Ambil Nomor Antrean</h3>
        <p style="font-size:12.5px; color:var(--text-secondary); margin-bottom:10px;">
          Pilih meja berstatus <strong>AVAILABLE</strong> dan masukkan jumlah tamu. Setiap meja &amp; sesi hanya dapat memiliki 1 tiket aktif.
        </p>
        <form id="takeQueueForm"
              method="post"
              action="<%= ctx %>/queue"
              data-has-active="<%= hasActiveTicket ? "true" : "false" %>"
              onsubmit="return lockQueueSubmit(this);">
          <input type="hidden" name="action" value="take">
          <input type="hidden" name="queueToken" value="<%= queueToken %>">

          <label for="queueTableSelect">Pilih Meja</label>
          <select id="queueTableSelect" name="tableNumber" required onchange="updateQueueFormState()" style="margin-bottom:10px;">
            <% if (tables.isEmpty()) { %>
              <option value="">Tidak ada data meja</option>
            <% } else {
                 for (DiningTable t : tables) {
                     boolean isAvail = (t.getStatus() == TableStatus.AVAILABLE);
                     boolean hasTkt = activeTableNumbers.contains(t.getTableNumber());
                     String note = isAvail ? (hasTkt ? "AVAILABLE - Sudah Ada Tiket" : "AVAILABLE") : t.getStatus().name();
            %>
              <option value="<%= t.getTableNumber() %>"
                      data-status="<%= t.getStatus().name() %>"
                      data-has-ticket="<%= hasTkt ? "true" : "false" %>"
                      <%= t.getTableNumber() == selectedTableNum ? "selected" : "" %>>
                Meja <%= t.getTableNumber() %> (Kap. <%= t.getCapacity() %>) &mdash; <%= note %>
              </option>
            <%   }
               } %>
          </select>

          <p style="font-size:12px; color:var(--text-muted); margin:6px 0 0;">
            Nomor tiket dibuat <strong>otomatis oleh sistem</strong> saat tombol ditekan agar tidak ada tiket ganda.
          </p>

          <div id="queueTableWarning"
               style="display:none; margin-top:10px; padding:8px 10px; border-radius:var(--radius-sm); background:#fef2f2; border:1px solid #fecaca; color:var(--red); font-size:12px;"></div>

          <button id="takeQueueBtn" type="submit" class="btn btn-primary" style="width:100%; margin-top:12px;">
            Ambil Tiket
          </button>
        </form>
      </div>
    </div>

    <div style="display:grid; gap:14px;">
      <!-- Status Meja Saat Ini -->
      <div class="card" style="padding:14px 18px;">
        <div style="display:flex; align-items:center; justify-content:space-between; gap:8px; margin-bottom:10px; flex-wrap:wrap;">
          <h3 class="section-heading" style="margin-bottom:0;">Status Meja Saat Ini</h3>
          <span style="font-size:12px; color:var(--text-muted);"><%= availableTables %> tersedia &middot; <%= reservedTables %> reserved</span>
        </div>
        <div style="display:flex; flex-wrap:wrap; gap:8px;">
          <% for (DiningTable t : tables) {
               boolean avail = (t.getStatus() == TableStatus.AVAILABLE);
               String pillClass = avail ? "status-available" : "status-reserved";
               String dotClass = avail ? "dot-available" : "dot-reserved";
          %>
            <span class="pill-status <%= pillClass %>" style="padding:6px 10px; font-size:12px;">
              <span class="dot <%= dotClass %>"></span>
              Meja <%= t.getTableNumber() %> (Kap. <%= t.getCapacity() %>) &middot; <%= t.getStatus() %>
            </span>
          <% } %>
        </div>
      </div>

      <!-- Daftar Antrean -->
      <div class="card" style="padding:0; overflow-x:auto;">
        <div style="padding:16px 18px 12px; border-bottom:1px solid var(--border); display:flex; align-items:center; justify-content:space-between; gap:8px; flex-wrap:wrap;">
          <h3 class="section-heading" style="margin-bottom:0;">Daftar Antrean</h3>
          <span style="font-size:12px; color:var(--text-muted);"><%= totalTodayCount %> tiket hari ini &middot; <%= queues.size() %> total riwayat</span>
        </div>
        <% if (queues.isEmpty()) { %>
          <div style="text-align:center; padding:32px 12px; color:var(--text-muted); font-size:13px;">
            Belum ada tiket antrean saat ini.
          </div>
        <% } else { %>
          <table>
            <thead>
              <tr>
                <th>No. Tiket</th>
                <th>Tamu</th>
                <th>Meja</th>
                <th>Waktu</th>
                <th>Status</th>
              </tr>
            </thead>
            <tbody>
            <% for (QueueTicket q : queues) {
                 String qs = q.getStatus().name().toLowerCase();
            %>
              <tr class="<%= (myQueueId != null && q.getId() == myQueueId) ? "row-highlight" : "" %>">
                <td class="num"><strong>#<%= String.format("%02d", q.getQueueNumber()) %></strong></td>
                <td class="num"><%= q.getGuestCount() %> org</td>
                <td><%= q.getTableNumber() != null ? ("Meja " + q.getTableNumber()) : "&mdash;" %></td>
                <td class="num"><%= q.getCreatedAt() != null ? q.getCreatedAt().format(tf) : "&mdash;" %></td>
                <td><span class="q-badge q-<%= qs %>"><%= q.getStatus() %></span></td>
              </tr>
            <% } %>
            </tbody>
          </table>
        <% } %>
      </div>
    </div>
  </div>
</main>
<script src="<%= ctx %>/assets/js/app.js?v=10"></script>
</body>
</html>
