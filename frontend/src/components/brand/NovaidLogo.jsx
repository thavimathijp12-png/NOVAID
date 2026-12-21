import { useId } from 'react';

export function NovaidLogo({ size = 34, showWordmark = true, subtitle = false, className = '' }) {
  const gradId = useId();
  const edgeGradId = useId();

  return (
    <div className={`inline-flex items-center gap-2.5 select-none ${className}`}>
      <svg
        width={size}
        height={size}
        viewBox="0 0 40 40"
        fill="none"
        xmlns="http://www.w3.org/2000/svg"
        aria-hidden="true"
        className="shrink-0"
      >
        <defs>
          <linearGradient id={gradId} x1="8" y1="4" x2="32" y2="36" gradientUnits="userSpaceOnUse">
            <stop offset="0%" stopColor="#FFFFFF" />
            <stop offset="48%" stopColor="#C0C0C0" />
            <stop offset="100%" stopColor="#7C7E87" />
          </linearGradient>
          <linearGradient id={edgeGradId} x1="20" y1="2" x2="20" y2="38" gradientUnits="userSpaceOnUse">
            <stop offset="0%" stopColor="#E5E7EB" />
            <stop offset="100%" stopColor="#52545E" />
          </linearGradient>
        </defs>

        {/* Matte black shield body with subtle silver metallic border */}
        <path
          d="M20 3L6 8.5V19.2C6 27.9 11.95 35.65 20 38C28.05 35.65 34 27.9 34 19.2V8.5L20 3Z"
          fill="#0B0B0D"
          stroke={`url(#${edgeGradId})`}
          strokeWidth="1.75"
          strokeLinejoin="round"
        />

        {/* Inner precision shield bezel */}
        <path
          d="M20 6.2L9.2 10.5V19.1C9.2 26.15 13.8 32.45 20 34.6C26.2 32.45 30.8 26.15 30.8 19.1V10.5L20 6.2Z"
          fill="#10131B"
          stroke="#C0C0C0"
          strokeOpacity="0.18"
          strokeWidth="1"
          strokeLinejoin="round"
        />

        {/* Stylish geometric N lettermark */}
        <path
          d="M14 26.5V13.5H16.8L23.2 22.3V13.5H26V26.5H23.2L16.8 17.7V26.5H14Z"
          fill={`url(#${gradId})`}
        />
      </svg>

      {showWordmark && (
        <div className="flex flex-col leading-none">
          <span className="text-[15px] font-semibold tracking-[0.18em] text-white">
            NOVA<span className="text-[#C0C0C0]">ID</span>
          </span>
          {subtitle && (
            <span className="mt-1 text-[10px] font-medium tracking-[0.08em] text-[#8B8B93] uppercase">
              Identity &amp; Recovery
            </span>
          )}
        </div>
      )}
    </div>
  );
}
