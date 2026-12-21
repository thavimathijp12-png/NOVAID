import { Inbox } from 'lucide-react';

export function EmptyState({
  icon: Icon = Inbox,
  title = 'No records found',
  description = 'There is nothing to display here yet.',
  action = null,
  className = '',
}) {
  return (
    <div
      className={`flex flex-col items-center justify-center text-center py-12 px-6 bg-[#10131B] border border-[#C0C0C0]/12 rounded-xl ${className}`}
    >
      <div className="h-12 w-12 rounded-xl bg-[#0B0B0D] border border-[#C0C0C0]/18 flex items-center justify-center text-[#C0C0C0] mb-4">
        <Icon className="h-6 w-6" />
      </div>
      <h3 className="text-sm font-semibold text-white">{title}</h3>
      <p className="text-xs text-[#8B8B93] mt-1.5 max-w-sm leading-relaxed">{description}</p>
      {action && <div className="mt-5">{action}</div>}
    </div>
  );
}
