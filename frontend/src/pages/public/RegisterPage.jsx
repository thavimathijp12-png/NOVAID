import { useState } from 'react';
import { Link, Navigate, useNavigate } from 'react-router-dom';
import { Lock, Mail, User, Phone, MapPin, ArrowRight } from 'lucide-react';
import { Card } from '../../components/common/Card';
import { Input } from '../../components/common/Input';
import { Button } from '../../components/common/Button';
import { ErrorBanner } from '../../components/common/ErrorBanner';
import { NovaidLogo } from '../../components/brand/NovaidLogo';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';
import { isValidEmail, validatePassword } from '../../utils/validators';
import { extractApiError } from '../../api/axiosClient';
import { ROLES } from '../../constants/domain';

export function RegisterPage() {
  const [form, setForm] = useState({
    fullName: '',
    email: '',
    phone: '',
    city: '',
    password: '',
    confirmPassword: '',
  });
  const [errors, setErrors] = useState({});
  const [submitError, setSubmitError] = useState('');
  const [loading, setLoading] = useState(false);

  const { register, isAuthenticated, user } = useAuth();
  const { showToast } = useToast();
  const navigate = useNavigate();

  if (isAuthenticated && !loading) {
    return <Navigate to={user?.role === ROLES.ADMIN ? '/admin' : '/dashboard'} replace />;
  }

  const updateField = (field, value) => {
    setForm((prev) => ({ ...prev, [field]: value }));
    if (errors[field]) {
      setErrors((prev) => ({ ...prev, [field]: undefined }));
    }
  };

  const validate = () => {
    const next = {};
    if (!form.fullName.trim() || form.fullName.trim().length < 2) {
      next.fullName = 'Full name must be at least 2 characters.';
    }
    if (!isValidEmail(form.email)) {
      next.email = 'Enter a valid email address.';
    }
    const pwdErr = validatePassword(form.password);
    if (pwdErr) next.password = pwdErr;
    if (form.confirmPassword !== form.password) {
      next.confirmPassword = 'Passwords do not match.';
    }
    setErrors(next);
    return Object.keys(next).length === 0;
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setSubmitError('');
    if (!validate()) return;

    setLoading(true);
    try {
      await register({
        fullName: form.fullName.trim(),
        email: form.email.trim(),
        phone: form.phone.trim(),
        city: form.city.trim(),
        password: form.password,
      });
      showToast({
        type: 'success',
        title: 'Account Created',
        message: 'Welcome to NOVAID. Your digital vault is ready.',
      });
      navigate('/dashboard', { replace: true });
    } catch (err) {
      setSubmitError(extractApiError(err, 'Registration failed. Please check your details.'));
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="min-h-[calc(100vh-8rem)] flex items-center justify-center px-4 py-12">
      <div className="w-full max-w-lg space-y-6">
        <div className="text-center space-y-2">
          <div className="flex justify-center">
            <NovaidLogo size={40} showWordmark={false} />
          </div>
          <h1 className="text-2xl font-semibold text-white tracking-tight">Create Your NOVAID</h1>
          <p className="text-sm text-[#8B8B93]">
            Register belongings, generate unique QR codes, and manage recoveries securely.
          </p>
        </div>

        <Card className="p-6 space-y-5">
          <ErrorBanner title="Registration Error" message={submitError} />

          <form onSubmit={handleSubmit} className="space-y-4" noValidate aria-busy={loading}>
            <Input
              label="Full Name"
              name="fullName"
              autoComplete="name"
              icon={User}
              placeholder="e.g., Alex Mercer"
              value={form.fullName}
              onChange={(e) => updateField('fullName', e.target.value)}
              error={errors.fullName}
              required
            />

            <Input
              label="Email Address"
              name="email"
              type="email"
              autoComplete="email"
              icon={Mail}
              placeholder="you@domain.com"
              value={form.email}
              onChange={(e) => updateField('email', e.target.value)}
              error={errors.email}
              hint="Never displayed on public QR recovery pages."
              required
            />

            <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
              <Input
                label="Phone (Optional)"
                name="phone"
                autoComplete="tel"
                icon={Phone}
                placeholder="+1 (555) 000-0000"
                value={form.phone}
                onChange={(e) => updateField('phone', e.target.value)}
              />
              <Input
                label="City (Optional)"
                name="city"
                autoComplete="address-level2"
                icon={MapPin}
                placeholder="San Francisco, CA"
                value={form.city}
                onChange={(e) => updateField('city', e.target.value)}
              />
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
              <Input
                label="Password"
                name="password"
                type="password"
                autoComplete="new-password"
                icon={Lock}
                placeholder="Min. 8 chars, Aa1"
                value={form.password}
                onChange={(e) => updateField('password', e.target.value)}
                error={errors.password}
                required
              />
              <Input
                label="Confirm Password"
                name="confirmPassword"
                type="password"
                autoComplete="new-password"
                icon={Lock}
                placeholder="Re-enter password"
                value={form.confirmPassword}
                onChange={(e) => updateField('confirmPassword', e.target.value)}
                error={errors.confirmPassword}
                required
              />
            </div>

            <Button type="submit" loading={loading} className="w-full gap-2">
              Create NOVAID Account
              <ArrowRight className="h-4 w-4" />
            </Button>
          </form>
        </Card>

        <p className="text-center text-xs text-[#8B8B93]">
          Already registered?{' '}
          <Link to="/login" className="text-[#E5E7EB] hover:text-white font-medium">
            Sign in instead
          </Link>
        </p>
      </div>
    </div>
  );
}
