export function StatCard({ label, value, icon: Icon, hint, tone = 'default' }) {
  const tones = {
    default: 'text-[#C0C0C0] bg-white/5 border-[#C0C0C0]/15',
    success: 'text-emerald-300 bg-emerald-500/10 border-emerald-500/20',
    danger: 'text-rose-300 bg-rose-500/10 border-rose-500/20',
    warning: 'text-amber-300 bg-amber-500/10 border-amber-500/20',
    info: 'text-sky-300 bg-sky-500/10 border-sky-500/20',
  };

  return (
    <div className="bg-[#10131B] border border-[#C0C0C0]/12 rounded-xl p-5 flex items-start justify-between gap-4 hover:border-[#C0C0C0]/25 transition-colors">
      <div>
        <p className="text-xs font-medium text-[#8B8B93] uppercase tracking-wider">{label}</p>
        <p className="text-2xl font-semibold text-white mt-2 tabular-nums">{value}</p>
        {hint && <p className="text-xs text-[#8B8B93] mt-1.5">{hint}</p>}
      </div>
      {Icon && (
        <div className={`p-2.5 rounded-lg border shrink-0 ${tones[tone] || tones.default}`}>
          <Icon className="h-5 w-5" />
        </div>
      )}
    </div>
  );
}
