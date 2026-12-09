import React, { useState, useEffect, useCallback } from 'react';
import {
  ResponsiveContainer, BarChart, Bar, XAxis, YAxis, Tooltip, CartesianGrid,
  AreaChart, Area, Legend
} from 'recharts';
import {
  Users, BedDouble, Percent, MessageSquareWarning, Utensils, Zap, Wallet,
  Dumbbell, Pill, CalendarClock, Wrench, ShieldCheck, Filter
} from 'lucide-react';
import api, { unwrap, errorMsg } from '../api/client';
import { formatHostelLabel } from '../utils/hostels';
import { PageHeader, StatCard, LoadingSkeleton, ErrorBanner } from '../components/ui';

export default function DashboardPage() {
  const [data, setData] = useState(null);
  const [loading, setLoading] = useState(true);
  const [err, setErr] = useState('');
  const [fromDate, setFromDate] = useState(() => {
    const d = new Date();
    d.setDate(d.getDate() - 30);
    return d.toISOString().slice(0, 10);
  });
  const [toDate, setToDate] = useState(() => new Date().toISOString().slice(0, 10));

  const load = useCallback(async () => {
    setLoading(true);
    setErr('');
    try {
      const res = unwrap(await api.get(`/reports/admin-dashboard?from=${fromDate}&to=${toDate}`));
      setData(res);
    } catch (e) {
      setErr(errorMsg(e));
    } finally {
      setLoading(false);
    }
  }, [fromDate, toDate]);

  useEffect(() => {
    load();
  }, [load]);

  if (loading) return <LoadingSkeleton rows={6} />;
  if (err) return <ErrorBanner message={err} onRetry={load} />;
  if (!data) return null;

  const hostelOccupancyChart = (data.hostelOccupancy || []).map((h) => ({
    ...h,
    displayName: formatHostelLabel(h.name, h.hostelType)
  }));

  return (
    <div className="space-y-6">
      <PageHeader
        title="Smart Overview"
        badge="Live Database Telemetry"
        subtitle={`Operational metrics from MySQL records (${data.fromDate} to ${data.toDate})`}
        actions={
          <div className="flex items-center gap-2 bg-[#F5F7F6] border border-[#E5E9E7] rounded-lg px-3 py-1.5">
            <Filter className="w-3.5 h-3.5 text-[#21865B]" />
            <input type="date" value={fromDate} onChange={(e) => setFromDate(e.target.value)} className="bg-transparent text-xs text-[#253238] focus:outline-none" />
            <span className="text-[#718096] text-xs">→</span>
            <input type="date" value={toDate} onChange={(e) => setToDate(e.target.value)} className="bg-transparent text-xs text-[#253238] focus:outline-none" />
          </div>
        }
      />

      {/* Primary KPI Grid */}
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
        <StatCard label="Total Residents" value={data.totalResidents} hint="Active registered profiles" icon={Users} accent="green" />
        <StatCard label="Available Beds" value={data.availableBeds} hint={`${data.occupiedBeds} occupied of ${data.totalBeds} beds`} icon={BedDouble} accent="cyan" />
        <StatCard label="Occupancy Rate" value={`${data.occupancyPercentage}%`} hint="Derived from active allocations" icon={Percent} accent="green" />
        <StatCard label="Open Complaints" value={data.openComplaints} hint={`Avg resolution: ${data.avgComplaintResolutionHours} hrs`} icon={MessageSquareWarning} accent="amber" />
      </div>

      {/* Secondary Operational KPIs */}
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
        <StatCard label="Meals Selected" value={data.totalMealsSelected} hint={`Wastage: ${data.totalFoodWastageKg} kg`} icon={Utensils} accent="green" />
        <StatCard label="Fees Collected" value={`₹${Number(data.feesCollected || 0).toLocaleString()}`} hint={`Pending: ₹${Number(data.feesPending || 0).toLocaleString()}`} icon={Wallet} accent="cyan" />
        <StatCard label="Gym Accesses" value={data.gymAllowedEntries} hint={`${data.completedWorkouts} workouts completed`} icon={Dumbbell} accent="green" />
        <StatCard label="Alerts & Queues" value={data.pendingLeaves + data.pendingOutpasses + data.openWorkOrders} hint={`${data.medicineLowStockAlerts} low-stock med | ${data.utilityAnomaliesPending} utility flags`} icon={Wrench} accent="amber" />
      </div>

      {/* Charts Row */}
      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        <div className="erp-panel p-5">
          <div className="flex items-center justify-between mb-4">
            <div>
              <h3 className="text-sm font-semibold text-[#253238]">Hostel-Wise Occupancy</h3>
              <p className="text-xs text-[#718096]">Occupied vs Available beds across residential halls</p>
            </div>
            <ShieldCheck className="w-4 h-4 text-[#21865B]" />
          </div>
          <div className="h-64">
            <ResponsiveContainer width="100%" height="100%">
              <BarChart data={hostelOccupancyChart}>
                <CartesianGrid strokeDasharray="3 3" stroke="#E5E9E7" />
                <XAxis dataKey="name" stroke="#718096" fontSize={11} />
                <YAxis stroke="#718096" fontSize={11} />
                <Tooltip contentStyle={{ backgroundColor: '#FFFFFF', borderColor: '#E5E9E7', borderRadius: 8, color: '#253238', fontSize: 12 }} />
                <Legend wrapperStyle={{ fontSize: 11 }} />
                <Bar dataKey="occupiedBeds" name="Occupied" fill="#21865B" radius={[4, 4, 0, 0]} />
                <Bar dataKey="availableBeds" name="Available" fill="#E6B94D" radius={[4, 4, 0, 0]} />
              </BarChart>
            </ResponsiveContainer>
          </div>
        </div>

        <div className="erp-panel p-5">
          <div className="flex items-center justify-between mb-4">
            <div>
              <h3 className="text-sm font-semibold text-[#253238]">Electricity &amp; Water Trends</h3>
              <p className="text-xs text-[#718096]">Monthly consumption from meter reading deltas</p>
            </div>
            <Zap className="w-4 h-4 text-[#E6B94D]" />
          </div>
          <div className="h-64">
            <ResponsiveContainer width="100%" height="100%">
              <AreaChart data={data.utilityTrends || []}>
                <CartesianGrid strokeDasharray="3 3" stroke="#E5E9E7" />
                <XAxis dataKey="billingMonth" stroke="#718096" fontSize={11} />
                <YAxis stroke="#718096" fontSize={11} />
                <Tooltip contentStyle={{ backgroundColor: '#FFFFFF', borderColor: '#E5E9E7', borderRadius: 8, color: '#253238', fontSize: 12 }} />
                <Legend wrapperStyle={{ fontSize: 11 }} />
                <Area type="monotone" dataKey="electricityKwh" name="Electricity (kWh)" stroke="#172B35" fill="rgba(23,43,53,0.12)" />
                <Area type="monotone" dataKey="waterKl" name="Water (kL)" stroke="#21865B" fill="rgba(33,134,91,0.18)" />
              </AreaChart>
            </ResponsiveContainer>
          </div>
        </div>
      </div>

      {/* MessMate Demand & Operational Health Summary */}
      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        <div className="lg:col-span-2 erp-panel p-5">
          <div className="flex items-center justify-between mb-4">
            <div>
              <h3 className="text-sm font-semibold text-[#253238]">MessMate Demand vs Prepared vs Served</h3>
              <p className="text-xs text-[#718096]">Reproducible meal counts separated from wastage metrics</p>
            </div>
            <Utensils className="w-4 h-4 text-[#21865B]" />
          </div>
          <div className="h-60">
            <ResponsiveContainer width="100%" height="100%">
              <BarChart data={data.mealDemandSeries || []}>
                <CartesianGrid strokeDasharray="3 3" stroke="#E5E9E7" />
                <XAxis dataKey="label" stroke="#718096" fontSize={10} />
                <YAxis stroke="#718096" fontSize={11} />
                <Tooltip contentStyle={{ backgroundColor: '#FFFFFF', borderColor: '#E5E9E7', borderRadius: 8, color: '#253238', fontSize: 12 }} />
                <Legend wrapperStyle={{ fontSize: 11 }} />
                <Bar dataKey="selected" name="Selected" fill="#172B35" radius={[4, 4, 0, 0]} />
                <Bar dataKey="prepared" name="Prepared" fill="#E6B94D" radius={[4, 4, 0, 0]} />
                <Bar dataKey="served" name="Served" fill="#21865B" radius={[4, 4, 0, 0]} />
              </BarChart>
            </ResponsiveContainer>
          </div>
        </div>

        <div className="erp-panel p-5 flex flex-col justify-between">
          <div>
            <h3 className="text-sm font-semibold text-[#253238] mb-4">Operational Health Summary</h3>
            <div className="space-y-2.5 text-xs">
              <div className="flex items-center justify-between p-3 rounded-lg bg-[#F5F7F6] border border-[#E5E9E7]">
                <span className="flex items-center gap-2 text-[#253238]"><CalendarClock className="w-4 h-4 text-[#E6B94D]" /> Pending Leaves</span>
                <span className="font-mono font-bold text-[#253238]">{data.pendingLeaves}</span>
              </div>
              <div className="flex items-center justify-between p-3 rounded-lg bg-[#F5F7F6] border border-[#E5E9E7]">
                <span className="flex items-center gap-2 text-[#253238]"><ShieldCheck className="w-4 h-4 text-[#21865B]" /> Pending Outpasses</span>
                <span className="font-mono font-bold text-[#253238]">{data.pendingOutpasses}</span>
              </div>
              <div className="flex items-center justify-between p-3 rounded-lg bg-[#F5F7F6] border border-[#E5E9E7]">
                <span className="flex items-center gap-2 text-[#253238]"><Wrench className="w-4 h-4 text-[#172B35]" /> Active Work Orders</span>
                <span className="font-mono font-bold text-[#253238]">{data.openWorkOrders}</span>
              </div>
              <div className="flex items-center justify-between p-3 rounded-lg bg-[#F5F7F6] border border-[#E5E9E7]">
                <span className="flex items-center gap-2 text-[#253238]"><Pill className="w-4 h-4 text-red-600" /> Medicine Low-Stock / Expiring</span>
                <span className="font-mono font-bold text-[#253238]">{data.medicineLowStockAlerts} / {data.medicineExpiringSoonAlerts}</span>
              </div>
            </div>
          </div>
          <p className="text-[11px] text-[#718096] mt-4">All indicators reflect live MySQL records.</p>
        </div>
      </div>
    </div>
  );
}
