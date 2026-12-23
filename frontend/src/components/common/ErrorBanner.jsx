import { AlertCircle } from 'lucide-react';
import { Button } from './Button';

export function ErrorBanner({ title = 'Unable to complete request', message, onRetry }) {
  if (!message) return null;
  return (
    <div
      role="alert"
      className="p-4 rounded-xl bg-rose-500/10 border border-rose-500/30 flex flex-wrap items-center justify-between gap-3"
    >
      <div className="flex items-start gap-3">
        <AlertCircle aria-hidden="true" className="h-5 w-5 text-rose-300 shrink-0 mt-0.5" />
        <div>
          <p className="text-sm font-medium text-rose-200">{title}</p>
          <p className="text-xs text-rose-300/80 mt-0.5">{message}</p>
        </div>
      </div>
      {onRetry && (
        <Button variant="secondary" size="sm" onClick={onRetry}>
          Try Again
        </Button>
      )}
    </div>
  );
}
