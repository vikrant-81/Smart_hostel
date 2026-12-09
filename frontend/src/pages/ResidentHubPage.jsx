import React, { useState, useEffect, useCallback } from 'react';
import { Link } from 'react-router-dom';
import {
  BedDouble, Utensils, Dumbbell, Wallet, Bell, CalendarCheck,
  MessageSquareWarning, CheckCircle2, XCircle, ArrowRight, Flame
} from 'lucide-react';
import api, { unwrap, errorMsg } from '../api/client';
import { useToast } from '../context/ToastContext';
import { formatHostelLabel } from '../utils/hostels';
import { PageHeader, StatCard, StatusBadge, LoadingSkeleton, ErrorBanner } from '../components/ui';

export default function ResidentHubPage() {
  const toast = useToast();
  const [data, setData] = useState(null);
  const [loading, setLoading] = useState(true);
  const [err, setErr] = useState('');

  const load = useCallback(async () => {
    setLoading(true);
    setErr('');
    try {
      setData(unwrap(await api.get('/reports/resident-dashboard')));
    } catch (e) {
      setErr(errorMsg(e));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    load();
  }, [load]);

  const toggleMeal = async (meal) => {
    const cancel = meal.mySelectionStatus === 'SELECTED';
    try {
      await api.post('/meal-selections', { mealId: meal.id, cancel });
      toast.success(cancel ? `${meal.mealType} cancelled` : `${meal.mealType} selected`);
      load();
    } catch (e) {
      toast.error(errorMsg(e));
    }
  };

  if (loading) return <LoadingSkeleton rows={6} />;
  if (err) return <ErrorBanner message={err} onRetry={load} />;
  if (!data) return null;

  const p = data.profile;
  const gym = data.gymAccessNow;
  const wp = data.workoutProgress;

  return (
    <div className="space-y-6">
      <PageHeader
        title={`Welcome, ${p.fullName}`}
        badge={`Year ${p.academicYear} • ${p.residentCode}`}
        subtitle={`${p.program} (${p.department}) • Roll No: ${p.rollNumber}`}
      />

      {/* Personal Snapshot */}
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
        <StatCard
          label="My Room & Bed"
          value={p.activeRoomNumber ? `${p.activeRoomNumber} / ${p.activeBedNumber}` : 'Unassigned'}
          hint={p.activeHostelName ? formatHostelLabel(p.activeHostelName) : 'Contact warden for allotment'}
          icon={BedDouble}
          accent="green"
        />
        <StatCard
          label="Pending Fees"
          value={`₹${Number(data.pendingFeesAmount || 0).toLocaleString()}`}
          hint="Gym & sports included free"
          icon={Wallet}
          accent="cyan"
        />
        <StatCard
          label="Workout Streak"
          value={`${wp.currentStreakDays} Days`}
          hint={`${wp.completedSessions} sessions completed`}
          icon={Flame}
          accent="amber"
        />
        <StatCard
          label="Requests & Alerts"
          value={`${data.openComplaintsCount + data.activeLeavesCount}`}
          hint={`${data.unreadNotifications} unread notifications`}
          icon={Bell}
          accent="green"
        />
      </div>

      {/* Gym Live Access + Today's MessMate Menu */}
      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        <div className="erp-panel p-5 flex flex-col justify-between">
          <div>
            <div className="flex items-center justify-between mb-3">
              <span className="text-xs font-semibold uppercase tracking-wider text-[#718096]">Free Hostel Gym Monitor</span>
              <Dumbbell className="w-4 h-4 text-[#21865B]" />
            </div>
            <div className={`p-4 rounded-lg border ${
              gym.decision === 'ALLOWED'
                ? 'bg-[#EAF5F0] border-[#21865B]/30'
                : 'bg-red-50 border-red-200'
            }`}>
              <div className="flex items-center gap-2.5">
                {gym.decision === 'ALLOWED' ? (
                  <CheckCircle2 className="w-6 h-6 text-[#21865B] shrink-0" />
                ) : (
                  <XCircle className="w-6 h-6 text-red-600 shrink-0" />
                )}
                <div>
                  <p className="text-lg font-bold text-[#253238]">{gym.decision.replace('_', ' ')}</p>
                  <p className="text-xs text-[#718096] font-mono">Checked at {gym.checkedTime?.slice(0, 5)} • Year {gym.academicYear}</p>
                </div>
              </div>
              <p className="text-xs text-[#253238] mt-3">{gym.reason}</p>
            </div>
            <div className="mt-4 text-xs text-[#718096] space-y-1">
              <p>• Morning (06:00–08:00 AM): All years allowed</p>
              <p>• Evening (05:00–08:00 PM): Years 2, 3 &amp; 4 only</p>
              <p className="text-[#21865B] font-semibold">• Free facility — no booking or fee required</p>
            </div>
          </div>
          <Link to="/gym" className="btn-primary mt-5 w-full">
            <span>Open Training &amp; Access Log</span>
            <ArrowRight className="w-4 h-4" />
          </Link>
        </div>

        <div className="lg:col-span-2 erp-panel p-5">
          <div className="flex items-center justify-between mb-4">
            <div>
              <h3 className="text-sm font-semibold text-[#253238] flex items-center gap-2">
                <Utensils className="w-4 h-4 text-[#21865B]" /> Today&apos;s MessMate Menu
              </h3>
              <p className="text-xs text-[#718096]">Select or cancel meals before the configured cutoff deadline</p>
            </div>
            <Link to="/mess" className="text-xs font-semibold text-[#21865B] hover:underline">Full MessMate →</Link>
          </div>
          <div className="grid sm:grid-cols-2 gap-3">
            {(data.todaysMeals || []).map((m) => (
              <div key={m.id} className="erp-card-muted p-3.5 flex flex-col justify-between">
                <div>
                  <div className="flex items-center justify-between">
                    <span className="text-xs font-bold text-[#172B35]">{m.mealType}</span>
                    <StatusBadge status={m.mySelectionStatus || 'NOT_SELECTED'} />
                  </div>
                  <p className="text-xs text-[#253238] mt-2 leading-relaxed">{m.itemsDescription}</p>
                  <p className="text-[11px] font-mono text-[#718096] mt-2">
                    {m.startTime?.slice(0, 5)}–{m.endTime?.slice(0, 5)} • Cutoff {m.selectionDeadline?.slice(11, 16)}
                  </p>
                </div>
                <button
                  disabled={m.deadlinePassed}
                  onClick={() => toggleMeal(m)}
                  className={`mt-3 w-full py-1.5 rounded-lg text-xs font-semibold ${
                    m.mySelectionStatus === 'SELECTED' ? 'btn-secondary' : 'btn-primary'
                  }`}
                >
                  {m.deadlinePassed
                    ? 'Deadline Passed'
                    : m.mySelectionStatus === 'SELECTED'
                    ? 'Cancel Selection'
                    : 'Select Meal'}
                </button>
              </div>
            ))}
          </div>
        </div>
      </div>

      {/* Recent Attendance & Quick Links */}
      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        <div className="erp-panel p-5">
          <h3 className="text-sm font-semibold text-[#253238] flex items-center gap-2 mb-3">
            <CalendarCheck className="w-4 h-4 text-[#21865B]" /> Recent Attendance
          </h3>
          <div className="space-y-2">
            {(data.recentAttendance || []).length === 0 ? (
              <p className="text-xs text-[#718096]">No attendance records yet.</p>
            ) : (
              data.recentAttendance.map((a) => (
                <div key={a.id} className="flex items-center justify-between p-2.5 rounded-lg bg-[#F5F7F6] border border-[#E5E9E7] text-xs">
                  <span className="font-mono text-[#253238]">{a.attendanceDate}</span>
                  <StatusBadge status={a.status} />
                </div>
              ))
            )}
          </div>
        </div>

        <div className="erp-panel p-5">
          <h3 className="text-sm font-semibold text-[#253238] flex items-center gap-2 mb-3">
            <MessageSquareWarning className="w-4 h-4 text-[#E6B94D]" /> Quick Campus Actions
          </h3>
          <div className="grid grid-cols-2 gap-3 text-xs">
            <Link to="/leaves" className="erp-card-muted p-3.5 text-[#253238] font-medium hover:border-[#21865B]">Apply / Track Leave →</Link>
            <Link to="/outpasses" className="erp-card-muted p-3.5 text-[#253238] font-medium hover:border-[#21865B]">Request Outpass →</Link>
            <Link to="/complaints" className="erp-card-muted p-3.5 text-[#253238] font-medium hover:border-[#21865B]">Raise Complaint →</Link>
            <Link to="/events" className="erp-card-muted p-3.5 text-[#253238] font-medium hover:border-[#21865B]">Register for Events →</Link>
            <Link to="/finance" className="erp-card-muted p-3.5 text-[#253238] font-medium hover:border-[#21865B]">Fees &amp; Receipts →</Link>
            <Link to="/medical" className="erp-card-muted p-3.5 text-[#253238] font-medium hover:border-[#21865B]">My Medical Summary →</Link>
          </div>
        </div>
      </div>
    </div>
  );
}
