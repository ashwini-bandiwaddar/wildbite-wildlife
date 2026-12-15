const API_BASE_URL = "http://localhost:8080/api";
const TOKEN_STORAGE_KEY = "wildbite_auth_token";
const USER_STORAGE_KEY = "wildbite_auth_user";

exportFallbackGuard();

function exportFallbackGuard() {
  // Script loaded in standard browser global scope without module bundler.
}

const WildBiteApi = {
  getToken() {
    return localStorage.getItem(TOKEN_STORAGE_KEY);
  },

  getUser() {
    const raw = localStorage.getItem(USER_STORAGE_KEY);
    if (!raw) return null;
    try {
      return JSON.parse(raw);
    } catch {
      return null;
    }
  },

  setSession(token, user) {
    localStorage.setItem(TOKEN_STORAGE_KEY, token);
    localStorage.setItem(USER_STORAGE_KEY, JSON.stringify(user));
  },

  updateStoredUser(user) {
    localStorage.setItem(USER_STORAGE_KEY, JSON.stringify(user));
  },

  clearSession() {
    localStorage.removeItem(TOKEN_STORAGE_KEY);
    localStorage.removeItem(USER_STORAGE_KEY);
  },

  async request(path, options = {}) {
    const headers = {
      "Content-Type": "application/json",
      ...(options.headers || {}),
    };

    const token = this.getToken();
    if (token) {
      headers.Authorization = `Bearer ${token}`;
    }

    const response = await fetch(`${API_BASE_URL}${path}`, {
      ...options,
      headers,
    });

    const text = await response.text();
    let payload = null;
    if (text) {
      try {
        payload = JSON.parse(text);
      } catch {
        payload = { message: text };
      }
    }

    if (!response.ok) {
      if (response.status === 401 && token && !path.startsWith("/auth/")) {
        this.clearSession();
      }
      const fieldMsg = payload && payload.errors
        ? Object.values(payload.errors).join("; ")
        : null;
      const errMsg = fieldMsg || (payload && payload.message) || `Request failed (${response.status})`;
      const error = new Error(errMsg);
      error.status = response.status;
      throw error;
    }

    return payload;
  },

  formatCurrency(amount) {
    const num = Number(amount || 0);
    return `INR ${num.toLocaleString("en-IN", {
      minimumFractionDigits: 2,
      maximumFractionDigits: 2,
    })}`;
  },

  formatDateTime(iso) {
    if (!iso) return "-";
    const dt = new Date(iso);
    return Number.isNaN(dt.getTime()) ? iso : dt.toLocaleString("en-IN");
  },

  escapeHtml(value) {
    if (value === null || value === undefined) return "";
    return String(value)
      .replaceAll("&", "&amp;")
      .replaceAll("<", "&lt;")
      .replaceAll(">", "&gt;")
      .replaceAll('"', "&quot;")
      .replaceAll("'", "&#39;");
  },

  toast(message, isError = false) {
    const container = document.getElementById("toast-container");
    if (!container) return;
    const item = document.createElement("div");
    item.className = `toast${isError ? " error" : ""}`;
    item.textContent = message;
    container.appendChild(item);
    setTimeout(() => {
      item.remove();
    }, 4200);
  },
};
