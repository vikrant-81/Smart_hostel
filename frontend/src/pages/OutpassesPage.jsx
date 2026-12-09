import React, { useState, useEffect, useCallback } from 'react';
import { ShieldCheck, Plus, CheckCircle2, XCircle, LogOut, LogIn } from 'lucide-react';
import api, { unwrap, errorMsg } from '../api/client';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import { PageHeader, StatusBadge, LoadingSkeleton, ErrorBanner, Modal, EmptyState } from '../components/ui';

export default function OutpassesPage() {
  const { hasPermission } = useAuth();
  const toast = useToast();
  const canApply = hasPermission('OUTPASS:APPLY');
  const canApprove = hasPermission('OUTPASS:APPROVE');
  const canVerifyGate = hasPermission('OUTPASS:VERIFY_GATE');

  const [items, setItems] = useState([]);
  const [loading, setLoading] = useState(true);
  const [err, setErr] = useState('');
  const [createOpen, setCreateOpen] = useState(false);
  const [form, setForm] = useState({ purpose: '', destination: '', expectedDeparture: '', expectedReturn: '' });

  const load = useCallback(async () => {
    setLoading(true);
    setErr('');
    try {
      setItems(unwrap(await api.get('/outpasses'))?.content || []);
    } catch (e) {
      setErr(errorMsg(e));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => { load(); }, [load]);

  const handleCreate = async (e) => {
    e.preventDefault();
    try {
      await api.post('/outpasses', form);
      toast.success('Outpass request submitted');
      setCreateOpen(false);
      setForm({ purpose: '', destination: '', expectedDeparture: '', expectedReturn: '' });
      load();
    } catch (err) {
      toast.error(errorMsg(err));
    }
  };

  const decide = async (id, decision) => {
    try {
      await api.post(`/outpasses/${id}/decision`, { decision, comment: `${decision} by authority` });
      toast.success(`Outpass ${decision.toLowerCase()}`);
      load();
    } catch (err) {
      toast.error(errorMsg(err));
    }
  };

  const verifyExit = async (id) => {
    try {
      await api.post(`/outpasses/${id}/verify-exit`);
      toast.success('Gate exit verified');
      load();
    } catch (err) {
      toast.error(errorMsg(err));
    }
  };

  const recordReturn = async (id) => {
    try {
      await api.post(`/outpasses/${id}/record-return`);
      toast.success('Gate return recorded and outpass closed');
      load();
    } catch (err) {
      toast.error(errorMsg(err));
    }
  };

  return (
    <div className="space-y-6">
      <PageHeader
        title="Outpass &amp; Security Gate Verification"
        badge="Strict Separation of Duties"
        subtitle="Security Staff can verify approved outpasses at exit/return but cannot alter approval decisions"
        actions={
          canApply && (
            <button onClick={() => setCreateOpen(true)} className="btn-primary">
              <Plus className="w-4 h-4" /> Request Outpass
            </button>
          )
        }
      />

      {loading ? <LoadingSkeleton /> : err ? <ErrorBanner message={err} onRetry={load} /> : items.length === 0 ? (
        <EmptyState title="No outpass records" description="No outpass requests available for your role." />
      ) : (
        <div className="grid gap-3">
          {items.map((o) => (
            <div key={o.id} className="erp-card p-4 flex flex-col lg:flex-row lg:items-center justify-between gap-4">
              <div className="space-y-1">
                <div className="flex items-center gap-2.5 flex-wrap">
                  <ShieldCheck className="w-4 h-4 text-[#21865B]" />
                  <span className="font-mono text-xs font-bold text-[#21865B]">{o.outpassCode}</span>
                  <span className="text-sm font-bold text-[#253238]">{o.residentName}</span>
                  <span className="text-[11px] font-mono text-[#718096]">({o.residentCode})</span>
                  <StatusBadge status={o.status} />
                </div>
                <p className="text-xs text-[#253238]"><strong className="text-[#718096]">Destination:</strong> {o.destination} — {o.purpose}</p>
                <p className="text-[11px] font-mono text-[#718096]">
                  Planned: {o.expectedDeparture?.replace('T', ' ').slice(0, 16)} → {o.expectedReturn?.replace('T', ' ').slice(0, 16)}
                </p>
              </div>

              <div className="flex flex-wrap items-center gap-2 shrink-0">
                {canApprove && ['REQUESTED', 'PENDING_APPROVAL'].includes(o.status) && (
                  <>
                    <button onClick={() => decide(o.id, 'APPROVED')} className="btn-primary py-1.5 px-3 text-xs"><CheckCircle2 className="w-3.5 h-3.5" /> Approve</button>
                    <button onClick={() => decide(o.id, 'REJECTED')} className="btn-danger py-1.5 px-3 text-xs"><XCircle className="w-3.5 h-3.5" /> Reject</button>
                  </>
                )}
                {canVerifyGate && o.status === 'APPROVED' && (
                  <button onClick={() => verifyExit(o.id)} className="btn-primary py-1.5 px-3 text-xs"><LogOut className="w-3.5 h-3.5" /> Verify Exit</button>
                )}
                {canVerifyGate && o.status === 'VERIFIED_AT_EXIT' && (
                  <button onClick={() => recordReturn(o.id)} className="btn-secondary py-1.5 px-3 text-xs text-[#21865B]"><LogIn className="w-3.5 h-3.5" /> Record Return</button>
                )}
              </div>
            </div>
          ))}
        </div>
      )}

      <Modal open={createOpen} onClose={() => setCreateOpen(false)} title="Request Campus Outpass">
        <form onSubmit={handleCreate} className="space-y-3.5 text-xs">
          <div><label className="block font-semibold mb-1">Destination</label><input required value={form.destination} onChange={(e) => setForm({ ...form, destination: e.target.value })} placeholder="e.g. Mathura City Center" className="os-input" /></div>
          <div><label className="block font-semibold mb-1">Purpose</label><input required value={form.purpose} onChange={(e) => setForm({ ...form, purpose: e.target.value })} placeholder="e.g. Personal errands / medical" className="os-input" /></div>
          <div className="grid grid-cols-2 gap-3">
            <div><label className="block font-semibold mb-1">Expected Departure</label><input required type="datetime-local" value={form.expectedDeparture} onChange={(e) => setForm({ ...form, expectedDeparture: e.target.value })} className="os-input" /></div>
            <div><label className="block font-semibold mb-1">Expected Return</label><input required type="datetime-local" value={form.expectedReturn} onChange={(e) => setForm({ ...form, expectedReturn: e.target.value })} className="os-input" /></div>
          </div>
          <div className="flex justify-end gap-2 pt-2">
            <button type="button" onClick={() => setCreateOpen(false)} className="btn-secondary">Cancel</button>
            <button type="submit" className="btn-primary">Submit Request</button>
          </div>
        </form>
      </Modal>
    </div>
  );
}
