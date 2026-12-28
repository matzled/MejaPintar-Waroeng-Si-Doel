<%@ page contentType="text/html;charset=UTF-8" %>
<% String ctx = request.getContextPath(); %>
<!DOCTYPE html>
<html lang="id">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>Login Admin — Waroeng Si Doel</title>
  <link rel="icon" type="image/png" href="<%= ctx %>/assets/img/logo-sidoel.png">
  <link rel="stylesheet" href="<%= ctx %>/assets/css/style.css?v=9">
</head>
<body>
<main class="login-shell">
  <div class="card login-card">
    <div class="login-header">
      <img src="<%= ctx %>/assets/img/logo-sidoel.png" alt="Logo Waroeng Si Doel" class="login-logo">
      <h1>Masuk Admin</h1>
      <p>Waroeng Si Doel &middot; MejaPintar</p>
    </div>
    <% if (request.getAttribute("error") != null) { %>
      <div class="alert alert-err"><%= request.getAttribute("error") %></div>
    <% } %>
    <form method="post" action="<%= ctx %>/login">
      <label for="email">Email</label>
      <input id="email" type="email" name="email" required value="admin@sidoel.id">
      <label for="password">Password</label>
      <input id="password" type="password" name="password" required placeholder="Masukkan password">
      <button type="submit" class="btn btn-primary" style="width:100%; margin-top:16px;">Masuk</button>
    </form>
    <div class="login-demo">
      Demo: <code>admin@sidoel.id</code> / <code>admin123</code>
    </div>
    <div style="margin-top:14px; text-align:center;">
      <a href="<%= ctx %>/menu" style="font-size:12.5px; color:var(--text-secondary); font-weight:500;">&larr; Kembali ke Menu</a>
    </div>
  </div>
</main>
</body>
</html>
