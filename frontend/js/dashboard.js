const WildBiteDashboards = {
  activeUserTab: "bookings",
  activeAdminTab: "overview",

  async openUserDashboard(tab = "bookings") {
    this.activeUserTab = tab;
    document.getElementById("user-dashboard-modal").classList.remove("hidden");
    this.highlightTab("user-dash-tabs", "data-user-tab", tab);
    await this.renderUserTab(tab);
  },

  async openAdminDashboard(tab = "overview") {
    this.activeAdminTab = tab;
    document.getElementById("admin-dashboard-modal").classList.remove("hidden");
    this.highlightTab("admin-dash-tabs", "data-admin-tab", tab);
    await this.renderAdminTab(tab);
  },

  highlightTab(containerId, attr, value) {
    const container = document.getElementById(containerId);
    if (!container) return;
    container.querySelectorAll(".tab-pill").forEach((btn) => {
      btn.classList.toggle("active", btn.getAttribute(attr) === value);
    });
  },

  async renderUserTab(tab) {
    const host = document.getElementById("user-dash-content");
    host.innerHTML = "<p class='card-meta'>Loading...</p>";
    const esc = WildBiteApi.escapeHtml;

    try {
      if (tab === "bookings") {
        const bookings = await WildBiteApi.request("/safari/bookings/my");
        if (!bookings.length) {
          host.innerHTML = "<p>You have no safari bookings yet. Explore Destinations to book your first safari!</p>";
          return;
        }
        host.innerHTML = `
          <div class="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Booking ID</th><th>Sanctuary</th><th>Date &amp; Slot</th><th>Visitors</th><th>Total</th><th>Status</th><th>Action</th>
                </tr>
              </thead>
              <tbody>
                ${bookings.map((b) => `
                  <tr>
                    <td><strong>${esc(b.bookingCode)}</strong></td>
                    <td>${esc(b.destinationName)}<br><small>${esc(b.destinationLocation)}</small></td>
                    <td>${esc(b.safariDate)}<br><small>${esc(b.timeSlot)}</small></td>
                    <td>${b.visitorsCount}</td>
                    <td>${WildBiteApi.formatCurrency(b.totalAmount)}</td>
                    <td><span class="pill pill-status-${esc(b.status)}">${esc(b.status)}</span></td>
                    <td style="display:flex; gap:0.4rem; flex-wrap:wrap;">
                      <button class="btn btn-outline btn-sm" data-print-booking="${b.id}">Pass</button>
                      ${b.status === "CONFIRMED" ? `<button class="btn btn-danger btn-sm" data-cancel-booking="${b.id}">Cancel</button>` : ""}
                    </td>
                  </tr>
                `).join("")}
              </tbody>
            </table>
          </div>`;

        host.querySelectorAll("[data-print-booking]").forEach((btn) => {
          btn.addEventListener("click", () => {
            const found = bookings.find((x) => x.id === Number(btn.dataset.printBooking));
            if (found && window.WildBiteApp) window.WildBiteApp.showSafariReceipt(found);
          });
        });

        host.querySelectorAll("[data-cancel-booking]").forEach((btn) => {
          btn.addEventListener("click", async () => {
            try {
              await WildBiteApi.request(`/safari/bookings/${btn.dataset.cancelBooking}/cancel`, { method: "PATCH" });
              WildBiteApi.toast("Safari booking cancelled");
              await this.renderUserTab("bookings");
            } catch (err) {
              WildBiteApi.toast(err.message, true);
            }
          });
        });
      } else if (tab === "orders") {
        const orders = await WildBiteApi.request("/cafe/orders/my");
        if (!orders.length) {
          host.innerHTML = "<p>You have no WildBite Cafe orders yet.</p>";
          return;
        }
        host.innerHTML = `
          <div class="table-wrap">
            <table>
              <thead>
                <tr><th>Order ID</th><th>Items</th><th>Total</th><th>Status</th><th>Placed</th><th>Invoice</th></tr>
              </thead>
              <tbody>
                ${orders.map((o) => `
                  <tr>
                    <td><strong>${esc(o.orderCode)}</strong></td>
                    <td>${o.items.map((i) => `${esc(i.itemName)} x${i.quantity}`).join("<br>")}</td>
                    <td>${WildBiteApi.formatCurrency(o.totalAmount)}</td>
                    <td><span class="pill pill-status-${esc(o.status)}">${esc(o.status)}</span></td>
                    <td>${esc(WildBiteApi.formatDateTime(o.createdAt))}</td>
                    <td><button class="btn btn-outline btn-sm" data-view-invoice="${o.id}">Invoice</button></td>
                  </tr>
                `).join("")}
              </tbody>
            </table>
          </div>`;

        host.querySelectorAll("[data-view-invoice]").forEach((btn) => {
          btn.addEventListener("click", () => {
            const found = orders.find((x) => x.id === Number(btn.dataset.viewInvoice));
            if (found && window.WildBiteApp) window.WildBiteApp.showFoodInvoice(found);
          });
        });
      } else if (tab === "notifications") {
        const items = await WildBiteApi.request("/users/me/notifications");
        host.innerHTML = `
          <div style="display:flex; justify-content:space-between; align-items:center; margin-bottom:1rem;">
            <strong>Recent Notifications (${items.length})</strong>
            ${items.length ? '<button id="mark-all-read-btn" class="btn btn-outline btn-sm" type="button">Mark All Read</button>' : ""}
          </div>
          ${items.length ? items.map((n) => `
            <div class="summary-box" style="margin-bottom:0.75rem; ${n.read ? "opacity:0.75;" : "border-left:4px solid var(--color-primary);"}">
              <div style="display:flex; justify-content:space-between; gap:0.5rem;">
                <strong>${esc(n.title)}</strong>
                <span class="pill">${esc(n.category)}</span>
              </div>
              <p style="margin:0.35rem 0;">${esc(n.message)}</p>
              <div style="display:flex; justify-content:space-between; align-items:center;">
                <small class="card-meta">${esc(WildBiteApi.formatDateTime(n.createdAt))}</small>
                ${n.read ? "<small>Read</small>" : `<button class="btn btn-outline btn-sm" data-read-notif="${n.id}">Mark Read</button>`}
              </div>
            </div>
          `).join("") : "<p>No notifications yet.</p>"}`;

        const markAllBtn = document.getElementById("mark-all-read-btn");
        if (markAllBtn) {
          markAllBtn.addEventListener("click", async () => {
            await WildBiteApi.request("/users/me/notifications/read-all", { method: "PATCH" });
            await this.renderUserTab("notifications");
          });
        }
        host.querySelectorAll("[data-read-notif]").forEach((btn) => {
          btn.addEventListener("click", async () => {
            await WildBiteApi.request(`/users/me/notifications/${btn.dataset.readNotif}/read`, { method: "PATCH" });
            await this.renderUserTab("notifications");
          });
        });
      } else if (tab === "alerts") {
        const alerts = await WildBiteApi.request("/emergency-alerts/my");
        if (!alerts.length) {
          host.innerHTML = "<p>No emergency requests submitted from your account.</p>";
          return;
        }
        host.innerHTML = `
          <div class="table-wrap">
            <table>
              <thead><tr><th>Alert ID</th><th>Type</th><th>Severity</th><th>Location</th><th>Status</th><th>Admin Notes</th></tr></thead>
              <tbody>
                ${alerts.map((a) => `
                  <tr>
                    <td><strong>${esc(a.alertCode)}</strong></td>
                    <td>${esc(a.emergencyType)}</td>
                    <td>${esc(a.severity)}</td>
                    <td>${esc(a.locationDetails)}</td>
                    <td><span class="pill pill-status-${esc(a.status)}">${esc(a.status)}</span></td>
                    <td>${esc(a.adminNotes || "Pending ranger review")}</td>
                  </tr>
                `).join("")}
              </tbody>
            </table>
          </div>`;
      } else if (tab === "profile") {
        const profile = await WildBiteApi.request("/users/me");
        WildBiteApi.updateStoredUser(profile);
        host.innerHTML = `
          <div class="grid-2">
            <form id="profile-update-form" class="summary-box">
              <h3 style="color:var(--color-primary); margin-bottom:0.85rem;">Account Profile &amp; Preferences</h3>
              <div class="form-group">
                <label>Email</label>
                <input class="input" value="${esc(profile.email)}" disabled />
              </div>
              <div class="form-group">
                <label for="prof-name">Full Name</label>
                <input id="prof-name" class="input" value="${esc(profile.fullName)}" required />
              </div>
              <div class="form-group">
                <label for="prof-phone">Phone</label>
                <input id="prof-phone" class="input" value="${esc(profile.phone)}" required />
              </div>
              <label style="display:flex; align-items:center; gap:0.5rem; margin-bottom:1rem; font-size:0.9rem;">
                <input id="prof-notif" type="checkbox" ${profile.notificationsEnabled ? "checked" : ""} />
                Receive booking, cafe &amp; safety notifications
              </label>
              <button class="btn btn-primary btn-sm" type="submit">Save Profile</button>
            </form>

            <form id="password-update-form" class="summary-box">
              <h3 style="color:var(--color-primary); margin-bottom:0.85rem;">Change Password</h3>
              <div class="form-group">
                <label for="cur-pass">Current Password</label>
                <input id="cur-pass" class="input" type="password" required />
              </div>
              <div class="form-group">
                <label for="new-pass">New Password (min 6 chars)</label>
                <input id="new-pass" class="input" type="password" minlength="6" required />
              </div>
              <button class="btn btn-accent btn-sm" type="submit">Update Password</button>
            </form>
          </div>`;

        document.getElementById("profile-update-form").addEventListener("submit", async (e) => {
          e.preventDefault();
          try {
            const updated = await WildBiteApi.request("/users/me", {
              method: "PUT",
              body: JSON.stringify({
                fullName: document.getElementById("prof-name").value,
                phone: document.getElementById("prof-phone").value,
                notificationsEnabled: document.getElementById("prof-notif").checked,
              }),
            });
            WildBiteApi.updateStoredUser(updated);
            WildBiteApi.toast("Profile saved");
          } catch (err) {
            WildBiteApi.toast(err.message, true);
          }
        });

        document.getElementById("password-update-form").addEventListener("submit", async (e) => {
          e.preventDefault();
          try {
            await WildBiteApi.request("/users/me/password", {
              method: "PUT",
              body: JSON.stringify({
                currentPassword: document.getElementById("cur-pass").value,
                newPassword: document.getElementById("new-pass").value,
              }),
            });
            e.target.reset();
            WildBiteApi.toast("Password updated successfully");
          } catch (err) {
            WildBiteApi.toast(err.message, true);
          }
        });
      }
    } catch (err) {
      host.innerHTML = `<p style="color:var(--color-danger);">${esc(err.message)}</p>`;
    }
  },

  async renderAdminTab(tab) {
    const host = document.getElementById("admin-dash-content");
    host.innerHTML = "<p class='card-meta'>Loading admin workspace...</p>";
    const esc = WildBiteApi.escapeHtml;

    try {
      if (tab === "overview") {
        const [stats, reports] = await Promise.all([
          WildBiteApi.request("/admin/stats"),
          WildBiteApi.request("/admin/reports"),
        ]);
        host.innerHTML = `
          <div class="stats-grid">
            <div class="stat-card"><span>Total Users</span><strong>${stats.totalUsers}</strong></div>
            <div class="stat-card"><span>Destinations</span><strong>${stats.totalDestinations}</strong></div>
            <div class="stat-card"><span>Animals</span><strong>${stats.totalAnimals}</strong></div>
            <div class="stat-card"><span>Active Offers</span><strong>${stats.activeOffers}</strong></div>
            <div class="stat-card"><span>Safari Bookings</span><strong>${stats.totalSafariBookings} (${stats.activeSafariBookings} active)</strong></div>
            <div class="stat-card"><span>Cafe Food Orders</span><strong>${stats.totalFoodOrders}</strong></div>
            <div class="stat-card"><span>Open Emergency Alerts</span><strong style="color:var(--color-danger);">${stats.openEmergencyAlerts}</strong></div>
            <div class="stat-card"><span>Total Revenue</span><strong>${WildBiteApi.formatCurrency(stats.totalRevenue)}</strong></div>
          </div>
          <div class="grid-2">
            <div class="summary-box">
              <h4 style="color:var(--color-primary); margin-bottom:0.6rem;">Revenue Breakdown</h4>
              <div class="summary-row"><span>Safari Revenue</span><strong>${WildBiteApi.formatCurrency(reports.safariRevenue)}</strong></div>
              <div class="summary-row"><span>WildBite Cafe Revenue</span><strong>${WildBiteApi.formatCurrency(reports.cafeRevenue)}</strong></div>
              <div class="summary-row summary-total"><span>Combined Revenue</span><span>${WildBiteApi.formatCurrency(reports.totalRevenue)}</span></div>
            </div>
            <div class="summary-box">
              <h4 style="color:var(--color-primary); margin-bottom:0.6rem;">Operational Status Reports</h4>
              <p class="card-meta"><strong>Bookings by Status:</strong> ${esc(JSON.stringify(reports.bookingsByStatus))}</p>
              <p class="card-meta"><strong>Orders by Status:</strong> ${esc(JSON.stringify(reports.ordersByStatus))}</p>
              <p class="card-meta"><strong>Alerts by Status:</strong> ${esc(JSON.stringify(reports.alertsByStatus))}</p>
              <p class="card-meta"><strong>Bookings by Park:</strong> ${esc(JSON.stringify(reports.bookingsByDestination))}</p>
            </div>
          </div>`;
      } else if (tab === "bookings") {
        const bookings = await WildBiteApi.request("/admin/bookings");
        host.innerHTML = `
          <div class="table-wrap">
            <table>
              <thead><tr><th>Code</th><th>Visitor</th><th>Sanctuary</th><th>Date &amp; Slot</th><th>Total</th><th>Status</th><th>Update</th></tr></thead>
              <tbody>
                ${bookings.map((b) => `
                  <tr>
                    <td><strong>${esc(b.bookingCode)}</strong></td>
                    <td>${esc(b.userName)}<br><small>${esc(b.userEmail)}</small></td>
                    <td>${esc(b.destinationName)}</td>
                    <td>${esc(b.safariDate)}<br><small>${esc(b.timeSlot)}</small></td>
                    <td>${WildBiteApi.formatCurrency(b.totalAmount)}</td>
                    <td><span class="pill pill-status-${esc(b.status)}">${esc(b.status)}</span></td>
                    <td>
                      <select class="select" data-admin-booking-status="${b.id}">
                        ${["CONFIRMED", "COMPLETED", "CANCELLED"].map((s) => `<option value="${s}" ${b.status === s ? "selected" : ""}>${s}</option>`).join("")}
                      </select>
                    </td>
                  </tr>
                `).join("")}
              </tbody>
            </table>
          </div>`;
        host.querySelectorAll("[data-admin-booking-status]").forEach((sel) => {
          sel.addEventListener("change", async () => {
            await WildBiteApi.request(`/admin/bookings/${sel.dataset.adminBookingStatus}/status`, {
              method: "PATCH",
              body: JSON.stringify({ status: sel.value }),
            });
            WildBiteApi.toast("Booking status updated");
            await this.renderAdminTab("bookings");
          });
        });
      } else if (tab === "orders") {
        const orders = await WildBiteApi.request("/admin/orders");
        host.innerHTML = `
          <div class="table-wrap">
            <table>
              <thead><tr><th>Order</th><th>Customer</th><th>Items</th><th>Total</th><th>Status</th><th>Update</th></tr></thead>
              <tbody>
                ${orders.map((o) => `
                  <tr>
                    <td><strong>${esc(o.orderCode)}</strong></td>
                    <td>${esc(o.userName)}<br><small>${esc(o.userEmail)}</small></td>
                    <td>${o.items.map((i) => `${esc(i.itemName)} x${i.quantity}`).join("<br>")}</td>
                    <td>${WildBiteApi.formatCurrency(o.totalAmount)}</td>
                    <td><span class="pill pill-status-${esc(o.status)}">${esc(o.status)}</span></td>
                    <td>
                      <select class="select" data-admin-order-status="${o.id}">
                        ${["PLACED", "PREPARING", "READY", "DELIVERED", "CANCELLED"].map((s) => `<option value="${s}" ${o.status === s ? "selected" : ""}>${s}</option>`).join("")}
                      </select>
                    </td>
                  </tr>
                `).join("")}
              </tbody>
            </table>
          </div>`;
        host.querySelectorAll("[data-admin-order-status]").forEach((sel) => {
          sel.addEventListener("change", async () => {
            await WildBiteApi.request(`/admin/orders/${sel.dataset.adminOrderStatus}/status`, {
              method: "PATCH",
              body: JSON.stringify({ status: sel.value }),
            });
            WildBiteApi.toast("Order status updated");
            await this.renderAdminTab("orders");
          });
        });
      } else if (tab === "destinations") {
        const destinations = await WildBiteApi.request("/admin/destinations");
        host.innerHTML = `
          <form id="admin-add-dest-form" class="summary-box" style="margin-bottom:1.25rem;">
            <h4 style="color:var(--color-primary); margin-bottom:0.75rem;">Add New Wildlife Destination</h4>
            <div class="form-grid">
              <input id="ad-dest-name" class="input" placeholder="Sanctuary Name" required />
              <input id="ad-dest-loc" class="input" placeholder="Location / District" required />
              <input id="ad-dest-state" class="input" placeholder="State" required />
              <input id="ad-dest-season" class="input" placeholder="Best Season (e.g. Oct to May)" required />
              <input id="ad-dest-entry" class="input" type="number" step="0.01" placeholder="Entry Fee (INR)" required />
              <input id="ad-dest-price" class="input" type="number" step="0.01" placeholder="Safari Price / Person (INR)" required />
              <input id="ad-dest-acts" class="input" placeholder="Activities (comma-separated)" required />
              <input id="ad-dest-img" class="input" value="assets/images/dest-corbett.jpg" placeholder="Image URL" required />
            </div>
            <div class="form-group" style="margin-top:0.75rem;">
              <textarea id="ad-dest-desc" class="textarea" rows="2" placeholder="Description..." required></textarea>
            </div>
            <button class="btn btn-primary btn-sm" type="submit">Add Destination</button>
          </form>
          <div class="table-wrap">
            <table>
              <thead><tr><th>Name</th><th>State</th><th>Safari Rate</th><th>Active</th><th>Action</th></tr></thead>
              <tbody>
                ${destinations.map((d) => `
                  <tr>
                    <td><strong>${esc(d.name)}</strong><br><small>${esc(d.location)}</small></td>
                    <td>${esc(d.state)}</td>
                    <td>${WildBiteApi.formatCurrency(d.safariPricePerPerson)}</td>
                    <td>${d.active ? "Yes" : "Inactive"}</td>
                    <td>${d.active ? `<button class="btn btn-danger btn-sm" data-del-dest="${d.id}">Deactivate</button>` : "-"}</td>
                  </tr>
                `).join("")}
              </tbody>
            </table>
          </div>`;

        document.getElementById("admin-add-dest-form").addEventListener("submit", async (e) => {
          e.preventDefault();
          try {
            await WildBiteApi.request("/admin/destinations", {
              method: "POST",
              body: JSON.stringify({
                name: document.getElementById("ad-dest-name").value,
                location: document.getElementById("ad-dest-loc").value,
                state: document.getElementById("ad-dest-state").value,
                bestSeason: document.getElementById("ad-dest-season").value,
                entryFee: Number(document.getElementById("ad-dest-entry").value),
                safariPricePerPerson: Number(document.getElementById("ad-dest-price").value),
                activities: document.getElementById("ad-dest-acts").value,
                imageUrl: document.getElementById("ad-dest-img").value,
                description: document.getElementById("ad-dest-desc").value,
                featured: true,
                active: true,
              }),
            });
            WildBiteApi.toast("Destination added");
            if (window.WildBiteApp) await window.WildBiteApp.loadDestinations();
            await this.renderAdminTab("destinations");
          } catch (err) {
            WildBiteApi.toast(err.message, true);
          }
        });

        host.querySelectorAll("[data-del-dest]").forEach((btn) => {
          btn.addEventListener("click", async () => {
            await WildBiteApi.request(`/admin/destinations/${btn.dataset.delDest}`, { method: "DELETE" });
            WildBiteApi.toast("Destination deactivated");
            if (window.WildBiteApp) await window.WildBiteApp.loadDestinations();
            await this.renderAdminTab("destinations");
          });
        });
      } else if (tab === "animals") {
        const [animals, destinations] = await Promise.all([
          WildBiteApi.request("/animals"),
          WildBiteApi.request("/admin/destinations"),
        ]);
        host.innerHTML = `
          <form id="admin-add-animal-form" class="summary-box" style="margin-bottom:1.25rem;">
            <h4 style="color:var(--color-primary); margin-bottom:0.75rem;">Add Animal Information</h4>
            <div class="form-grid">
              <input id="ad-an-name" class="input" placeholder="Animal Name" required />
              <input id="ad-an-species" class="input" placeholder="Scientific Species" required />
              <input id="ad-an-habitat" class="input" placeholder="Habitat" required />
              <input id="ad-an-food" class="input" placeholder="Food Habits" required />
              <select id="ad-an-status" class="select">
                <option value="Endangered">Endangered</option>
                <option value="Vulnerable">Vulnerable</option>
                <option value="Near Threatened">Near Threatened</option>
                <option value="Least Concern">Least Concern</option>
              </select>
              <select id="ad-an-dest" class="select">
                <option value="">Optional Linked Sanctuary</option>
                ${destinations.map((d) => `<option value="${d.id}">${esc(d.name)}</option>`).join("")}
              </select>
              <input id="ad-an-img" class="input" value="assets/images/animal-tiger.svg" placeholder="Image URL" required />
            </div>
            <div class="form-group" style="margin-top:0.75rem;">
              <textarea id="ad-an-facts" class="textarea" rows="2" placeholder="Interesting field facts..." required></textarea>
            </div>
            <button class="btn btn-primary btn-sm" type="submit">Add Animal</button>
          </form>
          <div class="table-wrap">
            <table>
              <thead><tr><th>Animal</th><th>Species</th><th>Status</th><th>Habitat</th><th>Action</th></tr></thead>
              <tbody>
                ${animals.map((a) => `
                  <tr>
                    <td><strong>${esc(a.name)}</strong></td>
                    <td><em>${esc(a.species)}</em></td>
                    <td>${esc(a.conservationStatus)}</td>
                    <td>${esc(a.habitat)}</td>
                    <td><button class="btn btn-danger btn-sm" data-del-animal="${a.id}">Delete</button></td>
                  </tr>
                `).join("")}
              </tbody>
            </table>
          </div>`;

        document.getElementById("admin-add-animal-form").addEventListener("submit", async (e) => {
          e.preventDefault();
          const destId = document.getElementById("ad-an-dest").value;
          try {
            await WildBiteApi.request("/admin/animals", {
              method: "POST",
              body: JSON.stringify({
                name: document.getElementById("ad-an-name").value,
                species: document.getElementById("ad-an-species").value,
                habitat: document.getElementById("ad-an-habitat").value,
                foodHabits: document.getElementById("ad-an-food").value,
                conservationStatus: document.getElementById("ad-an-status").value,
                destinationId: destId ? Number(destId) : null,
                imageUrl: document.getElementById("ad-an-img").value,
                interestingFacts: document.getElementById("ad-an-facts").value,
                featured: true,
              }),
            });
            WildBiteApi.toast("Animal added");
            if (window.WildBiteApp) await window.WildBiteApp.loadAnimals();
            await this.renderAdminTab("animals");
          } catch (err) {
            WildBiteApi.toast(err.message, true);
          }
        });

        host.querySelectorAll("[data-del-animal]").forEach((btn) => {
          btn.addEventListener("click", async () => {
            await WildBiteApi.request(`/admin/animals/${btn.dataset.delAnimal}`, { method: "DELETE" });
            WildBiteApi.toast("Animal removed");
            if (window.WildBiteApp) await window.WildBiteApp.loadAnimals();
            await this.renderAdminTab("animals");
          });
        });
      } else if (tab === "cafe") {
        const [categories, menu] = await Promise.all([
          WildBiteApi.request("/cafe/categories"),
          WildBiteApi.request("/admin/cafe/menu"),
        ]);
        host.innerHTML = `
          <form id="admin-add-cafe-form" class="summary-box" style="margin-bottom:1.25rem;">
            <h4 style="color:var(--color-primary); margin-bottom:0.75rem;">Add Cafe Menu Item</h4>
            <div class="form-grid">
              <select id="ad-cafe-cat" class="select" required>
                ${categories.map((c) => `<option value="${c.id}">${esc(c.name)}</option>`).join("")}
              </select>
              <input id="ad-cafe-name" class="input" placeholder="Dish / Beverage Name" required />
              <input id="ad-cafe-price" class="input" type="number" step="0.01" placeholder="Price (INR)" required />
              <input id="ad-cafe-img" class="input" value="assets/images/cafe-cooler.jpg" placeholder="Image URL" required />
            </div>
            <div class="form-group" style="margin-top:0.75rem;">
              <input id="ad-cafe-desc" class="input" placeholder="Short description" required />
            </div>
            <label style="display:flex; align-items:center; gap:0.5rem; margin-bottom:0.75rem; font-size:0.9rem;">
              <input id="ad-cafe-veg" type="checkbox" checked /> Vegetarian Item
            </label>
            <button class="btn btn-primary btn-sm" type="submit">Add Cafe Item</button>
          </form>
          <div class="table-wrap">
            <table>
              <thead><tr><th>Item</th><th>Category</th><th>Price</th><th>Status</th><th>Action</th></tr></thead>
              <tbody>
                ${menu.map((m) => `
                  <tr>
                    <td><strong>${esc(m.name)}</strong></td>
                    <td>${esc(m.categoryName)}</td>
                    <td>${WildBiteApi.formatCurrency(m.price)}</td>
                    <td>${m.available ? "Available" : "Out of stock"}</td>
                    <td><button class="btn btn-danger btn-sm" data-del-cafe="${m.id}">Delete</button></td>
                  </tr>
                `).join("")}
              </tbody>
            </table>
          </div>`;

        document.getElementById("admin-add-cafe-form").addEventListener("submit", async (e) => {
          e.preventDefault();
          try {
            await WildBiteApi.request("/admin/cafe/menu", {
              method: "POST",
              body: JSON.stringify({
                categoryId: Number(document.getElementById("ad-cafe-cat").value),
                name: document.getElementById("ad-cafe-name").value,
                price: Number(document.getElementById("ad-cafe-price").value),
                imageUrl: document.getElementById("ad-cafe-img").value,
                description: document.getElementById("ad-cafe-desc").value,
                vegetarian: document.getElementById("ad-cafe-veg").checked,
                available: true,
              }),
            });
            WildBiteApi.toast("Cafe item added");
            if (window.WildBiteApp) await window.WildBiteApp.loadCafeMenu();
            await this.renderAdminTab("cafe");
          } catch (err) {
            WildBiteApi.toast(err.message, true);
          }
        });

        host.querySelectorAll("[data-del-cafe]").forEach((btn) => {
          btn.addEventListener("click", async () => {
            await WildBiteApi.request(`/admin/cafe/menu/${btn.dataset.delCafe}`, { method: "DELETE" });
            WildBiteApi.toast("Cafe item deleted");
            if (window.WildBiteApp) await window.WildBiteApp.loadCafeMenu();
            await this.renderAdminTab("cafe");
          });
        });
      } else if (tab === "offers") {
        const offers = await WildBiteApi.request("/admin/offers");
        const today = new Date().toISOString().slice(0, 10);
        host.innerHTML = `
          <form id="admin-add-offer-form" class="summary-box" style="margin-bottom:1.25rem;">
            <h4 style="color:var(--color-primary); margin-bottom:0.75rem;">Create Promotional / Seasonal Offer</h4>
            <div class="form-grid">
              <input id="ad-off-code" class="input" placeholder="Code (e.g. MONSOON25)" required />
              <input id="ad-off-title" class="input" placeholder="Offer Title" required />
              <input id="ad-off-pct" class="input" type="number" step="0.5" min="1" max="80" placeholder="Discount %" required />
              <select id="ad-off-scope" class="select">
                <option value="ALL">ALL (Safari + Cafe)</option>
                <option value="SAFARI">SAFARI</option>
                <option value="CAFE">CAFE</option>
              </select>
              <input id="ad-off-from" class="input" type="date" value="${today}" required />
              <input id="ad-off-until" class="input" type="date" required />
            </div>
            <div class="form-group" style="margin-top:0.75rem;">
              <input id="ad-off-desc" class="input" placeholder="Offer description..." required />
            </div>
            <button class="btn btn-primary btn-sm" type="submit">Create Offer</button>
          </form>
          <div class="table-wrap">
            <table>
              <thead><tr><th>Code</th><th>Title</th><th>Discount</th><th>Scope</th><th>Validity</th><th>Action</th></tr></thead>
              <tbody>
                ${offers.map((o) => `
                  <tr>
                    <td><code>${esc(o.code)}</code></td>
                    <td>${esc(o.title)}</td>
                    <td>${o.discountPercent}%</td>
                    <td>${esc(o.applicableTo)}</td>
                    <td>${esc(o.validFrom)} to ${esc(o.validUntil)}</td>
                    <td><button class="btn btn-danger btn-sm" data-del-offer="${o.id}">Delete</button></td>
                  </tr>
                `).join("")}
              </tbody>
            </table>
          </div>`;

        document.getElementById("admin-add-offer-form").addEventListener("submit", async (e) => {
          e.preventDefault();
          try {
            await WildBiteApi.request("/admin/offers", {
              method: "POST",
              body: JSON.stringify({
                code: document.getElementById("ad-off-code").value,
                title: document.getElementById("ad-off-title").value,
                discountPercent: Number(document.getElementById("ad-off-pct").value),
                applicableTo: document.getElementById("ad-off-scope").value,
                validFrom: document.getElementById("ad-off-from").value,
                validUntil: document.getElementById("ad-off-until").value,
                description: document.getElementById("ad-off-desc").value,
                seasonal: true,
                active: true,
              }),
            });
            WildBiteApi.toast("Offer created");
            if (window.WildBiteApp) await window.WildBiteApp.loadOffers();
            await this.renderAdminTab("offers");
          } catch (err) {
            WildBiteApi.toast(err.message, true);
          }
        });

        host.querySelectorAll("[data-del-offer]").forEach((btn) => {
          btn.addEventListener("click", async () => {
            await WildBiteApi.request(`/admin/offers/${btn.dataset.delOffer}`, { method: "DELETE" });
            WildBiteApi.toast("Offer deleted");
            if (window.WildBiteApp) await window.WildBiteApp.loadOffers();
            await this.renderAdminTab("offers");
          });
        });
      } else if (tab === "alerts") {
        const alerts = await WildBiteApi.request("/admin/emergency-alerts");
        host.innerHTML = `
          <div class="table-wrap">
            <table>
              <thead><tr><th>Alert</th><th>Reporter</th><th>Location</th><th>Type &amp; Severity</th><th>Status</th><th>Ranger Notes &amp; Update</th></tr></thead>
              <tbody>
                ${alerts.map((a) => `
                  <tr>
                    <td><strong>${esc(a.alertCode)}</strong></td>
                    <td>${esc(a.reporterName)}<br><small>${esc(a.reporterPhone)}</small></td>
                    <td>${esc(a.locationDetails)}<br><small>${esc(a.description)}</small></td>
                    <td>${esc(a.emergencyType)}<br><small>${esc(a.severity)}</small></td>
                    <td><span class="pill pill-status-${esc(a.status)}">${esc(a.status)}</span></td>
                    <td>
                      <select class="select" data-alert-status="${a.id}" style="margin-bottom:0.4rem;">
                        ${["OPEN", "ACKNOWLEDGED", "RESOLVED"].map((s) => `<option value="${s}" ${a.status === s ? "selected" : ""}>${s}</option>`).join("")}
                      </select>
                      <input class="input" data-alert-notes="${a.id}" value="${esc(a.adminNotes || "")}" placeholder="Dispatch note..." style="margin-bottom:0.4rem;" />
                      <button class="btn btn-primary btn-sm" data-save-alert="${a.id}">Save</button>
                    </td>
                  </tr>
                `).join("")}
              </tbody>
            </table>
          </div>`;
        host.querySelectorAll("[data-save-alert]").forEach((btn) => {
          btn.addEventListener("click", async () => {
            const id = btn.dataset.saveAlert;
            const status = host.querySelector(`[data-alert-status="${id}"]`).value;
            const adminNotes = host.querySelector(`[data-alert-notes="${id}"]`).value;
            await WildBiteApi.request(`/admin/emergency-alerts/${id}`, {
              method: "PATCH",
              body: JSON.stringify({ status, adminNotes }),
            });
            WildBiteApi.toast("Emergency alert updated");
            await this.renderAdminTab("alerts");
          });
        });
      } else if (tab === "users") {
        const users = await WildBiteApi.request("/admin/users");
        host.innerHTML = `
          <div class="table-wrap">
            <table>
              <thead><tr><th>Name</th><th>Email</th><th>Phone</th><th>Role</th><th>Status</th><th>Actions</th></tr></thead>
              <tbody>
                ${users.map((u) => `
                  <tr>
                    <td><strong>${esc(u.fullName)}</strong></td>
                    <td>${esc(u.email)}</td>
                    <td>${esc(u.phone)}</td>
                    <td><span class="pill">${esc(u.role)}</span></td>
                    <td>${u.active ? "Active" : "Disabled"}</td>
                    <td>
                      <button class="btn btn-outline btn-sm" data-toggle-user="${u.id}" data-next-active="${!u.active}">
                        ${u.active ? "Deactivate" : "Activate"}
                      </button>
                    </td>
                  </tr>
                `).join("")}
              </tbody>
            </table>
          </div>`;
        host.querySelectorAll("[data-toggle-user]").forEach((btn) => {
          btn.addEventListener("click", async () => {
            try {
              await WildBiteApi.request(`/admin/users/${btn.dataset.toggleUser}`, {
                method: "PATCH",
                body: JSON.stringify({ active: btn.dataset.nextActive === "true" }),
              });
              WildBiteApi.toast("User status updated");
              await this.renderAdminTab("users");
            } catch (err) {
              WildBiteApi.toast(err.message, true);
            }
          });
        });
      }
    } catch (err) {
      host.innerHTML = `<p style="color:var(--color-danger);">${esc(err.message)}</p>`;
    }
  },
};
