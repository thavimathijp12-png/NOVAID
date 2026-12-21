import { Shield, Lock, Server, Users } from 'lucide-react';
import { Card } from '../../components/common/Card';
import { Button } from '../../components/common/Button';
import { useNavigate } from 'react-router-dom';

export function AboutPage() {
  const navigate = useNavigate();

  const principles = [
    {
      icon: Lock,
      title: 'Privacy by Architecture',
      description:
        'Public QR finder endpoints only project sanitized item attributes. Owner email addresses, phone numbers, and internal IDs are filtered out at the service layer.',
    },
    {
      icon: Shield,
      title: 'Ownership Verification',
      description:
        'Every item mutation, QR regeneration, and recovery state transition derives the caller identity from the authenticated security context—never trusting client-supplied IDs.',
    },
    {
      icon: Server,
      title: 'Enterprise Reliability',
      description:
        'Engineered with a layered Spring Boot + MySQL 8 backend architecture, ZXing QR generation, and a modular React client for predictable performance.',
    },
    {
      icon: Users,
      title: 'Built for Everyday & Institutional Use',
      description:
        'From laptops and smartphones to passports, academic certificates, and travel bags, NOVAID organizes high-value belongings under one control plane.',
    },
  ];

  return (
    <div className="max-w-6xl mx-auto px-4 sm:px-6 lg:px-8 py-14 space-y-12">
      <div className="max-w-3xl space-y-4">
        <p className="text-xs font-mono uppercase tracking-widest text-[#C0C0C0]">About NOVAID</p>
        <h1 className="text-3xl sm:text-4xl font-semibold text-white tracking-tight">
          Restoring Lost Belongings Without Sacrificing Personal Privacy
        </h1>
        <p className="text-base text-[#8B8B93] leading-relaxed">
          Traditional lost-and-found labels force owners to print personal phone numbers or email
          addresses directly on their belongings—creating permanent privacy and security risks.
          NOVAID replaces static contact stickers with verifiable, revocable QR identities.
        </p>
      </div>

      <div className="grid grid-cols-1 md:grid-cols-2 gap-5">
        {principles.map((p) => {
          const Icon = p.icon;
          return (
            <Card key={p.title} className="p-6 space-y-3">
              <div className="h-10 w-10 rounded-lg bg-[#0B0B0D] border border-[#C0C0C0]/20 flex items-center justify-center text-[#E5E7EB]">
                <Icon className="h-5 w-5" />
              </div>
              <h2 className="text-base font-semibold text-white">{p.title}</h2>
              <p className="text-sm text-[#8B8B93] leading-relaxed">{p.description}</p>
            </Card>
          );
        })}
      </div>

      <Card className="p-6 sm:p-8 flex flex-col sm:flex-row sm:items-center justify-between gap-6">
        <div className="space-y-1.5">
          <h3 className="text-lg font-semibold text-white">Ready to protect your belongings?</h3>
          <p className="text-sm text-[#8B8B93]">
            Register your items in minutes and generate printable recovery QR tags.
          </p>
        </div>
        <div className="flex flex-wrap gap-3 shrink-0">
          <Button variant="secondary" onClick={() => navigate('/features')}>
            View Features
          </Button>
          <Button onClick={() => navigate('/register')}>Get Started</Button>
        </div>
      </Card>
    </div>
  );
}
