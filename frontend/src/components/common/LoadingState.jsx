export function LoadingState({ message = 'Loading data...', rows = 4 }) {
  return (
    <div role="status" aria-live="polite" className="space-y-4">
      <div className="flex items-center gap-2.5 text-xs text-[#8B8B93]">
        <span
          aria-hidden="true"
          className="h-4 w-4 rounded-full border-2 border-[#C0C0C0]/30 border-t-[#E5E7EB] animate-spin"
        />
        <span>{message}</span>
      </div>
      <div className="grid grid-cols-1 gap-3" aria-hidden="true">
        {Array.from({ length: rows }).map((_, i) => (
          <div
            key={i}
            className="h-16 rounded-xl bg-[#10131B] border border-[#C0C0C0]/10 animate-pulse"
          />
        ))}
      </div>
    </div>
  );
}

export function PageSpinner({ label = 'Authenticating session...' }) {
  return (
    <div className="min-h-screen bg-[#0B0B0D] flex flex-col items-center justify-center gap-3">
      <div className="h-8 w-8 rounded-full border-2 border-[#C0C0C0]/20 border-t-[#E5E7EB] animate-spin" />
      <p className="text-xs text-[#8B8B93] tracking-wide">{label}</p>
    </div>
  );
}
