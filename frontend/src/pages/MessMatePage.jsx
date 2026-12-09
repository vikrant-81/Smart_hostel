import React, { useState, useEffect, useCallback } from 'react';
import { Utensils, Plus, Flame, Scale, Clock, SlidersHorizontal } from 'lucide-react';
import { ResponsiveContainer, BarChart, Bar, XAxis, YAxis, Tooltip, CartesianGrid, Legend } from 'recharts';
import api, { unwrap, errorMsg } from '../api/client';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import { PageHeader, StatusBadge, LoadingSkeleton, ErrorBanner, Modal } from '../components/ui';

export default function MessMatePage() {
  const { hasPermission, hasRole } = useAuth();
  const toast = useToast();
  const canManage = hasPermission('MESS:MANAGE');
  const canSelect = hasPermission('MESS:SELECT');
  const isResident = hasRole('RESIDENT');

  const [menus, setMenus] = useState([]);
  const [wastage, setWastage] = useState([]);
  const [pref, setPref] = useState({ dietaryType: 'VEG', allergies: '', notes: '' });
  const [loading, setLoading] = useState(true);
  const [err, setErr] = useState('');

  const [menuModal, setMenuModal] = useState(false);
  const [mealModal, setMealModal] = useState(false);
  const [wastageModal, setWastageModal] = useState(false);
  const [prefModal, setPrefModal] = useState(false);
  const [menuForm, setMenuForm] = useState({ menuDate: new Date().toISOString().slice(0, 10), title: 'Daily Hostel Menu', holidayFlag: false, holidayNote: '' });
  const [mealForm, setMealForm] = useState({ menuId: '', mealType: 'LUNCH', itemsDescription: '', startTime: '12:30', endTime: '14:30', selectionDeadline: '', caloriesApprox: 650 });
  const [wastageForm, setWastageForm] = useState({ mealId: '', preparedKg: '', servedKg: '', wastageKg: '', reason: '' });

  const load = useCallback(async () => {
    setLoading(true);
    setErr('');
    try {
      const mList = unwrap(await api.get('/menus')) || [];
      setMenus(mList);
      if (canManage || hasPermission('MESS:VIEW')) {
        setWastage(unwrap(await api.get('/mess-wastage')) || []);
      }
      if (canSelect && isResident) {
        try {
          const p = unwrap(await api.get('/meal-selections/preference'));
          if (p) setPref({ dietaryType: p.dietaryType || 'VEG', allergies: p.allergies || '', notes: p.notes || '' });
        } catch {
          // non-resident
        }
      }
    } catch (e) {
      setErr(errorMsg(e));
    } finally {
      setLoading(false);
    }
  }, [canManage, canSelect, isResident, hasPermission]);

  useEffect(() => { load(); }, [load]);

  const selectMeal = async (meal, cancel = false) => {
    try {
      await api.post('/meal-selections', { mealId: meal.id, cancel });
      toast.success(cancel ? 'Meal selection cancelled' : 'Meal selected');
      load();
    } catch (e) {
      toast.error(errorMsg(e));
    }
  };

  const updateQuantities = async (meal) => {
    const prep = prompt(`Prepared plates for ${meal.mealType}:`, meal.preparedQuantity);
    if (prep === null) return;
    const serv = prompt(`Served plates for ${meal.mealType}:`, meal.servedQuantity);
    if (serv === null) return;
    try {
      await api.put(`/meals/${meal.id}/quantities`, { preparedQuantity: Number(prep), servedQuantity: Number(serv) });
      toast.success('Meal quantities updated');
      load();
    } catch (e) {
      toast.error(errorMsg(e));
    }
  };

  const handleCreateMenu = async (e) => {
    e.preventDefault();
    try {
      await api.post('/menus', menuForm);
      toast.success('Menu published');
      setMenuModal(false);
      load();
    } catch (e) {
      toast.error(errorMsg(e));
    }
  };

  const handleCreateMeal = async (e) => {
    e.preventDefault();
    try {
      await api.post('/meals', { ...mealForm, menuId: Number(mealForm.menuId), caloriesApprox: Number(mealForm.caloriesApprox) });
      toast.success('Meal slot added');
      setMealModal(false);
      load();
    } catch (e) {
      toast.error(errorMsg(e));
    }
  };

  const handleRecordWastage = async (e) => {
    e.preventDefault();
    try {
      await api.post('/mess-wastage', {
        ...wastageForm,
        mealId: Number(wastageForm.mealId),
        preparedKg: Number(wastageForm.preparedKg),
        servedKg: Number(wastageForm.servedKg),
        wastageKg: Number(wastageForm.wastageKg)
      });
      toast.success('Wastage record saved');
      setWastageModal(false);
      load();
    } catch (e) {
      toast.error(errorMsg(e));
    }
  };

  const handleSavePref = async (e) => {
    e.preventDefault();
    try {
      await api.put('/meal-selections/preference', pref);
      toast.success('Dietary preference saved');
      setPrefModal(false);
    } catch (e) {
      toast.error(errorMsg(e));
    }
  };

  if (loading) return <LoadingSkeleton rows={6} />;
  if (err) return <ErrorBanner message={err} onRetry={load} />;

  const allMeals = menus.flatMap((m) => m.meals || []);

  return (
    <div className="space-y-6">
      <PageHeader
        title="MessMate Management"
        badge="Menus • Deadlines • Counts • Wastage"
        subtitle="Reproducible meal counts separated from prepared, served and measured food wastage"
        actions={
          <div className="flex flex-wrap gap-2">
            {canSelect && (
              <button onClick={() => setPrefModal(true)} className="btn-secondary">
                <SlidersHorizontal className="w-4 h-4 text-[#21865B]" /> Dietary: {pref.dietaryType}
              </button>
            )}
            {canManage && (
              <>
                <button onClick={() => setMenuModal(true)} className="btn-secondary"><Plus className="w-4 h-4" /> New Menu</button>
                <button onClick={() => { setMealForm((f) => ({ ...f, menuId: menus[0]?.id || '' })); setMealModal(true); }} className="btn-secondary"><Plus className="w-4 h-4" /> Add Meal</button>
                <button onClick={() => { setWastageForm((f) => ({ ...f, mealId: allMeals[0]?.id || '' })); setWastageModal(true); }} className="btn-primary"><Scale className="w-4 h-4" /> Log Wastage</button>
              </>
            )}
          </div>
        }
      />

      <div className="space-y-5">
        {menus.map((menu) => (
          <div key={menu.id} className="erp-panel p-5 space-y-4">
            <div className="flex items-center justify-between border-b border-[#E5E9E7] pb-3">
              <div>
                <h3 className="text-base font-bold text-[#253238] flex items-center gap-2">
                  <Utensils className="w-4 h-4 text-[#21865B]" /> {menu.title}
                </h3>
                <p className="text-xs font-mono text-[#718096]">{menu.menuDate}</p>
              </div>
              {menu.holidayFlag && <StatusBadge status="HOLIDAY" />}
            </div>

            <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-4">
              {(menu.meals || []).map((meal) => (
                <div key={meal.id} className="erp-card-muted p-4 flex flex-col justify-between space-y-3">
                  <div>
                    <div className="flex items-center justify-between">
                      <span className="text-xs font-bold tracking-wider text-[#172B35]">{meal.mealType}</span>
                      {meal.mySelectionStatus && <StatusBadge status={meal.mySelectionStatus} />}
                    </div>
                    <p className="text-xs text-[#253238] mt-2 leading-relaxed">{meal.itemsDescription}</p>
                    <div className="mt-3 space-y-1 text-[11px] font-mono text-[#718096]">
                      <p className="flex items-center gap-1.5"><Clock className="w-3 h-3" /> {meal.startTime?.slice(0, 5)} – {meal.endTime?.slice(0, 5)}</p>
                      <p className="flex items-center gap-1.5"><Flame className="w-3 h-3 text-[#E6B94D]" /> ~{meal.caloriesApprox || 500} kcal</p>
                      <p>Cutoff: {meal.selectionDeadline?.replace('T', ' ').slice(0, 16)}</p>
                    </div>
                  </div>

                  <div className="grid grid-cols-3 gap-1.5 text-center text-[10px] pt-2 border-t border-[#E5E9E7]">
                    <div className="p-1.5 rounded bg-white border border-[#E5E9E7]"><p className="text-[#718096]">Selected</p><p className="font-mono font-bold text-[#172B35]">{meal.selectedCount}</p></div>
                    <div className="p-1.5 rounded bg-white border border-[#E5E9E7]"><p className="text-[#718096]">Prepared</p><p className="font-mono font-bold text-[#8D6910]">{meal.preparedQuantity}</p></div>
                    <div className="p-1.5 rounded bg-white border border-[#E5E9E7]"><p className="text-[#718096]">Served</p><p className="font-mono font-bold text-[#21865B]">{meal.servedQuantity}</p></div>
                  </div>

                  <div className="flex gap-2">
                    {canSelect && (
                      <button
                        disabled={meal.deadlinePassed && !canManage}
                        onClick={() => selectMeal(meal, meal.mySelectionStatus === 'SELECTED')}
                        className={`flex-1 py-1.5 rounded-lg text-xs font-semibold ${meal.mySelectionStatus === 'SELECTED' ? 'btn-secondary' : 'btn-primary'}`}
                      >
                        {meal.deadlinePassed && !canManage ? 'Cutoff Passed' : meal.mySelectionStatus === 'SELECTED' ? 'Cancel' : 'Select'}
                      </button>
                    )}
                    {canManage && (
                      <button onClick={() => updateQuantities(meal)} className="btn-secondary py-1.5 px-2.5 text-[11px]">
                        Counts
                      </button>
                    )}
                  </div>
                </div>
              ))}
            </div>
          </div>
        ))}
      </div>

      {wastage.length > 0 && (
        <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
          <div className="erp-panel p-5">
            <h3 className="text-sm font-semibold text-[#253238] mb-4">Food Prepared vs Measured Wastage (kg)</h3>
            <div className="h-60">
              <ResponsiveContainer width="100%" height="100%">
                <BarChart data={wastage}>
                  <CartesianGrid strokeDasharray="3 3" stroke="#E5E9E7" />
                  <XAxis dataKey="mealType" stroke="#718096" fontSize={11} />
                  <YAxis stroke="#718096" fontSize={11} />
                  <Tooltip contentStyle={{ backgroundColor: '#FFFFFF', borderColor: '#E5E9E7', borderRadius: 8 }} />
                  <Legend wrapperStyle={{ fontSize: 11 }} />
                  <Bar dataKey="preparedKg" name="Prepared (kg)" fill="#21865B" radius={[4, 4, 0, 0]} />
                  <Bar dataKey="wastageKg" name="Wastage (kg)" fill="#E6B94D" radius={[4, 4, 0, 0]} />
                </BarChart>
              </ResponsiveContainer>
            </div>
          </div>
          <div className="erp-panel p-5">
            <h3 className="text-sm font-semibold text-[#253238] mb-3">Recent Wastage Logs</h3>
            <div className="space-y-2.5 max-h-60 overflow-y-auto text-xs">
              {wastage.map((w) => (
                <div key={w.id} className="p-3 rounded-lg bg-[#F5F7F6] border border-[#E5E9E7] flex items-center justify-between">
                  <div>
                    <p className="font-semibold text-[#253238]">{w.mealDate} • {w.mealType}</p>
                    <p className="text-[#718096] text-[11px]">{w.reason || 'No notes'}</p>
                  </div>
                  <div className="text-right font-mono">
                    <p className="text-red-700 font-bold">{w.wastageKg} kg ({w.wastagePercentage}%)</p>
                    <p className="text-[10px] text-[#718096]">Prep: {w.preparedKg} | Serv: {w.servedKg}</p>
                  </div>
                </div>
              ))}
            </div>
          </div>
        </div>
      )}

      <Modal open={menuModal} onClose={() => setMenuModal(false)} title="Publish Mess Menu">
        <form onSubmit={handleCreateMenu} className="space-y-3 text-xs">
          <div><label className="block font-semibold mb-1">Menu Date</label><input required type="date" value={menuForm.menuDate} onChange={(e) => setMenuForm({ ...menuForm, menuDate: e.target.value })} className="os-input" /></div>
          <div><label className="block font-semibold mb-1">Title</label><input required value={menuForm.title} onChange={(e) => setMenuForm({ ...menuForm, title: e.target.value })} className="os-input" /></div>
          <div className="flex justify-end gap-2 pt-2"><button type="button" onClick={() => setMenuModal(false)} className="btn-secondary">Cancel</button><button type="submit" className="btn-primary">Publish</button></div>
        </form>
      </Modal>

      <Modal open={mealModal} onClose={() => setMealModal(false)} title="Add Meal to Menu">
        <form onSubmit={handleCreateMeal} className="space-y-3 text-xs">
          <div>
            <label className="block font-semibold mb-1">Menu</label>
            <select required value={mealForm.menuId} onChange={(e) => setMealForm({ ...mealForm, menuId: e.target.value })} className="os-select">
              {menus.map((m) => <option key={m.id} value={m.id}>{m.menuDate} — {m.title}</option>)}
            </select>
          </div>
          <div>
            <label className="block font-semibold mb-1">Meal Type</label>
            <select value={mealForm.mealType} onChange={(e) => setMealForm({ ...mealForm, mealType: e.target.value })} className="os-select">
              <option value="BREAKFAST">BREAKFAST</option><option value="LUNCH">LUNCH</option><option value="SNACKS">SNACKS</option><option value="DINNER">DINNER</option>
            </select>
          </div>
          <div><label className="block font-semibold mb-1">Menu Items</label><textarea required rows={2} value={mealForm.itemsDescription} onChange={(e) => setMealForm({ ...mealForm, itemsDescription: e.target.value })} className="os-input" /></div>
          <div className="grid grid-cols-2 gap-3">
            <div><label className="block font-semibold mb-1">Start Time</label><input required type="time" value={mealForm.startTime} onChange={(e) => setMealForm({ ...mealForm, startTime: e.target.value })} className="os-input" /></div>
            <div><label className="block font-semibold mb-1">End Time</label><input required type="time" value={mealForm.endTime} onChange={(e) => setMealForm({ ...mealForm, endTime: e.target.value })} className="os-input" /></div>
          </div>
          <div><label className="block font-semibold mb-1">Selection Deadline</label><input required type="datetime-local" value={mealForm.selectionDeadline} onChange={(e) => setMealForm({ ...mealForm, selectionDeadline: e.target.value })} className="os-input" /></div>
          <div className="flex justify-end gap-2 pt-2"><button type="button" onClick={() => setMealModal(false)} className="btn-secondary">Cancel</button><button type="submit" className="btn-primary">Add Meal</button></div>
        </form>
      </Modal>

      <Modal open={wastageModal} onClose={() => setWastageModal(false)} title="Record Food Wastage">
        <form onSubmit={handleRecordWastage} className="space-y-3 text-xs">
          <div>
            <label className="block font-semibold mb-1">Meal</label>
            <select required value={wastageForm.mealId} onChange={(e) => setWastageForm({ ...wastageForm, mealId: e.target.value })} className="os-select">
              {allMeals.map((m) => <option key={m.id} value={m.id}>{m.mealDate} — {m.mealType}</option>)}
            </select>
          </div>
          <div className="grid grid-cols-3 gap-2">
            <div><label className="block font-semibold mb-1">Prepared (kg)</label><input required type="number" step="0.1" value={wastageForm.preparedKg} onChange={(e) => setWastageForm({ ...wastageForm, preparedKg: e.target.value })} className="os-input" /></div>
            <div><label className="block font-semibold mb-1">Served (kg)</label><input required type="number" step="0.1" value={wastageForm.servedKg} onChange={(e) => setWastageForm({ ...wastageForm, servedKg: e.target.value })} className="os-input" /></div>
            <div><label className="block font-semibold mb-1">Wastage (kg)</label><input required type="number" step="0.1" value={wastageForm.wastageKg} onChange={(e) => setWastageForm({ ...wastageForm, wastageKg: e.target.value })} className="os-input" /></div>
          </div>
          <div><label className="block font-semibold mb-1">Reason / Notes</label><input value={wastageForm.reason} onChange={(e) => setWastageForm({ ...wastageForm, reason: e.target.value })} className="os-input" /></div>
          <div className="flex justify-end gap-2 pt-2"><button type="button" onClick={() => setWastageModal(false)} className="btn-secondary">Cancel</button><button type="submit" className="btn-primary">Save Wastage</button></div>
        </form>
      </Modal>

      <Modal open={prefModal} onClose={() => setPrefModal(false)} title="My Dietary Preference">
        <form onSubmit={handleSavePref} className="space-y-3 text-xs">
          <div>
            <label className="block font-semibold mb-1">Dietary Type</label>
            <select value={pref.dietaryType} onChange={(e) => setPref({ ...pref, dietaryType: e.target.value })} className="os-select">
              <option value="VEG">VEG</option><option value="NON_VEG">NON-VEG</option><option value="JAIN">JAIN</option><option value="VEGAN">VEGAN</option>
            </select>
          </div>
          <div><label className="block font-semibold mb-1">Allergies</label><input value={pref.allergies} onChange={(e) => setPref({ ...pref, allergies: e.target.value })} placeholder="e.g. Peanuts, Lactose" className="os-input" /></div>
          <div><label className="block font-semibold mb-1">Notes</label><input value={pref.notes} onChange={(e) => setPref({ ...pref, notes: e.target.value })} className="os-input" /></div>
          <div className="flex justify-end gap-2 pt-2"><button type="button" onClick={() => setPrefModal(false)} className="btn-secondary">Cancel</button><button type="submit" className="btn-primary">Save</button></div>
        </form>
      </Modal>
    </div>
  );
}
