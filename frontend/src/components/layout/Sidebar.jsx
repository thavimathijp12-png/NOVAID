import { useEffect } from 'react';
import { NavLink, Link } from 'react-router-dom';
import {
  LayoutDashboard,
  Package,
  PlusCircle,
  AlertTriangle,
  Inbox,
  Bell,
  User,
  Settings,
  Shield,
  Users,
  Boxes,
  ClipboardList,
  Activity,
  X,
} from 'lucide-react';
import { NovaidLogo } from '../brand/NovaidLogo';
import { useAuth } from '../../context/AuthContext';

export function Sidebar({ unreadCount = 0, mobileOpen = false, onClose }) {
  const { isAdmin } = useAuth();

  useEffect(() => {
    if (!mobileOpen) return undefined;
    const handleKey = (event) => {
      if (event.key === 'Escape') {
        onClose?.();
      }
    };
    window.addEventListener('keydown', handleKey);
    return () => window.removeEventListener('keydown', handleKey);
  }, [mobileOpen, onClose]);

  const userLinks = [
    { to: '/dashboard', label: 'Dashboard', icon: LayoutDashboard },
    { to: '/items', label: 'My Digital Items', icon: Package },
    { to: '/items/new', label: 'Add New Item', icon: PlusCircle },
    { to: '/lost-items', label: 'Lost Items', icon: AlertTriangle },
    { to: '/recovery-requests', label: 'Recovery Requests', icon: Inbox },
    {
      to: '/notifications',
      label: 'Notifications',
      icon: Bell,
      badge: unreadCount > 0 ? unreadCount : null,
    },
    { to: '/profile', label: 'User Profile', icon: User },
    { to: '/settings', label: 'Settings', icon: Settings },
  ];

  const adminLinks = [
    { to: '/admin', label: 'Admin Dashboard', icon: Shield, end: true },
    { to: '/admin/users', label: 'User Management', icon: Users },
    { to: '/admin/items', label: 'Item Management', icon: Boxes },
    { to: '/admin/recoveries', label: 'Recovery Management', icon: ClipboardList },
    { to: '/admin/activity', label: 'System Activity', icon: Activity },
  ];

  const linkClass = ({ isActive }) =>
    `flex items-center justify-between gap-3 px-3 py-2 rounded-lg text-sm font-medium transition-colors ${
      isActive
        ? 'bg-[#C0C0C0]/12 text-white border border-[#C0C0C0]/25'
        : 'text-[#8B8B93] hover:text-[#E5E7EB] hover:bg-white/5 border border-transparent'
    }`;

  const content = (
    <div className="flex flex-col h-full bg-[#0B0B0D] border-r border-[#C0C0C0]/12 w-64">
      <div className="h-16 px-4 flex items-center justify-between border-b border-[#C0C0C0]/12 shrink-0">
        <Link to="/" onClick={onClose}>
          <NovaidLogo size={30} subtitle />
        </Link>
        <button
          type="button"
          onClick={onClose}
          className="lg:hidden p-1.5 rounded-lg text-[#8B8B93] hover:text-white"
          aria-label="Close sidebar"
        >
          <X className="h-4 w-4" />
        </button>
      </div>

      <div className="flex-1 overflow-y-auto px-3 py-4 space-y-6">
        <div>
          <p className="px-3 mb-2 text-[10px] font-semibold uppercase tracking-widest text-[#8B8B93]">
            Workspace
          </p>
          <nav aria-label="Workspace navigation" className="space-y-1">
            {userLinks.map((item) => {
              const Icon = item.icon;
              return (
                <NavLink key={item.to} to={item.to} className={linkClass} onClick={onClose}>
                  <span className="flex items-center gap-2.5">
                    <Icon className="h-4 w-4 shrink-0" />
                    <span>{item.label}</span>
                  </span>
                  {item.badge && (
                    <span className="px-1.5 py-0.5 text-[10px] font-semibold rounded-full bg-rose-500/20 text-rose-300 border border-rose-500/30">
                      {item.badge}
                    </span>
                  )}
                </NavLink>
              );
            })}
          </nav>
        </div>

        {isAdmin && (
          <div>
            <p className="px-3 mb-2 text-[10px] font-semibold uppercase tracking-widest text-[#C0C0C0]">
              Admin Console
            </p>
            <nav aria-label="Admin console navigation" className="space-y-1">
              {adminLinks.map((item) => {
                const Icon = item.icon;
                return (
                  <NavLink
                    key={item.to}
                    to={item.to}
                    end={item.end}
                    className={linkClass}
                    onClick={onClose}
                  >
                    <span className="flex items-center gap-2.5">
                      <Icon className="h-4 w-4 shrink-0" />
                      <span>{item.label}</span>
                    </span>
                  </NavLink>
                );
              })}
            </nav>
          </div>
        )}
      </div>

      <div className="p-3 border-t border-[#C0C0C0]/12">
        <div className="p-3 rounded-lg bg-[#10131B] border border-[#C0C0C0]/12 text-xs">
          <p className="font-medium text-[#E5E7EB]">Privacy Shield Active</p>
          <p className="text-[#8B8B93] mt-0.5 leading-relaxed">
            Personal details remain masked on all public QR recovery scans.
          </p>
        </div>
      </div>
    </div>
  );

  return (
    <>
      {/* Desktop sidebar */}
      <aside className="hidden lg:block shrink-0 no-print">{content}</aside>

      {/* Mobile drawer */}
      {mobileOpen && (
        <div
          id="mobile-navigation-drawer"
          role="dialog"
          aria-modal="true"
          aria-label="Navigation menu"
          className="fixed inset-0 z-50 lg:hidden flex no-print"
        >
          <div className="fixed inset-0 bg-black/75" onClick={onClose} />
          <div className="relative z-10 flex">{content}</div>
        </div>
      )}
    </>
  );
}
