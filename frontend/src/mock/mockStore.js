import {
  SEED_ACTIVITY_LOGS,
  SEED_CREDENTIALS,
  SEED_ITEMS,
  SEED_NOTIFICATIONS,
  SEED_RECOVERY_REQUESTS,
  SEED_USERS,
} from './seedData.js';
import { ITEM_STATUSES, RECOVERY_STATUSES, ROLES } from '../constants/domain.js';

const STORE_KEY = 'novaid_dev_mock_store_v1';

function clone(val) {
  return JSON.parse(JSON.stringify(val));
}

function defaultState() {
  return {
    users: clone(SEED_USERS),
    credentials: clone(SEED_CREDENTIALS),
    items: clone(SEED_ITEMS),
    recoveryRequests: clone(SEED_RECOVERY_REQUESTS),
    notifications: clone(SEED_NOTIFICATIONS),
    activityLogs: clone(SEED_ACTIVITY_LOGS),
    nextIds: {
      user: 10,
      item: 200,
      recovery: 600,
      notification: 1000,
      log: 100,
    },
  };
}

function loadStore() {
  try {
    const raw = localStorage.getItem(STORE_KEY);
    if (!raw) {
      const initial = defaultState();
      localStorage.setItem(STORE_KEY, JSON.stringify(initial));
      return initial;
    }
    return JSON.parse(raw);
  } catch {
    return defaultState();
  }
}

function saveStore(state) {
  localStorage.setItem(STORE_KEY, JSON.stringify(state));
}

function delay(ms = 180) {
  return new Promise((resolve) => setTimeout(resolve, ms));
}

function randomHex(len = 20) {
  const chars = '0123456789abcdef';
  let out = '';
  for (let i = 0; i < len; i++) {
    out += chars[Math.floor(Math.random() * chars.length)];
  }
  return out;
}

function generateUniqueItemCode(category) {
  const prefixMap = {
    'Mobile Phones': 'MP',
    Laptops: 'LP',
    Wallets: 'WL',
    Bags: 'BG',
    Watches: 'WT',
    Documents: 'DC',
    Certificates: 'CT',
  };
  const code = prefixMap[category] || 'OB';
  const num = Math.floor(100000 + Math.random() * 900000);
  return `NVD-${code}-${num}`;
}

function addActivityLog(state, actorEmail, action, target, detail) {
  state.activityLogs.unshift({
    id: state.nextIds.log++,
    actorEmail,
    action,
    target,
    detail,
    timestamp: new Date().toISOString(),
  });
}

