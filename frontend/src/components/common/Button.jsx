export function Button({
  children,
  variant = 'primary',
  size = 'md',
  type = 'button',
  loading = false,
  disabled = false,
  className = '',
  icon: Icon = null,
  ...props
}) {
  const variants = {
    primary:
      'bg-[#E5E7EB] text-[#0B0B0D] hover:bg-white border border-transparent font-medium shadow-xs',
    secondary:
      'bg-[#10131B] text-[#E5E7EB] hover:bg-[#171C28] border border-[#C0C0C0]/20 hover:border-[#C0C0C0]/40 font-medium',
    ghost:
      'bg-transparent text-[#C0C0C0] hover:text-white hover:bg-white/5 border border-transparent',
    danger:
      'bg-rose-500/15 text-rose-200 hover:bg-rose-500/25 border border-rose-500/35 font-medium',
    outline:
      'bg-transparent text-[#E5E7EB] hover:bg-white/5 border border-[#C0C0C0]/25 hover:border-[#C0C0C0]/45 font-medium',
  };

  const sizes = {
    sm: 'px-3 py-1.5 text-xs rounded-md gap-1.5',
    md: 'px-4 py-2 text-sm rounded-lg gap-2',
    lg: 'px-5 py-2.5 text-sm rounded-lg gap-2',
  };

  return (
    <button
      type={type}
      disabled={disabled || loading}
      className={`inline-flex items-center justify-center transition-colors duration-150 focus:outline-none focus-visible:ring-2 focus-visible:ring-[#C0C0C0]/60 disabled:opacity-50 disabled:cursor-not-allowed cursor-pointer ${variants[variant] || variants.primary} ${sizes[size] || sizes.md} ${className}`}
      {...props}
    >
      {loading ? (
        <span className="h-4 w-4 rounded-full border-2 border-current border-t-transparent animate-spin" />
      ) : Icon ? (
        <Icon className="h-4 w-4 shrink-0" />
      ) : null}
      {children}
    </button>
  );
}
