import { ITEM_STATUS_META, RECOVERY_STATUS_META } from '../../constants/domain';

export function Badge({ children, className = '', variant = 'neutral' }) {
  const variants = {
    neutral: 'bg-white/5 text-[#E5E7EB] border-[#C0C0C0]/20',
    silver: 'bg-[#C0C0C0]/15 text-[#E5E7EB] border-[#C0C0C0]/30',
    success: 'bg-emerald-500/10 text-emerald-300 border-emerald-500/25',
    warning: 'bg-amber-500/10 text-amber-300 border-amber-500/25',
    danger: 'bg-rose-500/15 text-rose-300 border-rose-500/30',
    info: 'bg-sky-500/10 text-sky-300 border-sky-500/25',
  };

  return (
    <span
      className={`inline-flex items-center gap-1.5 px-2.5 py-0.5 rounded-full text-xs font-medium border ${variants[variant] || variants.neutral} ${className}`}
    >
      {children}
    </span>
  );
}

export function ItemStatusBadge({ status }) {
  const meta = ITEM_STATUS_META[status] || {
    label: status || 'Unknown',
    className: 'bg-white/5 text-[#E5E7EB] border-[#C0C0C0]/20',
  };
  return (
    <span className={`inline-flex items-center gap-1.5 px-2.5 py-0.5 rounded-full text-xs font-medium border ${meta.className}`}>
      <span className="h-1.5 w-1.5 rounded-full bg-current" />
      {meta.label}
    </span>
  );
}

export function RecoveryStatusBadge({ status }) {
  const meta = RECOVERY_STATUS_META[status] || {
    label: status || 'Unknown',
    className: 'bg-white/5 text-[#E5E7EB] border-[#C0C0C0]/20',
  };
  return (
    <span className={`inline-flex items-center gap-1.5 px-2.5 py-0.5 rounded-full text-xs font-medium border ${meta.className}`}>
      <span className="h-1.5 w-1.5 rounded-full bg-current" />
      {meta.label}
    </span>
  );
}
