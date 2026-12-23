import { useId } from 'react';

export function Input({
  label,
  error,
  hint,
  id,
  className = '',
  icon: Icon = null,
  required = false,
  ...props
}) {
  const autoId = useId();
  const inputId = id || props.name || autoId;
  const feedbackId = error || hint ? `${inputId}-feedback` : undefined;

  return (
    <div className="space-y-1.5">
      {label && (
        <label htmlFor={inputId} className="block text-xs font-medium text-[#E5E7EB]">
          {label}
          {required && (
            <span className="text-rose-400 ml-1" aria-hidden="true">
              *
            </span>
          )}
        </label>
      )}
      <div className="relative">
        {Icon && (
          <Icon
            aria-hidden="true"
            className="h-4 w-4 text-[#8B8B93] absolute left-3 top-1/2 -translate-y-1/2 pointer-events-none"
          />
        )}
        <input
          id={inputId}
          aria-invalid={error ? true : undefined}
          aria-describedby={feedbackId}
          required={required}
          className={`w-full bg-[#0B0B0D] border rounded-lg text-sm text-white placeholder-[#8B8B93]/70 transition-colors focus:outline-none focus:ring-2 focus:ring-[#C0C0C0]/30 focus:border-[#C0C0C0]/60 disabled:opacity-50 ${
            Icon ? 'pl-9 pr-3.5' : 'px-3.5'
          } py-2.5 ${error ? 'border-rose-500/60' : 'border-[#C0C0C0]/18 hover:border-[#C0C0C0]/30'} ${className}`}
          {...props}
        />
      </div>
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
