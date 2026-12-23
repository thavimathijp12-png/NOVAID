import { useCallback, useEffect, useState } from 'react';
import { Link, Outlet, useNavigate } from 'react-router-dom';
import { Bell, LogOut, Menu, Plus, User as UserIcon } from 'lucide-react';
import { Sidebar } from './Sidebar';
import { useAuth } from '../../context/AuthContext';
import { notificationService } from '../../services/notificationService';
import { isMockMode } from '../../config/env';

export function AppLayout() {
  const [mobileOpen, setMobileOpen] = useState(false);
  const [unreadCount, setUnreadCount] = useState(0);
  const { user, logout, isAdmin } = useAuth();
  const navigate = useNavigate();

  const refreshUnread = useCallback(async () => {
    if (!user?.id) return;
    try {
      const data = await notificationService.getUnreadCount(user.id);
      setUnreadCount(Number(data?.unreadCount || 0));
    } catch {
      // ignore silent badge failure
    }
  }, [user?.id]);

  useEffect(() => {
    refreshUnread();
    const handleRefresh = () => refreshUnread();
    window.addEventListener('novaid:notifications-updated', handleRefresh);
    return () => window.removeEventListener('novaid:notifications-updated', handleRefresh);
  }, [refreshUnread]);

  const handleLogout = () => {
    logout();
    navigate('/login');
  };

  return (
    <div className="min-h-screen flex bg-[#0B0B0D] text-[#E5E7EB]">
      <Sidebar
        unreadCount={unreadCount}
        mobileOpen={mobileOpen}
        onClose={() => setMobileOpen(false)}
      />

      <div className="flex-1 flex flex-col min-w-0">
        <header className="sticky top-0 z-30 h-16 bg-[#0B0B0D]/95 backdrop-blur-sm border-b border-[#C0C0C0]/12 px-4 sm:px-6 flex items-center justify-between gap-4 no-print">
          <div className="flex items-center gap-3">
            <button
              type="button"
              onClick={() => setMobileOpen(true)}
              className="lg:hidden p-2 rounded-lg text-[#C0C0C0] hover:text-white hover:bg-white/5"
              aria-label="Open navigation menu"
              aria-expanded={mobileOpen}
              aria-controls="mobile-navigation-drawer"
            >
              <Menu className="h-5 w-5" />
            </button>

            {isMockMode() && (
              <span className="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-md text-[11px] font-mono bg-[#10131B] text-[#C0C0C0] border border-[#C0C0C0]/20">
                <span className="h-1.5 w-1.5 rounded-full bg-amber-400" />
                DEV MOCK MODE
              </span>
            )}
          </div>

          <div className="flex items-center gap-2.5">
            <Link
              to="/items/new"
              className="hidden sm:inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg text-xs font-medium bg-[#E5E7EB] text-[#0B0B0D] hover:bg-white transition-colors"
            >
              <Plus className="h-3.5 w-3.5" />
              Register Item
            </Link>

            <Link
              to="/notifications"
              className="relative p-2 rounded-lg text-[#C0C0C0] hover:text-white hover:bg-white/5 transition-colors"
              aria-label="Notifications"
            >
              <Bell className="h-4 w-4" />
              {unreadCount > 0 && (
                <span className="absolute top-1.5 right-1.5 h-2 w-2 rounded-full bg-rose-400" />
              )}
            </Link>

            <Link
              to="/profile"
              className="hidden sm:flex items-center gap-2 px-2.5 py-1.5 rounded-lg bg-[#10131B] border border-[#C0C0C0]/15 hover:border-[#C0C0C0]/30 transition-colors"
            >
              <UserIcon className="h-3.5 w-3.5 text-[#C0C0C0]" />
              <div className="text-left leading-tight">
                <p className="text-xs font-medium text-white">{user?.fullName}</p>
                <p className="text-[10px] text-[#8B8B93]">{isAdmin ? 'Administrator' : 'Member'}</p>
              </div>
            </Link>

            <button
              type="button"
              onClick={handleLogout}
              className="p-2 rounded-lg text-[#8B8B93] hover:text-white hover:bg-white/5 transition-colors cursor-pointer"
              title="Sign out"
              aria-label="Sign out"
            >
              <LogOut className="h-4 w-4" />
            </button>
          </div>
        </header>

        <main className="flex-1 p-4 sm:p-6 lg:p-8 max-w-7xl w-full mx-auto">
          <Outlet />
        </main>
      </div>
    </div>
  );
}
