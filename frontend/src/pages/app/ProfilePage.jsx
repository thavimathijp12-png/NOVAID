import { useState } from 'react';
import { User, Mail, Phone, MapPin, Shield, Save } from 'lucide-react';
import { PageHeader } from '../../components/common/PageHeader';
import { Card, CardHeader } from '../../components/common/Card';
import { Input } from '../../components/common/Input';
import { Button } from '../../components/common/Button';
import { Badge } from '../../components/common/Badge';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';
import { userService } from '../../services/userService';
import { extractApiError } from '../../api/axiosClient';
import { formatDate } from '../../utils/formatters';
import { ROLES } from '../../constants/domain';

export function ProfilePage() {
  const { user, updateSessionUser } = useAuth();
  const { showToast } = useToast();

  const [form, setForm] = useState({
    fullName: user?.fullName || '',
    phone: user?.phone || '',
    city: user?.city || '',
  });
  const [saving, setSaving] = useState(false);

  const handleSubmit = async (e) => {
    e.preventDefault();
    if (!form.fullName.trim()) {
      showToast({ type: 'error', title: 'Validation', message: 'Full name is required.' });
      return;
    }
    setSaving(true);
    try {
      const updated = await userService.updateProfile(user.id, form);
      updateSessionUser(updated);
      showToast({
        type: 'success',
        title: 'Profile Saved',
        message: 'Your account profile has been updated.',
      });
    } catch (err) {
      showToast({
        type: 'error',
        title: 'Save Failed',
        message: extractApiError(err, 'Could not update profile.'),
      });
    } finally {
      setSaving(false);
    }
  };

  return (
    <div className="max-w-3xl">
      <PageHeader
        title="User Profile"
        description="Manage your private identity details. These are never shown on public QR recovery pages."
      />

      <div className="space-y-6">
        <Card className="p-6 flex flex-wrap items-center justify-between gap-4">
          <div className="flex items-center gap-4">
            <div className="h-14 w-14 rounded-xl bg-[#0B0B0D] border border-[#C0C0C0]/25 flex items-center justify-center text-lg font-semibold text-white">
              {(user?.fullName || 'N')
                .trim()
                .split(/\s+/)
                .map((n) => n[0])
                .join('')
                .slice(0, 2)
                .toUpperCase()}
            </div>
            <div>
              <h2 className="text-base font-semibold text-white">{user?.fullName}</h2>
              <p className="text-xs text-[#8B8B93]">{user?.email}</p>
              <p className="text-[11px] text-[#8B8B93] mt-1">
                Member since {formatDate(user?.createdAt)}
              </p>
            </div>
          </div>
          <Badge variant={user?.role === ROLES.ADMIN ? 'silver' : 'success'}>
            <Shield className="h-3 w-3" />
            {user?.role === ROLES.ADMIN ? 'Administrator' : 'Verified Member'}
          </Badge>
        </Card>

        <Card className="p-6">
          <CardHeader
            title="Private Contact Details"
            subtitle="Used solely for account security and private recovery notifications"
          />
          <form onSubmit={handleSubmit} className="space-y-4">
            <Input
              label="Full Name"
              icon={User}
              value={form.fullName}
              onChange={(e) => setForm((p) => ({ ...p, fullName: e.target.value }))}
              required
            />
            <Input
              label="Email Address"
              icon={Mail}
              value={user?.email || ''}
              disabled
              hint="Primary account email identifier."
            />
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
              <Input
                label="Phone Number"
                icon={Phone}
                placeholder="+1 (555) 000-0000"
                value={form.phone}
                onChange={(e) => setForm((p) => ({ ...p, phone: e.target.value }))}
              />
              <Input
                label="City / Region"
                icon={MapPin}
                placeholder="San Francisco, CA"
                value={form.city}
                onChange={(e) => setForm((p) => ({ ...p, city: e.target.value }))}
              />
            </div>

            <div className="pt-2 flex justify-end">
              <Button type="submit" loading={saving} icon={Save}>
                Save Profile
              </Button>
            </div>
          </form>
        </Card>
      </div>
    </div>
  );
}
