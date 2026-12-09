import React, { useState, useEffect, useCallback } from 'react';
import { Bell, Pin, Plus, CheckCheck } from 'lucide-react';
import api, { unwrap, errorMsg } from '../api/client';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import { PageHeader, StatusBadge, LoadingSkeleton, ErrorBanner, Modal } from '../components/ui';

export default function NoticesPage() {
  const { hasPermission } = useAuth();
  const toast = useToast();
  const canPublish = hasPermission('NOTICE:PUBLISH');

  const [notices, setNotices] = useState([]);
  const [notifications, setNotifications] = useState([]);
  const [loading, setLoading] = useState(true);
  const [err, setErr] = useState('');
  const [modal, setModal] = useState(false);
  const [form, setForm] = useState({ title: '', content: '', category: 'HOSTEL', targetRole: '', pinned: false });

  const load = useCallback(async () => {
    setLoading(true);
    setErr('');
    try {
      const [n1, n2] = await Promise.all([api.get('/notices?size=30'), api.get('/notifications?size=50')]);
      setNotices(unwrap(n1)?.content || []);
      setNotifications(unwrap(n2)?.content || []);
    } catch (e) {
      setErr(errorMsg(e));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => { load(); }, [load]);

  const publish = async (e) => {
    e.preventDefault();
    try {
      await api.post('/notices', form);
      toast.success('Notice published and delivered to Notification Center');
      setModal(false);
      setForm({ title: '', content: '', category: 'HOSTEL', targetRole: '', pinned: false });
      load();
    } catch (e) {
      toast.error(errorMsg(e));
    }
  };

  const markAllRead = async () => {
    try {
      await api.post('/notifications/read-all');
      toast.success('All notifications marked read');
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
        title="Notices &amp; Notification Center"
        badge="In-App Alert Stream"
        subtitle="Centralized hostel notices, workflow updates, deadline reminders and emergency alerts"
        actions={
          <div className="flex gap-2">
            <button onClick={markAllRead} className="btn-secondary"><CheckCheck className="w-4 h-4 text-[#21865B]" /> Mark All Read</button>
            {canPublish && <button onClick={() => setModal(true)} className="btn-primary"><Plus className="w-4 h-4" /> Publish Notice</button>}
          </div>
        }
      />

      <div className="grid lg:grid-cols-2 gap-6">
        <div className="erp-panel p-5 space-y-3">
          <h3 className="text-sm font-semibold text-[#253238]">Hostel Notice Board</h3>
          {notices.map((n) => (
            <div key={n.id} className="erp-card-muted p-4 space-y-1.5 text-xs">
              <div className="flex items-center justify-between">
                <span className="font-bold text-[#253238] flex items-center gap-1.5">
                  {n.pinned && <Pin className="w-3.5 h-3.5 text-[#E6B94D]" />} {n.title}
                </span>
                <StatusBadge status={n.category} />
              </div>
              <p className="text-[#253238] leading-relaxed">{n.content}</p>
              <p className="font-mono text-[10px] text-[#718096]">{n.publishedAt?.slice(0, 16).replace('T', ' ')}</p>
            </div>
          ))}
        </div>

        <div className="erp-panel p-5 space-y-3">
          <h3 className="text-sm font-semibold text-[#253238] flex items-center gap-2"><Bell className="w-4 h-4 text-[#21865B]" /> My Notification Inbox</h3>
          <div className="space-y-2 max-h-[520px] overflow-y-auto text-xs">
            {notifications.map((n) => (
              <div key={n.id} className={`p-3 rounded-lg border ${n.read ? 'bg-[#F5F7F6] border-[#E5E9E7] text-[#718096]' : 'bg-[#EAF5F0] border-[#21865B]/30 text-[#253238]'}`}>
                <div className="flex justify-between font-semibold">
                  <span>{n.title}</span>
                  <StatusBadge status={n.category} />
                </div>
                <p className="mt-1">{n.message}</p>
                <p className="font-mono text-[10px] text-[#718096] mt-1">{n.deliveredAt?.slice(0, 16).replace('T', ' ')}</p>
              </div>
            ))}
          </div>
        </div>
      </div>

      <Modal open={modal} onClose={() => setModal(false)} title="Publish Hostel Notice">
        <form onSubmit={publish} className="space-y-3 text-xs">
          <div><label className="block font-semibold mb-1">Title</label><input required value={form.title} onChange={(e) => setForm({ ...form, title: e.target.value })} className="os-input" /></div>
          <div className="grid grid-cols-2 gap-3">
            <div><label className="block font-semibold mb-1">Category</label><select value={form.category} onChange={(e) => setForm({ ...form, category: e.target.value })} className="os-select"><option value="HOSTEL">HOSTEL</option><option value="MESS">MESS</option><option value="EVENT">EVENT</option><option value="EMERGENCY">EMERGENCY</option><option value="FINANCE">FINANCE</option><option value="MAINTENANCE">MAINTENANCE</option></select></div>
            <div><label className="block font-semibold mb-1">Target Role (Optional)</label><input value={form.targetRole} onChange={(e) => setForm({ ...form, targetRole: e.target.value })} placeholder="All roles if blank" className="os-input" /></div>
          </div>
          <div><label className="block font-semibold mb-1">Message</label><textarea required rows={3} value={form.content} onChange={(e) => setForm({ ...form, content: e.target.value })} className="os-input" /></div>
          <label className="flex items-center gap-2"><input type="checkbox" checked={form.pinned} onChange={(e) => setForm({ ...form, pinned: e.target.checked })} /> Pin to top</label>
          <div className="flex justify-end gap-2 pt-2"><button type="button" onClick={() => setModal(false)} className="btn-secondary">Cancel</button><button type="submit" className="btn-primary">Publish</button></div>
        </form>
      </Modal>
    </div>
  );
}
