import React from 'react';
import { Inbox, AlertCircle, X } from 'lucide-react';

export function PageHeader({ title, subtitle, badge, actions }) {
  return (
    <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4 mb-6 pb-4 border-b border-[#E5E9E7]">
      <div>
        <div className="flex items-center gap-3 flex-wrap">
          <h1 className="text-xl sm:text-2xl font-bold tracking-tight text-[#253238]">{title}</h1>
          {badge && (
            <span className="px-2.5 py-0.5 text-[11px] font-semibold rounded-md bg-[#EAF5F0] text-[#21865B] border border-[#21865B]/25">
              {badge}
            </span>
          )}
        </div>
        {subtitle && <p className="text-sm text-[#718096] mt-1">{subtitle}</p>}
      </div>
      {actions && <div className="flex flex-wrap items-center gap-2.5">{actions}</div>}
    </div>
  );
}

export function StatCard({ label, value, hint, icon: Icon, accent = 'green' }) {
  const accentMap = {
    green: 'bg-[#EAF5F0] text-[#21865B] border-[#21865B]/20',
    blue: 'bg-[#EAF5F0] text-[#21865B] border-[#21865B]/20',
    cyan: 'bg-[#F5F7F6] text-[#172B35] border-[#E5E9E7]',
    violet: 'bg-[#F5F7F6] text-[#172B35] border-[#E5E9E7]',
    emerald: 'bg-[#EAF5F0] text-[#21865B] border-[#21865B]/20',
    amber: 'bg-[#FDF7E7] text-[#9A7414] border-[#E6B94D]/40',
    rose: 'bg-red-50 text-red-700 border-red-200'
  };
  return (
    <div className="erp-card p-4 hover:border-[#CBD5D2]">
      <div className="flex items-start justify-between gap-3">
        <div>
          <p className="text-xs font-semibold uppercase tracking-wider text-[#718096]">{label}</p>
          <p className="text-2xl font-bold text-[#253238] mt-1.5 font-mono">{value}</p>
          {hint && <p className="text-xs text-[#718096] mt-1">{hint}</p>}
        </div>
        {Icon && (
          <div className={`p-2.5 rounded-lg border ${accentMap[accent] || accentMap.green}`}>
            <Icon className="w-5 h-5" />
          </div>
        )}
      </div>
    </div>
  );
}

const BADGE_MAP = {
  ACTIVE: 'bg-[#EAF5F0] text-[#21865B] border-[#21865B]/25',
  AVAILABLE: 'bg-[#EAF5F0] text-[#21865B] border-[#21865B]/25',
  ALLOWED: 'bg-[#EAF5F0] text-[#21865B] border-[#21865B]/25',
  APPROVED: 'bg-[#EAF5F0] text-[#21865B] border-[#21865B]/25',
  PAID: 'bg-[#EAF5F0] text-[#21865B] border-[#21865B]/25',
  VERIFIED: 'bg-[#EAF5F0] text-[#21865B] border-[#21865B]/25',
  COMPLETED: 'bg-[#EAF5F0] text-[#21865B] border-[#21865B]/25',
  RESOLVED: 'bg-[#EAF5F0] text-[#21865B] border-[#21865B]/25',
  PRESENT: 'bg-[#EAF5F0] text-[#21865B] border-[#21865B]/25',
  NORMAL: 'bg-[#EAF5F0] text-[#21865B] border-[#21865B]/25',
  ACHIEVED: 'bg-[#EAF5F0] text-[#21865B] border-[#21865B]/25',
  REGISTERED: 'bg-[#EAF5F0] text-[#21865B] border-[#21865B]/25',
  SELECTED: 'bg-[#EAF5F0] text-[#21865B] border-[#21865B]/25',
  OCCUPIED: 'bg-[#172B35]/10 text-[#172B35] border-[#172B35]/20',
  ASSIGNED: 'bg-[#172B35]/10 text-[#172B35] border-[#172B35]/20',
  VERIFIED_AT_EXIT: 'bg-[#EAF5F0] text-[#21865B] border-[#21865B]/25',
  IN_PROGRESS: 'bg-[#FDF7E7] text-[#8D6910] border-[#E6B94D]/45',
  SUBMITTED: 'bg-[#FDF7E7] text-[#8D6910] border-[#E6B94D]/45',
  PENDING: 'bg-[#FDF7E7] text-[#8D6910] border-[#E6B94D]/45',
  PENDING_APPROVAL: 'bg-[#FDF7E7] text-[#8D6910] border-[#E6B94D]/45',
  UNDER_REVIEW: 'bg-[#FDF7E7] text-[#8D6910] border-[#E6B94D]/45',
  WAITLISTED: 'bg-[#FDF7E7] text-[#8D6910] border-[#E6B94D]/45',
  PARTIAL: 'bg-[#FDF7E7] text-[#8D6910] border-[#E6B94D]/45',
  OPEN: 'bg-[#FDF7E7] text-[#8D6910] border-[#E6B94D]/45',
  MAINTENANCE: 'bg-[#FDF7E7] text-[#8D6910] border-[#E6B94D]/45',
  UNDER_MAINTENANCE: 'bg-[#FDF7E7] text-[#8D6910] border-[#E6B94D]/45',
  HIGH: 'bg-[#FDF7E7] text-[#8D6910] border-[#E6B94D]/45',
  REJECTED: 'bg-red-50 text-red-700 border-red-200',
  NOT_ALLOWED: 'bg-red-50 text-red-700 border-red-200',
  CANCELLED: 'bg-red-50 text-red-700 border-red-200',
  ABSENT: 'bg-red-50 text-red-700 border-red-200',
  OVERDUE: 'bg-red-50 text-red-700 border-red-200',
  REOPENED: 'bg-red-50 text-red-700 border-red-200',
  URGENT: 'bg-red-50 text-red-700 border-red-200',
  CLOSED: 'bg-[#F5F7F6] text-[#718096] border-[#E5E9E7]',
  VACATED: 'bg-[#F5F7F6] text-[#718096] border-[#E5E9E7]',
  TRANSFERRED: 'bg-[#F5F7F6] text-[#253238] border-[#E5E9E7]',
  RETIRED: 'bg-[#F5F7F6] text-[#718096] border-[#E5E9E7]'
};

export function StatusBadge({ status }) {
  const key = String(status || 'UNKNOWN').toUpperCase();
  const cls = BADGE_MAP[key] || 'bg-[#F5F7F6] text-[#718096] border-[#E5E9E7]';
  return (
    <span className={`inline-flex items-center px-2.5 py-0.5 rounded-md text-[11px] font-semibold tracking-wide border ${cls}`}>
      {key.replace(/_/g, ' ')}
    </span>
  );
}

export function LoadingSkeleton({ rows = 5 }) {
  return (
    <div className="space-y-3 animate-pulse">
      {Array.from({ length: rows }).map((_, i) => (
        <div key={i} className="h-12 rounded-lg bg-[#F5F7F6] border border-[#E5E9E7]" />
      ))}
    </div>
  );
}

export function EmptyState({ title = 'No records found', description = 'Try adjusting your filters or create a new record.', action }) {
  return (
    <div className="erp-card p-10 text-center flex flex-col items-center justify-center bg-[#F5F7F6]/60">
      <div className="w-11 h-11 rounded-lg bg-white border border-[#E5E9E7] flex items-center justify-center text-[#718096] mb-3">
        <Inbox className="w-5 h-5" />
      </div>
      <h3 className="text-sm font-semibold text-[#253238]">{title}</h3>
      <p className="text-xs text-[#718096] max-w-md mt-1">{description}</p>
      {action && <div className="mt-4">{action}</div>}
    </div>
  );
}

export function ErrorBanner({ message, onRetry }) {
  return (
    <div className="rounded-lg p-4 border border-red-200 bg-red-50 flex items-center justify-between gap-3">
      <div className="flex items-center gap-3 text-red-800 text-sm">
        <AlertCircle className="w-5 h-5 text-red-600 shrink-0" />
        <span>{message}</span>
      </div>
      {onRetry && (
        <button onClick={onRetry} className="btn-secondary text-xs py-1.5 px-3">
          Retry
        </button>
      )}
    </div>
  );
}

export function Modal({ open, onClose, title, children, maxWidth = 'max-w-lg' }) {
  if (!open) return null;
  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-[#172B35]/50">
      <div className={`bg-white border border-[#E5E9E7] rounded-xl shadow-xl w-full ${maxWidth} max-h-[90vh] flex flex-col overflow-hidden`}>
        <div className="flex items-center justify-between px-5 py-4 border-b border-[#E5E9E7] bg-[#F5F7F6]">
          <h3 className="text-base font-semibold text-[#253238]">{title}</h3>
          <button onClick={onClose} className="p-1.5 rounded-lg text-[#718096] hover:text-[#253238] hover:bg-white transition">
            <X className="w-4 h-4" />
          </button>
        </div>
        <div className="p-5 overflow-y-auto text-[#253238]">{children}</div>
      </div>
    </div>
  );
}

export function ConfirmDialog({ open, onClose, onConfirm, title, message, confirmLabel = 'Confirm', danger = false }) {
  return (
    <Modal open={open} onClose={onClose} title={title} maxWidth="max-w-md">
      <p className="text-sm text-[#718096] leading-relaxed mb-5">{message}</p>
      <div className="flex justify-end gap-2.5">
        <button onClick={onClose} className="btn-secondary">Cancel</button>
        <button onClick={onConfirm} className={danger ? 'btn-danger' : 'btn-primary'}>{confirmLabel}</button>
      </div>
    </Modal>
  );
}
