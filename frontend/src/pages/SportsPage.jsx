import React, { useState, useEffect, useCallback } from 'react';
import { Trophy, Plus, Users, Dumbbell } from 'lucide-react';
import api, { unwrap, errorMsg } from '../api/client';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import { PageHeader, StatusBadge, LoadingSkeleton, ErrorBanner, Modal } from '../components/ui';

export default function SportsPage() {
  const { hasPermission } = useAuth();
  const toast = useToast();
  const canManage = hasPermission('SPORTS:MANAGE');

  const [facilities, setFacilities] = useState([]);
  const [equipment, setEquipment] = useState([]);
  const [teams, setTeams] = useState([]);
  const [activities, setActivities] = useState([]);
  const [loading, setLoading] = useState(true);
  const [err, setErr] = useState('');
  const [actModal, setActModal] = useState(false);
  const [actForm, setActForm] = useState({ title: '', activityType: 'PRACTICE', facilityId: '', teamId: '', scheduledDate: new Date().toISOString().slice(0, 10), startTime: '17:00', endTime: '18:30', description: '' });

  const load = useCallback(async () => {
    setLoading(true);
    setErr('');
    try {
      const [f, eq, t, a] = await Promise.all([
        api.get('/sports/facilities'),
        api.get('/sports/equipment'),
        api.get('/sports/teams'),
        api.get('/sports/activities')
      ]);
      setFacilities(unwrap(f) || []);
      setEquipment(unwrap(eq) || []);
      setTeams(unwrap(t) || []);
      setActivities(unwrap(a) || []);
    } catch (e) {
      setErr(errorMsg(e));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => { load(); }, [load]);

  const joinActivity = async (id) => {
    try {
      await api.post(`/sports/activities/${id}/participate`, {});
      toast.success('Registered for sports activity');
    } catch (e) {
      toast.error(errorMsg(e));
    }
  };

  const createActivity = async (e) => {
    e.preventDefault();
    try {
      await api.post('/sports/activities', {
        ...actForm,
        facilityId: actForm.facilityId ? Number(actForm.facilityId) : null,
        teamId: actForm.teamId ? Number(actForm.teamId) : null
      });
      toast.success('Sports activity scheduled');
      setActModal(false);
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
        title="Sports Arena &amp; Equipment"
        badge="Grounds • Courts • Teams • Competitions"
        subtitle="Manage hostel sports facilities, equipment availability, practice schedules and competitions"
        actions={
          canManage && (
            <button onClick={() => setActModal(true)} className="btn-primary">
              <Plus className="w-4 h-4" /> Schedule Activity
            </button>
          )
        }
      />

      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        <div className="erp-panel p-5 space-y-3">
          <h3 className="text-sm font-semibold text-[#253238] flex items-center gap-2"><Trophy className="w-4 h-4 text-[#E6B94D]" /> Facilities</h3>
          {facilities.map((f) => (
            <div key={f.id} className="erp-card-muted p-3 text-xs flex justify-between items-center">
              <div>
                <p className="font-semibold text-[#253238]">{f.name}</p>
                <p className="text-[#718096]">{f.facilityType} • {f.location} (Cap: {f.capacity})</p>
              </div>
              <StatusBadge status={f.status} />
            </div>
          ))}
        </div>

        <div className="erp-panel p-5 space-y-3">
          <h3 className="text-sm font-semibold text-[#253238] flex items-center gap-2"><Dumbbell className="w-4 h-4 text-[#21865B]" /> Equipment Pool</h3>
          {equipment.map((eq) => (
            <div key={eq.id} className="erp-card-muted p-3 text-xs flex justify-between items-center">
              <div>
                <p className="font-semibold text-[#253238]">{eq.name}</p>
                <p className="font-mono text-[11px] text-[#718096]">{eq.equipmentCode} • {eq.conditionStatus}</p>
              </div>
              <span className="font-mono font-bold text-[#21865B]">{eq.availableQuantity}/{eq.totalQuantity}</span>
            </div>
          ))}
        </div>

        <div className="erp-panel p-5 space-y-3">
          <h3 className="text-sm font-semibold text-[#253238] flex items-center gap-2"><Users className="w-4 h-4 text-[#172B35]" /> Hostel Teams</h3>
          {teams.map((t) => (
            <div key={t.id} className="erp-card-muted p-3 text-xs">
              <p className="font-semibold text-[#253238]">{t.name}</p>
              <p className="text-[#718096]">{t.sportType} • Coach: {t.coachName || 'TBD'}</p>
            </div>
          ))}
        </div>
      </div>

      <div className="erp-panel p-5 space-y-3">
        <h3 className="text-sm font-semibold text-[#253238]">Practice Schedules &amp; Competitions</h3>
        <div className="grid md:grid-cols-2 gap-3">
          {activities.map((a) => (
            <div key={a.id} className="erp-card-muted p-4 flex items-center justify-between gap-3 text-xs">
              <div>
                <div className="flex items-center gap-2">
                  <span className="font-bold text-[#253238] text-sm">{a.title}</span>
                  <StatusBadge status={a.activityType} />
                </div>
                <p className="text-[#718096] mt-1">{a.description}</p>
                <p className="font-mono text-[#21865B] font-medium mt-1.5">
                  {a.scheduledDate} • {a.startTime?.slice(0, 5)}–{a.endTime?.slice(0, 5)} {a.facility ? `@ ${a.facility.name}` : ''}
                </p>
              </div>
              <button onClick={() => joinActivity(a.id)} className="btn-primary py-1.5 px-3 text-xs shrink-0">Join</button>
            </div>
          ))}
        </div>
      </div>

      <Modal open={actModal} onClose={() => setActModal(false)} title="Schedule Sports Activity">
        <form onSubmit={createActivity} className="space-y-3 text-xs">
          <div><label className="block font-semibold mb-1">Title</label><input required value={actForm.title} onChange={(e) => setActForm({ ...actForm, title: e.target.value })} className="os-input" /></div>
          <div className="grid grid-cols-2 gap-3">
            <div><label className="block font-semibold mb-1">Type</label><select value={actForm.activityType} onChange={(e) => setActForm({ ...actForm, activityType: e.target.value })} className="os-select"><option value="PRACTICE">PRACTICE</option><option value="COMPETITION">COMPETITION</option><option value="TOURNAMENT">TOURNAMENT</option></select></div>
            <div><label className="block font-semibold mb-1">Facility</label><select value={actForm.facilityId} onChange={(e) => setActForm({ ...actForm, facilityId: e.target.value })} className="os-select"><option value="">-- Any --</option>{facilities.map((f) => <option key={f.id} value={f.id}>{f.name}</option>)}</select></div>
          </div>
          <div className="grid grid-cols-3 gap-2">
            <div><label className="block font-semibold mb-1">Date</label><input required type="date" value={actForm.scheduledDate} onChange={(e) => setActForm({ ...actForm, scheduledDate: e.target.value })} className="os-input" /></div>
            <div><label className="block font-semibold mb-1">Start</label><input required type="time" value={actForm.startTime} onChange={(e) => setActForm({ ...actForm, startTime: e.target.value })} className="os-input" /></div>
            <div><label className="block font-semibold mb-1">End</label><input required type="time" value={actForm.endTime} onChange={(e) => setActForm({ ...actForm, endTime: e.target.value })} className="os-input" /></div>
          </div>
          <div><label className="block font-semibold mb-1">Description</label><textarea rows={2} value={actForm.description} onChange={(e) => setActForm({ ...actForm, description: e.target.value })} className="os-input" /></div>
          <div className="flex justify-end gap-2 pt-2"><button type="button" onClick={() => setActModal(false)} className="btn-secondary">Cancel</button><button type="submit" className="btn-primary">Schedule</button></div>
        </form>
      </Modal>
    </div>
  );
}
