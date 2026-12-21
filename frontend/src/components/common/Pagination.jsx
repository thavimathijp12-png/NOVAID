import { ChevronLeft, ChevronRight } from 'lucide-react';
import { Button } from './Button';

export function Pagination({ page = 0, totalPages = 0, totalElements = 0, onPageChange }) {
  if (!totalPages || totalPages <= 1) return null;

  return (
    <div className="mt-5 flex flex-col sm:flex-row items-center justify-between gap-3 px-4 py-3 rounded-xl bg-[#10131B] border border-[#C0C0C0]/12 text-xs text-[#8B8B93]">
      <span>
        Page <strong className="text-white">{page + 1}</strong> of{' '}
        <strong className="text-white">{totalPages}</strong> &middot;{' '}
        <span className="tabular-nums">{totalElements}</span> total
      </span>
      <div className="flex items-center gap-2">
        <Button
          variant="secondary"
          size="sm"
          icon={ChevronLeft}
          disabled={page <= 0}
          onClick={() => onPageChange(page - 1)}
        >
          Previous
        </Button>
        <Button
          variant="secondary"
          size="sm"
          disabled={page >= totalPages - 1}
          onClick={() => onPageChange(page + 1)}
        >
          Next
          <ChevronRight className="h-3.5 w-3.5" />
        </Button>
      </div>
    </div>
  );
}
