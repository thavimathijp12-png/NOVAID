export const ITEM_CATEGORIES = [
  'Mobile Phones',
  'Laptops',
  'Wallets',
  'Bags',
  'Watches',
  'Documents',
  'Certificates',
  'Other Personal Belongings',
];

export const ITEM_STATUSES = {
  ACTIVE: 'ACTIVE',
  LOST: 'LOST',
  RECOVERED: 'RECOVERED',
  ARCHIVED: 'ARCHIVED',
};

export const ITEM_STATUS_META = {
  ACTIVE: {
    label: 'Active',
    className: 'bg-emerald-500/10 text-emerald-300 border-emerald-500/25',
  },
  LOST: {
    label: 'Lost Mode',
    className: 'bg-rose-500/15 text-rose-300 border-rose-500/30',
  },
  RECOVERED: {
    label: 'Recovered',
    className: 'bg-sky-500/10 text-sky-300 border-sky-500/25',
  },
  ARCHIVED: {
    label: 'Archived',
    className: 'bg-[#8B8B93]/10 text-[#8B8B93] border-[#8B8B93]/25',
  },
};

export const RECOVERY_STATUSES = {
  PENDING: 'PENDING',
  ACCEPTED: 'ACCEPTED',
  REJECTED: 'REJECTED',
  IN_PROGRESS: 'IN_PROGRESS',
  RECOVERED: 'RECOVERED',
};

export const RECOVERY_STATUS_META = {
  PENDING: {
    label: 'Pending Review',
    className: 'bg-amber-500/10 text-amber-300 border-amber-500/25',
  },
  ACCEPTED: {
    label: 'Accepted',
    className: 'bg-sky-500/10 text-sky-300 border-sky-500/25',
  },
  IN_PROGRESS: {
    label: 'In Progress',
    className: 'bg-indigo-500/15 text-indigo-300 border-indigo-500/30',
  },
  RECOVERED: {
    label: 'Recovered',
    className: 'bg-emerald-500/10 text-emerald-300 border-emerald-500/25',
  },
  REJECTED: {
    label: 'Rejected',
    className: 'bg-rose-500/10 text-rose-300 border-rose-500/25',
  },
};

export const ROLES = {
  USER: 'ROLE_USER',
  ADMIN: 'ROLE_ADMIN',
};

export const MAX_IMAGE_SIZE_BYTES = 2 * 1024 * 1024; // 2 MB
export const ALLOWED_IMAGE_TYPES = ['image/jpeg', 'image/png', 'image/webp'];
