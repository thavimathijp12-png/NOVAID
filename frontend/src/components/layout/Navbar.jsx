import { useState } from 'react';
import { Link, NavLink, useNavigate } from 'react-router-dom';
import { Menu, X, ArrowRight, LayoutDashboard, LogOut } from 'lucide-react';
import { NovaidLogo } from '../brand/NovaidLogo';
import { Button } from '../common/Button';
import { useAuth } from '../../context/AuthContext';
import { isMockMode } from '../../config/env';

export function Navbar() {
  const [mobileOpen, setMobileOpen] = useState(false);
  const { isAuthenticated, isAdmin, user, logout } = useAuth();
  const navigate = useNavigate();

  const navLinkClass = ({ isActive }) =>
    `text-sm font-medium transition-colors ${
      isActive ? 'text-white' : 'text-[#8B8B93] hover:text-[#E5E7EB]'
    }`;

  const handleLogout = () => {
    logout();
    setMobileOpen(false);
    navigate('/');
  };

  return (
    <header className="sticky top-0 z-40 bg-[#0B0B0D]/95 backdrop-blur-sm border-b border-[#C0C0C0]/12">
      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 h-16 flex items-center justify-between gap-4">
        <div className="flex items-center gap-3">
          <Link to="/" className="focus:outline-none">
            <NovaidLogo size={32} />
          </Link>
          {isMockMode() && (
            <span className="hidden sm:inline-flex items-center px-2 py-0.5 rounded text-[10px] font-mono tracking-wide uppercase bg-[#10131B] text-[#C0C0C0] border border-[#C0C0C0]/20">
              Dev Mock Data
            </span>
          )}
        </div>

        <nav className="hidden md:flex items-center gap-7" aria-label="Primary navigation">
          <NavLink to="/" end className={navLinkClass}>
            Home
          </NavLink>
          <NavLink to="/features" className={navLinkClass}>
            Features
          </NavLink>
          <NavLink to="/about" className={navLinkClass}>
            About NOVAID
          </NavLink>
          <NavLink to="/qr-demo" className={navLinkClass}>
            QR Finder Demo
          </NavLink>
        </nav>

        <div className="hidden md:flex items-center gap-3">
          {isAuthenticated ? (
            <>
              <Button
                variant="secondary"
                size="sm"
                icon={LayoutDashboard}
                onClick={() => navigate(isAdmin ? '/admin' : '/dashboard')}
              >
                {isAdmin ? 'Admin Console' : 'Dashboard'}
              </Button>
              <Button variant="ghost" size="sm" icon={LogOut} onClick={handleLogout}>
                Sign out
              </Button>
            </>
          ) : (
            <>
              <Link
                to="/login"
                className="text-sm font-medium text-[#E5E7EB] hover:text-white px-3 py-1.5 transition-colors"
              >
                Sign in
              </Link>
              <Button
                variant="primary"
                size="sm"
                onClick={() => navigate('/register')}
                className="gap-1.5"
              >
                Get Started
                <ArrowRight className="h-3.5 w-3.5" />
              </Button>
            </>
          )}
        </div>

        <button
          type="button"
          className="md:hidden p-2 rounded-lg text-[#C0C0C0] hover:text-white hover:bg-white/5"
          onClick={() => setMobileOpen((v) => !v)}
          aria-expanded={mobileOpen}
          aria-controls="mobile-primary-nav"
          aria-label="Toggle navigation menu"
        >
          {mobileOpen ? <X className="h-5 w-5" /> : <Menu className="h-5 w-5" />}
        </button>
      </div>

      {mobileOpen && (
        <div
          id="mobile-primary-nav"
          className="md:hidden border-t border-[#C0C0C0]/12 bg-[#10131B] px-4 py-4 space-y-3"
        >
          <div className="flex flex-col space-y-2.5">
            <NavLink to="/" end className={navLinkClass} onClick={() => setMobileOpen(false)}>
              Home
            </NavLink>
            <NavLink to="/features" className={navLinkClass} onClick={() => setMobileOpen(false)}>
              Features
            </NavLink>
            <NavLink to="/about" className={navLinkClass} onClick={() => setMobileOpen(false)}>
              About NOVAID
            </NavLink>
            <NavLink
              to="/qr-demo"
              className={navLinkClass}
              onClick={() => setMobileOpen(false)}
            >
              QR Finder Demo
            </NavLink>
          </div>
          <div className="pt-3 border-t border-[#C0C0C0]/12 flex flex-col gap-2">
            {isAuthenticated ? (
              <>
                <div className="text-xs text-[#8B8B93] pb-1">Signed in as {user?.email}</div>
                <Button
                  variant="primary"
                  onClick={() => {
                    setMobileOpen(false);
                    navigate(isAdmin ? '/admin' : '/dashboard');
                  }}
                >
                  Open {isAdmin ? 'Admin Console' : 'Dashboard'}
                </Button>
                <Button variant="secondary" onClick={handleLogout}>
                  Sign out
                </Button>
              </>
            ) : (
              <>
                <Button
                  variant="secondary"
                  onClick={() => {
                    setMobileOpen(false);
                    navigate('/login');
                  }}
                >
                  Sign in
                </Button>
                <Button
                  variant="primary"
                  onClick={() => {
                    setMobileOpen(false);
                    navigate('/register');
                  }}
                >
                  Create Account
                </Button>
              </>
            )}
          </div>
        </div>
      )}
    </header>
  );
}
