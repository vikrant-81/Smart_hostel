import React, { useState, useEffect, useCallback } from 'react';
import { Wallet, Plus, Receipt as ReceiptIcon, ShieldCheck } from 'lucide-react';
import api, { unwrap, errorMsg } from '../api/client';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import { PageHeader, StatCard, StatusBadge, LoadingSkeleton, ErrorBanner, Modal } from '../components/ui';

export default function FinancePage() {
  const { hasPermission } = useAuth();
  const toast = useToast();
  const canManage = hasPermission('FINANCE:MANAGE');

  const [fees, setFees] = useState([]);
  const [feeTypes, setFeeTypes] = useState([]);
  const [receipts, setReceipts] = useState([]);
  const [residents, setResidents] = useState([]);
  const [loading, setLoading] = useState(true);
  const [err, setErr] = useState('');

  const [feeModal, setFeeModal] = useState(false);
  const [payModal, setPayModal] = useState(null);
  const [feeForm, setFeeForm] = useState({ residentId: '', feeTypeId: '', billingPeriod: '2026-ODD-SEM', amount: '', dueDate: '' });
  const [payForm, setPayForm] = useState({ amount: '', paymentMethod: 'BANK_TRANSFER', transactionReference: '', remarks: '' });

  const load = useCallback(async () => {
    setLoading(true);
    setErr('');
    try {
      const [fRes, ftRes] = await Promise.all([api.get('/fees?size=100'), api.get('/fees/types')]);
      setFees(unwrap(fRes)?.content || []);
      const ftList = unwrap(ftRes) || [];
      setFeeTypes(ftList);

      try {
        setReceipts(unwrap(await api.get('/receipts')) || []);
      } catch {
        setReceipts([]);
      }

      if (canManage) {
        const rList = unwrap(await api.get('/residents?size=100'))?.content || [];
        setResidents(rList);
        setFeeForm((f) => ({
          ...f,
          residentId: f.residentId || (rList[0]?.id ? String(rList[0].id) : ''),
          feeTypeId: f.feeTypeId || (ftList[0]?.id ? String(ftList[0].id) : '')
        }));
      }
    } catch (e) {
      setErr(errorMsg(e));
    } finally {
      setLoading(false);
    }
  }, [canManage]);

  useEffect(() => { load(); }, [load]);

  const handleCreateFee = async (e) => {
    e.preventDefault();
    try {
      await api.post('/fees', {
        residentId: Number(feeForm.residentId),
        feeTypeId: Number(feeForm.feeTypeId),
        billingPeriod: feeForm.billingPeriod,
        amount: feeForm.amount ? Number(feeForm.amount) : null,
        dueDate: feeForm.dueDate
      });
      toast.success('Fee record issued and resident notified');
      setFeeModal(false);
      load();
    } catch (e) {
      toast.error(errorMsg(e));
    }
  };

  const handleRecordPayment = async (e) => {
    e.preventDefault();
    try {
      const rcpt = unwrap(await api.post('/payments', {
        feeRecordId: payModal.id,
        amount: Number(payForm.amount),
        paymentMethod: payForm.paymentMethod,
        transactionReference: payForm.transactionReference,
        remarks: payForm.remarks
      }));
      toast.success(`Verified payment recorded — Receipt ${rcpt.receiptNumber} issued`);
      setPayModal(null);
      load();
    } catch (e) {
      toast.error(errorMsg(e));
    }
  };

  if (loading) return <LoadingSkeleton />;
  if (err) return <ErrorBanner message={err} onRetry={load} />;

  const totalBilled = fees.reduce((s, f) => s + Number(f.amount || 0), 0);
  const totalCollected = fees.reduce((s, f) => s + Number(f.paidAmount || 0), 0);
  const totalPending = totalBilled - totalCollected;

  return (
    <div className="space-y-6">
      <PageHeader
        title="Finance Center"
        badge="Verified Administrative Workflow"
        subtitle="Hostel & mess fees, verified payment recording and atomic receipt generation (online gateway is future scope)"
        actions={
          canManage && (
            <button onClick={() => setFeeModal(true)} className="btn-primary">
              <Plus className="w-4 h-4" /> Issue Fee Charge
            </button>
          )
        }
      />

      <div className="grid sm:grid-cols-3 gap-4">
        <StatCard label="Total Billed" value={`₹${totalBilled.toLocaleString()}`} icon={Wallet} accent="cyan" />
        <StatCard label="Verified Collected" value={`₹${totalCollected.toLocaleString()}`} icon={ShieldCheck} accent="green" />
        <StatCard label="Pending Dues" value={`₹${totalPending.toLocaleString()}`} icon={ReceiptIcon} accent="amber" />
      </div>

      <div className="erp-panel overflow-hidden">
        <div className="px-5 py-3.5 border-b border-[#E5E9E7] bg-[#F5F7F6] flex items-center justify-between">
          <h3 className="text-sm font-semibold text-[#253238]">Fee Records</h3>
          <span className="text-[11px] text-[#718096]">Payments require verified transaction reference by Finance Staff</span>
        </div>
        <div className="overflow-x-auto">
          <table className="w-full text-left text-xs">
            <thead>
              <tr className="border-b border-[#E5E9E7] text-[#718096] bg-white">
                <th className="py-3 px-4">Resident</th>
                <th className="py-3 px-4">Fee Type / Period</th>
                <th className="py-3 px-4">Due Date</th>
                <th className="py-3 px-4">Amount / Paid</th>
                <th className="py-3 px-4">Status</th>
                {canManage && <th className="py-3 px-4 text-right">Action</th>}
              </tr>
            </thead>
            <tbody className="divide-y divide-[#E5E9E7]">
              {fees.map((f) => {
                const remaining = Number(f.amount) - Number(f.paidAmount);
                return (
                  <tr key={f.id} className="hover:bg-[#F5F7F6]/60">
                    <td className="py-3 px-4">
                      <p className="font-semibold text-[#253238]">{f.resident?.firstName} {f.resident?.lastName}</p>
                      <p className="font-mono text-[11px] text-[#718096]">{f.resident?.residentCode}</p>
                    </td>
                    <td className="py-3 px-4">
                      <p className="text-[#253238] font-medium">{f.feeType?.name}</p>
                      <p className="font-mono text-[11px] text-[#718096]">{f.billingPeriod}</p>
                    </td>
                    <td className="py-3 px-4 font-mono text-[#253238]">{f.dueDate}</td>
                    <td className="py-3 px-4 font-mono">
                      <span className="text-[#253238] font-bold">₹{Number(f.amount).toLocaleString()}</span>
                      <span className="text-[#21865B] block text-[11px]">Paid: ₹{Number(f.paidAmount).toLocaleString()}</span>
                    </td>
                    <td className="py-3 px-4"><StatusBadge status={f.status} /></td>
                    {canManage && (
                      <td className="py-3 px-4 text-right">
                        {remaining > 0 && f.status !== 'WAIVED' && (
                          <button
                            onClick={() => {
                              setPayModal(f);
                              setPayForm({ amount: String(remaining), paymentMethod: 'BANK_TRANSFER', transactionReference: '', remarks: '' });
                            }}
                            className="btn-primary py-1 px-2.5 text-[11px]"
                          >
                            Record Verified Payment
                          </button>
                        )}
                      </td>
                    )}
                  </tr>
                );
              })}
            </tbody>
          </table>
        </div>
      </div>

      {receipts.length > 0 && (
        <div className="erp-panel p-5 space-y-3">
          <h3 className="text-sm font-semibold text-[#253238] flex items-center gap-2"><ReceiptIcon className="w-4 h-4 text-[#21865B]" /> Issued Official Receipts</h3>
          <div className="grid sm:grid-cols-2 lg:grid-cols-3 gap-3 text-xs">
            {receipts.map((r) => (
              <div key={r.id} className="erp-card-muted p-3.5 space-y-1">
                <div className="flex justify-between font-mono font-bold">
                  <span className="text-[#172B35]">{r.receiptNumber}</span>
                  <span className="text-[#21865B]">₹{Number(r.amount).toLocaleString()}</span>
                </div>
                <p className="text-[#253238]">{r.notes}</p>
                <p className="text-[10px] font-mono text-[#718096]">Issued: {r.issuedAt?.slice(0, 16).replace('T', ' ')}</p>
              </div>
            ))}
          </div>
        </div>
      )}

      <Modal open={feeModal} onClose={() => setFeeModal(false)} title="Issue Fee Record">
        <form onSubmit={handleCreateFee} className="space-y-3 text-xs">
          <div><label className="block font-semibold mb-1">Resident</label><select required value={feeForm.residentId} onChange={(e) => setFeeForm({ ...feeForm, residentId: e.target.value })} className="os-select">{residents.map((r) => <option key={r.id} value={r.id}>{r.residentCode} — {r.fullName}</option>)}</select></div>
          <div><label className="block font-semibold mb-1">Fee Type</label><select required value={feeForm.feeTypeId} onChange={(e) => setFeeForm({ ...feeForm, feeTypeId: e.target.value })} className="os-select">{feeTypes.map((ft) => <option key={ft.id} value={ft.id}>{ft.name} (Default ₹{ft.defaultAmount})</option>)}</select></div>
          <div className="grid grid-cols-2 gap-3">
            <div><label className="block font-semibold mb-1">Billing Period</label><input required value={feeForm.billingPeriod} onChange={(e) => setFeeForm({ ...feeForm, billingPeriod: e.target.value })} className="os-input" /></div>
            <div><label className="block font-semibold mb-1">Due Date</label><input required type="date" value={feeForm.dueDate} onChange={(e) => setFeeForm({ ...feeForm, dueDate: e.target.value })} className="os-input" /></div>
          </div>
          <div><label className="block font-semibold mb-1">Override Amount (₹, optional)</label><input type="number" step="0.01" value={feeForm.amount} onChange={(e) => setFeeForm({ ...feeForm, amount: e.target.value })} className="os-input" /></div>
          <div className="flex justify-end gap-2 pt-2"><button type="button" onClick={() => setFeeModal(false)} className="btn-secondary">Cancel</button><button type="submit" className="btn-primary">Issue Fee</button></div>
        </form>
      </Modal>

      <Modal open={Boolean(payModal)} onClose={() => setPayModal(null)} title={`Verify Payment — ${payModal?.feeType?.name}`}>
        <form onSubmit={handleRecordPayment} className="space-y-3 text-xs">
          <div className="p-3 rounded-lg bg-[#FDF7E7] border border-[#E6B94D]/45 text-[#8D6910] font-medium">
            Confirm bank/UPI/cash instrument verification before issuing an official receipt.
          </div>
          <div className="grid grid-cols-2 gap-3">
            <div><label className="block font-semibold mb-1">Verified Amount (₹)</label><input required type="number" step="0.01" value={payForm.amount} onChange={(e) => setPayForm({ ...payForm, amount: e.target.value })} className="os-input font-mono" /></div>
            <div><label className="block font-semibold mb-1">Method</label><select value={payForm.paymentMethod} onChange={(e) => setPayForm({ ...payForm, paymentMethod: e.target.value })} className="os-select"><option value="BANK_TRANSFER">BANK TRANSFER / NEFT</option><option value="UPI_MANUAL">UPI (VERIFIED)</option><option value="CASH">CASH COUNTER</option><option value="DD_CHEQUE">DD / CHEQUE</option><option value="CHALLAN">BANK CHALLAN</option></select></div>
          </div>
          <div><label className="block font-semibold mb-1">Transaction Reference / Challan No</label><input required value={payForm.transactionReference} onChange={(e) => setPayForm({ ...payForm, transactionReference: e.target.value })} placeholder="e.g. NEFT-2026-99104" className="os-input font-mono" /></div>
          <div><label className="block font-semibold mb-1">Remarks</label><input value={payForm.remarks} onChange={(e) => setPayForm({ ...payForm, remarks: e.target.value })} className="os-input" /></div>
          <div className="flex justify-end gap-2 pt-2"><button type="button" onClick={() => setPayModal(null)} className="btn-secondary">Cancel</button><button type="submit" className="btn-primary">Verify &amp; Issue Receipt</button></div>
        </form>
      </Modal>
    </div>
  );
}
