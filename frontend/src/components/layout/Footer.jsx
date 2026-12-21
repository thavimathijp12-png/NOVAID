import { Link } from 'react-router-dom';
import { ShieldCheck } from 'lucide-react';
import { NovaidLogo } from '../brand/NovaidLogo';

export function Footer() {
  return (
    <footer className="border-t border-[#C0C0C0]/12 bg-[#0B0B0D] mt-auto no-print">
      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-12">
        <div className="grid grid-cols-1 md:grid-cols-4 gap-8">
          <div className="md:col-span-2 space-y-3">
            <NovaidLogo size={30} subtitle />
            <p className="text-xs text-[#8B8B93] max-w-md leading-relaxed">
              Your Identity. Your Security. Your Control. Privacy-preserving QR digital identity and
              lost-item recovery platform engineered for verifiable asset protection.
            </p>
            <div className="inline-flex items-center gap-2 text-xs text-[#C0C0C0]">
              <ShieldCheck className="h-4 w-4 text-emerald-400" />
              <span>Zero personal contact exposure on public QR pages</span>
            </div>
          </div>

          <div>
            <h4 className="text-xs font-semibold uppercase tracking-wider text-white mb-3">
              Platform
            </h4>
            <ul className="space-y-2 text-xs text-[#8B8B93]">
              <li>
                <Link to="/features" className="hover:text-white transition-colors">
                  Platform Features
                </Link>
              </li>
              <li>
                <Link to="/about" className="hover:text-white transition-colors">
                  About NOVAID
                </Link>
              </li>
              <li>
                <Link
                  to="/recover/nvq_8f4a9c2e71b04d3a92e1"
                  className="hover:text-white transition-colors"
                >
                  Public QR Recovery Demo
                </Link>
              </li>
            </ul>
          </div>

          <div>
            <h4 className="text-xs font-semibold uppercase tracking-wider text-white mb-3">
              Account
            </h4>
            <ul className="space-y-2 text-xs text-[#8B8B93]">
              <li>
                <Link to="/login" className="hover:text-white transition-colors">
                  Sign in
                </Link>
              </li>
              <li>
                <Link to="/register" className="hover:text-white transition-colors">
                  Create Account
                </Link>
              </li>
              <li>
                <Link to="/dashboard" className="hover:text-white transition-colors">
                  Member Dashboard
                </Link>
              </li>
            </ul>
          </div>
        </div>

        <div className="mt-10 pt-6 border-t border-[#C0C0C0]/10 flex flex-col sm:flex-row items-center justify-between gap-3 text-xs text-[#8B8B93]">
          <p>&copy; {new Date().getFullYear()} NOVAID Platform. All rights reserved.</p>
          <p>Privacy-First Digital Identity &amp; Recovery Architecture</p>
        </div>
      </div>
    </footer>
  );
}
