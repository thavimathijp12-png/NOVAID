import { CheckCircle2, AlertCircle, Info, X } from 'lucide-react';

export function ToastContainer({ toasts, onDismiss }) {
  if (!toasts || toasts.length === 0) return null;

  const styles = {
    success: {
      icon: CheckCircle2,
      box: 'bg-[#10131B] border-emerald-500/35 text-emerald-200',
    },
    error: {
      icon: AlertCircle,
      box: 'bg-[#10131B] border-rose-500/35 text-rose-200',
    },
    info: {
      icon: Info,
      box: 'bg-[#10131B] border-[#C0C0C0]/30 text-[#E5E7EB]',
    },
  };

  return (
    <div
      aria-live="polite"
      aria-atomic="true"
      className="fixed bottom-4 right-4 z-50 flex flex-col gap-2 w-full max-w-sm px-4 sm:px-0 pointer-events-none"
    >
      {toasts.map((toast) => {
        const cfg = styles[toast.type] || styles.info;
        const Icon = cfg.icon;
        return (
          <div
            key={toast.id}
            role={toast.type === 'error' ? 'alert' : 'status'}
            className={`pointer-events-auto flex items-start gap-3 p-3.5 rounded-xl border shadow-xl ${cfg.box}`}
          >
            <Icon className="h-4 w-4 shrink-0 mt-0.5" />
            <div className="flex-1 text-xs leading-relaxed">
              {toast.title && <p className="font-semibold text-white">{toast.title}</p>}
              <p className="text-[#E5E7EB]/90">{toast.message}</p>
            </div>
            <button
              type="button"
              onClick={() => onDismiss(toast.id)}
              className="text-[#8B8B93] hover:text-white cursor-pointer"
              aria-label="Dismiss notification"
            >
              <X className="h-3.5 w-3.5" />
            </button>
          </div>
        );
      })}
    </div>
  );
}
