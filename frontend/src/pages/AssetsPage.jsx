import React, { useState, useEffect, useCallback } from 'react';
import { Package, Plus, ArrowRightLeft } from 'lucide-react';
import api, { unwrap, errorMsg } from '../api/client';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import { PageHeader, StatusBadge, LoadingSkeleton, ErrorBanner, Modal } from '../components/ui';

export default function AssetsPage() {
  const { hasPermission } = useAuth();
  const toast = useToast();
  const canManage = hasPermission('ASSET:MANAGE');

  const [assets, setAssets] = useState([]);
  const [loading, setLoading] = useState(true);
  const [err, setErr] = useState('');
  const [createOpen, setCreateOpen] = useState(false);
  const [moveModal, setMoveModal] = useState(null);
  const [moveForm, setMoveForm] = useState({ movementType: 'ISSUE', toLocation: '', remarks: '' });
  const [form, setForm] = useState({ assetCode: '', name: '', category: 'FAN', locationLabel: '', conditionStatus: 'GOOD', purchaseCost: '2500' });

  const load = useCallback(async () => {
    setLoading(true);
    setErr('');
    try {
      setAssets(unwrap(await api.get('/assets?size=100'))?.content || []);
    } catch (e) {
      setErr(errorMsg(e));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => { load(); }, [load]);

  const handleCreate = async (e) => {
    e.preventDefault();
    try {
      await api.post('/assets', { ...form, purchaseCost: Number(form.purchaseCost || 0) });
      toast.success('Asset registered');
      setCreateOpen(false);
      load();
    } catch (e) {
      toast.error(errorMsg(e));
    }
  };

  const handleMove = async (e) => {
    e.preventDefault();
    try {
      await api.post(`/assets/${moveModal.id}/movements`, moveForm);
      toast.success('Asset movement recorded');
      setMoveModal(null);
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
        title="Asset &amp; Inventory Registry"
        badge="Assigned • Under Maintenance • Retired"
        subtitle="Track hostel furniture, appliances, computers, sports and medical equipment lifecycle"
        actions={
          canManage && (
            <button onClick={() => setCreateOpen(true)} className="btn-primary">
              <Plus className="w-4 h-4" /> Register Asset
            </button>
          )
        }
      />

      <div className="erp-panel overflow-hidden">
        <table className="w-full text-left text-xs">
          <thead>
            <tr className="border-b border-[#E5E9E7] text-[#718096] bg-[#F5F7F6]">
              <th className="py-3 px-4">Asset</th>
              <th className="py-3 px-4">Category</th>
              <th className="py-3 px-4">Location</th>
              <th className="py-3 px-4">Condition</th>
              <th className="py-3 px-4">Lifecycle</th>
              {canManage && <th className="py-3 px-4 text-right">Movement</th>}
            </tr>
          </thead>
          <tbody className="divide-y divide-[#E5E9E7]">
            {assets.map((a) => (
              <tr key={a.id} className="hover:bg-[#F5F7F6]/60">
                <td className="py-3 px-4">
                  <p className="font-semibold text-[#253238] flex items-center gap-2"><Package className="w-3.5 h-3.5 text-[#21865B]" /> {a.name}</p>
                  <p className="font-mono text-[11px] text-[#718096]">{a.assetCode}</p>
                </td>
                <td className="py-3 px-4 font-mono text-[#253238]">{a.category}</td>
                <td className="py-3 px-4 text-[#253238]">{a.locationLabel}</td>
                <td className="py-3 px-4"><StatusBadge status={a.conditionStatus} /></td>
                <td className="py-3 px-4"><StatusBadge status={a.lifecycleStatus} /></td>
                {canManage && (
                  <td className="py-3 px-4 text-right">
                    <button disabled={a.lifecycleStatus === 'RETIRED'} onClick={() => { setMoveModal(a); setMoveForm({ movementType: 'ISSUE', toLocation: a.locationLabel, remarks: '' }); }} className="btn-secondary py-1 px-2.5 text-[11px]">
                      <ArrowRightLeft className="w-3 h-3" /> Move
                    </button>
                  </td>
                )}
              </tr>
            ))}
          </tbody>
        </table>
      </div>

      <Modal open={createOpen} onClose={() => setCreateOpen(false)} title="Register Physical Asset">
        <form onSubmit={handleCreate} className="space-y-3 text-xs">
          <div className="grid grid-cols-2 gap-3">
            <div><label className="block font-semibold mb-1">Asset Code</label><input required value={form.assetCode} onChange={(e) => setForm({ ...form, assetCode: e.target.value })} placeholder="AST-CHR-202" className="os-input" /></div>
            <div><label className="block font-semibold mb-1">Category</label><select value={form.category} onChange={(e) => setForm({ ...form, category: e.target.value })} className="os-select"><option value="BED">BED</option><option value="TABLE">TABLE</option><option value="CHAIR">CHAIR</option><option value="FAN">FAN</option><option value="COMPUTER">COMPUTER</option><option value="APPLIANCE">APPLIANCE</option><option value="SPORTS_EQUIPMENT">SPORTS EQUIPMENT</option><option value="MEDICAL_EQUIPMENT">MEDICAL EQUIPMENT</option><option value="OTHER">OTHER</option></select></div>
          </div>
          <div><label className="block font-semibold mb-1">Name</label><input required value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} className="os-input" /></div>
          <div><label className="block font-semibold mb-1">Location</label><input required value={form.locationLabel} onChange={(e) => setForm({ ...form, locationLabel: e.target.value })} placeholder="Vikram Sarabhai Hall / A-102" className="os-input" /></div>
          <div className="flex justify-end gap-2 pt-2"><button type="button" onClick={() => setCreateOpen(false)} className="btn-secondary">Cancel</button><button type="submit" className="btn-primary">Register</button></div>
        </form>
      </Modal>

      <Modal open={Boolean(moveModal)} onClose={() => setMoveModal(null)} title={`Asset Movement — ${moveModal?.assetCode}`}>
        <form onSubmit={handleMove} className="space-y-3 text-xs">
          <div><label className="block font-semibold mb-1">Movement Type</label><select value={moveForm.movementType} onChange={(e) => setMoveForm({ ...moveForm, movementType: e.target.value })} className="os-select"><option value="ISSUE">ISSUE</option><option value="RETURN">RETURN</option><option value="TRANSFER">TRANSFER</option><option value="RETIRE">RETIRE</option></select></div>
          <div><label className="block font-semibold mb-1">Target Location</label><input value={moveForm.toLocation} onChange={(e) => setMoveForm({ ...moveForm, toLocation: e.target.value })} className="os-input" /></div>
          <div><label className="block font-semibold mb-1">Remarks</label><input value={moveForm.remarks} onChange={(e) => setMoveForm({ ...moveForm, remarks: e.target.value })} className="os-input" /></div>
          <div className="flex justify-end gap-2 pt-2"><button type="button" onClick={() => setMoveModal(null)} className="btn-secondary">Cancel</button><button type="submit" className="btn-primary">Record Movement</button></div>
        </form>
      </Modal>
    </div>
  );
}
