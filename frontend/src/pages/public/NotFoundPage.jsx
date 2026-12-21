import { Link } from 'react-router-dom';
import { ShieldAlert, ArrowLeft } from 'lucide-react';
import { Button } from '../../components/common/Button';

export function NotFoundPage() {
  return (
    <div className="min-h-[70vh] flex flex-col items-center justify-center px-4 text-center space-y-4">
      <div className="h-12 w-12 rounded-xl bg-[#10131B] border border-[#C0C0C0]/20 flex items-center justify-center text-[#C0C0C0]">
        <ShieldAlert className="h-6 w-6" />
      </div>
      <h1 className="text-2xl font-semibold text-white">Page Not Found</h1>
      <p className="text-sm text-[#8B8B93] max-w-md">
        The NOVAID route you requested does not exist or may have moved.
      </p>
      <Link to="/">
        <Button variant="secondary" icon={ArrowLeft}>
          Back to Home
        </Button>
      </Link>
    </div>
  );
}
