import React, { useState, useEffect, useCallback } from 'react';
import { CalendarCheck, Check, X, Clock } from 'lucide-react';
import api, { unwrap, errorMsg } from '../api/client';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import { PageHeader, StatusBadge, LoadingSkeleton, ErrorBanner } from '../components/ui';

export default function AttendancePage() {
  const { hasPermission } = useAuth();
  const toast = useToast();
  const canManage = hasPermission('ATTENDANCE:MANAGE');
  const [date, setDate] = useState(() => new Date().toISOString().slice(0, 10));
  const [records, setRecords] = useState([]);
  const [residents, setResidents] = useState([]);
  const [loading, setLoading] = useState(true);
  const [err, setErr] = useState('');

  const load = useCallback(async () => {
    setLoading(true);
    setErr('');
    try {
      const attRes = unwrap(await api.get(`/attendance?date=${date}`));
      setRecords(attRes || []);
      if (canManage) {
        const resPage = unwrap(await api.get('/residents?size=100'));
        setResidents(resPage?.content || []);
      }
    } catch (e) {
      setErr(errorMsg(e));
    } finally {
      setLoading(false);
    }
  }, [date, canManage]);

  useEffect(() => { load(); }, [load]);

  const mark = async (residentId, status) => {
    try {
      await api.post('/attendance', { residentId, attendanceDate: date, status });
      toast.success(`Marked ${status}`);
      load();
    } catch (e) {
      toast.error(errorMsg(e));
    }
  };

  if (loading) return <LoadingSkeleton rows={6} />;
  if (err) return <ErrorBanner message={err} onRetry={load} />;

  const statusByResident = Object.fromEntries(records.map((r) => [r.residentId, r]));

  return (
    <div className="space-y-6">
      <PageHeader
        title="Attendance Management"
        badge={canManage ? 'Warden & Admin Register' : 'My Attendance'}
        subtitle="Date-wise attendance recording, history and resident indicators"
        actions={
          canManage && (
            <input type="date" value={date} onChange={(e) => setDate(e.target.value)} className="os-input w-44" />
          )
        }
      />

      {canManage ? (
        <div className="erp-panel overflow-hidden">
          <table className="w-full text-left text-xs">
            <thead>
              <tr className="border-b border-[#E5E9E7] text-[#718096] bg-[#F5F7F6]">
                <th className="py-3 px-4">Resident</th>
                <th className="py-3 px-4">Room</th>
                <th className="py-3 px-4">Status ({date})</th>
                <th className="py-3 px-4 text-right">Mark Attendance</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-[#E5E9E7]">
              {residents.map((res) => {
                const rec = statusByResident[res.id];
                return (
                  <tr key={res.id} className="hover:bg-[#F5F7F6]/60">
                    <td className="py-3 px-4">
                      <p className="font-semibold text-[#253238]">{res.fullName}</p>
                      <p className="font-mono text-[11px] text-[#718096]">{res.residentCode}</p>
                    </td>
                    <td className="py-3 px-4 font-mono text-[#253238]">{res.activeRoomNumber || '—'}</td>
                    <td className="py-3 px-4">
                      {rec ? <StatusBadge status={rec.status} /> : <span className="text-[#718096]">Not marked</span>}
                    </td>
                    <td className="py-3 px-4 text-right space-x-1.5">
                      <button onClick={() => mark(res.id, 'PRESENT')} className="btn-secondary py-1 px-2.5 text-[11px] text-[#21865B]"><Check className="w-3 h-3" /> Present</button>
                      <button onClick={() => mark(res.id, 'LATE')} className="btn-secondary py-1 px-2.5 text-[11px] text-[#8D6910]"><Clock className="w-3 h-3" /> Late</button>
                      <button onClick={() => mark(res.id, 'ABSENT')} className="btn-danger py-1 px-2.5 text-[11px]"><X className="w-3 h-3" /> Absent</button>
                    </td>
                  </tr>
                );
              })}
            </tbody>
          </table>
        </div>
      ) : (
        <div className="erp-panel p-5 space-y-2.5">
          {records.map((r) => (
            <div key={r.id} className="flex items-center justify-between p-3 rounded-lg bg-[#F5F7F6] border border-[#E5E9E7] text-xs">
              <div className="flex items-center gap-3">
                <CalendarCheck className="w-4 h-4 text-[#21865B]" />
                <span className="font-mono text-[#253238] font-semibold">{r.attendanceDate}</span>
                {r.remarks && <span className="text-[#718096]">— {r.remarks}</span>}
              </div>
              <StatusBadge status={r.status} />
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
