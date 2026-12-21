import {
  QrCode,
  AlertTriangle,
  ClipboardCheck,
  Bell,
  Search,
  ShieldAlert,
  KeyRound,
  Activity,
} from 'lucide-react';
import { Card } from '../../components/common/Card';
import { Button } from '../../components/common/Button';
import { useNavigate } from 'react-router-dom';

export function FeaturesPage() {
  const navigate = useNavigate();

  const featureGroups = [
    {
      icon: QrCode,
      title: 'Unique QR Identity Engine',
      description:
        'Each registered asset receives a unique item ID and a non-guessable public token rendered as a high-contrast printable QR card.',
    },
    {
      icon: AlertTriangle,
      title: 'One-Click Lost Mode',
      description:
        'Toggle Lost Mode instantly to highlight an item on its public scan page with custom handoff instructions for finders.',
    },
    {
      icon: ClipboardCheck,
      title: 'Structured Recovery Workflow',
      description:
        'Track every finder submission across Pending, Accepted, In Progress, Recovered, and Rejected states with private owner notes.',
    },
    {
      icon: Bell,
      title: 'Real-Time Owner Notifications',
      description:
        'Receive immediate in-app alerts whenever a finder submits a recovery report or when Lost Mode states change.',
    },
    {
      icon: Search,
      title: 'Search & Category Filtering',
      description:
        'Organize Mobile Phones, Laptops, Wallets, Bags, Watches, Documents, and Certificates with fast search and status filters.',
    },
    {
      icon: ShieldAlert,
      title: 'Privacy-Safe Public Portal',
      description:
        'Finders never see your phone number, home address, or email. Communication starts securely through the recovery request form.',
    },
    {
      icon: KeyRound,
      title: 'Role-Based Access Control',
      description:
        'Dedicated standard user workspace and protected administrator console with JWT security and BCrypt credential protection.',
    },
    {
      icon: Activity,
      title: 'System Audit & Governance',
      description:
        'Administrators monitor platform health, account status, registered assets, recovery workflows, and security activity logs.',
    },
  ];

  return (
    <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-14 space-y-10">
      <div className="flex flex-col md:flex-row md:items-end justify-between gap-4">
        <div className="max-w-2xl space-y-3">
          <p className="text-xs font-mono uppercase tracking-widest text-[#C0C0C0]">
            Platform Capabilities
          </p>
          <h1 className="text-3xl sm:text-4xl font-semibold text-white tracking-tight">
            Enterprise-Grade Asset Identity &amp; Recovery Controls
          </h1>
          <p className="text-sm sm:text-base text-[#8B8B93]">
            Every module in NOVAID is built around security, clarity, and reliable item return.
          </p>
        </div>
        <Button onClick={() => navigate('/recover/nvq_8f4a9c2e71b04d3a92e1')} variant="secondary">
          Inspect Live QR Demo
        </Button>
      </div>

      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-5">
        {featureGroups.map((f) => {
          const Icon = f.icon;
          return (
            <Card key={f.title} className="p-5 space-y-3">
              <div className="h-9 w-9 rounded-lg bg-[#0B0B0D] border border-[#C0C0C0]/20 flex items-center justify-center text-[#E5E7EB]">
                <Icon className="h-4 w-4" />
              </div>
              <h2 className="text-sm font-semibold text-white">{f.title}</h2>
              <p className="text-xs text-[#8B8B93] leading-relaxed">{f.description}</p>
            </Card>
          );
        })}
      </div>
    </div>
  );
}