export const mockStore = {
  reset() {
    const fresh = defaultState();
    saveStore(fresh);
    return fresh;
  },

  async login(email, password) {
    await delay(250);
    const state = loadStore();
    const normalized = String(email || '').trim().toLowerCase();
    const user = state.users.find((u) => u.email.toLowerCase() === normalized);
    if (!user || state.credentials[user.email] !== password) {
      throw new Error('Invalid email or password.');
    }
    if (user.status !== 'ACTIVE') {
      throw new Error('This account has been suspended. Contact an administrator.');
    }
    const token = `mock-jwt.${btoa(JSON.stringify({ sub: user.id, role: user.role }))}.${randomHex(12)}`;
    addActivityLog(state, user.email, 'USER_LOGIN', user.email, 'Authenticated session started.');
    saveStore(state);
    return { token, user: clone(user) };
  },

  async register({ fullName, email, password, phone, city }) {
    await delay(280);
    const state = loadStore();
    const normalized = String(email || '').trim().toLowerCase();
    if (state.users.some((u) => u.email.toLowerCase() === normalized)) {
      throw new Error('An account with this email already exists.');
    }
    const newUser = {
      id: state.nextIds.user++,
      fullName: fullName.trim(),
      email: normalized,
      phone: phone?.trim() || '',
      city: city?.trim() || '',
      role: ROLES.USER,
      status: 'ACTIVE',
      emailNotifications: true,
      recoveryAlerts: true,
      privacyMaskContact: true,
      createdAt: new Date().toISOString(),
    };
    state.users.push(newUser);
    state.credentials[normalized] = password;
    state.notifications.unshift({
      id: state.nextIds.notification++,
      userId: newUser.id,
      type: 'SYSTEM',
      title: 'Welcome to NOVAID',
      message: 'Your secure digital identity vault is ready. Register your first belonging to generate a QR code.',
      relatedItemId: null,
      relatedRequestId: null,
      read: false,
      createdAt: new Date().toISOString(),
    });
    addActivityLog(state, normalized, 'USER_REGISTERED', normalized, 'New NOVAID account registered.');
    saveStore(state);
    const token = `mock-jwt.${btoa(JSON.stringify({ sub: newUser.id, role: newUser.role }))}.${randomHex(12)}`;
    return { token, user: clone(newUser) };
  },

  async getDashboardSummary(userId) {
    await delay(180);
    const state = loadStore();
    const myItems = state.items.filter((i) => i.ownerId === userId);
    const myRequests = state.recoveryRequests.filter((r) => r.ownerId === userId);
    const myNotifications = state.notifications.filter((n) => n.userId === userId);

    return {
      totalItems: myItems.length,
      activeItems: myItems.filter((i) => i.status === ITEM_STATUSES.ACTIVE).length,
      lostItems: myItems.filter((i) => i.status === ITEM_STATUSES.LOST || i.lostModeActive).length,
      recoveredItems: myItems.filter((i) => i.status === ITEM_STATUSES.RECOVERED).length,
      pendingRecoveryRequests: myRequests.filter((r) => r.status === RECOVERY_STATUSES.PENDING).length,
      unreadNotifications: myNotifications.filter((n) => !n.read).length,
      recentItems: clone(myItems.slice().sort((a, b) => new Date(b.createdAt) - new Date(a.createdAt)).slice(0, 5)),
      recentActivity: clone(myNotifications.slice(0, 5)),
      recoveryBreakdown: {
        pending: myRequests.filter((r) => r.status === RECOVERY_STATUSES.PENDING).length,
        accepted: myRequests.filter((r) => r.status === RECOVERY_STATUSES.ACCEPTED).length,
        inProgress: myRequests.filter((r) => r.status === RECOVERY_STATUSES.IN_PROGRESS).length,
        recovered: myRequests.filter((r) => r.status === RECOVERY_STATUSES.RECOVERED).length,
        rejected: myRequests.filter((r) => r.status === RECOVERY_STATUSES.REJECTED).length,
      },
    };
  },

  async getItems(userId, filters = {}) {
    await delay(160);
    const state = loadStore();
    let list = state.items.filter((i) => i.ownerId === userId);
    if (filters.search) {
      const q = filters.search.toLowerCase();
      list = list.filter(
        (i) =>
          i.name.toLowerCase().includes(q) ||
          i.brand.toLowerCase().includes(q) ||
          i.model.toLowerCase().includes(q) ||
          i.uniqueItemCode.toLowerCase().includes(q)
      );
    }
    if (filters.category && filters.category !== 'ALL') {
      list = list.filter((i) => i.category === filters.category);
    }
    if (filters.status && filters.status !== 'ALL') {
      list = list.filter((i) => i.status === filters.status);
    }
    return clone(list.sort((a, b) => new Date(b.updatedAt) - new Date(a.updatedAt)));
  },

  async getItemById(userId, itemId, isAdmin = false) {
    await delay(140);
    const state = loadStore();
    const item = state.items.find((i) => Number(i.id) === Number(itemId));
    if (!item) throw new Error('Digital item not found.');
    if (!isAdmin && item.ownerId !== userId) {
      throw new Error('Access denied: you do not own this item.');
    }
    return clone(item);
  },

  async createItem(userId, payload) {
    await delay(240);
    const state = loadStore();
    const owner = state.users.find((u) => u.id === userId);
    const now = new Date().toISOString();
    const newItem = {
      id: state.nextIds.item++,
      ownerId: userId,
      uniqueItemCode: generateUniqueItemCode(payload.category),
      publicToken: `nvq_${randomHex(20)}`,
      name: payload.name.trim(),
      category: payload.category,
      brand: payload.brand.trim(),
      model: payload.model.trim(),
      description: payload.description.trim(),
      imageUrl: payload.imageUrl || null,
      status: ITEM_STATUSES.ACTIVE,
      lostModeActive: false,
      lostMessage: payload.lostMessage?.trim() || '',
      showPublicDescription: payload.showPublicDescription !== false,
      createdAt: now,
      updatedAt: now,
    };
    state.items.unshift(newItem);
    addActivityLog(
      state,
      owner?.email || 'user',
      'ITEM_REGISTERED',
      newItem.uniqueItemCode,
      `Registered new item "${newItem.name}".`
    );
    saveStore(state);
    return clone(newItem);
  },

  async updateItem(userId, itemId, payload) {
    await delay(220);
    const state = loadStore();
    const idx = state.items.findIndex((i) => Number(i.id) === Number(itemId));
    if (idx === -1) throw new Error('Digital item not found.');
    if (state.items[idx].ownerId !== userId) throw new Error('Access denied: you do not own this item.');

    const updated = {
      ...state.items[idx],
      name: payload.name?.trim() ?? state.items[idx].name,
      category: payload.category ?? state.items[idx].category,
      brand: payload.brand?.trim() ?? state.items[idx].brand,
      model: payload.model?.trim() ?? state.items[idx].model,
      description: payload.description?.trim() ?? state.items[idx].description,
      imageUrl: payload.imageUrl !== undefined ? payload.imageUrl : state.items[idx].imageUrl,
      showPublicDescription:
        payload.showPublicDescription !== undefined
          ? payload.showPublicDescription
          : state.items[idx].showPublicDescription,
      lostMessage: payload.lostMessage !== undefined ? payload.lostMessage.trim() : state.items[idx].lostMessage,
      updatedAt: new Date().toISOString(),
    };
    state.items[idx] = updated;
    saveStore(state);
    return clone(updated);
  },

  async deleteItem(userId, itemId) {
    await delay(200);
    const state = loadStore();
    const item = state.items.find((i) => Number(i.id) === Number(itemId));
    if (!item) throw new Error('Digital item not found.');
    if (item.ownerId !== userId) throw new Error('Access denied: you do not own this item.');
    state.items = state.items.filter((i) => Number(i.id) !== Number(itemId));
    state.recoveryRequests = state.recoveryRequests.filter((r) => Number(r.itemId) !== Number(itemId));
    saveStore(state);
    return { deleted: true };
  },

  async toggleLostMode(userId, itemId, { lostModeActive, lostMessage }) {
    await delay(200);
    const state = loadStore();
    const idx = state.items.findIndex((i) => Number(i.id) === Number(itemId));
    if (idx === -1) throw new Error('Digital item not found.');
    const item = state.items[idx];
    if (item.ownerId !== userId) throw new Error('Access denied.');

    const owner = state.users.find((u) => u.id === userId);
    const nextStatus = lostModeActive
      ? ITEM_STATUSES.LOST
      : item.status === ITEM_STATUSES.LOST
        ? ITEM_STATUSES.ACTIVE
        : item.status;

    state.items[idx] = {
      ...item,
      lostModeActive: Boolean(lostModeActive),
      lostMessage: lostMessage !== undefined ? lostMessage.trim() : item.lostMessage,
      status: nextStatus,
      updatedAt: new Date().toISOString(),
    };

    state.notifications.unshift({
      id: state.nextIds.notification++,
      userId,
      type: 'LOST_MODE',
      title: lostModeActive ? 'Lost Mode Activated' : 'Lost Mode Deactivated',
      message: `${lostModeActive ? 'Lost Mode enabled' : 'Lost Mode disabled'} for "${item.name}" (${item.uniqueItemCode}).`,
      relatedItemId: item.id,
      relatedRequestId: null,
      read: false,
      createdAt: new Date().toISOString(),
    });

    addActivityLog(
      state,
      owner?.email || 'user',
      lostModeActive ? 'LOST_MODE_ENABLED' : 'LOST_MODE_DISABLED',
      item.uniqueItemCode,
      `${lostModeActive ? 'Enabled' : 'Disabled'} Lost Mode for ${item.name}.`
    );
    saveStore(state);
    return clone(state.items[idx]);
  },

  async getQrDetails(userId, itemId) {
    await delay(140);
    const item = await this.getItemById(userId, itemId);
    return {
      itemId: item.id,
      itemName: item.name,
      uniqueItemCode: item.uniqueItemCode,
      publicToken: item.publicToken,
      status: item.status,
      lostModeActive: item.lostModeActive,
      qrImageUrl: null, // Generated by ZXing backend in Phase 7-9
      createdAt: item.createdAt,
    };
  },

  async regenerateQrToken(userId, itemId) {
    await delay(200);
    const state = loadStore();
    const idx = state.items.findIndex((i) => Number(i.id) === Number(itemId));
    if (idx === -1) throw new Error('Digital item not found.');
    if (state.items[idx].ownerId !== userId) throw new Error('Access denied.');

    state.items[idx].publicToken = `nvq_${randomHex(20)}`;
    state.items[idx].updatedAt = new Date().toISOString();
    saveStore(state);
    return clone(state.items[idx]);
  },

  async getPublicQrInfo(publicToken) {
    await delay(180);
    const state = loadStore();
    const item = state.items.find((i) => i.publicToken === publicToken);
    if (!item) {
      throw new Error('This NOVAID QR identifier is invalid or has been revoked by its owner.');
    }
    // Strictly privacy-safe projection: never return owner email, phone, address, or userId
    return {
      publicToken: item.publicToken,
      uniqueItemCode: item.uniqueItemCode,
      itemName: item.name,
      category: item.category,
      brand: item.brand,
      model: item.model,
      description: item.showPublicDescription ? item.description : 'Protected item description hidden by owner.',
      imageUrl: item.imageUrl,
      status: item.status,
      lostModeActive: item.lostModeActive,
      lostMessage: item.lostModeActive ? item.lostMessage : '',
      ownerAlias: 'Verified NOVAID Owner',
    };
  },

  async submitPublicRecoveryRequest(payload) {
    await delay(260);
    const state = loadStore();
    const item = state.items.find((i) => i.publicToken === payload.publicToken);
    if (!item) {
      throw new Error('Unable to locate the registered item for this QR code.');
    }
    const now = new Date().toISOString();
    const newReq = {
      id: state.nextIds.recovery++,
      itemId: item.id,
      ownerId: item.ownerId,
      publicToken: item.publicToken,
      itemName: item.name,
      uniqueItemCode: item.uniqueItemCode,
      finderName: payload.finderName.trim(),
      finderEmail: (payload.finderEmail || payload.finderContact || '').trim(),
      finderPhone: payload.finderPhone?.trim() || '',
      finderContact: (payload.finderEmail || payload.finderContact || '').trim(),
      foundLocation: payload.foundLocation?.trim() || '',
      message: payload.message.trim(),
      status: RECOVERY_STATUSES.PENDING,
      ownerNotes: '',
      createdAt: now,
      updatedAt: now,
    };
    state.recoveryRequests.unshift(newReq);

    state.notifications.unshift({
      id: state.nextIds.notification++,
      userId: item.ownerId,
      type: 'RECOVERY_REQUEST',
      title: 'New Recovery Request Received',
      message: `${newReq.finderName} submitted a recovery report for "${item.name}" at ${newReq.foundLocation}.`,
      relatedItemId: item.id,
      relatedRequestId: newReq.id,
      read: false,
      createdAt: now,
    });

    addActivityLog(
      state,
      'finder@public',
      'RECOVERY_REQUEST_SUBMITTED',
      item.uniqueItemCode,
      `Finder submitted recovery request #${newReq.id}.`
    );
    saveStore(state);
    return {
      requestId: newReq.id,
      itemName: newReq.itemName,
      uniqueItemCode: newReq.uniqueItemCode,
      status: newReq.status,
      submittedAt: newReq.createdAt,
    };
  },

  async getRecoveryRequests(userId) {
    await delay(160);
    const state = loadStore();
    return clone(
      state.recoveryRequests
        .filter((r) => r.ownerId === userId)
        .sort((a, b) => new Date(b.createdAt) - new Date(a.createdAt))
    );
  },

  async getRecoveryRequestById(userId, requestId, isAdmin = false) {
    await delay(140);
    const state = loadStore();
    const req = state.recoveryRequests.find((r) => Number(r.id) === Number(requestId));
    if (!req) throw new Error('Recovery request not found.');
    if (!isAdmin && req.ownerId !== userId) {
      throw new Error('Access denied to this recovery request.');
    }
    const item = state.items.find((i) => i.id === req.itemId);
    return { ...clone(req), item: item ? clone(item) : null };
  },

  async updateRecoveryStatus(userId, requestId, { status, ownerNotes }, isAdmin = false) {
    await delay(200);
    const state = loadStore();
    const idx = state.recoveryRequests.findIndex((r) => Number(r.id) === Number(requestId));
    if (idx === -1) throw new Error('Recovery request not found.');
    const req = state.recoveryRequests[idx];
    if (!isAdmin && req.ownerId !== userId) {
      throw new Error('Access denied.');
    }
    const now = new Date().toISOString();
    state.recoveryRequests[idx] = {
      ...req,
      status,
      ownerNotes: ownerNotes !== undefined ? ownerNotes : req.ownerNotes,
      updatedAt: now,
    };

    const itemIdx = state.items.findIndex((i) => i.id === req.itemId);
    if (itemIdx !== -1 && status === RECOVERY_STATUSES.RECOVERED) {
      state.items[itemIdx] = {
        ...state.items[itemIdx],
        status: ITEM_STATUSES.RECOVERED,
        lostModeActive: false,
        updatedAt: now,
      };
    }

    state.notifications.unshift({
      id: state.nextIds.notification++,
      userId: req.ownerId,
      type: status === RECOVERY_STATUSES.RECOVERED ? 'RECOVERY_COMPLETED' : 'RECOVERY_STATUS',
      title: `Recovery Request #${req.id} Updated`,
      message: `Status for "${req.itemName}" changed to ${status.replace('_', ' ')}.`,
      relatedItemId: req.itemId,
      relatedRequestId: req.id,
      read: false,
      createdAt: now,
    });

    addActivityLog(
      state,
      isAdmin ? 'admin@novaid.io' : 'owner',
      'RECOVERY_STATUS_UPDATED',
      `REQ-${req.id}`,
      `Status updated to ${status}.`
    );
    saveStore(state);
    return clone(state.recoveryRequests[idx]);
  },

  async getNotifications(userId) {
    await delay(130);
    const state = loadStore();
    return clone(
      state.notifications
        .filter((n) => n.userId === userId)
        .sort((a, b) => new Date(b.createdAt) - new Date(a.createdAt))
    );
  },

  async markNotificationRead(userId, notificationId) {
    await delay(100);
    const state = loadStore();
    const idx = state.notifications.findIndex(
      (n) => Number(n.id) === Number(notificationId) && n.userId === userId
    );
    if (idx !== -1) {
      state.notifications[idx].read = true;
      saveStore(state);
    }
    return { ok: true };
  },

  async markAllNotificationsRead(userId) {
    await delay(120);
    const state = loadStore();
    state.notifications = state.notifications.map((n) =>
      n.userId === userId ? { ...n, read: true } : n
    );
    saveStore(state);
    return { ok: true };
  },

  async updateProfile(userId, payload) {
    await delay(200);
    const state = loadStore();
    const idx = state.users.findIndex((u) => u.id === userId);
    if (idx === -1) throw new Error('User not found.');
    state.users[idx] = {
      ...state.users[idx],
      fullName: payload.fullName?.trim() || state.users[idx].fullName,
      phone: payload.phone !== undefined ? payload.phone.trim() : state.users[idx].phone,
      city: payload.city !== undefined ? payload.city.trim() : state.users[idx].city,
      emailNotifications:
        payload.emailNotifications !== undefined
          ? payload.emailNotifications
          : state.users[idx].emailNotifications,
      recoveryAlerts:
        payload.recoveryAlerts !== undefined
          ? payload.recoveryAlerts
          : state.users[idx].recoveryAlerts,
      privacyMaskContact:
        payload.privacyMaskContact !== undefined
          ? payload.privacyMaskContact
          : state.users[idx].privacyMaskContact,
    };
    saveStore(state);
    return clone(state.users[idx]);
  },

  async changePassword(userId, currentPassword, newPassword) {
    await delay(220);
    const state = loadStore();
    const user = state.users.find((u) => u.id === userId);
    if (!user) throw new Error('User not found.');
    if (state.credentials[user.email] !== currentPassword) {
      throw new Error('Current password is incorrect.');
    }
    state.credentials[user.email] = newPassword;
    addActivityLog(state, user.email, 'PASSWORD_CHANGED', user.email, 'Account password updated.');
    saveStore(state);
    return { ok: true };
  },

  // Admin Mock APIs
  async getAdminOverview() {
    await delay(180);
    const state = loadStore();
    return {
      totalUsers: state.users.length,
      activeUsers: state.users.filter((u) => u.status === 'ACTIVE').length,
      totalItems: state.items.length,
      lostItems: state.items.filter((i) => i.status === ITEM_STATUSES.LOST || i.lostModeActive).length,
      recoveredItems: state.items.filter((i) => i.status === ITEM_STATUSES.RECOVERED).length,
      totalRecoveryRequests: state.recoveryRequests.length,
      pendingRecoveries: state.recoveryRequests.filter((r) => r.status === RECOVERY_STATUSES.PENDING).length,
      recentLogs: clone(state.activityLogs.slice(0, 8)),
    };
  },

  async getAdminUsers() {
    await delay(150);
    const state = loadStore();
    return clone(
      state.users.map((u) => ({
        ...u,
        itemCount: state.items.filter((i) => i.ownerId === u.id).length,
      }))
    );
  },

  async toggleUserStatus(targetUserId) {
    await delay(160);
    const state = loadStore();
    const idx = state.users.findIndex((u) => Number(u.id) === Number(targetUserId));
    if (idx === -1) throw new Error('User not found.');
    if (state.users[idx].role === ROLES.ADMIN) {
      throw new Error('Cannot suspend administrator account.');
    }
    state.users[idx].status = state.users[idx].status === 'ACTIVE' ? 'SUSPENDED' : 'ACTIVE';
    addActivityLog(
      state,
      'admin@novaid.io',
      'USER_STATUS_UPDATED',
      state.users[idx].email,
      `Set user account status to ${state.users[idx].status}.`
    );
    saveStore(state);
    return clone(state.users[idx]);
  },

  async getAdminItems() {
    await delay(150);
    const state = loadStore();
    return clone(
      state.items.map((item) => {
        const owner = state.users.find((u) => u.id === item.ownerId);
        return {
          ...item,
          ownerName: owner?.fullName || 'Unknown',
          ownerEmail: owner?.email || '—',
        };
      })
    );
  },

  async getAdminRecoveries() {
    await delay(150);
    const state = loadStore();
    return clone(
      state.recoveryRequests.map((req) => {
        const owner = state.users.find((u) => u.id === req.ownerId);
        return {
          ...req,
          ownerName: owner?.fullName || 'Unknown',
        };
      })
    );
  },

  async getAdminActivityLogs() {
    await delay(150);
    const state = loadStore();
    return clone(state.activityLogs);
  },
};
