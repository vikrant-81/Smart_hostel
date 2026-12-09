import React, { useState, useEffect, useCallback } from 'react';
import { MessageSquareWarning, Plus, Wrench, Star, History, RotateCcw } from 'lucide-react';
import api, { unwrap, errorMsg } from '../api/client';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import { PageHeader, StatusBadge, LoadingSkeleton, ErrorBanner, Modal, EmptyState } from '../components/ui';

export default function ComplaintsPage() {
  const { hasPermission } = useAuth();
  const toast = useToast();
  const canManage = hasPermission('COMPLAINT:MANAGE');
  const canCreate = hasPermission('COMPLAINT:CREATE');
  const canWO = hasPermission('WORK_ORDER:MANAGE');

  const [items, setItems] = useState([]);
  const [statusFilter, setStatusFilter] = useState('');
  const [loading, setLoading] = useState(true);
  const [err, setErr] = useState('');
  const [createOpen, setCreateOpen] = useState(false);
  const [historyModal, setHistoryModal] = useState(null);
  const [historyList, setHistoryList] = useState([]);
  const [form, setForm] = useState({ category: 'ELECTRICAL', priority: 'MEDIUM', title: '', description: '' });

  const load = useCallback(async () => {
    setLoading(true);
    setErr('');
    try {
      const q = statusFilter ? `?status=${statusFilter}` : '';
      setItems(unwrap(await api.get(`/complaints${q}`))?.content || []);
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
      await api.post('/complaints', form);
      toast.success('Complaint ticket registered');
      setCreateOpen(false);
      setForm({ category: 'ELECTRICAL', priority: 'MEDIUM', title: '', description: '' });
      load();
    } catch (e) {
      toast.error(errorMsg(e));
    }
  };

  const changeStatus = async (c, status) => {
    let notes = '';
    if (status === 'RESOLVED' || status === 'CLOSED') {
      notes = prompt(`Enter resolution notes for ${c.ticketNumber}:`, 'Issue resolved and verified') || '';
    }
    try {
      await api.patch(`/complaints/${c.id}/status`, { status, resolutionNotes: notes });
      toast.success(`Complaint marked ${status}`);
      load();
    } catch (e) {
      toast.error(errorMsg(e));
    }
  };

  const createLinkedWorkOrder = async (c) => {
    try {
      await api.post('/work-orders', {
        complaintId: c.id,
        roomId: c.roomId,
        workType: 'CORRECTIVE',
        priority: c.priority,
        title: `Repair: ${c.title}`,
        issueDescription: c.description
      });
      toast.success(`Work order created for ${c.ticketNumber}`);
      load();
    } catch (e) {
      toast.error(errorMsg(e));
    }
  };

  const reopen = async (c) => {
    const comment = prompt('Why does this complaint need to be reopened?', 'Issue still persists');
    if (comment === null) return;
    try {
      await api.post(`/complaints/${c.id}/reopen`, { comment });
      toast.info('Complaint reopened');
      load();
    } catch (e) {
      toast.error(errorMsg(e));
    }
  };

  const sendFeedback = async (c) => {
    const rating = prompt('Rate resolution (1-5):', '5');
    if (!rating) return;
    const comment = prompt('Optional feedback comment:', 'Resolved promptly') || '';
    try {
      await api.post(`/complaints/${c.id}/feedback`, { rating: Number(rating), comment });
      toast.success('Feedback submitted');
      load();
    } catch (e) {
      toast.error(errorMsg(e));
    }
  };

  const viewHistory = async (c) => {
    setHistoryModal(c);
    try {
      setHistoryList(unwrap(await api.get(`/complaints/${c.id}/history`)) || []);
    } catch {
      setHistoryList([]);
    }
  };

  return (
    <div className="space-y-6">
      <PageHeader
        title="Complaints &amp; Service Desk"
        badge="Open → Assigned → In Progress → Resolved → Closed"
        subtitle="Track service requests, status history, work-order linkage and resident feedback"
        actions={
          <div className="flex gap-2">
            <select value={statusFilter} onChange={(e) => setStatusFilter(e.target.value)} className="os-select w-40">
              <option value="">All Statuses</option>
              <option value="OPEN">Open</option>
              <option value="ASSIGNED">Assigned</option>
              <option value="IN_PROGRESS">In Progress</option>
              <option value="RESOLVED">Resolved</option>
              <option value="CLOSED">Closed</option>
              <option value="REOPENED">Reopened</option>
            </select>
            {canCreate && (
              <button onClick={() => setCreateOpen(true)} className="btn-primary">
                <Plus className="w-4 h-4" /> Raise Complaint
              </button>
            )}
          </div>
        }
      />

      {loading ? <LoadingSkeleton /> : err ? <ErrorBanner message={err} onRetry={load} /> : items.length === 0 ? (
        <EmptyState title="No complaints" description="No complaints match your current filter." />
      ) : (
        <div className="grid gap-3">
          {items.map((c) => (
            <div key={c.id} className="erp-card p-4 flex flex-col lg:flex-row lg:items-center justify-between gap-4 text-xs">
              <div className="space-y-1.5">
                <div className="flex items-center gap-2.5 flex-wrap">
                  <MessageSquareWarning className="w-4 h-4 text-[#E6B94D]" />
                  <span className="font-mono font-bold text-[#21865B]">{c.ticketNumber}</span>
                  <span className="text-sm font-bold text-[#253238]">{c.title}</span>
                  <StatusBadge status={c.priority} />
                  <StatusBadge status={c.status} />
                  <span className="px-2 py-0.5 rounded bg-[#F5F7F6] border border-[#E5E9E7] font-mono text-[10px]">{c.category}</span>
                </div>
                <p className="text-[#718096]">{c.description}</p>
                {c.resolutionNotes && <p className="text-[#21865B] font-medium"><strong>Resolution:</strong> {c.resolutionNotes}</p>}
                {c.feedbackRating && <p className="text-[#8D6910]">Rating: {c.feedbackRating}/5 — {c.feedbackComment}</p>}
              </div>

              <div className="flex flex-wrap items-center gap-2 shrink-0">
                <button onClick={() => viewHistory(c)} className="btn-secondary py-1.5 px-2.5 text-[11px]"><History className="w-3.5 h-3.5" /> Timeline</button>
                {canWO && ['OPEN', 'REOPENED', 'ASSIGNED'].includes(c.status) && (
                  <button onClick={() => createLinkedWorkOrder(c)} className="btn-secondary py-1.5 px-2.5 text-[11px] text-[#21865B]"><Wrench className="w-3.5 h-3.5" /> Spawn Work Order</button>
                )}
                {canManage && ['OPEN', 'ASSIGNED', 'REOPENED'].includes(c.status) && (
                  <button onClick={() => changeStatus(c, 'IN_PROGRESS')} className="btn-secondary py-1.5 px-2.5 text-[11px]">Start</button>
                )}
                {canManage && ['OPEN', 'ASSIGNED', 'IN_PROGRESS', 'REOPENED'].includes(c.status) && (
                  <button onClick={() => changeStatus(c, 'RESOLVED')} className="btn-primary py-1.5 px-2.5 text-[11px]">Resolve</button>
                )}
                {canManage && c.status === 'RESOLVED' && (
                  <button onClick={() => changeStatus(c, 'CLOSED')} className="btn-secondary py-1.5 px-2.5 text-[11px]">Close</button>
                )}
                {canCreate && ['RESOLVED', 'CLOSED'].includes(c.status) && (
                  <>
                    <button onClick={() => reopen(c)} className="btn-danger py-1.5 px-2.5 text-[11px]"><RotateCcw className="w-3 h-3" /> Reopen</button>
                    {!c.feedbackRating && <button onClick={() => sendFeedback(c)} className="btn-secondary py-1.5 px-2.5 text-[11px] text-[#8D6910]"><Star className="w-3 h-3" /> Rate</button>}
                  </>
                )}
              </div>
            </div>
          ))}
        </div>
      )}

      <Modal open={createOpen} onClose={() => setCreateOpen(false)} title="Submit Service Complaint">
        <form onSubmit={handleCreate} className="space-y-3 text-xs">
          <div className="grid grid-cols-2 gap-3">
            <div>
              <label className="block font-semibold mb-1">Category</label>
              <select value={form.category} onChange={(e) => setForm({ ...form, category: e.target.value })} className="os-select">
                <option value="ELECTRICAL">ELECTRICAL</option><option value="PLUMBING">PLUMBING</option>
                <option value="FURNITURE">FURNITURE</option><option value="INTERNET">INTERNET / WI-FI</option>
                <option value="CLEANING">CLEANING</option><option value="MESS">MESS</option><option value="OTHER">OTHER</option>
              </select>
            </div>
            <div>
              <label className="block font-semibold mb-1">Priority</label>
              <select value={form.priority} onChange={(e) => setForm({ ...form, priority: e.target.value })} className="os-select">
                <option value="LOW">LOW</option><option value="MEDIUM">MEDIUM</option><option value="HIGH">HIGH</option><option value="URGENT">URGENT</option>
              </select>
            </div>
          </div>
          <div><label className="block font-semibold mb-1">Title</label><input required value={form.title} onChange={(e) => setForm({ ...form, title: e.target.value })} className="os-input" /></div>
          <div><label className="block font-semibold mb-1">Description</label><textarea required rows={3} value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} className="os-input" /></div>
          <div className="flex justify-end gap-2 pt-2"><button type="button" onClick={() => setCreateOpen(false)} className="btn-secondary">Cancel</button><button type="submit" className="btn-primary">Submit Ticket</button></div>
        </form>
      </Modal>

      <Modal open={Boolean(historyModal)} onClose={() => setHistoryModal(null)} title={`Status Timeline — ${historyModal?.ticketNumber}`}>
        <div className="space-y-2.5 text-xs">
          {historyList.map((h) => (
            <div key={h.id} className="p-3 rounded-lg bg-[#F5F7F6] border border-[#E5E9E7] flex justify-between items-start">
              <div>
                <p className="font-semibold text-[#253238]">{h.fromStatus ? `${h.fromStatus} → ` : ''}{h.toStatus}</p>
                {h.comment && <p className="text-[#718096] mt-0.5">{h.comment}</p>}
              </div>
              <span className="font-mono text-[10px] text-[#718096]">{h.changedAt?.slice(0, 19).replace('T', ' ')}</span>
            </div>
          ))}
        </div>
      </Modal>
    </div>
  );
}
