export function PageHeader({ title, description, actions = null, breadcrumb = null }) {
  return (
    <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4 pb-6 border-b border-[#C0C0C0]/10 mb-6">
      <div>
        {breadcrumb && <div className="mb-1.5 text-xs text-[#8B8B93]">{breadcrumb}</div>}
        <h1 className="text-xl sm:text-2xl font-semibold text-white tracking-tight">{title}</h1>
        {description && <p className="text-sm text-[#8B8B93] mt-1">{description}</p>}
      </div>
      {actions && <div className="flex flex-wrap items-center gap-2.5 shrink-0">{actions}</div>}
    </div>
  );
}
