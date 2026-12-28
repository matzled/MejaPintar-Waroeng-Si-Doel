function applyMenuFilters(forcedCat) {
  const activePill = document.querySelector('.filter-pill.active');
  const cat = forcedCat || (activePill ? activePill.dataset.cat : 'ALL');
  const searchEl = document.getElementById('menuSearchInput');
  const q = searchEl ? searchEl.value.trim().toLowerCase() : '';

  document.querySelectorAll('.menu-card').forEach(card => {
    const matchCat = (cat === 'ALL' || card.dataset.category === cat);
    const matchQuery = !q || (card.dataset.name || '').includes(q) || (card.dataset.desc || '').includes(q);
    card.style.display = (matchCat && matchQuery) ? 'flex' : 'none';
  });
}

function filterCategory(cat, btn) {
  document.querySelectorAll('.filter-pill').forEach(p => p.classList.remove('active'));
  if (btn) btn.classList.add('active');
  applyMenuFilters(cat);
}

function changeTable(selectEl) {
  const val = selectEl.value;
  if (val) {
    const base = selectEl.dataset.base || '';
    window.location.href = base + '/menu?table=' + encodeURIComponent(val);
  }
}

function handleImgError(imgEl) {
  imgEl.style.display = 'none';
  const fallback = imgEl.nextElementSibling;
  if (fallback && fallback.classList.contains('menu-img-fallback')) {
    fallback.style.display = 'block';
  }
}

function startCountdowns() {
  document.querySelectorAll('[data-deadline]').forEach(el => {
    const deadline = new Date(el.dataset.deadline.replace(' ', 'T')).getTime();
    const tick = () => {
      const diff = deadline - Date.now();
      if (diff <= 0) { el.textContent = 'Kedaluwarsa (Auto-Close)'; return; }
      const m = Math.floor(diff / 60000);
      const s = Math.floor((diff % 60000) / 1000);
      el.textContent = m + 'm ' + (s < 10 ? '0' : '') + s + 'd';
    };
    tick();
    setInterval(tick, 1000);
  });
}

function updateQueueFormState() {
  const form = document.getElementById('takeQueueForm');
  const select = document.getElementById('queueTableSelect');
  const btn = document.getElementById('takeQueueBtn');
  const guestInput = document.getElementById('guestCount');
  const warning = document.getElementById('queueTableWarning');
  if (!form || !select || !btn) return;

  const hasActiveTicket = form.dataset.hasActive === 'true';
  if (hasActiveTicket) {
    btn.disabled = true;
    btn.textContent = 'Tiket Aktif Sudah Ada';
    if (guestInput) guestInput.disabled = true;
    select.disabled = true;
    if (warning) {
      warning.style.display = 'block';
      warning.textContent = 'Anda sudah memiliki tiket antrean aktif. Batalkan tiket tersebut jika ingin mengambil tiket baru.';
    }
    return;
  }

  const opt = select.options[select.selectedIndex];
  if (!opt || !opt.value) {
    btn.disabled = true;
    btn.textContent = 'Pilih Meja Terlebih Dahulu';
    if (guestInput) guestInput.disabled = true;
    if (warning) {
      warning.style.display = 'block';
      warning.textContent = 'Tidak ada meja AVAILABLE yang dipilih.';
    }
    return;
  }

  const status = opt.dataset.status || '';
  const hasTicket = opt.dataset.hasTicket === 'true';
  const tableNum = opt.value;

  if (status !== 'AVAILABLE') {
    btn.disabled = true;
    btn.textContent = 'Meja ' + tableNum + ' ' + status;
    if (guestInput) guestInput.disabled = true;
    if (warning) {
      warning.style.display = 'block';
      warning.textContent = 'Meja ' + tableNum + ' berstatus ' + status + '. Tidak dapat mengambil tiket untuk meja ini.';
    }
  } else if (hasTicket) {
    btn.disabled = true;
    btn.textContent = 'Meja ' + tableNum + ' Sudah Ada Tiket';
    if (guestInput) guestInput.disabled = true;
    if (warning) {
      warning.style.display = 'block';
      warning.textContent = 'Meja ' + tableNum + ' sudah memiliki tiket antrean aktif. Pilih meja AVAILABLE lain.';
    }
  } else {
    btn.disabled = false;
    btn.textContent = 'Ambil Tiket (Meja ' + tableNum + ')';
    if (guestInput) guestInput.disabled = false;
    if (warning) {
      warning.style.display = 'none';
      warning.textContent = '';
    }
  }
}

function lockQueueSubmit(form) {
  const btn = form.querySelector('button[type="submit"]');
  if (btn) {
    if (btn.disabled || form.dataset.submitted === 'true') {
      return false;
    }
    form.dataset.submitted = 'true';
    btn.disabled = true;
    btn.textContent = 'Memproses...';
  }
  return true;
}

function previewMenuImage(input) {
  const preview = document.getElementById('menuPhotoPreview');
  if (!preview) return;
  const file = input.files && input.files[0];
  if (!file || !file.type || !file.type.startsWith('image/')) {
    preview.src = '';
    preview.style.display = 'none';
    return;
  }
  const reader = new FileReader();
  reader.onload = e => {
    preview.src = e.target.result;
    preview.style.display = 'block';
  };
  reader.readAsDataURL(file);
}

function openModal(id) {
  const modal = document.getElementById(id);
  if (!modal) return;
  modal.classList.add('is-open');
  document.body.classList.add('modal-open');
}

function closeModal(id) {
  const modal = document.getElementById(id);
  if (!modal) return;
  modal.classList.remove('is-open');
  if (!document.querySelector('.modal-overlay.is-open')) {
    document.body.classList.remove('modal-open');
  }
}

function selectPaymentMethod(method) {
  const cards = document.querySelectorAll('.pay-method-card');
  cards.forEach(c => {
    c.classList.toggle('active', c.dataset.method === method);
  });
  const qrisPanel = document.getElementById('payPanelQris');
  const cashPanel = document.getElementById('payPanelCash');
  if (qrisPanel) qrisPanel.classList.toggle('active', method === 'QRIS');
  if (cashPanel) cashPanel.classList.toggle('active', method === 'CASH');
}

function confirmCancelOrder() {
  return window.confirm('Yakin ingin membatalkan pesanan ini? Stok menu akan dikembalikan dan meja akan dilepas.');
}

function printReceipt() {
  window.print();
}

document.addEventListener('keydown', e => {
  if (e.key === 'Escape') {
    const openModals = document.querySelectorAll('.modal-overlay.is-open');
    openModals.forEach(m => closeModal(m.id));
  }
});

document.addEventListener('DOMContentLoaded', () => {
  startCountdowns();
  updateQueueFormState();
  if (document.querySelector('.modal-overlay.is-open')) {
    document.body.classList.add('modal-open');
  }
});
