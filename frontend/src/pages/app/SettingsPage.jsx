import { useState } from 'react';
import { KeyRound, ShieldCheck, RotateCcw } from 'lucide-react';
import { PageHeader } from '../../components/common/PageHeader';
import { Card, CardHeader } from '../../components/common/Card';
import { Input } from '../../components/common/Input';
import { Button } from '../../components/common/Button';
import { ErrorBanner } from '../../components/common/ErrorBanner';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';
import { userService } from '../../services/userService';
import { validatePassword } from '../../utils/validators';
import { extractApiError } from '../../api/axiosClient';
import { isMockMode } from '../../config/env';
import { getMockStore } from '../../services/dataMode';

const PREFS_KEY_PREFIX = 'novaid_ui_prefs_';

function loadSavedPrefs(user) {
  if (!isMockMode() && user?.id) {
    try {
      const raw = localStorage.getItem(`${PREFS_KEY_PREFIX}${user.id}`);
      if (raw) return JSON.parse(raw);
    } catch {
      // ignore invalid JSON
    }
  }
  return {
    emailNotifications: user?.emailNotifications !== false,
    recoveryAlerts: user?.recoveryAlerts !== false,
    privacyMaskContact: user?.privacyMaskContact !== false,
  };
}

export function SettingsPage() {
  const { user, updateSessionUser, logout } = useAuth();
  const { showToast } = useToast();

  const [prefs, setPrefs] = useState(() => loadSavedPrefs(user));
  const [savingPrefs, setSavingPrefs] = useState(false);

  const [passwords, setPasswords] = useState({
    currentPassword: '',
    newPassword: '',
    confirmPassword: '',
  });
  const [pwdError, setPwdError] = useState('');
  const [savingPwd, setSavingPwd] = useState(false);

  const handleSavePrefs = async () => {
    setSavingPrefs(true);
    try {
      if (isMockMode()) {
        const updated = await userService.updateProfile(user.id, {
          fullName: user.fullName,
          phone: user.phone,
          city: user.city,
          ...prefs,
        });
        updateSessionUser(updated);
      } else if (user?.id) {
        localStorage.setItem(`${PREFS_KEY_PREFIX}${user.id}`, JSON.stringify(prefs));
      }
      showToast({
        type: 'success',
        title: 'Preferences Saved',
        message: 'Security and notification preferences updated.',
      });
    } catch (err) {
      showToast({
        type: 'error',
        title: 'Update Failed',
        message: extractApiError(err, 'Unable to save preferences.'),
      });
    } finally {
      setSavingPrefs(false);
    }
  };

  const handlePasswordSubmit = async (e) => {
    e.preventDefault();
    setPwdError('');
    if (!passwords.currentPassword) {
      setPwdError('Current password is required.');
      return;
    }
    const validation = validatePassword(passwords.newPassword);
    if (validation) {
      setPwdError(validation);
      return;
    }
    if (passwords.newPassword !== passwords.confirmPassword) {
      setPwdError('New passwords do not match.');
      return;
    }

    setSavingPwd(true);
    try {
      await userService.changePassword(
        user.id,
        passwords.currentPassword,
        passwords.newPassword
      );
      setPasswords({ currentPassword: '', newPassword: '', confirmPassword: '' });
      showToast({
        type: 'success',
        title: 'Password Updated',
        message: 'Your account password was changed successfully.',
      });
    } catch (err) {
      setPwdError(extractApiError(err, 'Unable to update password.'));
    } finally {
      setSavingPwd(false);
    }
  };

  const handleResetDemoData = async () => {
    const store = await getMockStore();
    store.reset();
    logout();
    showToast({
      type: 'info',
      title: 'Mock Store Reset',
      message: 'Sample data restored to initial state. Please sign in again.',
    });
  };

  return (
    <div className="max-w-3xl space-y-6">
      <PageHeader
        title="Settings"
        description="Configure privacy controls, recovery alert preferences, and account security."
      />

      <Card className="p-6 space-y-4">
        <CardHeader
          title="Privacy & Notification Preferences"
          subtitle="Control how NOVAID alerts you and protects your public QR pages"
        />

        <div className="space-y-3">
          {[
            {
              key: 'privacyMaskContact',
              title: 'Strict Public Contact Masking',
              desc: 'Always hide personal email, phone number, and city on public QR finder pages.',
            },
            {
              key: 'recoveryAlerts',
              title: 'Instant Recovery Request Alerts',
              desc: 'Generate high-priority in-app notifications when a finder scans and reports an item.',
            },
            {
              key: 'emailNotifications',
              title: 'Security & Lost Mode Email Summaries',
              desc: 'Receive confirmation notices when Lost Mode or recovery statuses change.',
            },
          ].map((opt) => (
            <label
              key={opt.key}
              className="flex items-start gap-3 p-3.5 rounded-xl bg-[#0B0B0D] border border-[#C0C0C0]/12 cursor-pointer"
            >
              <input
                type="checkbox"
                checked={prefs[opt.key]}
                onChange={(e) => setPrefs((p) => ({ ...p, [opt.key]: e.target.checked }))}
                className="mt-1 accent-[#E5E7EB]"
              />
              <div className="text-xs">
                <p className="font-medium text-white">{opt.title}</p>
                <p className="text-[#8B8B93] mt-0.5">{opt.desc}</p>
              </div>
            </label>
          ))}
        </div>

        <div className="flex justify-end pt-2">
          <Button onClick={handleSavePrefs} loading={savingPrefs} icon={ShieldCheck}>
            Save Preferences
          </Button>
        </div>
      </Card>

      <Card className="p-6 space-y-4">
        <CardHeader
          title="Change Password"
          subtitle="Use at least 8 characters with uppercase, lowercase, and numbers"
        />
        <ErrorBanner title="Password Error" message={pwdError} />

        <form onSubmit={handlePasswordSubmit} className="space-y-4">
          <Input
            label="Current Password"
            type="password"
            autoComplete="current-password"
            icon={KeyRound}
            value={passwords.currentPassword}
            onChange={(e) => setPasswords((p) => ({ ...p, currentPassword: e.target.value }))}
          />
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <Input
              label="New Password"
              type="password"
              autoComplete="new-password"
              value={passwords.newPassword}
              onChange={(e) => setPasswords((p) => ({ ...p, newPassword: e.target.value }))}
            />
            <Input
              label="Confirm New Password"
              type="password"
              autoComplete="new-password"
              value={passwords.confirmPassword}
              onChange={(e) => setPasswords((p) => ({ ...p, confirmPassword: e.target.value }))}
            />
          </div>
          <div className="flex justify-end">
            <Button type="submit" variant="secondary" loading={savingPwd}>
              Update Password
            </Button>
          </div>
        </form>
      </Card>

      {isMockMode() && (
        <Card className="p-6 flex flex-col sm:flex-row sm:items-center justify-between gap-4 border-amber-500/25">
          <div>
            <h3 className="text-sm font-semibold text-white">Development Mock Data Controls</h3>
            <p className="text-xs text-[#8B8B93] mt-1">
              Restore the local mock dataset to its original seeded items, requests, and users.
            </p>
          </div>
          <Button variant="outline" size="sm" icon={RotateCcw} onClick={handleResetDemoData}>
            Reset Sample Data
          </Button>
        </Card>
      )}
    </div>
  );
}
