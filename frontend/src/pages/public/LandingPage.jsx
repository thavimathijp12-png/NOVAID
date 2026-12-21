import { Link, useNavigate } from 'react-router-dom';
import {
  ShieldCheck,
  QrCode,
  EyeOff,
  BellRing,
  ArrowRight,
  Lock,
  CheckCircle2,
  ScanLine,
} from 'lucide-react';
import { Button } from '../../components/common/Button';
import { Card } from '../../components/common/Card';
import { QrCodePreview } from '../../components/common/QrCodePreview';
import { NovaidLogo } from '../../components/brand/NovaidLogo';

export function LandingPage() {
  const navigate = useNavigate();

  const pillars = [
    {
      icon: QrCode,
      title: 'Non-Guessable QR Identities',
      description:
        'Every registered belonging receives a cryptographically random public recovery token and downloadable QR tag.',
    },
    {
      icon: EyeOff,
      title: 'Zero Private Data Exposure',
      description:
        'Finders see only owner-approved item metadata. Phone numbers, emails, and home addresses stay completely hidden.',
    },
    {
      icon: BellRing,
      title: 'Lost Mode & Instant Alerts',
      description:
        'Activate Lost Mode in one click to display safe recovery instructions and receive structured handoff requests.',
    },
  ];

  const steps = [
    {
      num: '01',
      title: 'Register Your Belonging',
      detail: 'Add device, wallet, or document metadata and receive a unique NOVAID asset code.',
    },
    {
      num: '02',
      title: 'Attach Your NOVAID QR',
      detail: 'Download or print the unique QR card to keep inside your laptop sleeve, bag, or folio.',
    },
    {
      num: '03',
      title: 'Privacy-Safe Recovery',
      detail: 'If lost, any finder scans the QR code and submits a verified recovery request without seeing your contact info.',
    },
  ];

  return (
    <div>
      {/* Hero Section */}
      <section className="relative border-b border-[#C0C0C0]/10">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-16 sm:py-24">
          <div className="grid grid-cols-1 lg:grid-cols-12 gap-12 items-center">
            <div className="lg:col-span-7 space-y-6">
              <div className="inline-flex items-center gap-2 px-3 py-1 rounded-full bg-[#10131B] border border-[#C0C0C0]/20 text-xs text-[#C0C0C0]">
                <ShieldCheck className="h-3.5 w-3.5 text-emerald-400" />
                <span>Smart Digital Identity &amp; Recovery Platform</span>
              </div>

              <h1 className="text-3xl sm:text-5xl font-semibold tracking-tight text-white leading-[1.12]">
                Your Identity.{' '}
                <span className="text-[#C0C0C0]">Your Security.</span>{' '}
                Your Control.
              </h1>

              <p className="text-base sm:text-lg text-[#8B8B93] max-w-2xl leading-relaxed">
                NOVAID protects your essential devices, wallets, and official documents with
                privacy-preserving QR digital identities. Enable Lost Mode, coordinate safe
                recoveries, and never expose personal contact information to strangers.
              </p>

              <div className="flex flex-wrap items-center gap-3 pt-2">
                <Button size="lg" onClick={() => navigate('/register')} className="gap-2">
                  Create Secure Account
                  <ArrowRight className="h-4 w-4" />
                </Button>
                <Button
                  variant="secondary"
                  size="lg"
                  icon={ScanLine}
                  onClick={() => navigate('/recover/nvq_8f4a9c2e71b04d3a92e1')}
                >
                  Try Public QR Finder
                </Button>
              </div>

              <div className="pt-4 flex flex-wrap items-center gap-x-6 gap-y-2 text-xs text-[#8B8B93]">
                <span className="inline-flex items-center gap-1.5">
                  <CheckCircle2 className="h-3.5 w-3.5 text-[#C0C0C0]" />
                  No personal phone or email exposed
                </span>
                <span className="inline-flex items-center gap-1.5">
                  <CheckCircle2 className="h-3.5 w-3.5 text-[#C0C0C0]" />
                  Owner-controlled Lost Mode
                </span>
                <span className="inline-flex items-center gap-1.5">
                  <CheckCircle2 className="h-3.5 w-3.5 text-[#C0C0C0]" />
                  Audit-tracked recovery workflow
                </span>
              </div>
            </div>

            {/* Enterprise QR Preview Card */}
            <div className="lg:col-span-5">
              <Card className="p-6 border-[#C0C0C0]/20">
                <div className="flex items-center justify-between pb-4 border-b border-[#C0C0C0]/12">
                  <NovaidLogo size={26} />
                  <span className="px-2.5 py-0.5 rounded-full text-[11px] font-medium bg-rose-500/15 text-rose-300 border border-rose-500/30">
                    Lost Mode Demo
                  </span>
                </div>

                <div className="py-6 flex flex-col sm:flex-row items-center gap-6">
                  <QrCodePreview value="nvq_8f4a9c2e71b04d3a92e1" size={140} />
                  <div className="space-y-2 text-center sm:text-left">
                    <p className="text-[11px] font-mono uppercase tracking-wider text-[#8B8B93]">
                      Asset ID: NVD-LP-849201
                    </p>
                    <h3 className="text-base font-semibold text-white">MacBook Pro 14&quot; M3</h3>
                    <p className="text-xs text-[#8B8B93] leading-relaxed">
                      Scan or open the public recovery portal to report this item safely without
                      revealing owner identity.
                    </p>
                    <Link
                      to="/recover/nvq_8f4a9c2e71b04d3a92e1"
                      className="inline-flex items-center gap-1.5 text-xs font-medium text-[#E5E7EB] hover:text-white pt-1"
                    >
                      Open Finder View
                      <ArrowRight className="h-3.5 w-3.5" />
                    </Link>
                  </div>
                </div>

                <div className="pt-4 border-t border-[#C0C0C0]/12 flex items-center justify-between text-xs text-[#8B8B93]">
                  <span className="inline-flex items-center gap-1.5">
                    <Lock className="h-3.5 w-3.5 text-[#C0C0C0]" />
                    Owner Contact Masked
                  </span>
                  <span className="font-mono text-[11px] text-[#C0C0C0]">TLS / JWT Protected</span>
                </div>
              </Card>
            </div>
          </div>
        </div>
      </section>

      {/* Core Pillars */}
      <section className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-16">
        <div className="max-w-2xl mb-10">
          <h2 className="text-2xl font-semibold text-white tracking-tight">
            Designed for Real-World Security &amp; Privacy
          </h2>
          <p className="text-sm text-[#8B8B93] mt-2">
            Built with strict ownership isolation and privacy-first data projections so your
            personal information never leaks through a lost tag.
          </p>
        </div>

        <div className="grid grid-cols-1 md:grid-cols-3 gap-5">
          {pillars.map((pillar) => {
            const Icon = pillar.icon;
            return (
              <Card key={pillar.title} className="p-6">
                <div className="h-10 w-10 rounded-lg bg-[#0B0B0D] border border-[#C0C0C0]/20 flex items-center justify-center text-[#E5E7EB] mb-4">
                  <Icon className="h-5 w-5" />
                </div>
                <h3 className="text-base font-semibold text-white">{pillar.title}</h3>
                <p className="text-sm text-[#8B8B93] mt-2 leading-relaxed">{pillar.description}</p>
              </Card>
            );
          })}
        </div>
      </section>

      {/* Workflow Steps */}
      <section className="border-t border-[#C0C0C0]/10 bg-[#10131B]/50">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-16">
          <div className="flex flex-col sm:flex-row sm:items-end justify-between gap-4 mb-10">
            <div>
              <h2 className="text-2xl font-semibold text-white tracking-tight">
                How NOVAID Recovery Works
              </h2>
              <p className="text-sm text-[#8B8B93] mt-1">
                Three structured steps from asset registration to verified return.
              </p>
            </div>
            <Link
              to="/features"
              className="text-sm font-medium text-[#E5E7EB] hover:text-white inline-flex items-center gap-1.5"
            >
              Explore all capabilities
              <ArrowRight className="h-4 w-4" />
            </Link>
          </div>

          <div className="grid grid-cols-1 md:grid-cols-3 gap-5">
            {steps.map((step) => (
              <div
                key={step.num}
                className="p-6 rounded-xl bg-[#0B0B0D] border border-[#C0C0C0]/12 space-y-3"
              >
                <span className="text-xs font-mono text-[#C0C0C0] tracking-widest">
                  STEP {step.num}
                </span>
                <h3 className="text-base font-semibold text-white">{step.title}</h3>
                <p className="text-sm text-[#8B8B93] leading-relaxed">{step.detail}</p>
              </div>
            ))}
          </div>
        </div>
      </section>
    </div>
  );
}
