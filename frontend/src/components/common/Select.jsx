export function Select({
  label,
  error,
  hint,
  id,
  options = [],
  placeholder,
  required = false,
  className = '',
  ...props
}) {
  const selectId = id || props.name;
  return (
    <div className="space-y-1.5">
      {label && (
        <label htmlFor={selectId} className="block text-xs font-medium text-[#E5E7EB]">
          {label}
          {required && <span className="text-rose-400 ml-1">*</span>}
        </label>
      )}
      <select
        id={selectId}
        className={`w-full bg-[#0B0B0D] border rounded-lg text-sm text-white px-3.5 py-2.5 transition-colors focus:outline-none focus:ring-2 focus:ring-[#C0C0C0]/30 focus:border-[#C0C0C0]/60 disabled:opacity-50 ${
          error ? 'border-rose-500/60' : 'border-[#C0C0C0]/18 hover:border-[#C0C0C0]/30'
        } ${className}`}
        {...props}
      >
        {placeholder && (
          <option value="" className="bg-[#0B0B0D] text-[#8B8B93]">
            {placeholder}
          </option>
        )}
        {options.map((opt) => {
          const value = typeof opt === 'string' ? opt : opt.value;
          const text = typeof opt === 'string' ? opt : opt.label;
          return (
            <option key={value} value={value} className="bg-[#0B0B0D] text-white">
              {text}
            </option>
          );
        })}
      </select>
      {error && <p className="text-xs text-rose-400">{error}</p>}
      {!error && hint && <p className="text-xs text-[#8B8B93]">{hint}</p>}
    </div>
  );
}
