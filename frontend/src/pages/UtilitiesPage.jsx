import React, { useState, useEffect, useCallback } from 'react';
import { Zap, Droplets, Plus, AlertTriangle, Check } from 'lucide-react';
import { ResponsiveContainer, BarChart, Bar, XAxis, YAxis, Tooltip, CartesianGrid } from 'recharts';
import api, { unwrap, errorMsg } from '../api/client';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import { PageHeader, StatusBadge, LoadingSkeleton, ErrorBanner, Modal } from '../components/ui';

export default function UtilitiesPage() {
  const { hasPermission } = useAuth();
  const toast = useToast();
  const canManage = hasPermission('UTILITY:MANAGE');

  const [meters, setMeters] = useState([]);
  const [readings, setReadings] = useState([]);
  const [expenses, setExpenses] = useState([]);
  const [loading, setLoading] = useState(true);
  const [err, setErr] = useState('');
  const [readModal, setReadModal] = useState(false);
  const [form, setForm] = useState({ meterId: '', billingMonth: new Date().toISOString().slice(0, 7), currentReading: '', ratePerUnit: '8.50' });

  const load = useCallback(async () => {
    setLoading(true);
    setErr('');
    try {
      const [m, r, ex] = await Promise.all([
        api.get('/utility-readings/meters'),
        api.get('/utility-readings'),
        api.get('/utility-readings/expenses')
      ]);
      const mList = unwrap(m) || [];
      setMeters(mList);
      setReadings(unwrap(r) || []);
      setExpenses(unwrap(ex) || []);
      if (mList.length > 0 && !form.meterId) setForm((f) => ({ ...f, meterId: String(mList[0].id) }));
    } catch (e) {
      setErr(errorMsg(e));
    } finally {
      setLoading(false);
    }
  }, [form.meterId]);

  useEffect(() => { load(); }, [load]);

  const handleRecord = async (e) => {
    e.preventDefault();
    try {
      await api.post('/utility-readings', {
        meterId: Number(form.meterId),
        billingMonth: form.billingMonth,
        currentReading: Number(form.currentReading),
        ratePerUnit: form.ratePerUnit ? Number(form.ratePerUnit) : null
      });
      toast.success('Reading recorded and consumption computed from delta');
      setReadModal(false);
      load();
    } catch (e) {
      toast.error(errorMsg(e));
    }
  };

  const reviewAnomaly = async (id) => {
    try {
      await api.post(`/utility-readings/${id}/review-anomaly`);
      toast.success('Abnormal usage alert marked reviewed');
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
        title="Electricity &amp; Water Utilities"
        badge="Meter Readings • Consumption Deltas • Anomaly Flags"
        subtitle="Building-level electricity (kWh) and water (kL) consumption calculated from valid meter readings"
        actions={
          canManage && (
            <button onClick={() => setReadModal(true)} className="btn-primary">
              <Plus className="w-4 h-4" /> Record Reading
            </button>
          )
        }
      />

      <div className="grid md:grid-cols-2 gap-4">
        {meters.map((m) => (
          <div key={m.id} className="erp-card p-4 flex items-center justify-between text-xs">
            <div className="flex items-center gap-3">
              {m.utilityType === 'ELECTRICITY' ? <Zap className="w-5 h-5 text-[#E6B94D]" /> : <Droplets className="w-5 h-5 text-[#21865B]" />}
              <div>
                <p className="font-bold text-[#253238]">{m.locationDescription}</p>
                <p className="font-mono text-[#718096]">{m.meterCode} • {m.utilityType} ({m.unit})</p>
              </div>
            </div>
            <StatusBadge status={m.status} />
          </div>
        ))}
      </div>

      <div className="grid lg:grid-cols-2 gap-6">
        <div className="erp-panel p-5">
          <h3 className="text-sm font-semibold text-[#253238] mb-4">Meter Consumption History</h3>
          <div className="h-60">
            <ResponsiveContainer width="100%" height="100%">
              <BarChart data={[...readings].reverse()}>
                <CartesianGrid strokeDasharray="3 3" stroke="#E5E9E7" />
                <XAxis dataKey="billingMonth" stroke="#718096" fontSize={11} />
                <YAxis stroke="#718096" fontSize={11} />
                <Tooltip contentStyle={{ backgroundColor: '#FFFFFF', borderColor: '#E5E9E7', borderRadius: 8 }} />
                <Bar dataKey="consumption" name="Consumption" fill="#21865B" radius={[4, 4, 0, 0]} />
              </BarChart>
            </ResponsiveContainer>
          </div>
        </div>

        <div className="erp-panel p-5 space-y-3">
          <h3 className="text-sm font-semibold text-[#253238]">Utility Expenses</h3>
          <div className="space-y-2 text-xs max-h-60 overflow-y-auto">
            {expenses.map((ex) => (
              <div key={ex.id} className="p-3 rounded-lg bg-[#F5F7F6] border border-[#E5E9E7] flex justify-between items-center">
                <div>
                  <p className="font-semibold text-[#253238]">{ex.meter?.locationDescription}</p>
                  <p className="font-mono text-[#718096]">{ex.billingMonth} • Rate: ₹{ex.ratePerUnit}/{ex.meter?.unit}</p>
                </div>
                <span className="font-mono font-bold text-[#21865B]">₹{Number(ex.amount).toLocaleString()}</span>
              </div>
            ))}
          </div>
        </div>
      </div>

      <div className="erp-panel overflow-hidden">
        <table className="w-full text-left text-xs">
          <thead>
            <tr className="border-b border-[#E5E9E7] text-[#718096] bg-[#F5F7F6]">
              <th className="py-3 px-4">Meter</th>
              <th className="py-3 px-4">Month / Date</th>
              <th className="py-3 px-4">Previous → Current</th>
              <th className="py-3 px-4">Consumption</th>
              <th className="py-3 px-4">Alert Status</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-[#E5E9E7]">
            {readings.map((r) => (
              <tr key={r.id} className="hover:bg-[#F5F7F6]/60">
                <td className="py-3 px-4 font-semibold text-[#253238]">{r.meter?.meterCode} ({r.meter?.utilityType})</td>
                <td className="py-3 px-4 font-mono text-[#718096]">{r.billingMonth} ({r.readingDate})</td>
                <td className="py-3 px-4 font-mono text-[#253238]">{r.previousReading} → {r.currentReading}</td>
                <td className="py-3 px-4 font-mono font-bold text-[#21865B]">{r.consumption} {r.meter?.unit}</td>
                <td className="py-3 px-4">
                  {r.anomalyFlagged ? (
                    <div className="flex items-center gap-2">
                      <span className="inline-flex items-center gap-1 px-2 py-0.5 rounded-md bg-[#FDF7E7] text-[#8D6910] border border-[#E6B94D]/45 text-[10px] font-semibold">
                        <AlertTriangle className="w-3 h-3" /> {r.anomalyReviewed ? 'Reviewed' : 'Review Required'}
                      </span>
                      {!r.anomalyReviewed && canManage && (
                        <button onClick={() => reviewAnomaly(r.id)} className="btn-secondary py-1 px-2 text-[10px]"><Check className="w-3 h-3" /> Mark Reviewed</button>
                      )}
                    </div>
                  ) : (
                    <StatusBadge status="NORMAL" />
                  )}
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>

      <Modal open={readModal} onClose={() => setReadModal(false)} title="Record Utility Meter Reading">
        <form onSubmit={handleRecord} className="space-y-3 text-xs">
          <div>
            <label className="block font-semibold mb-1">Meter</label>
            <select required value={form.meterId} onChange={(e) => setForm({ ...form, meterId: e.target.value })} className="os-select">
              {meters.map((m) => <option key={m.id} value={m.id}>{m.meterCode} — {m.locationDescription}</option>)}
            </select>
          </div>
          <div className="grid grid-cols-2 gap-3">
            <div><label className="block font-semibold mb-1">Billing Month (YYYY-MM)</label><input required value={form.billingMonth} onChange={(e) => setForm({ ...form, billingMonth: e.target.value })} className="os-input font-mono" /></div>
            <div><label className="block font-semibold mb-1">Current Meter Reading</label><input required type="number" step="0.01" value={form.currentReading} onChange={(e) => setForm({ ...form, currentReading: e.target.value })} className="os-input font-mono" /></div>
          </div>
          <div><label className="block font-semibold mb-1">Rate per Unit (₹, optional)</label><input type="number" step="0.01" value={form.ratePerUnit} onChange={(e) => setForm({ ...form, ratePerUnit: e.target.value })} className="os-input font-mono" /></div>
          <div className="flex justify-end gap-2 pt-2"><button type="button" onClick={() => setReadModal(false)} className="btn-secondary">Cancel</button><button type="submit" className="btn-primary">Save Reading</button></div>
        </form>
      </Modal>
    </div>
  );
}
