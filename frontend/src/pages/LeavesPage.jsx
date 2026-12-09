import React, { useState, useEffect, useCallback } from 'react';
import { FileClock, Plus, CheckCircle2, XCircle } from 'lucide-react';
import api, { unwrap, errorMsg } from '../api/client';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import { PageHeader, StatusBadge, LoadingSkeleton, ErrorBanner, Modal, EmptyState } from '../components/ui';

export default function LeavesPage() {
  const { hasPermission } = useAuth();
  const toast = useToast();
  const canApply = hasPermission('LEAVE:APPLY');
  const canApprove = hasPermission('LEAVE:APPROVE');

  const [items, setItems] = useState([]);
  const [statusFilter, setStatusFilter] = useState('');
  const [loading, setLoading] = useState(true);
  const [err, setErr] = useState('');
  const [createOpen, setCreateOpen] = useState(false);
  const [form, setForm] = useState({ leaveType: 'HOME_VISIT', reason: '', startDate: '', endDate: '', submitImmediately: true });

  const load = useCallback(async () => {
    setLoading(true);
    setErr('');
    try {
      const q = statusFilter ? `?status=${statusFilter}` : '';
      setItems(unwrap(await api.get(`/leaves${q}`))?.content || []);
    } catch (e) {
      setErr(errorMsg(e));
    } finally {
      setLoading(false);
    }
  }, [statusFilter]);

  useEffect(() => { load(); }, [load]);

  const handleCreate = async (e) => {
    e.preventDefault();
    try {
      await api.post('/leaves', form);
      toast.success('Leave request saved');
      setCreateOpen(false);
      setForm({ leaveType: 'HOME_VISIT', reason: '', startDate: '', endDate: '', submitImmediately: true });
      load();
    } catch (err) {
      toast.error(errorMsg(err));
    }
  };

  const review = async (id, decision) => {
    try {
      await api.post(`/leaves/${id}/review`, { decision, comment: `${decision} via portal` });
      toast.success(`Leave ${decision.toLowerCase()}`);
      load();
    } catch (err) {
      toast.error(errorMsg(err));
    }
  };

  const cancel = async (id) => {
    try {
      await api.post(`/leaves/${id}/cancel`);
      toast.info('Leave cancelled');
      load();
    } catch (err) {
      toast.error(errorMsg(err));
    }
  };

  return (
    <div className="space-y-6">
      <PageHeader
        title="Leave Management"
        badge="Draft → Submitted → Review → Approved/Rejected"
        subtitle="Institutional leave applications, warden review queue and resident notifications"
        actions={
          <div className="flex items-center gap-2">
            <select value={statusFilter} onChange={(e) => setStatusFilter(e.target.value)} className="os-select w-40">
              <option value="">All Statuses</option>
              <option value="SUBMITTED">Submitted</option>
              <option value="UNDER_REVIEW">Under Review</option>
              <option value="APPROVED">Approved</option>
              <option value="REJECTED">Rejected</option>
              <option value="CANCELLED">Cancelled</option>
            </select>
            {canApply && (
              <button onClick={() => setCreateOpen(true)} className="btn-primary">
                <Plus className="w-4 h-4" /> Apply Leave
              </button>
            )}
          </div>
        }
      />

      {loading ? <LoadingSkeleton /> : err ? <ErrorBanner message={err} onRetry={load} /> : items.length === 0 ? (
        <EmptyState title="No leave requests" description="No leave requests match the selected filter." />
      ) : (
        <div className="grid gap-3">
          {items.map((l) => (
            <div key={l.id} className="erp-card p-4 flex flex-col md:flex-row md:items-center justify-between gap-4">
              <div className="space-y-1">
                <div className="flex items-center gap-2.5 flex-wrap">
                  <FileClock className="w-4 h-4 text-[#21865B]" />
                  <span className="text-sm font-bold text-[#253238]">{l.residentName}</span>
                  <span className="text-[11px] font-mono text-[#718096]">({l.residentCode})</span>
                  <StatusBadge status={l.status} />
                  <span className="px-2 py-0.5 rounded bg-[#F5F7F6] border border-[#E5E9E7] text-[10px] font-mono text-[#253238]">{l.leaveType}</span>
                </div>
                <p className="text-xs text-[#253238]">{l.reason}</p>
                <p className="text-[11px] font-mono text-[#718096]">Duration: {l.startDate} → {l.endDate}</p>
              </div>
              <div className="flex items-center gap-2 shrink-0">
                {canApprove && ['SUBMITTED', 'UNDER_REVIEW'].includes(l.status) && (
                  <>
                    <button onClick={() => review(l.id, 'APPROVED')} className="btn-primary py-1.5 px-3 text-xs"><CheckCircle2 className="w-3.5 h-3.5" /> Approve</button>
                    <button onClick={() => review(l.id, 'REJECTED')} className="btn-danger py-1.5 px-3 text-xs"><XCircle className="w-3.5 h-3.5" /> Reject</button>
                  </>
                )}
                {canApply && ['DRAFT', 'SUBMITTED', 'UNDER_REVIEW'].includes(l.status) && (
                  <button onClick={() => cancel(l.id)} className="btn-secondary py-1.5 px-3 text-xs">Cancel</button>
                )}
              </div>
            </div>
          ))}
        </div>
      )}

      <Modal open={createOpen} onClose={() => setCreateOpen(false)} title="Submit Leave Request">
        <form onSubmit={handleCreate} className="space-y-3.5 text-xs">
          <div>
            <label className="block font-semibold mb-1">Leave Type</label>
            <select value={form.leaveType} onChange={(e) => setForm({ ...form, leaveType: e.target.value })} className="os-select">
              <option value="HOME_VISIT">HOME VISIT</option><option value="MEDICAL">MEDICAL</option><option value="ACADEMIC">ACADEMIC / EVENT</option><option value="PERSONAL">PERSONAL</option>
            </select>
          </div>
          <div className="grid grid-cols-2 gap-3">
            <div><label className="block font-semibold mb-1">Start Date</label><input required type="date" value={form.startDate} onChange={(e) => setForm({ ...form, startDate: e.target.value })} className="os-input" /></div>
            <div><label className="block font-semibold mb-1">End Date</label><input required type="date" value={form.endDate} onChange={(e) => setForm({ ...form, endDate: e.target.value })} className="os-input" /></div>
          </div>
          <div><label className="block font-semibold mb-1">Reason</label><textarea required rows={3} value={form.reason} onChange={(e) => setForm({ ...form, reason: e.target.value })} className="os-input" /></div>
          <div className="flex justify-end gap-2 pt-2">
            <button type="button" onClick={() => setCreateOpen(false)} className="btn-secondary">Cancel</button>
            <button type="submit" className="btn-primary">Submit Leave</button>
          </div>
        </form>
      </Modal>
    </div>
  );
}
