import { useId } from 'react';

export function Textarea({
  label,
  error,
  hint,
  id,
  required = false,
  rows = 4,
  className = '',
  ...props
}) {
  const autoId = useId();
  const areaId = id || props.name || autoId;
  const feedbackId = error || hint ? `${areaId}-feedback` : undefined;

  return (
    <div className="space-y-1.5">
      {label && (
        <label htmlFor={areaId} className="block text-xs font-medium text-[#E5E7EB]">
          {label}
          {required && (
            <span className="text-rose-400 ml-1" aria-hidden="true">
              *
            </span>
          )}
        </label>
      )}
      <textarea
        id={areaId}
        rows={rows}
        aria-invalid={error ? true : undefined}
        aria-describedby={feedbackId}
        required={required}
        className={`w-full bg-[#0B0B0D] border rounded-lg text-sm text-white placeholder-[#8B8B93]/70 px-3.5 py-2.5 transition-colors focus:outline-none focus:ring-2 focus:ring-[#C0C0C0]/30 focus:border-[#C0C0C0]/60 disabled:opacity-50 ${
          error ? 'border-rose-500/60' : 'border-[#C0C0C0]/18 hover:border-[#C0C0C0]/30'
        } ${className}`}
        {...props}
      />
      {error && (
        <p id={feedbackId} role="alert" className="text-xs text-rose-400">
          {error}
        </p>
      )}
      {!error && hint && (
        <p id={feedbackId} className="text-xs text-[#8B8B93]">
          {hint}
        </p>
      )}
    </div>
  );
}
