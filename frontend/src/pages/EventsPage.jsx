import React, { useState, useEffect, useCallback } from 'react';
import { CalendarDays, Plus, MapPin, Users } from 'lucide-react';
import api, { unwrap, errorMsg } from '../api/client';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import { PageHeader, StatusBadge, LoadingSkeleton, ErrorBanner, Modal } from '../components/ui';

export default function EventsPage() {
  const { hasPermission } = useAuth();
  const toast = useToast();
  const canManage = hasPermission('EVENT:MANAGE');
  const canRegister = hasPermission('EVENT:REGISTER');

  const [events, setEvents] = useState([]);
  const [loading, setLoading] = useState(true);
  const [err, setErr] = useState('');
  const [createOpen, setCreateOpen] = useState(false);
  const [form, setForm] = useState({ title: '', category: 'Technical', description: '', venue: 'Main Auditorium', eventDate: '', startTime: '10:00', endTime: '13:00', capacity: 50, capacityPolicy: 'BLOCK', announcement: '' });

  const load = useCallback(async () => {
    setLoading(true);
    setErr('');
    try {
      setEvents(unwrap(await api.get('/events')) || []);
    } catch (e) {
      setErr(errorMsg(e));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => { load(); }, [load]);

  const register = async (eventId) => {
    try {
      const res = unwrap(await api.post('/registrations', { eventId }));
      toast.success(`Registration status: ${res.status}`);
      load();
    } catch (e) {
      toast.error(errorMsg(e));
    }
  };

  const handleCreate = async (e) => {
    e.preventDefault();
    try {
      await api.post('/events', { ...form, capacity: Number(form.capacity) });
      toast.success('Event published');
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
        title="Events &amp; Activities Hub"
        badge="Capacity • Waitlist • Announcements"
        subtitle="Hostel cultural, technical and community events with duplicate & capacity enforcement"
        actions={
          canManage && (
            <button onClick={() => setCreateOpen(true)} className="btn-primary">
              <Plus className="w-4 h-4" /> Create Event
            </button>
          )
        }
      />

      <div className="grid md:grid-cols-2 lg:grid-cols-3 gap-4">
        {events.map((ev) => {
          const pct = Math.min(100, Math.round((ev.registeredCount / Math.max(1, ev.capacity)) * 100));
          return (
            <div key={ev.id} className="erp-card p-5 flex flex-col justify-between space-y-4 text-xs">
              <div className="space-y-2">
                <div className="flex items-center justify-between gap-2">
                  <span className="px-2 py-0.5 rounded bg-[#EAF5F0] text-[#21865B] font-semibold">{ev.category}</span>
                  <StatusBadge status={ev.myRegistrationStatus || ev.status} />
                </div>
                <h3 className="text-base font-bold text-[#253238]">{ev.title}</h3>
                <p className="text-[#718096] leading-relaxed">{ev.description}</p>
                {ev.announcement && (
                  <p className="p-2.5 rounded-lg bg-[#FDF7E7] border border-[#E6B94D]/40 text-[#8D6910] text-[11px] font-medium">{ev.announcement}</p>
                )}
              </div>

              <div className="space-y-3">
                <div className="space-y-1 font-mono text-[11px] text-[#718096]">
                  <p className="flex items-center gap-1.5"><CalendarDays className="w-3.5 h-3.5 text-[#21865B]" /> {ev.eventDate} • {ev.startTime?.slice(0, 5)}–{ev.endTime?.slice(0, 5)}</p>
                  <p className="flex items-center gap-1.5"><MapPin className="w-3.5 h-3.5 text-[#172B35]" /> {ev.venue}</p>
                </div>

                <div>
                  <div className="flex justify-between text-[11px] mb-1">
                    <span className="text-[#718096] flex items-center gap-1"><Users className="w-3 h-3" /> {ev.registeredCount} / {ev.capacity} registered</span>
                    <span className="font-mono text-[#718096]">Policy: {ev.capacityPolicy}</span>
                  </div>
                  <div className="h-2 rounded-full bg-[#F5F7F6] border border-[#E5E9E7] overflow-hidden">
                    <div className="h-full bg-[#21865B]" style={{ width: `${pct}%` }} />
                  </div>
                </div>

                {canRegister && (
                  <button
                    disabled={Boolean(ev.myRegistrationStatus && ev.myRegistrationStatus !== 'CANCELLED')}
                    onClick={() => register(ev.id)}
                    className="btn-primary w-full"
                  >
                    {ev.myRegistrationStatus && ev.myRegistrationStatus !== 'CANCELLED'
                      ? `Status: ${ev.myRegistrationStatus}`
                      : ev.registeredCount >= ev.capacity && ev.capacityPolicy === 'WAITLIST'
                      ? 'Join Waitlist'
                      : 'Register Now'}
                  </button>
                )}
              </div>
            </div>
          );
        })}
      </div>

      <Modal open={createOpen} onClose={() => setCreateOpen(false)} title="Create Hostel Event">
        <form onSubmit={handleCreate} className="space-y-3 text-xs">
          <div><label className="block font-semibold mb-1">Title</label><input required value={form.title} onChange={(e) => setForm({ ...form, title: e.target.value })} className="os-input" /></div>
          <div className="grid grid-cols-2 gap-3">
            <div><label className="block font-semibold mb-1">Category</label><input required value={form.category} onChange={(e) => setForm({ ...form, category: e.target.value })} className="os-input" /></div>
            <div><label className="block font-semibold mb-1">Venue</label><input required value={form.venue} onChange={(e) => setForm({ ...form, venue: e.target.value })} className="os-input" /></div>
          </div>
          <div className="grid grid-cols-3 gap-2">
            <div><label className="block font-semibold mb-1">Date</label><input required type="date" value={form.eventDate} onChange={(e) => setForm({ ...form, eventDate: e.target.value })} className="os-input" /></div>
            <div><label className="block font-semibold mb-1">Start</label><input required type="time" value={form.startTime} onChange={(e) => setForm({ ...form, startTime: e.target.value })} className="os-input" /></div>
            <div><label className="block font-semibold mb-1">End</label><input required type="time" value={form.endTime} onChange={(e) => setForm({ ...form, endTime: e.target.value })} className="os-input" /></div>
          </div>
          <div className="grid grid-cols-2 gap-3">
            <div><label className="block font-semibold mb-1">Capacity</label><input required type="number" min="1" value={form.capacity} onChange={(e) => setForm({ ...form, capacity: e.target.value })} className="os-input" /></div>
            <div><label className="block font-semibold mb-1">Full Capacity Policy</label><select value={form.capacityPolicy} onChange={(e) => setForm({ ...form, capacityPolicy: e.target.value })} className="os-select"><option value="BLOCK">BLOCK</option><option value="WAITLIST">WAITLIST</option></select></div>
          </div>
          <div><label className="block font-semibold mb-1">Description</label><textarea required rows={2} value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} className="os-input" /></div>
          <div className="flex justify-end gap-2 pt-2"><button type="button" onClick={() => setCreateOpen(false)} className="btn-secondary">Cancel</button><button type="submit" className="btn-primary">Publish Event</button></div>
        </form>
      </Modal>
    </div>
  );
}
