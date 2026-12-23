import { useCallback, useEffect, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import {
  ShieldCheck,
  AlertTriangle,
  CheckCircle2,
  MapPin,
  User,
  MessageSquare,
  Send,
  Lock,
  Search,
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

const DEMO_SAMPLE_ITEM = {
  publicToken: 'demo_preview',
  uniqueItemCode: 'NVD-LP-849201',
  itemName: 'MacBook Pro 14" M3',
  category: 'Laptops',
  brand: 'Apple',
  model: 'Space Black 2024',
  description:
    'Workstation laptop inside dark charcoal protective sleeve. Asset tag affixed inside lid.',
  imageUrl: null,
  status: 'LOST',
  lostModeActive: true,
  lostAt: '2026-12-20T14:30:00Z',
  lostMessage:
    'Sample Lost Mode note: Left near Terminal 2 Gate B14. Please hand in to airport concierge or submit this demo form.',
  ownerAlias: 'Verified NOVAID Owner',
};

export function PublicQrFinderPage({ demoMode = false }) {
  const { publicToken } = useParams();
  const navigate = useNavigate();

  const [item, setItem] = useState(demoMode ? DEMO_SAMPLE_ITEM : null);
  const [loading, setLoading] = useState(!demoMode);
  const [loadError, setLoadError] = useState('');
  const [lookupToken, setLookupToken] = useState('');

  const [form, setForm] = useState({
    finderName: '',
    finderEmail: '',
    finderPhone: '',
    foundLocation: '',
    message: '',
  });
  const [fieldErrors, setFieldErrors] = useState({});
  const [submitting, setSubmitting] = useState(false);
  const [submitError, setSubmitError] = useState('');
  const [receipt, setReceipt] = useState(null);

  const loadItem = useCallback(async () => {
    setReceipt(null);
    setSubmitError('');
    setFieldErrors({});
    setForm({
      finderName: '',
      finderEmail: '',
      finderPhone: '',
      foundLocation: '',
      message: '',
    });

    if (demoMode) {
      setItem(DEMO_SAMPLE_ITEM);
      setLoadError('');
      setLoading(false);
      return;
    }

    setLoading(true);
    setLoadError('');
    try {
      const data = await recoveryService.getPublicQrInfo(publicToken);
      setItem(data);
    } catch (err) {
      setLoadError(extractApiError(err, 'Unable to verify this NOVAID QR identifier.'));
    } finally {
      setLoading(false);
    }
  }, [publicToken, demoMode]);

  useEffect(() => {
    loadItem();
  }, [loadItem]);

  const handleField = (field, value) => {
    setForm((prev) => ({ ...prev, [field]: value }));
    if (fieldErrors[field]) {
      setFieldErrors((prev) => ({ ...prev, [field]: undefined }));
    }
  };

  const handleTokenLookup = (e) => {
    e.preventDefault();
    const raw = lookupToken.trim();
    if (!raw) return;
    const tokenPart = raw.includes('/recover/')
      ? raw.split('/recover/').pop().split(/[?#]/)[0]
      : raw.includes('/find/')
        ? raw.split('/find/').pop().split(/[?#]/)[0]
        : raw;
    if (tokenPart) {
      navigate(`/recover/${encodeURIComponent(tokenPart)}`);
    }
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setSubmitError('');
    const errors = validateRecoveryRequestForm(form);
    setFieldErrors(errors);
    if (Object.keys(errors).length > 0) return;

    if (demoMode) {
      setReceipt({
        requestId: 'DEMO-PREVIEW',
        itemName: DEMO_SAMPLE_ITEM.itemName,
        status: 'PENDING',
        submittedAt: new Date().toISOString(),
        isDemo: true,
      });
      return;
    }

    setSubmitting(true);
    try {
      const result = await recoveryService.submitPublicRequest({
        publicToken,
        finderName: form.finderName.trim(),
        finderEmail: form.finderEmail.trim(),
        finderPhone: form.finderPhone.trim() || undefined,
        foundLocation: form.foundLocation.trim() || undefined,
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
      {demoMode && (
        <div className="p-4 rounded-xl bg-[#10131B] border border-amber-500/30 flex flex-col lg:flex-row lg:items-center justify-between gap-4">
          <div className="space-y-1">
            <p className="text-xs font-mono uppercase tracking-wider text-amber-300">
              Interactive Public QR Demo Preview
            </p>
            <p className="text-xs text-[#8B8B93]">
              Previewing sample asset <span className="font-mono text-[#E5E7EB]">NVD-LP-849201</span>{' '}
              without querying or writing to the database. Enter a registered QR token below to
              open a live item.
            </p>
          </div>
          <form
            onSubmit={handleTokenLookup}
            role="search"
            aria-label="Verify QR Token"
            className="flex items-center gap-2 shrink-0"
          >
            <input
              type="text"
              value={lookupToken}
              onChange={(e) => setLookupToken(e.target.value)}
              placeholder="Paste live nvq_... token"
              aria-label="Lookup live QR token"
              className="px-3 py-1.5 rounded-lg bg-[#0B0B0D] border border-[#C0C0C0]/20 text-xs text-white placeholder-[#8B8B93] focus:outline-none focus:border-[#C0C0C0]/50 w-52"
            />
            <Button type="submit" variant="secondary" size="sm" icon={Search}>
              Open Live QR
            </Button>
          </form>
        </div>
      )}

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
            {item.lostAt && (
              <p className="text-[11px] text-rose-300/75">
                Reported lost: {formatDateTime(item.lostAt)}
              </p>
            )}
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
                    {receipt.isDemo
                      ? 'Demo Recovery Form Verified'
                      : 'Recovery Request Sent Securely'}
                  </h2>
                  <p className="text-sm text-[#8B8B93] mt-1">
                    {receipt.isDemo ? (
                      <>
                        Sample submission previewed for{' '}
                        <strong className="text-white">{receipt.itemName}</strong>. Register an item
                        or open a live <span className="font-mono">nvq_</span> QR link to submit
                        real recovery alerts.
                      </>
                    ) : (
                      <>
                        Thank you for helping return{' '}
                        <strong className="text-white">{receipt.itemName}</strong>. The verified
                        owner has been notified inside NOVAID.
                      </>
                    )}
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
                      finderEmail: '',
                      finderPhone: '',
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
                    label="Contact Email"
                    name="finderEmail"
                    type="email"
                    icon={MessageSquare}
                    placeholder="finder@example.com"
                    value={form.finderEmail}
                    onChange={(e) => handleField('finderEmail', e.target.value)}
                    error={fieldErrors.finderEmail}
                    required
                  />
                </div>

                <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
                  <Input
                    label="Phone / Desk Note (Optional)"
                    name="finderPhone"
                    placeholder="e.g., +1 415 555 0188"
                    value={form.finderPhone}
                    onChange={(e) => handleField('finderPhone', e.target.value)}
                    error={fieldErrors.finderPhone}
                  />
                  <Input
                    label="Where Was It Found? (Optional)"
                    name="foundLocation"
                    icon={MapPin}
                    placeholder="e.g., SFO Terminal 2 Gate B14"
                    value={form.foundLocation}
                    onChange={(e) => handleField('foundLocation', e.target.value)}
                    error={fieldErrors.foundLocation}
                  />
                </div>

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
