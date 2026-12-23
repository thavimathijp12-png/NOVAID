import { useCallback, useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import {
  ArrowLeft,
  Copy,
  Download,
  ExternalLink,
  Printer,
  RefreshCw,
  ShieldCheck,
} from 'lucide-react';
import { PageHeader } from '../../components/common/PageHeader';
import { Card } from '../../components/common/Card';
import { Button } from '../../components/common/Button';
import { ItemStatusBadge } from '../../components/common/Badge';
import { QrCodePreview } from '../../components/common/QrCodePreview';
import { LoadingState } from '../../components/common/LoadingState';
import { ErrorBanner } from '../../components/common/ErrorBanner';
import { ConfirmDialog } from '../../components/common/ConfirmDialog';
import { NovaidLogo } from '../../components/brand/NovaidLogo';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';
import { itemService } from '../../services/itemService';
import { extractApiError } from '../../api/axiosClient';
import { getPublicRecoveryUrl } from '../../utils/formatters';
import { isMockMode } from '../../config/env';

export function QrCodeDetailsPage() {
  const { id } = useParams();
  const { user } = useAuth();
  const { showToast } = useToast();

  const [qrData, setQrData] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [confirmRegen, setConfirmRegen] = useState(false);
  const [regenerating, setRegenerating] = useState(false);

  const loadQr = useCallback(async () => {
    if (!user?.id) return;
    setLoading(true);
    setError('');
    try {
      const data = await itemService.getQrDetails(user.id, id);
      setQrData(data);
    } catch (err) {
      setError(extractApiError(err, 'Unable to load QR code details.'));
    } finally {
      setLoading(false);
    }
  }, [user?.id, id]);

  useEffect(() => {
    loadQr();
  }, [loadQr]);

  if (loading) return <LoadingState message="Loading QR identity..." rows={3} />;
  if (error) return <ErrorBanner message={error} onRetry={loadQr} />;

  const recoveryUrl = qrData.recoveryUrl || getPublicRecoveryUrl(qrData.publicToken);
  const svgElementId = `novaid-qr-${qrData.itemId}`;

  const handleCopyUrl = async () => {
    try {
      await navigator.clipboard.writeText(recoveryUrl);
      showToast({
        type: 'success',
        title: 'Link Copied',
        message: 'Public recovery URL copied to clipboard.',
      });
    } catch {
      showToast({
        type: 'error',
        title: 'Copy Failed',
        message: 'Copy the URL manually from the text box.',
      });
    }
  };

  const handleDownloadQr = async () => {
    if (!isMockMode()) {
      try {
        const blob = await itemService.downloadQrImage(qrData.itemId, 320);
        const url = URL.createObjectURL(blob);
        const link = document.createElement('a');
        link.href = url;
        link.download = `${qrData.uniqueItemCode}-qr.png`;
        link.click();
        URL.revokeObjectURL(url);
        showToast({
          type: 'success',
          title: 'QR Downloaded',
          message: `Saved ${qrData.uniqueItemCode}-qr.png`,
        });
      } catch (err) {
        showToast({
          type: 'error',
          title: 'Download Failed',
          message: extractApiError(err, 'Could not download QR image.'),
        });
      }
      return;
    }

    if (qrData.qrImageUrl) {
      const link = document.createElement('a');
      link.href = qrData.qrImageUrl;
      link.download = `${qrData.uniqueItemCode}-qr.png`;
      link.click();
      showToast({
        type: 'success',
        title: 'QR Downloaded',
        message: `Saved ${qrData.uniqueItemCode}-qr.png`,
      });
      return;
    }

    const svgEl = document.getElementById(svgElementId);
    if (!svgEl) return;
    const serializer = new XMLSerializer();
    const svgStr = serializer.serializeToString(svgEl);
    const blob = new Blob([svgStr], { type: 'image/svg+xml;charset=utf-8' });
    const url = URL.createObjectURL(blob);
    const link = document.createElement('a');
    link.href = url;
    link.download = `${qrData.uniqueItemCode}-qr.svg`;
    link.click();
    URL.revokeObjectURL(url);
    showToast({
      type: 'success',
      title: 'QR Downloaded',
      message: `Saved ${qrData.uniqueItemCode}-qr.svg`,
    });
  };

  const handleRegenerate = async () => {
    setRegenerating(true);
    try {
      const updated = await itemService.regenerateQrToken(user.id, qrData.itemId);
      setQrData((prev) => ({ ...prev, ...updated }));
      setConfirmRegen(false);
      showToast({
        type: 'success',
        title: 'QR Token Rotated',
        message: 'Previous QR stickers are now invalid. Download and print the updated QR.',
      });
    } catch (err) {
      showToast({
        type: 'error',
        title: 'Rotation Failed',
        message: extractApiError(err, 'Could not regenerate QR token.'),
      });
    } finally {
      setRegenerating(false);
    }
  };

  return (
    <div className="max-w-4xl">
      <PageHeader
        breadcrumb={
          <Link to={`/items/${qrData.itemId}`} className="inline-flex items-center gap-1 hover:text-white no-print">
            <ArrowLeft className="h-3.5 w-3.5" />
            Back to {qrData.itemName}
          </Link>
        }
        title="QR Code Details & Printable Tag"
        description="Attach this privacy-safe NOVAID tag to your belonging or print a wallet insert card."
        actions={
          <div className="flex flex-wrap gap-2 no-print">
            <Button variant="secondary" icon={Printer} onClick={() => window.print()}>
              Print Tag
            </Button>
            <Button icon={Download} onClick={handleDownloadQr}>
              Download QR
            </Button>
          </div>
        }
      />

      <div className="grid grid-cols-1 md:grid-cols-12 gap-6 items-start">
        {/* Printable Card */}
        <Card className="md:col-span-6 p-6 flex flex-col items-center text-center space-y-5 print-card">
          <div className="w-full flex items-center justify-between border-b border-[#C0C0C0]/15 pb-3">
            <NovaidLogo size={26} />
            <ItemStatusBadge status={qrData.status} />
          </div>

          <QrCodePreview
            value={recoveryUrl}
            qrImageUrl={qrData.qrImageUrl}
            size={210}
            svgId={svgElementId}
          />

          <div className="space-y-1">
            <p className="text-base font-semibold text-white">{qrData.itemName}</p>
            <p className="text-xs font-mono text-[#C0C0C0]">{qrData.uniqueItemCode}</p>
            <p className="text-xs text-[#8B8B93] pt-1 max-w-xs">
              Scan to return this belonging safely via NOVAID. Personal owner details remain
              protected.
            </p>
          </div>
        </Card>

        {/* Actions & Security Info */}
        <div className="md:col-span-6 space-y-5 no-print">
          <Card className="p-5 space-y-4">
            <h3 className="text-sm font-semibold text-white">Public Recovery Endpoint</h3>
            <p className="text-xs text-[#8B8B93] leading-relaxed">
              This URL embeds a random, non-guessable token. Anyone who scans the QR opens the
              privacy-safe recovery portal directly.
            </p>

            <div
              aria-label="Public recovery URL"
              className="p-3 rounded-lg bg-[#0B0B0D] border border-[#C0C0C0]/15 font-mono text-xs text-[#E5E7EB] break-all"
            >
              {recoveryUrl}
            </div>

            <div className="flex flex-wrap gap-2.5">
              <Button variant="secondary" size="sm" icon={Copy} onClick={handleCopyUrl}>
                Copy Recovery Link
              </Button>
              <Link
                to={`/recover/${qrData.publicToken}`}
                className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-md text-xs font-medium bg-[#10131B] text-[#E5E7EB] border border-[#C0C0C0]/20 hover:border-[#C0C0C0]/40"
              >
                <ExternalLink className="h-3.5 w-3.5" />
                Open Finder Page
              </Link>
            </div>
          </Card>

          <Card className="p-5 space-y-3">
            <div className="flex items-start gap-2.5">
              <ShieldCheck className="h-4 w-4 text-emerald-400 shrink-0 mt-0.5" />
              <div className="text-xs">
                <p className="font-medium text-white">Rotate QR Token</p>
                <p className="text-[#8B8B93] mt-1 leading-relaxed">
                  If a printed tag was exposed or damaged, rotate the public token to invalidate old
                  QR scans immediately.
                </p>
              </div>
            </div>
            <Button
              variant="outline"
              size="sm"
              icon={RefreshCw}
              onClick={() => setConfirmRegen(true)}
            >
              Regenerate QR Token
            </Button>
          </Card>
        </div>
      </div>

      <ConfirmDialog
        isOpen={confirmRegen}
        onClose={() => setConfirmRegen(false)}
        onConfirm={handleRegenerate}
        title="Regenerate QR Token"
        message="Rotating the QR token immediately invalidates any previously printed QR tags for this item. Continue?"
        confirmLabel="Rotate Token"
        variant="primary"
        loading={regenerating}
      />
    </div>
  );
}
