import { useState } from 'react';
import { Link, Navigate, useLocation, useNavigate } from 'react-router-dom';
import { Lock, Mail, ArrowRight } from 'lucide-react';
import { Card } from '../../components/common/Card';
import { Input } from '../../components/common/Input';
import { Button } from '../../components/common/Button';
import { ErrorBanner } from '../../components/common/ErrorBanner';
import { NovaidLogo } from '../../components/brand/NovaidLogo';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';
import { isValidEmail } from '../../utils/validators';
import { extractApiError } from '../../api/axiosClient';
import { isMockMode } from '../../config/env';
import { ROLES } from '../../constants/domain';

export function LoginPage() {
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [fieldErrors, setFieldErrors] = useState({});
  const [submitError, setSubmitError] = useState('');
  const [loading, setLoading] = useState(false);

  const { login, isAuthenticated, isAdmin } = useAuth();
  const { showToast } = useToast();
  const navigate = useNavigate();
  const location = useLocation();

  if (isAuthenticated && !loading) {
    return <Navigate to={isAdmin ? '/admin' : '/dashboard'} replace />;
  }

  const validate = () => {
    const errors = {};
    if (!isValidEmail(email)) errors.email = 'Enter a valid email address.';
    if (!password) errors.password = 'Password is required.';
    setFieldErrors(errors);
    return Object.keys(errors).length === 0;
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setSubmitError('');
    if (!validate()) return;

    setLoading(true);
    try {
      const loggedUser = await login({ email: email.trim(), password });
      showToast({
        type: 'success',
        title: 'Signed in',
        message: `Welcome back, ${loggedUser.fullName}.`,
      });
      const fallback = loggedUser.role === ROLES.ADMIN ? '/admin' : '/dashboard';
      navigate(location.state?.from || fallback, { replace: true });
    } catch (err) {
      setSubmitError(extractApiError(err, 'Unable to sign in. Verify your credentials.'));
    } finally {
      setLoading(false);
    }
  };

  const fillDemo = (demoEmail, demoPassword) => {
    setEmail(demoEmail);
    setPassword(demoPassword);
    setFieldErrors({});
    setSubmitError('');
  };

  return (
    <div className="min-h-[calc(100vh-8rem)] flex items-center justify-center px-4 py-12">
      <div className="w-full max-w-md space-y-6">
        <div className="text-center space-y-2">
          <div className="flex justify-center">
            <NovaidLogo size={40} showWordmark={false} />
          </div>
          <h1 className="text-2xl font-semibold text-white tracking-tight">Sign in to NOVAID</h1>
          <p className="text-sm text-[#8B8B93]">
            Access your protected items, QR codes, and recovery requests.
          </p>
        </div>

        <Card className="p-6 space-y-5">
          <ErrorBanner title="Authentication Failed" message={submitError} />

          <form onSubmit={handleSubmit} className="space-y-4" noValidate aria-busy={loading}>
            <Input
              label="Email Address"
              name="email"
              type="email"
              autoComplete="email"
              icon={Mail}
              placeholder="you@domain.com"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              error={fieldErrors.email}
              required
            />

            <Input
              label="Password"
              name="password"
              type="password"
              autoComplete="current-password"
              icon={Lock}
              placeholder="Enter your password"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              error={fieldErrors.password}
              required
            />

            <Button type="submit" loading={loading} className="w-full gap-2">
              Sign In
              <ArrowRight className="h-4 w-4" />
            </Button>
          </form>

          {isMockMode() && (
            <div className="pt-4 border-t border-[#C0C0C0]/12 space-y-2.5">
              <p className="text-[11px] font-mono uppercase tracking-wider text-[#8B8B93]">
                Development Sample Accounts (Mock Mode)
              </p>
              <div className="grid grid-cols-2 gap-2">
                <Button
                  variant="secondary"
                  size="sm"
                  onClick={() => fillDemo('alex.mercer@novaid.io', 'User@1234')}
                >
                  Fill User Demo
                </Button>
                <Button
                  variant="secondary"
                  size="sm"
                  onClick={() => fillDemo('admin@novaid.io', 'Admin@1234')}
                >
                  Fill Admin Demo
                </Button>
              </div>
            </div>
          )}
        </Card>

        <p className="text-center text-xs text-[#8B8B93]">
          Don&apos;t have a NOVAID account?{' '}
          <Link to="/register" className="text-[#E5E7EB] hover:text-white font-medium">
            Create an account
          </Link>
        </p>
      </div>
    </div>
  );
}
