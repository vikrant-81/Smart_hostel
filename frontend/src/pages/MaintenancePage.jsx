import React, { useState, useEffect, useCallback } from 'react';
import { Wrench, Plus, CheckCircle2, Play } from 'lucide-react';
import api, { unwrap, errorMsg } from '../api/client';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import { PageHeader, StatusBadge, LoadingSkeleton, ErrorBanner, Modal } from '../components/ui';

export default function MaintenancePage() {
  const { hasPermission } = useAuth();
  const toast = useToast();
  const canManage = hasPermission('WORK_ORDER:MANAGE');

  const [orders, setOrders] = useState([]);
  const [history, setHistory] = useState([]);
  const [assets, setAssets] = useState([]);
  const [loading, setLoading] = useState(true);
  const [err, setErr] = useState('');
  const [createOpen, setCreateOpen] = useState(false);
  const [completeModal, setCompleteModal] = useState(null);
  const [completeForm, setCompleteForm] = useState({ partsUsed: '', costAmount: '0', completionNotes: '' });
  const [form, setForm] = useState({ workType: 'PREVENTIVE', priority: 'MEDIUM', title: '', issueDescription: '', assetId: '', scheduledDate: '' });

  const load = useCallback(async () => {
    setLoading(true);
    setErr('');
    try {
      const [woRes, histRes] = await Promise.all([
        api.get('/work-orders?size=50'),
        api.get('/work-orders/history')
      ]);
      setOrders(unwrap(woRes)?.content || []);
      setHistory(unwrap(histRes) || []);
      if (canManage) {
        try {
          setAssets(unwrap(await api.get('/assets?size=100'))?.content || []);
        } catch {
          // ignore
        }
      }
    } catch (e) {
      setErr(errorMsg(e));
    } finally {
      setLoading(false);
    }
  }, [canManage]);

  useEffect(() => { load(); }, [load]);

  const startOrder = async (wo) => {
    try {
      await api.patch(`/work-orders/${wo.id}/progress`, { status: 'IN_PROGRESS' });
      toast.info(`${wo.workOrderNumber} started`);
      load();
    } catch (e) {
      toast.error(errorMsg(e));
    }
  };

  const handleComplete = async (e) => {
    e.preventDefault();
    try {
      await api.patch(`/work-orders/${completeModal.id}/progress`, {
        status: 'COMPLETED',
        partsUsed: completeForm.partsUsed,
        costAmount: Number(completeForm.costAmount || 0),
        completionNotes: completeForm.completionNotes
      });
      toast.success('Work order completed and repair history logged');
      setCompleteModal(null);
      load();
    } catch (e) {
      toast.error(errorMsg(e));
    }
  };

  const handleCreate = async (e) => {
    e.preventDefault();
    try {
      await api.post('/work-orders', {
        ...form,
        assetId: form.assetId ? Number(form.assetId) : null
      });
      toast.success('Work order created');
      setCreateOpen(false);
      load();
    } catch (e) {
      toast.error(errorMsg(e));
    }
  };

  if (loading) return <LoadingSkeleton />;
  if (err) return <ErrorBanner message={err} onRetry={load} />;

  return (
    <div className="space-y-6">
      <PageHeader
        title="Maintenance Control Center"
        badge="Corrective &amp; Preventive Work Orders"
        subtitle="Track priority work orders, room/asset repairs, parts costs and completion history"
        actions={
          canManage && (
            <button onClick={() => setCreateOpen(true)} className="btn-primary">
              <Plus className="w-4 h-4" /> New Work Order
            </button>
          )
        }
      />

      <div className="grid gap-3">
        {orders.map((wo) => (
          <div key={wo.id} className="erp-card p-4 flex flex-col lg:flex-row lg:items-center justify-between gap-4 text-xs">
            <div className="space-y-1">
              <div className="flex items-center gap-2.5 flex-wrap">
                <Wrench className="w-4 h-4 text-[#21865B]" />
                <span className="font-mono font-bold text-[#21865B]">{wo.workOrderNumber}</span>
                <span className="text-sm font-bold text-[#253238]">{wo.title}</span>
                <StatusBadge status={wo.workType} />
                <StatusBadge status={wo.priority} />
                <StatusBadge status={wo.status} />
              </div>
              <p className="text-[#718096]">{wo.issueDescription}</p>
              <p className="font-mono text-[11px] text-[#718096]">
                {wo.roomId ? `Room #${wo.roomId} • ` : ''}{wo.assetId ? `Asset #${wo.assetId} • ` : ''}
                Cost: ₹{wo.costAmount || 0} {wo.partsUsed ? `• Parts: ${wo.partsUsed}` : ''}
              </p>
              {wo.completionNotes && <p className="text-[#21865B] font-medium"><strong>Notes:</strong> {wo.completionNotes}</p>}
            </div>
            <div className="flex items-center gap-2 shrink-0">
              {['OPEN', 'ASSIGNED'].includes(wo.status) && (
                <button onClick={() => startOrder(wo)} className="btn-secondary py-1.5 px-3 text-xs"><Play className="w-3.5 h-3.5" /> Start Work</button>
              )}
              {['OPEN', 'ASSIGNED', 'IN_PROGRESS'].includes(wo.status) && (
                <button onClick={() => { setCompleteModal(wo); setCompleteForm({ partsUsed: '', costAmount: '0', completionNotes: '' }); }} className="btn-primary py-1.5 px-3 text-xs"><CheckCircle2 className="w-3.5 h-3.5" /> Complete</button>
              )}
            </div>
          </div>
        ))}
      </div>

      {history.length > 0 && (
        <div className="erp-panel p-5 space-y-3">
          <h3 className="text-sm font-semibold text-[#253238]">Repair History Ledger</h3>
          <div className="space-y-2 text-xs">
            {history.map((h) => (
              <div key={h.id} className="p-3 rounded-lg bg-[#F5F7F6] border border-[#E5E9E7] flex justify-between">
                <div>
                  <p className="font-semibold text-[#253238]">WO #{h.workOrderId} — {h.summary}</p>
                  <p className="text-[11px] font-mono text-[#718096]">{h.performedAt?.slice(0, 16).replace('T', ' ')}</p>
                </div>
                <span className="font-mono font-bold text-[#21865B]">₹{h.partsCost}</span>
              </div>
            ))}
          </div>
        </div>
      )}

      <Modal open={createOpen} onClose={() => setCreateOpen(false)} title="Create Maintenance Work Order">
        <form onSubmit={handleCreate} className="space-y-3 text-xs">
          <div className="grid grid-cols-2 gap-3">
            <div><label className="block font-semibold mb-1">Work Type</label><select value={form.workType} onChange={(e) => setForm({ ...form, workType: e.target.value })} className="os-select"><option value="CORRECTIVE">CORRECTIVE</option><option value="PREVENTIVE">PREVENTIVE</option></select></div>
            <div><label className="block font-semibold mb-1">Priority</label><select value={form.priority} onChange={(e) => setForm({ ...form, priority: e.target.value })} className="os-select"><option value="LOW">LOW</option><option value="MEDIUM">MEDIUM</option><option value="HIGH">HIGH</option><option value="URGENT">URGENT</option></select></div>
          </div>
          <div><label className="block font-semibold mb-1">Title</label><input required value={form.title} onChange={(e) => setForm({ ...form, title: e.target.value })} className="os-input" /></div>
          <div><label className="block font-semibold mb-1">Issue / Schedule Description</label><textarea required rows={2} value={form.issueDescription} onChange={(e) => setForm({ ...form, issueDescription: e.target.value })} className="os-input" /></div>
          <div className="grid grid-cols-2 gap-3">
            <div><label className="block font-semibold mb-1">Linked Asset (Optional)</label><select value={form.assetId} onChange={(e) => setForm({ ...form, assetId: e.target.value })} className="os-select"><option value="">-- None --</option>{assets.map((a) => <option key={a.id} value={a.id}>{a.assetCode} — {a.name}</option>)}</select></div>
            <div><label className="block font-semibold mb-1">Scheduled Date</label><input type="date" value={form.scheduledDate} onChange={(e) => setForm({ ...form, scheduledDate: e.target.value })} className="os-input" /></div>
          </div>
          <div className="flex justify-end gap-2 pt-2"><button type="button" onClick={() => setCreateOpen(false)} className="btn-secondary">Cancel</button><button type="submit" className="btn-primary">Create Order</button></div>
        </form>
      </Modal>

      <Modal open={Boolean(completeModal)} onClose={() => setCompleteModal(null)} title={`Complete ${completeModal?.workOrderNumber}`}>
        <form onSubmit={handleComplete} className="space-y-3 text-xs">
          <div><label className="block font-semibold mb-1">Parts Used</label><input value={completeForm.partsUsed} onChange={(e) => setCompleteForm({ ...completeForm, partsUsed: e.target.value })} placeholder="e.g. 2.5uF Fan Capacitor" className="os-input" /></div>
          <div><label className="block font-semibold mb-1">Parts &amp; Labor Cost (₹)</label><input type="number" min="0" step="0.01" value={completeForm.costAmount} onChange={(e) => setCompleteForm({ ...completeForm, costAmount: e.target.value })} className="os-input" /></div>
          <div><label className="block font-semibold mb-1">Completion Notes (Required)</label><textarea required rows={3} value={completeForm.completionNotes} onChange={(e) => setCompleteForm({ ...completeForm, completionNotes: e.target.value })} className="os-input" /></div>
          <div className="flex justify-end gap-2 pt-2"><button type="button" onClick={() => setCompleteModal(null)} className="btn-secondary">Cancel</button><button type="submit" className="btn-primary">Close Work Order</button></div>
        </form>
      </Modal>
    </div>
  );
}
