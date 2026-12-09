import React, { useState, useEffect, useCallback } from 'react';
import { Stethoscope, Pill, Plus, AlertTriangle, ShieldAlert } from 'lucide-react';
import api, { unwrap, errorMsg } from '../api/client';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import { PageHeader, StatusBadge, LoadingSkeleton, ErrorBanner, Modal } from '../components/ui';

export default function DispensaryPage() {
  const { hasPermission } = useAuth();
  const toast = useToast();
  const canManage = hasPermission('MEDICAL:MANAGE');

  const [tab, setTab] = useState('visits');
  const [visits, setVisits] = useState([]);
  const [medicines, setMedicines] = useState([]);
  const [residents, setResidents] = useState([]);
  const [loading, setLoading] = useState(true);
  const [err, setErr] = useState('');

  const [visitModal, setVisitModal] = useState(false);
  const [medModal, setMedModal] = useState(false);
  const [visitForm, setVisitForm] = useState({ residentId: '', symptoms: '', diagnosis: '', emergency: false, clinicalNotes: '', residentSummary: '', medicineId: '', dosage: '1 tab', frequency: 'Twice daily', durationDays: 3, quantityDispensed: 4 });
  const [medForm, setMedForm] = useState({ medicineCode: '', name: '', category: 'Analgesic', unit: 'Tablets', initialStock: 50, reorderLevel: 15, batchNumber: '', expiryDate: '', unitCost: '5.00' });

  const load = useCallback(async () => {
    setLoading(true);
    setErr('');
    try {
      const vData = unwrap(await api.get('/medical-visits?size=50'));
      setVisits(vData?.content || []);
      if (canManage) {
        const [mData, rData] = await Promise.all([api.get('/medicines'), api.get('/residents?size=100')]);
        setMedicines(unwrap(mData) || []);
        setResidents(unwrap(rData)?.content || []);
      }
    } catch (e) {
      setErr(errorMsg(e));
    } finally {
      setLoading(false);
    }
  }, [canManage]);

  useEffect(() => { load(); }, [load]);

  const handleCreateVisit = async (e) => {
    e.preventDefault();
    try {
      const medObj = medicines.find((m) => String(m.id) === String(visitForm.medicineId));
      const payload = {
        residentId: Number(visitForm.residentId),
        symptoms: visitForm.symptoms,
        diagnosis: visitForm.diagnosis,
        emergency: visitForm.emergency,
        clinicalNotes: visitForm.clinicalNotes,
        residentSummary: visitForm.residentSummary,
        prescriptions: medObj ? [{
          medicineId: medObj.id,
          medicineName: medObj.name,
          dosage: visitForm.dosage,
          frequency: visitForm.frequency,
          durationDays: Number(visitForm.durationDays),
          quantityDispensed: Number(visitForm.quantityDispensed)
        }] : []
      };
      await api.post('/medical-visits', payload);
      toast.success('Medical visit & prescription recorded (audit logged)');
      setVisitModal(false);
      load();
    } catch (err) {
      toast.error(errorMsg(err));
    }
  };

  const handleCreateMed = async (e) => {
    e.preventDefault();
    try {
      await api.post('/medicines', {
        ...medForm,
        initialStock: Number(medForm.initialStock),
        reorderLevel: Number(medForm.reorderLevel),
        unitCost: Number(medForm.unitCost)
      });
      toast.success('Medicine registered in inventory');
      setMedModal(false);
      load();
    } catch (err) {
      toast.error(errorMsg(err));
    }
  };

  const adjustStock = async (med, type) => {
    const qtyStr = prompt(`Enter quantity for ${type} on ${med.name}:`, '10');
    if (!qtyStr) return;
    try {
      await api.post(`/medicines/${med.id}/movements`, { movementType: type, quantity: Number(qtyStr), remarks: `Manual ${type}` });
      toast.success(`Stock ${type} recorded`);
      load();
    } catch (err) {
      toast.error(errorMsg(err));
    }
  };

  return (
    <div className="space-y-6">
      <PageHeader
        title="Dispensary &amp; Medical Records"
        badge="Strict RBAC &amp; Audit Protected"
        subtitle={canManage ? 'Clinical visits, prescriptions, medicine inventory and low-stock/expiry alerts' : 'Your permitted medical visit summaries (internal clinical notes protected)'}
        actions={
          canManage && (
            <div className="flex gap-2">
              <button onClick={() => { setVisitForm((f) => ({ ...f, residentId: residents[0]?.id || '' })); setVisitModal(true); }} className="btn-primary"><Plus className="w-4 h-4" /> Record Visit</button>
              <button onClick={() => setMedModal(true)} className="btn-secondary"><Pill className="w-4 h-4" /> Add Medicine</button>
            </div>
          )
        }
      />

      <div className="flex items-center justify-between gap-4 flex-wrap">
        {canManage && (
          <div className="flex gap-2">
            <button onClick={() => setTab('visits')} className={tab === 'visits' ? 'btn-primary py-2' : 'btn-secondary py-2'}>Medical Visits ({visits.length})</button>
            <button onClick={() => setTab('inventory')} className={tab === 'inventory' ? 'btn-primary py-2' : 'btn-secondary py-2'}>Medicine Inventory ({medicines.length})</button>
          </div>
        )}
        <div className="flex items-center gap-2 text-xs text-[#718096]">
          <ShieldAlert className="w-4 h-4 text-[#21865B]" />
          <span>Administrative record system only; does not replace professional medical judgement.</span>
        </div>
      </div>

      {loading ? <LoadingSkeleton /> : err ? <ErrorBanner message={err} onRetry={load} /> : tab === 'visits' ? (
        <div className="grid gap-3">
          {visits.map((v) => (
            <div key={v.id} className="erp-card p-4 space-y-2 text-xs">
              <div className="flex items-center justify-between flex-wrap gap-2">
                <div className="flex items-center gap-2.5">
                  <Stethoscope className="w-4 h-4 text-[#21865B]" />
                  <span className="font-mono font-bold text-[#21865B]">{v.visitCode}</span>
                  <span className="text-sm font-bold text-[#253238]">{v.residentName}</span>
                  {v.emergency && <StatusBadge status="URGENT" />}
                </div>
                <span className="font-mono text-[#718096]">{v.visitDate?.slice(0, 10)}</span>
              </div>
              <p className="text-[#253238]"><strong className="text-[#718096]">Symptoms:</strong> {v.symptoms}</p>
              <p className="text-[#253238]"><strong className="text-[#718096]">Diagnosis:</strong> {v.diagnosis}</p>
              {v.residentSummary && <p className="text-[#21865B] font-medium"><strong className="text-[#718096]">Care Summary:</strong> {v.residentSummary}</p>}
              {canManage && v.clinicalNotes && <p className="text-[#8D6910] bg-[#FDF7E7] px-2.5 py-1.5 rounded border border-[#E6B94D]/35"><strong>Clinical Notes (Staff Only):</strong> {v.clinicalNotes}</p>}
              {v.prescriptions?.length > 0 && (
                <div className="pt-2 border-t border-[#E5E9E7] flex flex-wrap gap-2">
                  {v.prescriptions.map((p) => (
                    <span key={p.id} className="px-2.5 py-1 rounded-md bg-[#F5F7F6] border border-[#E5E9E7] font-mono text-[11px] text-[#253238]">
                      {p.medicineName} • {p.dosage} • {p.frequency} ({p.durationDays}d)
                    </span>
                  ))}
                </div>
              )}
            </div>
          ))}
        </div>
      ) : (
        <div className="erp-panel overflow-hidden">
          <table className="w-full text-left text-xs">
            <thead>
              <tr className="border-b border-[#E5E9E7] text-[#718096] bg-[#F5F7F6]">
                <th className="py-3 px-4">Medicine</th>
                <th className="py-3 px-4">Stock / Reorder</th>
                <th className="py-3 px-4">Batch &amp; Expiry</th>
                <th className="py-3 px-4">Alerts</th>
                <th className="py-3 px-4 text-right">Stock Movement</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-[#E5E9E7]">
              {medicines.map((m) => (
                <tr key={m.id} className="hover:bg-[#F5F7F6]/60">
                  <td className="py-3 px-4">
                    <p className="font-semibold text-[#253238]">{m.name}</p>
                    <p className="font-mono text-[11px] text-[#718096]">{m.medicineCode} • {m.category}</p>
                  </td>
                  <td className="py-3 px-4 font-mono">
                    <span className={m.lowStockAlert ? 'text-red-700 font-bold' : 'text-[#21865B] font-semibold'}>{m.currentStock} {m.unit}</span>
                    <span className="text-[#718096]"> (min {m.reorderLevel})</span>
                  </td>
                  <td className="py-3 px-4 font-mono text-[#253238]">{m.batchNumber || '—'} • Exp: {m.expiryDate || 'N/A'}</td>
                  <td className="py-3 px-4 space-x-1.5">
                    {m.lowStockAlert && <span className="inline-flex items-center gap-1 px-2 py-0.5 rounded-md bg-red-50 text-red-700 border border-red-200 text-[10px] font-semibold"><AlertTriangle className="w-3 h-3" /> Low Stock</span>}
                    {m.expiringSoonAlert && <span className="inline-flex items-center gap-1 px-2 py-0.5 rounded-md bg-[#FDF7E7] text-[#8D6910] border border-[#E6B94D]/45 text-[10px] font-semibold">Expiring Soon</span>}
                    {!m.lowStockAlert && !m.expiringSoonAlert && <StatusBadge status="ACTIVE" />}
                  </td>
                  <td className="py-3 px-4 text-right space-x-1.5">
                    <button onClick={() => adjustStock(m, 'IN')} className="btn-secondary py-1 px-2 text-[11px]">+ Stock In</button>
                    <button onClick={() => adjustStock(m, 'OUT')} className="btn-secondary py-1 px-2 text-[11px]">- Issue</button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      <Modal open={visitModal} onClose={() => setVisitModal(false)} title="Record Dispensary Visit" maxWidth="max-w-xl">
        <form onSubmit={handleCreateVisit} className="space-y-3 text-xs">
          <div><label className="block font-semibold mb-1">Resident</label><select required value={visitForm.residentId} onChange={(e) => setVisitForm({ ...visitForm, residentId: e.target.value })} className="os-select">{residents.map((r) => <option key={r.id} value={r.id}>{r.residentCode} — {r.fullName}</option>)}</select></div>
          <div><label className="block font-semibold mb-1">Symptoms</label><input required value={visitForm.symptoms} onChange={(e) => setVisitForm({ ...visitForm, symptoms: e.target.value })} className="os-input" /></div>
          <div><label className="block font-semibold mb-1">Diagnosis</label><input required value={visitForm.diagnosis} onChange={(e) => setVisitForm({ ...visitForm, diagnosis: e.target.value })} className="os-input" /></div>
          <div><label className="block font-semibold mb-1">Resident Care Summary</label><input value={visitForm.residentSummary} onChange={(e) => setVisitForm({ ...visitForm, residentSummary: e.target.value })} className="os-input" /></div>
          <div><label className="block font-semibold mb-1">Clinical Notes (Protected)</label><input value={visitForm.clinicalNotes} onChange={(e) => setVisitForm({ ...visitForm, clinicalNotes: e.target.value })} className="os-input" /></div>
          <div className="grid grid-cols-2 gap-3">
            <div><label className="block font-semibold mb-1">Dispense Medicine (Optional)</label><select value={visitForm.medicineId} onChange={(e) => setVisitForm({ ...visitForm, medicineId: e.target.value })} className="os-select"><option value="">-- None --</option>{medicines.map((m) => <option key={m.id} value={m.id}>{m.name} ({m.currentStock} left)</option>)}</select></div>
            <div><label className="block font-semibold mb-1">Qty Dispensed</label><input type="number" min="0" value={visitForm.quantityDispensed} onChange={(e) => setVisitForm({ ...visitForm, quantityDispensed: e.target.value })} className="os-input" /></div>
          </div>
          <label className="flex items-center gap-2 text-red-700 font-semibold"><input type="checkbox" checked={visitForm.emergency} onChange={(e) => setVisitForm({ ...visitForm, emergency: e.target.checked })} /> Emergency Case</label>
          <div className="flex justify-end gap-2 pt-2"><button type="button" onClick={() => setVisitModal(false)} className="btn-secondary">Cancel</button><button type="submit" className="btn-primary">Save Visit</button></div>
        </form>
      </Modal>

      <Modal open={medModal} onClose={() => setMedModal(false)} title="Add Medicine to Catalogue">
        <form onSubmit={handleCreateMed} className="grid grid-cols-2 gap-3 text-xs">
          <div><label className="block font-semibold mb-1">Code</label><input required value={medForm.medicineCode} onChange={(e) => setMedForm({ ...medForm, medicineCode: e.target.value })} placeholder="MED-VITC" className="os-input" /></div>
          <div><label className="block font-semibold mb-1">Name</label><input required value={medForm.name} onChange={(e) => setMedForm({ ...medForm, name: e.target.value })} className="os-input" /></div>
          <div><label className="block font-semibold mb-1">Category</label><input required value={medForm.category} onChange={(e) => setMedForm({ ...medForm, category: e.target.value })} className="os-input" /></div>
          <div><label className="block font-semibold mb-1">Unit</label><input required value={medForm.unit} onChange={(e) => setMedForm({ ...medForm, unit: e.target.value })} className="os-input" /></div>
          <div><label className="block font-semibold mb-1">Initial Stock</label><input required type="number" value={medForm.initialStock} onChange={(e) => setMedForm({ ...medForm, initialStock: e.target.value })} className="os-input" /></div>
          <div><label className="block font-semibold mb-1">Reorder Level</label><input required type="number" value={medForm.reorderLevel} onChange={(e) => setMedForm({ ...medForm, reorderLevel: e.target.value })} className="os-input" /></div>
          <div><label className="block font-semibold mb-1">Batch</label><input value={medForm.batchNumber} onChange={(e) => setMedForm({ ...medForm, batchNumber: e.target.value })} className="os-input" /></div>
          <div><label className="block font-semibold mb-1">Expiry Date</label><input type="date" value={medForm.expiryDate} onChange={(e) => setMedForm({ ...medForm, expiryDate: e.target.value })} className="os-input" /></div>
          <div className="col-span-2 flex justify-end gap-2 pt-2"><button type="button" onClick={() => setMedModal(false)} className="btn-secondary">Cancel</button><button type="submit" className="btn-primary">Add Medicine</button></div>
        </form>
      </Modal>
    </div>
  );
}
