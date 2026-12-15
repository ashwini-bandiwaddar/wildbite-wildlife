const WildBiteApp = {
  destinations: [],
  animals: [],
  categories: [],
  menuItems: [],
  offers: [],
  selectedCategoryId: null,
  selectedSlot: "MORNING_06_00",
  safariOfferDiscountPercent: 0,
  appliedSafariOfferCode: null,
  appliedCartOfferCode: null,

  async init() {
    this.bindEvents();
    this.setDefaultBookingDate();
    this.syncAuthUI();

    await Promise.all([
      this.checkHealth(),
      this.loadDestinations(),
      this.loadAnimals(),
      this.loadCafeCatalog(),
      this.loadOffers(),
      this.loadEmergencyInfo(),
    ]);

    if (WildBiteApi.getToken()) {
      await this.refreshCart();
    } else {
      this.renderCartDrawer(null);
    }
  },

  bindEvents() {
    document.getElementById("nav-toggle-btn").addEventListener("click", () => {
      document.getElementById("nav-links").classList.toggle("open");
    });

    document.getElementById("check-health-btn").addEventListener("click", () => this.checkHealth());

    // Destinations search/filter
    document.getElementById("dest-search").addEventListener("input", () => this.loadDestinations());
    document.getElementById("dest-state-filter").addEventListener("change", () => this.loadDestinations());
    document.getElementById("dest-reset-btn").addEventListener("click", () => {
      document.getElementById("dest-search").value = "";
      document.getElementById("dest-state-filter").value = "";
      this.loadDestinations();
    });

    // Animals search/filter
    document.getElementById("animal-search").addEventListener("input", () => this.loadAnimals());
    document.getElementById("animal-status-filter").addEventListener("change", () => this.loadAnimals());
    document.getElementById("animal-reset-btn").addEventListener("click", () => {
      document.getElementById("animal-search").value = "";
      document.getElementById("animal-status-filter").value = "";
      this.loadAnimals();
    });

    // Safari booking
    document.getElementById("booking-destination").addEventListener("change", () => {
      this.loadSafariSlots();
      this.updateSafariSummary();
    });
    document.getElementById("booking-date").addEventListener("change", () => this.loadSafariSlots());
    document.getElementById("booking-visitors").addEventListener("input", () => this.updateSafariSummary());
    document.getElementById("validate-safari-offer-btn").addEventListener("click", () => this.applySafariOffer());
    document.getElementById("safari-booking-form").addEventListener("submit", (e) => this.submitSafariBooking(e));

    // Cafe search & veg filter
    document.getElementById("cafe-search").addEventListener("input", () => this.loadCafeMenu());
    document.getElementById("cafe-veg-only").addEventListener("change", () => this.loadCafeMenu());

    // Cart Drawer
    document.getElementById("open-cart-btn").addEventListener("click", () => this.openCartDrawer());
    document.getElementById("cafe-view-cart-btn").addEventListener("click", () => this.openCartDrawer());
    document.getElementById("close-cart-btn").addEventListener("click", () => this.closeCartDrawer());
    document.getElementById("apply-cart-offer-btn").addEventListener("click", () => {
      this.appliedCartOfferCode = document.getElementById("cart-offer-input").value.trim() || null;
      this.refreshCart();
    });
    document.getElementById("place-food-order-btn").addEventListener("click", () => this.placeFoodOrder());

    // Emergency Form
    document.getElementById("emergency-form").addEventListener("submit", (e) => this.submitEmergencyAlert(e));

    // Auth Modal & Tabs
    document.getElementById("open-auth-btn").addEventListener("click", () => this.openAuthModal("login"));
    document.getElementById("tab-login-btn").addEventListener("click", () => this.switchAuthTab("login"));
    document.getElementById("tab-register-btn").addEventListener("click", () => this.switchAuthTab("register"));
    document.getElementById("login-form").addEventListener("submit", (e) => this.handleLogin(e));
    document.getElementById("register-form").addEventListener("submit", (e) => this.handleRegister(e));
    document.getElementById("logout-btn").addEventListener("click", () => this.handleLogout());

    // Dashboards
    document.getElementById("open-dashboard-btn").addEventListener("click", () => {
      WildBiteDashboards.openUserDashboard("bookings");
    });
    document.getElementById("footer-dashboard-link").addEventListener("click", (e) => {
      e.preventDefault();
      if (WildBiteApi.getToken()) {
        WildBiteDashboards.openUserDashboard("bookings");
      } else {
        this.openAuthModal("login");
      }
    });
    document.getElementById("open-admin-btn").addEventListener("click", () => {
      WildBiteDashboards.openAdminDashboard("overview");
    });

    document.querySelectorAll("[data-user-tab]").forEach((btn) => {
      btn.addEventListener("click", () => {
        WildBiteDashboards.highlightTab("user-dash-tabs", "data-user-tab", btn.dataset.userTab);
        WildBiteDashboards.renderUserTab(btn.dataset.userTab);
      });
    });

    document.querySelectorAll("[data-admin-tab]").forEach((btn) => {
      btn.addEventListener("click", () => {
        WildBiteDashboards.highlightTab("admin-dash-tabs", "data-admin-tab", btn.dataset.adminTab);
        WildBiteDashboards.renderAdminTab(btn.dataset.adminTab);
      });
    });

    // Modal close buttons
    document.querySelectorAll("[data-close-modal]").forEach((btn) => {
      btn.addEventListener("click", () => {
        document.getElementById(btn.dataset.closeModal).classList.add("hidden");
      });
    });

    document.getElementById("print-invoice-btn").addEventListener("click", () => window.print());
  },

  setDefaultBookingDate() {
    const today = new Date().toISOString().slice(0, 10);
    const input = document.getElementById("booking-date");
    input.min = today;
    input.value = today;
  },

  syncAuthUI() {
    const user = WildBiteApi.getUser();
    const isLoggedIn = Boolean(WildBiteApi.getToken() && user);
    const isAdmin = isLoggedIn && user.role === "ROLE_ADMIN";

    document.getElementById("open-auth-btn").classList.toggle("hidden", isLoggedIn);
    document.getElementById("logout-btn").classList.toggle("hidden", !isLoggedIn);
    document.getElementById("open-dashboard-btn").classList.toggle("hidden", !isLoggedIn);
    document.getElementById("open-admin-btn").classList.toggle("hidden", !isAdmin);

    if (isLoggedIn) {
      document.getElementById("open-dashboard-btn").textContent = user.fullName.split(" ")[0] + "'s Dashboard";
      if (!document.getElementById("emg-name").value) {
        document.getElementById("emg-name").value = user.fullName;
      }
      if (!document.getElementById("emg-phone").value) {
        document.getElementById("emg-phone").value = user.phone;
      }
    }
  },

  async checkHealth() {
    const statusEl = document.getElementById("health-status");
    const dotEl = document.getElementById("health-dot");
    try {
      const data = await WildBiteApi.request("/health");
      const dbStatus = data.database ? data.database.status : "UNKNOWN";
      statusEl.textContent = `API ${data.status} | MySQL: ${dbStatus}`;
      dotEl.className = "dot ok";
    } catch {
      statusEl.textContent = "Backend unreachable on port 8080";
      dotEl.className = "dot error";
    }
  },

  async loadDestinations() {
    const q = document.getElementById("dest-search").value.trim();
    const state = document.getElementById("dest-state-filter").value;
    const params = new URLSearchParams();
    if (q) params.set("q", q);
    if (state) params.set("state", state);

    try {
      const list = await WildBiteApi.request(`/destinations${params.toString() ? `?${params}` : ""}`);
      this.destinations = list;
      if (!q && !state) {
        this.populateDestinationSelectors(list);
        document.getElementById("stat-destinations").textContent = String(list.length);
      }
      this.renderDestinations(list);
    } catch (err) {
      document.getElementById("destinations-grid").innerHTML = `<p>${WildBiteApi.escapeHtml(err.message)}</p>`;
    }
  },

  populateDestinationSelectors(list) {
    const stateFilter = document.getElementById("dest-state-filter");
    const currentVal = stateFilter.value;
    const states = [...new Set(list.map((d) => d.state))];
    stateFilter.innerHTML = `<option value="">All States</option>${states
      .map((s) => `<option value="${WildBiteApi.escapeHtml(s)}">${WildBiteApi.escapeHtml(s)}</option>`)
      .join("")}`;
    stateFilter.value = currentVal;

    const bookingSelect = document.getElementById("booking-destination");
    const prevDest = bookingSelect.value;
    bookingSelect.innerHTML = list
      .map((d) => `<option value="${d.id}">${WildBiteApi.escapeHtml(d.name)} (${WildBiteApi.escapeHtml(d.state)})</option>`)
      .join("");
    if (prevDest && list.some((d) => String(d.id) === prevDest)) {
      bookingSelect.value = prevDest;
    }
    this.loadSafariSlots();
    this.updateSafariSummary();
  },

  renderDestinations(list) {
    const grid = document.getElementById("destinations-grid");
    const esc = WildBiteApi.escapeHtml;
    if (!list.length) {
      grid.innerHTML = "<p class='card-meta'>No matching wildlife destinations found.</p>";
      return;
    }
    grid.innerHTML = list.map((d) => `
      <article class="card">
        <div class="card-img-wrap">
          <img src="${esc(d.imageUrl)}" alt="${esc(d.name)}" />
          <span class="card-badge">${esc(d.state)}</span>
          ${d.featured ? '<span class="card-badge card-badge-right">Popular</span>' : ""}
        </div>
        <div class="card-body">
          <h3 class="card-title">${esc(d.name)}</h3>
          <p class="card-meta">${esc(d.location)} &bull; Best: ${esc(d.bestSeason)}</p>
          <p class="card-text">${esc(d.description)}</p>
          <p class="card-meta"><strong>Activities:</strong> ${esc(d.activities)}</p>
          <div class="card-footer">
            <span class="price-tag">${WildBiteApi.formatCurrency(d.safariPricePerPerson)}<small>/person</small></span>
            <div style="display:flex; gap:0.45rem;">
              <button class="btn btn-outline btn-sm" data-dest-detail="${d.id}" type="button">Details</button>
              <button class="btn btn-primary btn-sm" data-dest-book="${d.id}" type="button">Book</button>
            </div>
          </div>
        </div>
      </article>
    `).join("");

    grid.querySelectorAll("[data-dest-detail]").forEach((btn) => {
      btn.addEventListener("click", () => {
        const dest = list.find((x) => x.id === Number(btn.dataset.destDetail));
        if (dest) this.openDestinationModal(dest);
      });
    });
    grid.querySelectorAll("[data-dest-book]").forEach((btn) => {
      btn.addEventListener("click", () => {
        document.getElementById("booking-destination").value = btn.dataset.destBook;
        this.loadSafariSlots();
        this.updateSafariSummary();
        document.getElementById("safari-booking").scrollIntoView({ behavior: "smooth" });
      });
    });
  },

  openDestinationModal(dest) {
    const esc = WildBiteApi.escapeHtml;
    document.getElementById("detail-modal-title").textContent = dest.name;
    document.getElementById("detail-modal-body").innerHTML = `
      <img src="${esc(dest.imageUrl)}" alt="${esc(dest.name)}" style="width:100%; height:240px; object-fit:cover; border-radius:10px; margin-bottom:1rem;" />
      <p class="card-meta" style="margin-bottom:0.6rem;"><strong>Location:</strong> ${esc(dest.location)}, ${esc(dest.state)} | <strong>Best Season:</strong> ${esc(dest.bestSeason)}</p>
      <p style="margin-bottom:1rem;">${esc(dest.description)}</p>
      <div class="summary-box" style="margin-bottom:1rem;">
        <div class="summary-row"><span>Activities</span><strong>${esc(dest.activities)}</strong></div>
        <div class="summary-row"><span>Sanctuary Entry Fee</span><span>${WildBiteApi.formatCurrency(dest.entryFee)}</span></div>
        <div class="summary-row"><span>Guided Safari Fee</span><strong>${WildBiteApi.formatCurrency(dest.safariPricePerPerson)} / person</strong></div>
      </div>
      <button id="modal-book-dest-btn" class="btn btn-primary" type="button">Book Safari at ${esc(dest.name)}</button>
    `;
    document.getElementById("modal-book-dest-btn").addEventListener("click", () => {
      document.getElementById("detail-modal").classList.add("hidden");
      document.getElementById("booking-destination").value = String(dest.id);
      this.loadSafariSlots();
      this.updateSafariSummary();
      document.getElementById("safari-booking").scrollIntoView({ behavior: "smooth" });
    });
    document.getElementById("detail-modal").classList.remove("hidden");
  },

  async loadAnimals() {
    const q = document.getElementById("animal-search").value.trim();
    const status = document.getElementById("animal-status-filter").value;
    const params = new URLSearchParams();
    if (q) params.set("q", q);
    if (status) params.set("status", status);

    try {
      const list = await WildBiteApi.request(`/animals${params.toString() ? `?${params}` : ""}`);
      this.animals = list;
      if (!q && !status) {
        document.getElementById("stat-animals").textContent = String(list.length);
      }
      this.renderAnimals(list);
    } catch (err) {
      document.getElementById("animals-grid").innerHTML = `<p>${WildBiteApi.escapeHtml(err.message)}</p>`;
    }
  },

  renderAnimals(list) {
    const grid = document.getElementById("animals-grid");
    const esc = WildBiteApi.escapeHtml;
    if (!list.length) {
      grid.innerHTML = "<p class='card-meta'>No matching animals found.</p>";
      return;
    }
    grid.innerHTML = list.map((a) => `
      <article class="card">
        <div class="card-img-wrap">
          <img src="${esc(a.imageUrl)}" alt="${esc(a.name)}" />
          <span class="card-badge">${esc(a.conservationStatus)}</span>
        </div>
        <div class="card-body">
          <h3 class="card-title">${esc(a.name)}</h3>
          <p class="card-meta"><em>${esc(a.species)}</em></p>
          <p class="card-meta"><strong>Habitat:</strong> ${esc(a.habitat)}</p>
          <p class="card-meta"><strong>Diet:</strong> ${esc(a.foodHabits)}</p>
          <p class="card-text">${esc(a.interestingFacts)}</p>
          <div class="card-footer">
            <span class="card-meta">${esc(a.destinationName || "Multiple Parks")}</span>
            <button class="btn btn-outline btn-sm" data-animal-detail="${a.id}" type="button">Species Card</button>
          </div>
        </div>
      </article>
    `).join("");

    grid.querySelectorAll("[data-animal-detail]").forEach((btn) => {
      btn.addEventListener("click", () => {
        const animal = list.find((x) => x.id === Number(btn.dataset.animalDetail));
        if (!animal) return;
        document.getElementById("detail-modal-title").textContent = `${animal.name} (${animal.species})`;
        document.getElementById("detail-modal-body").innerHTML = `
          <img src="${esc(animal.imageUrl)}" alt="${esc(animal.name)}" style="width:100%; height:240px; object-fit:cover; border-radius:10px; margin-bottom:1rem;" />
          <div class="summary-box">
            <div class="summary-row"><span>Scientific Species</span><em>${esc(animal.species)}</em></div>
            <div class="summary-row"><span>Conservation Status</span><strong>${esc(animal.conservationStatus)}</strong></div>
            <div class="summary-row"><span>Habitat</span><span>${esc(animal.habitat)}</span></div>
            <div class="summary-row"><span>Food Habits</span><span>${esc(animal.foodHabits)}</span></div>
            <div class="summary-row"><span>Primary Sanctuary</span><span>${esc(animal.destinationName || "Various Sanctuaries")}</span></div>
          </div>
          <p style="margin-top:1rem;"><strong>Interesting Field Facts:</strong> ${esc(animal.interestingFacts)}</p>
        `;
        document.getElementById("detail-modal").classList.remove("hidden");
      });
    });
  },

  async loadSafariSlots() {
    const destId = document.getElementById("booking-destination").value;
    const date = document.getElementById("booking-date").value;
    const grid = document.getElementById("safari-slots-grid");
    if (!destId || !date) return;

    try {
      const slots = await WildBiteApi.request(`/safari/slots?destinationId=${destId}&date=${date}`);
      grid.innerHTML = slots.map((s) => `
        <button type="button" class="slot-card ${this.selectedSlot === s.timeSlot ? "active" : ""}" data-slot="${WildBiteApi.escapeHtml(s.timeSlot)}">
          <strong>${WildBiteApi.escapeHtml(s.label)}</strong>
          <span>${s.remainingSpots} / ${s.maxCapacity} seats open</span>
        </button>
      `).join("");

      grid.querySelectorAll("[data-slot]").forEach((btn) => {
        btn.addEventListener("click", () => {
          this.selectedSlot = btn.dataset.slot;
          grid.querySelectorAll(".slot-card").forEach((c) => c.classList.remove("active"));
          btn.classList.add("active");
        });
      });
    } catch (err) {
      grid.innerHTML = `<p class="card-meta">${WildBiteApi.escapeHtml(err.message)}</p>`;
    }
  },

  async applySafariOffer() {
    const code = document.getElementById("booking-offer-code").value.trim();
    if (!code) {
      this.safariOfferDiscountPercent = 0;
      this.appliedSafariOfferCode = null;
      this.updateSafariSummary();
      return;
    }
    try {
      const res = await WildBiteApi.request(`/offers/validate?code=${encodeURIComponent(code)}&scope=SAFARI`);
      this.safariOfferDiscountPercent = Number(res.discountPercent);
      this.appliedSafariOfferCode = res.code;
      WildBiteApi.toast(`Offer ${res.code} applied (${res.discountPercent}% off)`);
      this.updateSafariSummary();
    } catch (err) {
      this.safariOfferDiscountPercent = 0;
      this.appliedSafariOfferCode = null;
      WildBiteApi.toast(err.message, true);
      this.updateSafariSummary();
    }
  },

  updateSafariSummary() {
    const destId = Number(document.getElementById("booking-destination").value);
    const visitors = Math.max(1, Number(document.getElementById("booking-visitors").value || 1));
    const dest = this.destinations.find((d) => d.id === destId);
    if (!dest) return;

    const perVisitor = Number(dest.safariPricePerPerson) + Number(dest.entryFee);
    const subtotal = perVisitor * visitors;
    const discount = subtotal * (this.safariOfferDiscountPercent / 100);
    const taxable = Math.max(0, subtotal - discount);
    const tax = taxable * 0.05;
    const total = taxable + tax;

    document.getElementById("sum-dest-name").textContent = dest.name;
    document.getElementById("sum-per-visitor").textContent = WildBiteApi.formatCurrency(perVisitor);
    document.getElementById("sum-visitors").textContent = String(visitors);
    document.getElementById("sum-subtotal").textContent = WildBiteApi.formatCurrency(subtotal);
    document.getElementById("sum-discount").textContent = `- ${WildBiteApi.formatCurrency(discount)}`;
    document.getElementById("sum-tax").textContent = WildBiteApi.formatCurrency(tax);
    document.getElementById("sum-total").textContent = WildBiteApi.formatCurrency(total);
  },

  async submitSafariBooking(e) {
    e.preventDefault();
    if (!WildBiteApi.getToken()) {
      WildBiteApi.toast("Please sign in first to confirm your safari booking", true);
      this.openAuthModal("login");
      return;
    }
    try {
      const payload = {
        destinationId: Number(document.getElementById("booking-destination").value),
        safariDate: document.getElementById("booking-date").value,
        timeSlot: this.selectedSlot,
        visitorsCount: Number(document.getElementById("booking-visitors").value),
        offerCode: this.appliedSafariOfferCode || document.getElementById("booking-offer-code").value.trim() || null,
        specialRequests: document.getElementById("booking-notes").value.trim() || null,
      };
      const booking = await WildBiteApi.request("/safari/bookings", {
        method: "POST",
        body: JSON.stringify(payload),
      });
      WildBiteApi.toast(`Safari confirmed: ${booking.bookingCode}`);
      await this.loadSafariSlots();
      this.showSafariReceipt(booking);
    } catch (err) {
      WildBiteApi.toast(err.message, true);
    }
  },

  showSafariReceipt(b) {
    const esc = WildBiteApi.escapeHtml;
    document.getElementById("invoice-modal-title").textContent = `Safari Pass & Receipt — ${b.bookingCode}`;
    document.getElementById("invoice-modal-body").innerHTML = `
      <div style="border:2px solid var(--color-primary); border-radius:12px; padding:1.25rem;">
        <div style="display:flex; justify-content:space-between; align-items:center; margin-bottom:1rem;">
          <div>
            <h2 style="color:var(--color-primary);">Smart WildBite Safari Pass</h2>
            <p class="card-meta">Booking Code: <strong>${esc(b.bookingCode)}</strong></p>
          </div>
          <span class="pill pill-status-${esc(b.status)}">${esc(b.status)}</span>
        </div>
        <div class="summary-box">
          <div class="summary-row"><span>Visitor Name</span><strong>${esc(b.userName)}</strong></div>
          <div class="summary-row"><span>Sanctuary</span><strong>${esc(b.destinationName)}</strong></div>
          <div class="summary-row"><span>Safari Date</span><span>${esc(b.safariDate)}</span></div>
          <div class="summary-row"><span>Time Slot</span><span>${esc(b.timeSlot)}</span></div>
          <div class="summary-row"><span>Visitors</span><span>${b.visitorsCount}</span></div>
          <div class="summary-row"><span>Subtotal</span><span>${WildBiteApi.formatCurrency(b.subtotal)}</span></div>
          <div class="summary-row"><span>Discount ${b.offerCode ? `(${esc(b.offerCode)})` : ""}</span><span>- ${WildBiteApi.formatCurrency(b.discountAmount)}</span></div>
          <div class="summary-row"><span>Eco-Tourism GST (5%)</span><span>${WildBiteApi.formatCurrency(b.taxAmount)}</span></div>
          <div class="summary-row summary-total"><span>Total Paid</span><span>${WildBiteApi.formatCurrency(b.totalAmount)}</span></div>
        </div>
      </div>
    `;
    document.getElementById("invoice-modal").classList.remove("hidden");
  },

  async loadCafeCatalog() {
    try {
      const categories = await WildBiteApi.request("/cafe/categories");
      this.categories = categories;
      this.renderCafeCategories(categories);
      await this.loadCafeMenu();
    } catch (err) {
      document.getElementById("cafe-menu-grid").innerHTML = `<p>${WildBiteApi.escapeHtml(err.message)}</p>`;
    }
  },

  renderCafeCategories(categories) {
    const tabs = document.getElementById("cafe-category-tabs");
    const esc = WildBiteApi.escapeHtml;
    tabs.innerHTML = `
      <button type="button" class="tab-pill ${this.selectedCategoryId === null ? "active" : ""}" data-cat-id="">All Items</button>
      ${categories.map((c) => `
        <button type="button" class="tab-pill ${this.selectedCategoryId === c.id ? "active" : ""}" data-cat-id="${c.id}">
          ${esc(c.name)}
        </button>
      `).join("")}
    `;
    tabs.querySelectorAll("[data-cat-id]").forEach((btn) => {
      btn.addEventListener("click", () => {
        this.selectedCategoryId = btn.dataset.catId ? Number(btn.dataset.catId) : null;
        this.renderCafeCategories(categories);
        this.loadCafeMenu();
      });
    });
  },

  async loadCafeMenu() {
    const q = document.getElementById("cafe-search").value.trim();
    const vegOnly = document.getElementById("cafe-veg-only").checked;
    const params = new URLSearchParams();
    if (this.selectedCategoryId !== null) params.set("categoryId", String(this.selectedCategoryId));
    if (q) params.set("q", q);
    if (vegOnly) params.set("vegOnly", "true");

    try {
      const items = await WildBiteApi.request(`/cafe/menu${params.toString() ? `?${params}` : ""}`);
      this.menuItems = items;
      if (this.selectedCategoryId === null && !q && !vegOnly) {
        document.getElementById("stat-cafe-items").textContent = String(items.length);
      }
      this.renderCafeMenu(items);
    } catch (err) {
      document.getElementById("cafe-menu-grid").innerHTML = `<p>${WildBiteApi.escapeHtml(err.message)}</p>`;
    }
  },

  renderCafeMenu(items) {
    const grid = document.getElementById("cafe-menu-grid");
    const esc = WildBiteApi.escapeHtml;
    if (!items.length) {
      grid.innerHTML = "<p class='card-meta'>No matching dishes found in WildBite Cafe.</p>";
      return;
    }
    grid.innerHTML = items.map((m) => `
      <article class="card">
        <div class="card-img-wrap">
          <img src="${esc(m.imageUrl)}" alt="${esc(m.name)}" />
          <span class="card-badge">${esc(m.categoryName)}</span>
        </div>
        <div class="card-body">
          <div style="display:flex; justify-content:space-between; align-items:center; gap:0.5rem;">
            <h3 class="card-title">${esc(m.name)}</h3>
            <span class="pill ${m.vegetarian ? "pill-veg" : "pill-nonveg"}">${m.vegetarian ? "Veg" : "Non-Veg"}</span>
          </div>
          <p class="card-text">${esc(m.description)}</p>
          <div class="card-footer">
            <span class="price-tag">${WildBiteApi.formatCurrency(m.price)}</span>
            <button class="btn btn-primary btn-sm" data-add-cart="${m.id}" type="button">Add to Cart</button>
          </div>
        </div>
      </article>
    `).join("");

    grid.querySelectorAll("[data-add-cart]").forEach((btn) => {
      btn.addEventListener("click", () => this.addToCart(Number(btn.dataset.addCart)));
    });
  },

  async addToCart(menuItemId) {
    if (!WildBiteApi.getToken()) {
      WildBiteApi.toast("Please sign in to add items to your cafe cart", true);
      this.openAuthModal("login");
      return;
    }
    try {
      const summary = await WildBiteApi.request("/cart/items", {
        method: "POST",
        body: JSON.stringify({ menuItemId, quantity: 1 }),
      });
      this.renderCartDrawer(summary);
      WildBiteApi.toast("Added to WildBite Cafe cart");
    } catch (err) {
      WildBiteApi.toast(err.message, true);
    }
  },

  async refreshCart() {
    if (!WildBiteApi.getToken()) {
      this.renderCartDrawer(null);
      return;
    }
    try {
      const query = this.appliedCartOfferCode
        ? `?offerCode=${encodeURIComponent(this.appliedCartOfferCode)}`
        : "";
      const summary = await WildBiteApi.request(`/cart${query}`);
      this.renderCartDrawer(summary);
    } catch (err) {
      this.appliedCartOfferCode = null;
      WildBiteApi.toast(err.message, true);
    }
  },

  renderCartDrawer(summary) {
    const count = summary ? summary.totalQuantity : 0;
    document.getElementById("cart-badge").textContent = String(count);
    document.getElementById("cafe-cart-count").textContent = String(count);

    const itemsHost = document.getElementById("cart-items-container");
    const totalsBox = document.getElementById("cart-totals-box");
    const esc = WildBiteApi.escapeHtml;

    if (!summary || !summary.items.length) {
      itemsHost.innerHTML = "<p class='card-meta'>Your WildBite Cafe cart is empty.</p>";
      totalsBox.innerHTML = `
        <div class="summary-row summary-total"><span>Total Payable</span><span>INR 0.00</span></div>
      `;
      return;
    }

    itemsHost.innerHTML = summary.items.map((item) => `
      <div class="cart-row">
        <img src="${esc(item.imageUrl)}" alt="${esc(item.name)}" />
        <div style="flex:1;">
          <strong>${esc(item.name)}</strong>
          <div class="card-meta">${WildBiteApi.formatCurrency(item.unitPrice)} each</div>
          <div class="qty-controls" style="margin-top:0.35rem;">
            <button class="btn btn-outline btn-sm" data-cart-dec="${item.cartItemId}" data-qty="${item.quantity}" type="button">-</button>
            <strong>${item.quantity}</strong>
            <button class="btn btn-outline btn-sm" data-cart-inc="${item.cartItemId}" data-qty="${item.quantity}" type="button">+</button>
            <button class="btn btn-danger btn-sm" data-cart-del="${item.cartItemId}" type="button">Remove</button>
          </div>
        </div>
        <strong>${WildBiteApi.formatCurrency(item.lineTotal)}</strong>
      </div>
    `).join("");

    totalsBox.innerHTML = `
      <div class="summary-row"><span>Subtotal</span><span>${WildBiteApi.formatCurrency(summary.subtotal)}</span></div>
      <div class="summary-row"><span>Discount ${summary.appliedOfferCode ? `(${esc(summary.appliedOfferCode)})` : ""}</span><span>- ${WildBiteApi.formatCurrency(summary.discountAmount)}</span></div>
      <div class="summary-row"><span>Cafe GST (${summary.taxRatePercent}%)</span><span>${WildBiteApi.formatCurrency(summary.taxAmount)}</span></div>
      <div class="summary-row summary-total"><span>Final Bill</span><span>${WildBiteApi.formatCurrency(summary.totalAmount)}</span></div>
    `;

    itemsHost.querySelectorAll("[data-cart-dec]").forEach((btn) => {
      btn.addEventListener("click", () => this.updateCartQty(btn.dataset.cartDec, Number(btn.dataset.qty) - 1));
    });
    itemsHost.querySelectorAll("[data-cart-inc]").forEach((btn) => {
      btn.addEventListener("click", () => this.updateCartQty(btn.dataset.cartInc, Number(btn.dataset.qty) + 1));
    });
    itemsHost.querySelectorAll("[data-cart-del]").forEach((btn) => {
      btn.addEventListener("click", () => this.removeCartItem(btn.dataset.cartDel));
    });
  },

  async updateCartQty(cartItemId, quantity) {
    try {
      await WildBiteApi.request(`/cart/items/${cartItemId}`, {
        method: "PATCH",
        body: JSON.stringify({ quantity }),
      });
      await this.refreshCart();
    } catch (err) {
      WildBiteApi.toast(err.message, true);
    }
  },

  async removeCartItem(cartItemId) {
    try {
      await WildBiteApi.request(`/cart/items/${cartItemId}`, { method: "DELETE" });
      await this.refreshCart();
    } catch (err) {
      WildBiteApi.toast(err.message, true);
    }
  },

  async placeFoodOrder() {
    if (!WildBiteApi.getToken()) {
      WildBiteApi.toast("Please sign in to place your cafe order", true);
      this.openAuthModal("login");
      return;
    }
    try {
      const order = await WildBiteApi.request("/cafe/orders", {
        method: "POST",
        body: JSON.stringify({
          offerCode: this.appliedCartOfferCode || document.getElementById("cart-offer-input").value.trim() || null,
          deliveryNotes: document.getElementById("cart-delivery-notes").value.trim() || null,
        }),
      });
      this.appliedCartOfferCode = null;
      document.getElementById("cart-offer-input").value = "";
      document.getElementById("cart-delivery-notes").value = "";
      this.closeCartDrawer();
      await this.refreshCart();
      WildBiteApi.toast(`Order confirmed: ${order.orderCode}`);
      this.showFoodInvoice(order);
    } catch (err) {
      WildBiteApi.toast(err.message, true);
    }
  },

  showFoodInvoice(order) {
    const esc = WildBiteApi.escapeHtml;
    document.getElementById("invoice-modal-title").textContent = `WildBite Cafe Invoice — ${order.orderCode}`;
    document.getElementById("invoice-modal-body").innerHTML = `
      <div style="border:2px solid var(--color-primary); border-radius:12px; padding:1.25rem;">
        <div style="display:flex; justify-content:space-between; align-items:center; margin-bottom:1rem;">
          <div>
            <h2 style="color:var(--color-primary);">WildBite Forest Cafe — Tax Invoice</h2>
            <p class="card-meta">Order ID: <strong>${esc(order.orderCode)}</strong> | Date: ${esc(WildBiteApi.formatDateTime(order.createdAt))}</p>
          </div>
          <span class="pill pill-status-${esc(order.status)}">${esc(order.status)}</span>
        </div>
        <p style="margin-bottom:0.85rem;"><strong>Customer:</strong> ${esc(order.userName)} (${esc(order.userEmail)})</p>
        <div class="table-wrap" style="margin-bottom:1rem;">
          <table>
            <thead><tr><th>Item</th><th>Qty</th><th>Unit Price</th><th>Amount</th></tr></thead>
            <tbody>
              ${order.items.map((i) => `
                <tr>
                  <td>${esc(i.itemName)}</td>
                  <td>${i.quantity}</td>
                  <td>${WildBiteApi.formatCurrency(i.unitPrice)}</td>
                  <td>${WildBiteApi.formatCurrency(i.lineTotal)}</td>
                </tr>
              `).join("")}
            </tbody>
          </table>
        </div>
        <div class="summary-box">
          <div class="summary-row"><span>Subtotal</span><span>${WildBiteApi.formatCurrency(order.subtotal)}</span></div>
          <div class="summary-row"><span>Discount ${order.offerCode ? `(${esc(order.offerCode)})` : ""}</span><span>- ${WildBiteApi.formatCurrency(order.discountAmount)}</span></div>
          <div class="summary-row"><span>Cafe GST (5%)</span><span>${WildBiteApi.formatCurrency(order.taxAmount)}</span></div>
          <div class="summary-row summary-total"><span>Total Bill</span><span>${WildBiteApi.formatCurrency(order.totalAmount)}</span></div>
        </div>
      </div>
    `;
    document.getElementById("invoice-modal").classList.remove("hidden");
  },

  async loadOffers() {
    try {
      const offers = await WildBiteApi.request("/offers/active");
      this.offers = offers;
      const grid = document.getElementById("offers-grid");
      const esc = WildBiteApi.escapeHtml;
      if (!offers.length) {
        grid.innerHTML = "<p class='card-meta'>No active seasonal offers right now.</p>";
        return;
      }
      grid.innerHTML = offers.map((o) => `
        <article class="offer-card">
          <div>
            <span class="pill" style="background:rgba(255,255,255,0.18); color:#fff;">
              ${o.seasonal ? "Seasonal Offer" : "Special Offer"} &bull; ${esc(o.applicableTo)}
            </span>
            <h3 style="margin:0.65rem 0 0.35rem;">${esc(o.title)}</h3>
            <p style="font-size:0.9rem; color:#e4efe8;">${esc(o.description)}</p>
          </div>
          <div>
            <div class="offer-code-box">
              <code>${esc(o.code)}</code>
              <button class="btn btn-accent btn-sm" data-use-offer="${esc(o.code)}" data-scope="${esc(o.applicableTo)}" type="button">Apply</button>
            </div>
            <small style="display:block; margin-top:0.45rem; color:#cde0d4;">Valid: ${esc(o.validFrom)} to ${esc(o.validUntil)}</small>
          </div>
        </article>
      `).join("");

      grid.querySelectorAll("[data-use-offer]").forEach((btn) => {
        btn.addEventListener("click", () => {
          const code = btn.dataset.useOffer;
          const scope = btn.dataset.scope;
          if (scope === "CAFE") {
            document.getElementById("cart-offer-input").value = code;
            this.appliedCartOfferCode = code;
            this.openCartDrawer();
            this.refreshCart();
          } else {
            document.getElementById("booking-offer-code").value = code;
            this.applySafariOffer();
            document.getElementById("safari-booking").scrollIntoView({ behavior: "smooth" });
          }
        });
      });
    } catch (err) {
      document.getElementById("offers-grid").innerHTML = `<p>${WildBiteApi.escapeHtml(err.message)}</p>`;
    }
  },

  async loadEmergencyInfo() {
    try {
      const data = await WildBiteApi.request("/emergency-alerts/contacts");
      const esc = WildBiteApi.escapeHtml;
      document.getElementById("emergency-contacts-list").innerHTML = data.contacts
        .map((c) => `
          <li class="contact-item">
            <div><strong>${esc(c.label)}</strong><div class="card-meta">${esc(c.hours)}</div></div>
            <strong>${esc(c.phone)}</strong>
          </li>
        `).join("");
      document.getElementById("safety-rules-list").innerHTML = data.safetyInstructions
        .map((r) => `<li>${esc(r)}</li>`)
        .join("");
      document.getElementById("emg-channel-notice").textContent = data.channelNotice;
    } catch {
      // Leave section usable even if contacts failed to load.
    }
  },

  async submitEmergencyAlert(e) {
    e.preventDefault();
    try {
      const alert = await WildBiteApi.request("/emergency-alerts", {
        method: "POST",
        body: JSON.stringify({
          reporterName: document.getElementById("emg-name").value.trim(),
          reporterPhone: document.getElementById("emg-phone").value.trim(),
          emergencyType: document.getElementById("emg-type").value,
          severity: document.getElementById("emg-severity").value,
          locationDetails: document.getElementById("emg-location").value.trim(),
          description: document.getElementById("emg-desc").value.trim(),
        }),
      });
      e.target.reset();
      this.syncAuthUI();
      WildBiteApi.toast(`Emergency alert logged (${alert.alertCode}). Rangers notified on Admin Dashboard.`);
    } catch (err) {
      WildBiteApi.toast(err.message, true);
    }
  },

  openCartDrawer() {
    document.getElementById("cart-drawer-backdrop").classList.remove("hidden");
    this.refreshCart();
  },

  closeCartDrawer() {
    document.getElementById("cart-drawer-backdrop").classList.add("hidden");
  },

  openAuthModal(mode = "login") {
    this.switchAuthTab(mode);
    document.getElementById("auth-modal").classList.remove("hidden");
  },

  switchAuthTab(mode) {
    const isLogin = mode === "login";
    document.getElementById("tab-login-btn").classList.toggle("active", isLogin);
    document.getElementById("tab-register-btn").classList.toggle("active", !isLogin);
    document.getElementById("login-form").classList.toggle("hidden", !isLogin);
    document.getElementById("register-form").classList.toggle("hidden", isLogin);
    document.getElementById("auth-modal-title").textContent = isLogin
      ? "Sign In to Smart WildBite"
      : "Create Your WildBite Account";
  },

  async handleLogin(e) {
    e.preventDefault();
    try {
      const res = await WildBiteApi.request("/auth/login", {
        method: "POST",
        body: JSON.stringify({
          email: document.getElementById("login-email").value.trim(),
          password: document.getElementById("login-password").value,
        }),
      });
      WildBiteApi.setSession(res.token, res.user);
      document.getElementById("auth-modal").classList.add("hidden");
      e.target.reset();
      this.syncAuthUI();
      await this.refreshCart();
      WildBiteApi.toast(`Welcome back, ${res.user.fullName}`);
    } catch (err) {
      WildBiteApi.toast(err.message, true);
    }
  },

  async handleRegister(e) {
    e.preventDefault();
    try {
      const res = await WildBiteApi.request("/auth/register", {
        method: "POST",
        body: JSON.stringify({
          fullName: document.getElementById("reg-name").value.trim(),
          email: document.getElementById("reg-email").value.trim(),
          phone: document.getElementById("reg-phone").value.trim(),
          password: document.getElementById("reg-password").value,
        }),
      });
      WildBiteApi.setSession(res.token, res.user);
      document.getElementById("auth-modal").classList.add("hidden");
      e.target.reset();
      this.syncAuthUI();
      await this.refreshCart();
      WildBiteApi.toast(`Account created! Welcome, ${res.user.fullName}`);
    } catch (err) {
      WildBiteApi.toast(err.message, true);
    }
  },

  async handleLogout() {
    try {
      await WildBiteApi.request("/auth/logout", { method: "POST" });
    } catch {
      // Clear local session regardless of server status.
    }
    WildBiteApi.clearSession();
    this.syncAuthUI();
    this.renderCartDrawer(null);
    document.getElementById("user-dashboard-modal").classList.add("hidden");
    document.getElementById("admin-dashboard-modal").classList.add("hidden");
    WildBiteApi.toast("Logged out successfully");
  },
};

window.WildBiteApp = WildBiteApp;
document.addEventListener("DOMContentLoaded", () => WildBiteApp.init());
