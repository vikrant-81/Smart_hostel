import React, { useState, useEffect, useCallback } from 'react';
import { Plus, Search, Eye } from 'lucide-react';
import api, { unwrap, errorMsg } from '../api/client';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import { formatHostelLabel } from '../utils/hostels';
import { PageHeader, StatusBadge, LoadingSkeleton, ErrorBanner, Modal, EmptyState } from '../components/ui';

export default function ResidentsPage() {
  const { hasPermission } = useAuth();
  const toast = useToast();
  const [items, setItems] = useState([]);
  const [hostels, setHostels] = useState([]);
  const [q, setQ] = useState('');
  const [hostelFilter, setHostelFilter] = useState('');
  const [yearFilter, setYearFilter] = useState('');
  const [loading, setLoading] = useState(true);
  const [err, setErr] = useState('');
  const [selected, setSelected] = useState(null);
  const [allocHistory, setAllocHistory] = useState([]);
  const [createOpen, setCreateOpen] = useState(false);
  const [form, setForm] = useState({
    residentCode: '', firstName: '', lastName: '', email: '', phone: '',
    gender: 'MALE', academicYear: 1, program: 'B.Tech CSE', department: 'Computer Science',
    rollNumber: '', guardianName: '', guardianPhone: '', assignedHostelId: ''
  });

  const canManage = hasPermission('RESIDENT:MANAGE');

  const load = useCallback(async () => {
    setLoading(true);
    setErr('');
    try {
      const params = new URLSearchParams({ size: '50' });
      if (q.trim()) params.set('q', q.trim());
      if (hostelFilter) params.set('hostelId', hostelFilter);
      if (yearFilter) params.set('year', yearFilter);
      const [resData, hData] = await Promise.all([
        api.get(`/residents?${params.toString()}`),
        api.get('/hostels')
      ]);
      setItems(unwrap(resData)?.content || []);
      setHostels(unwrap(hData) || []);
    } catch (e) {
      setErr(errorMsg(e));
    } finally {
      setLoading(false);
    }
  }, [q, hostelFilter, yearFilter]);

  useEffect(() => { load(); }, [load]);

  const inspectResident = async (r) => {
    setSelected(r);
    try {
      setAllocHistory(unwrap(await api.get(`/residents/${r.id}/allocations`)) || []);
    } catch {
      setAllocHistory([]);
    }
  };

  const handleCreate = async (e) => {
    e.preventDefault();
    try {
      await api.post('/residents', {
        ...form,
        academicYear: Number(form.academicYear),
        assignedHostelId: form.assignedHostelId ? Number(form.assignedHostelId) : null
      });
      toast.success('Resident registered and login account provisioned');
      setCreateOpen(false);
      setForm({
        residentCode: '', firstName: '', lastName: '', email: '', phone: '',
        gender: 'MALE', academicYear: 1, program: 'B.Tech CSE', department: 'Computer Science',
        rollNumber: '', guardianName: '', guardianPhone: '', assignedHostelId: ''
      });
      load();
    } catch (err) {
      toast.error(errorMsg(err));
    }
  };

  return (
    <div className="space-y-6">
      <PageHeader
        title="Resident Directory"
        badge="Shared Identity Hub"
        subtitle="Centralized resident profiles linked to accommodation, attendance, services and finance"
        actions={
          canManage && (
            <button onClick={() => setCreateOpen(true)} className="btn-primary">
              <Plus className="w-4 h-4" /> Register Resident
            </button>
          )
        }
      />

      {/* Search & Filter */}
      <div className="erp-panel p-4 flex flex-col sm:flex-row gap-3">
        <div className="relative flex-1">
          <Search className="w-4 h-4 text-[#718096] absolute left-3.5 top-1/2 -translate-y-1/2" />
          <input
            value={q}
            onChange={(e) => setQ(e.target.value)}
            placeholder="Search by name, resident code, or roll number..."
            className="os-input pl-10"
          />
        </div>
        <select value={hostelFilter} onChange={(e) => setHostelFilter(e.target.value)} className="os-select sm:w-64">
          <option value="">All Hostels</option>
          {hostels.map((h) => (
            <option key={h.id} value={h.id}>{formatHostelLabel(h.name, h.hostelType)}</option>
          ))}
        </select>
        <select value={yearFilter} onChange={(e) => setYearFilter(e.target.value)} className="os-select sm:w-44">
          <option value="">All Years</option>
          <option value="1">1st Year</option>
          <option value="2">2nd Year</option>
          <option value="3">3rd Year</option>
          <option value="4">4th Year</option>
        </select>
      </div>

      {loading ? (
        <LoadingSkeleton rows={6} />
      ) : err ? (
        <ErrorBanner message={err} onRetry={load} />
      ) : items.length === 0 ? (
        <EmptyState title="No matching residents" description="Adjust search filters or register a new resident." />
      ) : (
        <div className="erp-panel overflow-hidden">
          <div className="overflow-x-auto">
            <table className="w-full text-left text-xs">
              <thead>
                <tr className="border-b border-[#E5E9E7] text-[#718096] bg-[#F5F7F6]">
                  <th className="py-3 px-4">Resident</th>
                  <th className="py-3 px-4">Academic</th>
                  <th className="py-3 px-4">Hostel / Room / Bed</th>
                  <th className="py-3 px-4">Contact</th>
                  <th className="py-3 px-4">Eligibility</th>
                  <th className="py-3 px-4 text-right">Inspect</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-[#E5E9E7]">
                {items.map((r) => (
                  <tr key={r.id} className="hover:bg-[#F5F7F6]/60">
                    <td className="py-3 px-4">
                      <p className="font-semibold text-[#253238]">{r.fullName}</p>
                      <p className="font-mono text-[11px] text-[#21865B]">{r.residentCode} • {r.rollNumber}</p>
                    </td>
                    <td className="py-3 px-4">
                      <p className="text-[#253238]">Year {r.academicYear} • {r.program}</p>
                      <p className="text-[11px] text-[#718096]">{r.department}</p>
                    </td>
                    <td className="py-3 px-4 font-mono text-[#253238]">
                      {r.activeRoomNumber ? `${formatHostelLabel(r.activeHostelName)} • ${r.activeRoomNumber}/${r.activeBedNumber}` : <span className="text-[#718096]">Unallocated</span>}
                    </td>
                    <td className="py-3 px-4">
                      <p className="text-[#253238]">{r.phone}</p>
                      <p className="text-[11px] text-[#718096]">{r.email}</p>
                    </td>
                    <td className="py-3 px-4"><StatusBadge status={r.eligibilityStatus} /></td>
                    <td className="py-3 px-4 text-right">
                      <button onClick={() => inspectResident(r)} className="btn-secondary py-1.5 px-2.5 text-[11px]">
                        <Eye className="w-3.5 h-3.5" /> Details
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}

      {/* Details Modal */}
      <Modal open={Boolean(selected)} onClose={() => setSelected(null)} title={selected?.fullName || 'Resident Details'} maxWidth="max-w-2xl">
        {selected && (
          <div className="space-y-4 text-xs">
            <div className="grid sm:grid-cols-2 gap-3 erp-card-muted p-4">
              <div><span className="text-[#718096]">Resident Code:</span> <span className="font-mono font-semibold text-[#253238] ml-1">{selected.residentCode}</span></div>
              <div><span className="text-[#718096]">Roll Number:</span> <span className="font-mono text-[#253238] ml-1">{selected.rollNumber}</span></div>
              <div><span className="text-[#718096]">Academic Year:</span> <span className="text-[#253238] ml-1">Year {selected.academicYear}</span></div>
              <div><span className="text-[#718096]">Program:</span> <span className="text-[#253238] ml-1">{selected.program}</span></div>
              <div><span className="text-[#718096]">Guardian:</span> <span className="text-[#253238] ml-1">{selected.guardianName} ({selected.guardianPhone})</span></div>
              <div><span className="text-[#718096]">Current Room:</span> <span className="text-[#21865B] font-semibold ml-1">{selected.activeRoomNumber ? `${formatHostelLabel(selected.activeHostelName)} • ${selected.activeRoomNumber}/${selected.activeBedNumber}` : 'None'}</span></div>
            </div>
            <div>
              <h4 className="font-semibold text-[#253238] mb-2">Allocation History</h4>
              {allocHistory.length === 0 ? (
                <p className="text-[#718096]">No allocation records.</p>
              ) : (
                <div className="space-y-2">
                  {allocHistory.map((a) => (
                    <div key={a.id} className="flex items-center justify-between p-2.5 rounded-lg bg-[#F5F7F6] border border-[#E5E9E7]">
                      <div>
                        <p className="font-mono text-[#253238]">{formatHostelLabel(a.hostelName)} • {a.roomNumber} / {a.bedNumber}</p>
                        {a.transferReason && <p className="text-[11px] text-[#718096]">{a.transferReason}</p>}
                      </div>
                      <StatusBadge status={a.status} />
                    </div>
                  ))}
                </div>
              )}
            </div>
          </div>
        )}
      </Modal>

      {/* Register Modal */}
      <Modal open={createOpen} onClose={() => setCreateOpen(false)} title="Register New Resident" maxWidth="max-w-2xl">
        <form onSubmit={handleCreate} className="grid sm:grid-cols-2 gap-3.5 text-xs">
          <div><label className="block font-semibold mb-1">Resident Code</label><input required value={form.residentCode} onChange={(e) => setForm({ ...form, residentCode: e.target.value })} placeholder="RES-2026-010" className="os-input" /></div>
          <div><label className="block font-semibold mb-1">Roll Number</label><input required value={form.rollNumber} onChange={(e) => setForm({ ...form, rollNumber: e.target.value })} placeholder="2300640100999" className="os-input" /></div>
          <div><label className="block font-semibold mb-1">First Name</label><input required value={form.firstName} onChange={(e) => setForm({ ...form, firstName: e.target.value })} className="os-input" /></div>
          <div><label className="block font-semibold mb-1">Last Name</label><input required value={form.lastName} onChange={(e) => setForm({ ...form, lastName: e.target.value })} className="os-input" /></div>
          <div><label className="block font-semibold mb-1">Email</label><input required type="email" value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} className="os-input" /></div>
          <div><label className="block font-semibold mb-1">Phone</label><input required value={form.phone} onChange={(e) => setForm({ ...form, phone: e.target.value })} className="os-input" /></div>
          <div>
            <label className="block font-semibold mb-1">Gender</label>
            <select value={form.gender} onChange={(e) => setForm({ ...form, gender: e.target.value })} className="os-select">
              <option value="MALE">MALE</option><option value="FEMALE">FEMALE</option><option value="OTHER">OTHER</option>
            </select>
          </div>
          <div>
            <label className="block font-semibold mb-1">Academic Year (1–4)</label>
            <select value={form.academicYear} onChange={(e) => setForm({ ...form, academicYear: e.target.value })} className="os-select">
              <option value="1">1st Year</option><option value="2">2nd Year</option><option value="3">3rd Year</option><option value="4">4th Year</option>
            </select>
          </div>
          <div><label className="block font-semibold mb-1">Program</label><input required value={form.program} onChange={(e) => setForm({ ...form, program: e.target.value })} className="os-input" /></div>
          <div><label className="block font-semibold mb-1">Department</label><input required value={form.department} onChange={(e) => setForm({ ...form, department: e.target.value })} className="os-input" /></div>
          <div><label className="block font-semibold mb-1">Guardian Name</label><input required value={form.guardianName} onChange={(e) => setForm({ ...form, guardianName: e.target.value })} className="os-input" /></div>
          <div><label className="block font-semibold mb-1">Guardian Phone</label><input required value={form.guardianPhone} onChange={(e) => setForm({ ...form, guardianPhone: e.target.value })} className="os-input" /></div>
          <div className="sm:col-span-2">
            <label className="block font-semibold mb-1">Assigned Hostel</label>
            <select value={form.assignedHostelId} onChange={(e) => setForm({ ...form, assignedHostelId: e.target.value })} className="os-select">
              <option value="">-- Optional --</option>
              {hostels.map((h) => <option key={h.id} value={h.id}>{formatHostelLabel(h.name, h.hostelType)}</option>)}
            </select>
          </div>
          <div className="sm:col-span-2 flex justify-end gap-2 pt-2">
            <button type="button" onClick={() => setCreateOpen(false)} className="btn-secondary">Cancel</button>
            <button type="submit" className="btn-primary">Register Resident</button>
          </div>
        </form>
      </Modal>
    </div>
  );
}
