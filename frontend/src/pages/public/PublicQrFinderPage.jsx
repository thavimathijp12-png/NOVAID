import { useCallback, useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import {
  ShieldCheck,
  AlertTriangle,
  CheckCircle2,
  MapPin,
  User,
  MessageSquare,
  Send,
  Lock,
} from 'lucide-react';
import { Card } from '../../components/common/Card';
import { Input } from '../../components/common/Input';
import { Textarea } from '../../components/common/Textarea';
import { Button } from '../../components/common/Button';
import { ItemStatusBadge } from '../../components/common/Badge';
import { LoadingState } from '../../components/common/LoadingState';
import { ErrorBanner } from '../../components/common/ErrorBanner';
import { recoveryService } from '../../services/recoveryService';
import { validateRecoveryRequestForm } from '../../utils/validators';
import { extractApiError } from '../../api/axiosClient';
import { formatDateTime } from '../../utils/formatters';

export function PublicQrFinderPage() {
  const { publicToken } = useParams();

  const [item, setItem] = useState(null);
  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState('');

  const [form, setForm] = useState({
    finderName: '',
    finderContact: '',
    foundLocation: '',
    message: '',
  });
  const [fieldErrors, setFieldErrors] = useState({});
  const [submitting, setSubmitting] = useState(false);
  const [submitError, setSubmitError] = useState('');
  const [receipt, setReceipt] = useState(null);

  const loadItem = useCallback(async () => {
    setLoading(true);
    setLoadError('');
    setReceipt(null);
    setSubmitError('');
    setFieldErrors({});
    setForm({
      finderName: '',
      finderContact: '',
      foundLocation: '',
      message: '',
    });
    try {
      const data = await recoveryService.getPublicQrInfo(publicToken);
      setItem(data);
    } catch (err) {
      setLoadError(extractApiError(err, 'Unable to verify this NOVAID QR identifier.'));
    } finally {
      setLoading(false);
    }
  }, [publicToken]);

  useEffect(() => {
    loadItem();
  }, [loadItem]);

  const handleField = (field, value) => {
    setForm((prev) => ({ ...prev, [field]: value }));
    if (fieldErrors[field]) {
      setFieldErrors((prev) => ({ ...prev, [field]: undefined }));
    }
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setSubmitError('');
    const errors = validateRecoveryRequestForm(form);
    setFieldErrors(errors);
    if (Object.keys(errors).length > 0) return;

    setSubmitting(true);
    try {
      const result = await recoveryService.submitPublicRequest({
        publicToken,
        finderName: form.finderName.trim(),
        finderContact: form.finderContact.trim(),
        foundLocation: form.foundLocation.trim(),
        message: form.message.trim(),
      });
      setReceipt(result);
      window.dispatchEvent(new CustomEvent('novaid:notifications-updated'));
    } catch (err) {
      setSubmitError(extractApiError(err, 'Unable to submit recovery request.'));
    } finally {
      setSubmitting(false);
    }
  };

  if (loading) {
    return (
      <div className="max-w-4xl mx-auto px-4 py-12">
        <LoadingState message="Verifying NOVAID QR token..." rows={4} />
      </div>
    );
  }

  if (loadError) {
    return (
      <div className="max-w-xl mx-auto px-4 py-16 space-y-6">
        <ErrorBanner title="Invalid or Revoked QR Code" message={loadError} onRetry={loadItem} />
        <div className="text-center">
          <Link to="/" className="text-sm text-[#C0C0C0] hover:text-white">
            Return to NOVAID Home
          </Link>
        </div>
      </div>
    );
  }

  return (
    <div className="max-w-5xl mx-auto px-4 sm:px-6 lg:px-8 py-10 space-y-6">
      {/* Privacy Banner */}
      <div className="p-4 rounded-xl bg-[#10131B] border border-[#C0C0C0]/20 flex flex-col sm:flex-row sm:items-center justify-between gap-3">
        <div className="flex items-start gap-3">
          <ShieldCheck className="h-5 w-5 text-emerald-400 shrink-0 mt-0.5" />
          <div>
            <p className="text-sm font-medium text-white">
              NOVAID Verified Public Recovery Portal
            </p>
            <p className="text-xs text-[#8B8B93] mt-0.5">
              For owner security, personal phone numbers, email addresses, and home addresses are
              never exposed on this page.
            </p>
          </div>
        </div>
        <span className="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-md bg-[#0B0B0D] border border-[#C0C0C0]/15 text-[11px] font-mono text-[#C0C0C0] shrink-0">
          <Lock className="h-3 w-3" />
          {item.uniqueItemCode}
        </span>
      </div>

      {/* Lost Mode Alert */}
      {item.lostModeActive && (
        <div className="p-4 rounded-xl bg-rose-500/10 border border-rose-500/35 flex items-start gap-3">
          <AlertTriangle className="h-5 w-5 text-rose-300 shrink-0 mt-0.5" />
          <div className="space-y-1">
            <p className="text-sm font-semibold text-rose-200">
              Owner Marked This Item as Lost
            </p>
            <p className="text-xs text-rose-200/85 leading-relaxed">
              {item.lostMessage ||
                'The owner is actively looking for this belonging. Please submit a recovery request below to coordinate a safe return.'}
            </p>
          </div>
        </div>
      )}

      <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 items-start">
        {/* Safe Item Summary */}
        <Card className="lg:col-span-5 p-5 space-y-4">
          {item.imageUrl && (
            <div className="overflow-hidden rounded-lg border border-[#C0C0C0]/15 bg-[#0B0B0D]">
              <img
                src={item.imageUrl}
                alt={item.itemName}
                className="w-full h-44 object-cover"
              />
            </div>
          )}

          <div className="flex items-start justify-between gap-2">
            <div>
              <p className="text-xs text-[#8B8B93]">{item.category}</p>
              <h1 className="text-xl font-semibold text-white mt-0.5">{item.itemName}</h1>
            </div>
            <ItemStatusBadge status={item.status} />
          </div>

          <dl className="grid grid-cols-2 gap-3 pt-2 border-t border-[#C0C0C0]/10 text-xs">
            <div>
              <dt className="text-[#8B8B93]">Brand</dt>
              <dd className="text-[#E5E7EB] font-medium mt-0.5">{item.brand}</dd>
            </div>
            <div>
              <dt className="text-[#8B8B93]">Model</dt>
              <dd className="text-[#E5E7EB] font-medium mt-0.5">{item.model}</dd>
            </div>
            <div>
              <dt className="text-[#8B8B93]">Asset Code</dt>
              <dd className="text-[#E5E7EB] font-mono mt-0.5">{item.uniqueItemCode}</dd>
            </div>
            <div>
              <dt className="text-[#8B8B93]">Owner Identity</dt>
              <dd className="text-emerald-300 font-medium mt-0.5">{item.ownerAlias}</dd>
            </div>
          </dl>

          <div className="pt-3 border-t border-[#C0C0C0]/10">
            <p className="text-xs text-[#8B8B93] mb-1">Owner-Approved Description</p>
            <p className="text-xs text-[#E5E7EB] leading-relaxed">{item.description}</p>
          </div>
        </Card>

        {/* Recovery Request Submission */}
        <Card className="lg:col-span-7 p-6">
          {receipt ? (
            <div className="py-6 space-y-5">
              <div className="flex items-start gap-3">
                <div className="p-2.5 rounded-lg bg-emerald-500/10 border border-emerald-500/30 text-emerald-300">
                  <CheckCircle2 className="h-6 w-6" />
                </div>
                <div>
                  <h2 className="text-lg font-semibold text-white">
                    Recovery Request Sent Securely
                  </h2>
                  <p className="text-sm text-[#8B8B93] mt-1">
                    Thank you for helping return <strong className="text-white">{receipt.itemName}</strong>.
                    The verified owner has been notified inside NOVAID.
                  </p>
                </div>
              </div>

              <div className="p-4 rounded-xl bg-[#0B0B0D] border border-[#C0C0C0]/15 grid grid-cols-1 sm:grid-cols-3 gap-3 text-xs">
                <div>
                  <p className="text-[#8B8B93]">Request Reference</p>
                  <p className="text-white font-mono mt-0.5">#{receipt.requestId}</p>
                </div>
                <div>
                  <p className="text-[#8B8B93]">Status</p>
                  <p className="text-amber-300 font-medium mt-0.5">{receipt.status}</p>
                </div>
                <div>
                  <p className="text-[#8B8B93]">Submitted At</p>
                  <p className="text-white mt-0.5">{formatDateTime(receipt.submittedAt)}</p>
                </div>
              </div>

              <div className="flex flex-wrap gap-3">
                <Button
                  variant="secondary"
                  onClick={() => {
                    setReceipt(null);
                    setForm({
                      finderName: '',
                      finderContact: '',
                      foundLocation: '',
                      message: '',
                    });
                  }}
                >
                  Submit Another Report
                </Button>
                <Link
                  to="/"
                  className="inline-flex items-center px-4 py-2 text-sm text-[#C0C0C0] hover:text-white"
                >
                  Return to NOVAID
                </Link>
              </div>
            </div>
          ) : (
            <div className="space-y-5">
              <div>
                <h2 className="text-lg font-semibold text-white">Submit a Recovery Request</h2>
                <p className="text-xs text-[#8B8B93] mt-1">
                  Your report is delivered privately to the registered owner so they can arrange a
                  safe pickup or drop-off.
                </p>
              </div>

              <ErrorBanner title="Submission Error" message={submitError} />

              <form onSubmit={handleSubmit} className="space-y-4" noValidate>
                <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
                  <Input
                    label="Your Name or Alias"
                    name="finderName"
                    icon={User}
                    placeholder="e.g., Jordan R."
                    value={form.finderName}
                    onChange={(e) => handleField('finderName', e.target.value)}
                    error={fieldErrors.finderName}
                    required
                  />
                  <Input
                    label="Safe Contact Method"
                    name="finderContact"
                    icon={MessageSquare}
                    placeholder="Email, phone, or concierge desk"
                    value={form.finderContact}
                    onChange={(e) => handleField('finderContact', e.target.value)}
                    error={fieldErrors.finderContact}
                    required
                  />
                </div>

                <Input
                  label="Where Was It Found?"
                  name="foundLocation"
                  icon={MapPin}
                  placeholder="e.g., SFO Terminal 2 Gate B14 or Civic Center Front Desk"
                  value={form.foundLocation}
                  onChange={(e) => handleField('foundLocation', e.target.value)}
                  error={fieldErrors.foundLocation}
                  required
                />

                <Textarea
                  label="Recovery Message & Handoff Details"
                  name="message"
                  rows={4}
                  placeholder="Describe the condition or where the owner can safely retrieve the item..."
                  value={form.message}
                  onChange={(e) => handleField('message', e.target.value)}
                  error={fieldErrors.message}
                  required
                />

                <Button type="submit" loading={submitting} icon={Send} className="w-full sm:w-auto">
                  Send Recovery Request
                </Button>
              </form>
            </div>
          )}
        </Card>
      </div>
    </div>
  );
}
