import React, { useState, useEffect, useCallback } from 'react';
import {
  Dumbbell, CheckCircle2, XCircle, Clock, Flame, Target, Trophy, Play, Plus, Timer
} from 'lucide-react';
import api, { unwrap, errorMsg } from '../api/client';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import { PageHeader, StatusBadge, LoadingSkeleton, ErrorBanner, Modal } from '../components/ui';

const EXERCISE_CATEGORIES = ['ALL', 'CHEST', 'BACK', 'SHOULDERS', 'ARMS', 'LEGS', 'CORE', 'CARDIO', 'MOBILITY', 'STRETCHING'];

export default function GymFitnessPage() {
  const { hasPermission, hasRole } = useAuth();
  const toast = useToast();
  const canManageRules = hasPermission('GYM:MANAGE_RULES');
  const canWorkout = hasPermission('WORKOUT:TRACK');
  const isResident = hasRole('RESIDENT');

  const [tab, setTab] = useState('access');
  const [rules, setRules] = useState([]);
  const [logs, setLogs] = useState([]);
  const [residents, setResidents] = useState([]);
  const [selectedResidentId, setSelectedResidentId] = useState('');
  const [checkTime, setCheckTime] = useState(() => new Date().toTimeString().slice(0, 5));
  const [decision, setDecision] = useState(null);

  const [exercises, setExercises] = useState([]);
  const [catFilter, setCatFilter] = useState('ALL');
  const [programs, setPrograms] = useState([]);
  const [sessions, setSessions] = useState([]);
  const [progress, setProgress] = useState(null);
  const [goals, setGoals] = useState([]);

  const [restLeft, setRestLeft] = useState(0);
  const [sessionModal, setSessionModal] = useState(false);
  const [ruleModal, setRuleModal] = useState(false);
  const [goalModal, setGoalModal] = useState(false);
  const [sessionForm, setSessionForm] = useState({ title: 'Evening Strength Session', programId: '', warmupNotes: '5 min dynamic warm-up', cooldownNotes: '5 min static stretching', durationMinutes: 45, restSeconds: 60, exerciseIds: [] });
  const [ruleForm, setRuleForm] = useState({ ruleName: '', startTime: '06:00', endTime: '08:00', endTimeExclusive: true, eligibleYears: '1,2,3,4', active: true, description: '' });
  const [goalForm, setGoalForm] = useState({ goalType: 'Weekly Workouts', targetValue: 4, currentValue: 1, unit: 'sessions/week' });

  const [loading, setLoading] = useState(true);
  const [err, setErr] = useState('');

  useEffect(() => {
    if (restLeft <= 0) return;
    const t = setTimeout(() => setRestLeft((s) => s - 1), 1000);
    return () => clearTimeout(t);
  }, [restLeft]);

  const load = useCallback(async () => {
    setLoading(true);
    setErr('');
    try {
      const [rList, lPage] = await Promise.all([
        api.get('/gym/rules'),
        api.get('/gym/logs?size=20')
      ]);
      setRules(unwrap(rList) || []);
      setLogs(unwrap(lPage)?.content || []);

      if (canManageRules) {
        const resPage = unwrap(await api.get('/residents?size=100'));
        const list = resPage?.content || [];
        setResidents(list);
        if (list.length > 0 && !selectedResidentId) setSelectedResidentId(String(list[0].id));
      }

      if (canWorkout) {
        const [ex, pr] = await Promise.all([
          api.get('/workouts/exercises'),
          api.get('/workouts/programs')
        ]);
        setExercises(unwrap(ex) || []);
        setPrograms(unwrap(pr) || []);
        if (isResident) {
          try {
            const [sess, prog, gl] = await Promise.all([
              api.get('/workouts/sessions'),
              api.get('/workouts/progress'),
              api.get('/workouts/goals')
            ]);
            setSessions(unwrap(sess) || []);
            setProgress(unwrap(prog));
            setGoals(unwrap(gl) || []);
          } catch {
            // Staff without resident profile skips personal sessions
          }
        }
      }
    } catch (e) {
      setErr(errorMsg(e));
    } finally {
      setLoading(false);
    }
  }, [canManageRules, canWorkout, isResident, selectedResidentId]);

  useEffect(() => { load(); }, [load]);

  const runAccessCheck = async (e) => {
    e?.preventDefault();
    try {
      const payload = { checkTime: `${checkTime}:00` };
      if (canManageRules && selectedResidentId) payload.residentId = Number(selectedResidentId);
      const res = unwrap(await api.post('/gym/check-access', payload));
      setDecision(res);
      toast[res.decision === 'ALLOWED' ? 'success' : 'error'](`Gym Access: ${res.decision.replace('_', ' ')}`);
      load();
    } catch (err) {
      toast.error(errorMsg(err));
    }
  };

  const handleSaveRule = async (e) => {
    e.preventDefault();
    try {
      await api.post('/gym/rules', ruleForm);
      toast.success('Gym access rule saved');
      setRuleModal(false);
      load();
    } catch (err) {
      toast.error(errorMsg(err));
    }
  };

  const handleCreateSession = async (e) => {
    e.preventDefault();
    try {
      const exPayload = sessionForm.exerciseIds.map((id) => ({
        exerciseId: Number(id), setsCount: 3, repsCount: 10, weightKg: 20, restSeconds: Number(sessionForm.restSeconds)
      }));
      await api.post('/workouts/sessions', {
        ...sessionForm,
        programId: sessionForm.programId ? Number(sessionForm.programId) : null,
        durationMinutes: Number(sessionForm.durationMinutes),
        restSeconds: Number(sessionForm.restSeconds),
        exercises: exPayload
      });
      toast.success('Workout session started');
      setSessionModal(false);
      load();
    } catch (err) {
      toast.error(errorMsg(err));
    }
  };

  const completeSession = async (id) => {
    try {
      await api.post(`/workouts/sessions/${id}/complete`, {});
      toast.success('Workout completed! Streak & PRs updated.');
      load();
    } catch (err) {
      toast.error(errorMsg(err));
    }
  };

  const handleCreateGoal = async (e) => {
    e.preventDefault();
    try {
      await api.post('/workouts/goals', { ...goalForm, targetValue: Number(goalForm.targetValue), currentValue: Number(goalForm.currentValue) });
      toast.success('Fitness goal added');
      setGoalModal(false);
      load();
    } catch (err) {
      toast.error(errorMsg(err));
    }
  };

  if (loading) return <LoadingSkeleton rows={6} />;
  if (err) return <ErrorBanner message={err} onRetry={load} />;

  const filteredExercises = catFilter === 'ALL' ? exercises : exercises.filter((ex) => ex.category === catFilter);

  return (
    <div className="space-y-6">
      <PageHeader
        title="Gym Access Monitor &amp; Training Platform"
        badge="FREE HOSTEL FACILITY • NO FEES OR BOOKING"
        subtitle="Rule-based access by academic year & local time, plus exercise library, workout programs & progress tracking"
        actions={
          <div className="flex flex-wrap gap-2">
            {restLeft > 0 && (
              <div className="px-3 py-2 rounded-lg bg-[#EAF5F0] border border-[#21865B]/30 text-xs font-mono font-semibold text-[#21865B] flex items-center gap-2">
                <Timer className="w-4 h-4" /> Rest: {restLeft}s
              </div>
            )}
            <button onClick={() => setRestLeft(60)} className="btn-secondary">
              <Timer className="w-4 h-4 text-[#21865B]" /> 60s Rest Timer
            </button>
            {canManageRules && (
              <button onClick={() => setRuleModal(true)} className="btn-primary">
                <Plus className="w-4 h-4" /> Add Access Rule
              </button>
            )}
          </div>
        }
      />

      <div className="flex flex-wrap gap-2">
        <button onClick={() => setTab('access')} className={tab === 'access' ? 'btn-primary py-2' : 'btn-secondary py-2'}>Access Monitor &amp; Schedule</button>
        {canWorkout && (
          <>
            <button onClick={() => setTab('training')} className={tab === 'training' ? 'btn-primary py-2' : 'btn-secondary py-2'}>My Workouts &amp; Progress</button>
            <button onClick={() => setTab('library')} className={tab === 'library' ? 'btn-primary py-2' : 'btn-secondary py-2'}>Exercise Library ({exercises.length})</button>
            <button onClick={() => setTab('programs')} className={tab === 'programs' ? 'btn-primary py-2' : 'btn-secondary py-2'}>Workout Programs ({programs.length})</button>
          </>
        )}
      </div>

      {tab === 'access' && (
        <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
          <div className="erp-panel p-5 space-y-4">
            <h3 className="text-sm font-semibold text-[#253238] flex items-center gap-2">
              <Dumbbell className="w-4 h-4 text-[#21865B]" /> Live Eligibility Evaluator
            </h3>
            <form onSubmit={runAccessCheck} className="space-y-3 text-xs">
              {canManageRules && (
                <div>
                  <label className="block font-semibold mb-1">Resident</label>
                  <select value={selectedResidentId} onChange={(e) => setSelectedResidentId(e.target.value)} className="os-select">
                    {residents.map((r) => (
                      <option key={r.id} value={r.id}>{r.residentCode} — {r.fullName} (Year {r.academicYear})</option>
                    ))}
                  </select>
                </div>
              )}
              <div>
                <label className="block font-semibold mb-1">Local Time to Evaluate</label>
                <input type="time" value={checkTime} onChange={(e) => setCheckTime(e.target.value)} className="os-input font-mono" />
              </div>
              <button type="submit" className="btn-primary w-full">Evaluate &amp; Log Gym Access</button>
            </form>

            {decision && (
              <div className={`p-4 rounded-lg border text-xs ${decision.decision === 'ALLOWED' ? 'bg-[#EAF5F0] border-[#21865B]/35' : 'bg-red-50 border-red-200'}`}>
                <div className="flex items-center gap-2 font-bold text-sm text-[#253238]">
                  {decision.decision === 'ALLOWED' ? <CheckCircle2 className="w-5 h-5 text-[#21865B]" /> : <XCircle className="w-5 h-5 text-red-600" />}
                  <span>{decision.decision.replace('_', ' ')}</span>
                </div>
                <p className="mt-2 text-[#253238]">{decision.reason}</p>
                <p className="mt-1 font-mono text-[11px] text-[#21865B] font-semibold">Free Facility: Yes • Booking Required: No</p>
              </div>
            )}
          </div>

          <div className="lg:col-span-2 erp-panel p-5 space-y-4">
            <h3 className="text-sm font-semibold text-[#253238]">Configured Gym Access Schedule (Admin-Configurable)</h3>
            <div className="grid sm:grid-cols-2 gap-3">
              {rules.map((r) => (
                <div key={r.id} className="erp-card-muted p-4 text-xs space-y-2">
                  <div className="flex items-center justify-between">
                    <span className="font-bold text-[#253238]">{r.ruleName}</span>
                    <StatusBadge status={r.active ? 'ACTIVE' : 'INACTIVE'} />
                  </div>
                  <p className="font-mono text-[#21865B] font-medium flex items-center gap-1.5">
                    <Clock className="w-3.5 h-3.5" /> {r.startTime?.slice(0, 5)} – {r.endTime?.slice(0, 5)} ({r.endTimeExclusive ? 'end exclusive' : 'end inclusive'})
                  </p>
                  <p className="text-[#253238]">Eligible Years: <span className="font-mono font-bold">{r.eligibleYears}</span></p>
                  <p className="text-[#718096] text-[11px]">{r.description}</p>
                </div>
              ))}
            </div>

            <h4 className="text-xs font-semibold uppercase tracking-wider text-[#718096] pt-2">Recent Access Logs</h4>
            <div className="space-y-2 max-h-60 overflow-y-auto">
              {logs.map((l) => (
                <div key={l.id} className="flex items-center justify-between p-2.5 rounded-lg bg-[#F5F7F6] border border-[#E5E9E7] text-xs">
                  <div>
                    <span className="font-semibold text-[#253238]">{l.residentName}</span>
                    <span className="text-[#718096] ml-2 font-mono">Yr {l.academicYear} @ {l.localTimeChecked?.slice(0, 5)}</span>
                    <p className="text-[11px] text-[#718096]">{l.reason}</p>
                  </div>
                  <StatusBadge status={l.decision} />
                </div>
              ))}
            </div>
          </div>
        </div>
      )}

      {tab === 'training' && (
        <div className="space-y-6">
          {progress && (
            <div className="grid grid-cols-2 lg:grid-cols-4 gap-4">
              <div className="erp-card p-4"><p className="text-xs text-[#718096]">Completed Workouts</p><p className="text-2xl font-bold font-mono text-[#253238] mt-1">{progress.completedSessions}</p></div>
              <div className="erp-card p-4"><p className="text-xs text-[#718096]">Current Streak</p><p className="text-2xl font-bold font-mono text-[#21865B] mt-1 flex items-center gap-1.5"><Flame className="w-5 h-5 text-[#E6B94D]" /> {progress.currentStreakDays}d</p></div>
              <div className="erp-card p-4"><p className="text-xs text-[#718096]">Weekly Minutes</p><p className="text-2xl font-bold font-mono text-[#172B35] mt-1">{progress.weeklyMinutes} min</p></div>
              <div className="erp-card p-4"><p className="text-xs text-[#718096]">Monthly Sessions</p><p className="text-2xl font-bold font-mono text-[#253238] mt-1">{progress.monthlySessions}</p></div>
            </div>
          )}

          <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
            <div className="lg:col-span-2 erp-panel p-5 space-y-4">
              <div className="flex items-center justify-between">
                <h3 className="text-sm font-semibold text-[#253238]">Workout Sessions</h3>
                <button onClick={() => setSessionModal(true)} className="btn-primary py-1.5 px-3 text-xs"><Play className="w-3.5 h-3.5" /> Start Session</button>
              </div>
              <div className="space-y-3">
                {sessions.map((s) => (
                  <div key={s.id} className="erp-card-muted p-4 text-xs space-y-2">
                    <div className="flex items-center justify-between">
                      <div>
                        <span className="font-bold text-[#253238] text-sm">{s.title}</span>
                        <span className="font-mono text-[#718096] ml-2">{s.sessionDate} • {s.durationMinutes} min</span>
                      </div>
                      <div className="flex items-center gap-2">
                        <StatusBadge status={s.status} />
                        {s.status !== 'COMPLETED' && (
                          <button onClick={() => completeSession(s.id)} className="btn-primary py-1 px-2.5 text-[11px]">Complete</button>
                        )}
                      </div>
                    </div>
                    {s.exercises?.length > 0 && (
                      <div className="flex flex-wrap gap-1.5 pt-1">
                        {s.exercises.map((we) => (
                          <span key={we.id} className="px-2 py-0.5 rounded bg-white border border-[#E5E9E7] font-mono text-[11px] text-[#253238]">
                            {we.exercise?.name}: {we.setsCount}×{we.repsCount} @ {we.weightKg}kg
                          </span>
                        ))}
                      </div>
                    )}
                  </div>
                ))}
              </div>
            </div>

            <div className="erp-panel p-5 space-y-4">
              <div className="flex items-center justify-between">
                <h3 className="text-sm font-semibold text-[#253238] flex items-center gap-2"><Target className="w-4 h-4 text-[#21865B]" /> Fitness Goals</h3>
                <button onClick={() => setGoalModal(true)} className="btn-secondary py-1 px-2.5 text-xs"><Plus className="w-3 h-3" /> Goal</button>
              </div>
              <div className="space-y-2.5 text-xs">
                {goals.map((g) => (
                  <div key={g.id} className="erp-card-muted p-3 space-y-1.5">
                    <div className="flex justify-between font-semibold text-[#253238]">
                      <span>{g.goalType}</span>
                      <StatusBadge status={g.status} />
                    </div>
                    <p className="font-mono text-[#21865B] font-semibold">{g.currentValue} / {g.targetValue} {g.unit}</p>
                  </div>
                ))}
              </div>
              {progress?.personalRecordsKg && Object.keys(progress.personalRecordsKg).length > 0 && (
                <div className="pt-3 border-t border-[#E5E9E7]">
                  <h4 className="text-xs font-bold uppercase tracking-wider text-[#8D6910] flex items-center gap-1.5 mb-2"><Trophy className="w-3.5 h-3.5 text-[#E6B94D]" /> Personal Records</h4>
                  {Object.entries(progress.personalRecordsKg).map(([ex, kg]) => (
                    <div key={ex} className="flex justify-between text-xs py-1">
                      <span className="text-[#253238]">{ex}</span>
                      <span className="font-mono font-bold text-[#253238]">{kg} kg</span>
                    </div>
                  ))}
                </div>
              )}
            </div>
          </div>
        </div>
      )}

      {tab === 'library' && (
        <div className="space-y-4">
          <div className="flex flex-wrap gap-1.5">
            {EXERCISE_CATEGORIES.map((c) => (
              <button key={c} onClick={() => setCatFilter(c)} className={`px-3 py-1.5 rounded-lg text-xs font-semibold transition-colors ${catFilter === c ? 'bg-[#21865B] text-white' : 'bg-[#F5F7F6] border border-[#E5E9E7] text-[#253238] hover:bg-[#EAEFED]'}`}>
                {c}
              </button>
            ))}
          </div>
          <div className="grid sm:grid-cols-2 lg:grid-cols-3 gap-4">
            {filteredExercises.map((ex) => (
              <div key={ex.id} className="erp-card p-4 space-y-2 text-xs">
                <div className="flex items-center justify-between">
                  <span className="text-sm font-bold text-[#253238]">{ex.name}</span>
                  <span className="px-2 py-0.5 rounded bg-[#EAF5F0] text-[#21865B] font-mono text-[10px] font-semibold">{ex.category}</span>
                </div>
                <p className="text-[#172B35] font-mono text-[11px]">{ex.difficulty} • {ex.equipment}</p>
                <p className="text-[#718096] leading-relaxed">{ex.instructions}</p>
              </div>
            ))}
          </div>
        </div>
      )}

      {tab === 'programs' && (
        <div className="grid sm:grid-cols-2 lg:grid-cols-3 gap-4">
          {programs.map((p) => (
            <div key={p.id} className="erp-card p-5 space-y-2.5 text-xs">
              <div className="flex items-center justify-between">
                <span className="text-sm font-bold text-[#253238]">{p.name}</span>
                <StatusBadge status={p.difficulty} />
              </div>
              <p className="font-mono text-[#21865B] font-semibold">{p.programType.replace(/_/g, ' ')} • {p.durationWeeks}w • {p.daysPerWeek}d/wk</p>
              <p className="text-[#718096] leading-relaxed">{p.description}</p>
            </div>
          ))}
        </div>
      )}

      <Modal open={ruleModal} onClose={() => setRuleModal(false)} title="Configure Gym Access Rule">
        <form onSubmit={handleSaveRule} className="space-y-3 text-xs">
          <div><label className="block font-semibold mb-1">Rule Name</label><input required value={ruleForm.ruleName} onChange={(e) => setRuleForm({ ...ruleForm, ruleName: e.target.value })} placeholder="e.g. Afternoon Slot" className="os-input" /></div>
          <div className="grid grid-cols-2 gap-3">
            <div><label className="block font-semibold mb-1">Start Time</label><input required type="time" value={ruleForm.startTime} onChange={(e) => setRuleForm({ ...ruleForm, startTime: e.target.value })} className="os-input" /></div>
            <div><label className="block font-semibold mb-1">End Time</label><input required type="time" value={ruleForm.endTime} onChange={(e) => setRuleForm({ ...ruleForm, endTime: e.target.value })} className="os-input" /></div>
          </div>
          <div><label className="block font-semibold mb-1">Eligible Years (comma-separated, e.g. 2,3,4)</label><input required value={ruleForm.eligibleYears} onChange={(e) => setRuleForm({ ...ruleForm, eligibleYears: e.target.value })} className="os-input font-mono" /></div>
          <label className="flex items-center gap-2"><input type="checkbox" checked={ruleForm.endTimeExclusive} onChange={(e) => setRuleForm({ ...ruleForm, endTimeExclusive: e.target.checked })} /> End time exclusive</label>
          <div className="flex justify-end gap-2 pt-2"><button type="button" onClick={() => setRuleModal(false)} className="btn-secondary">Cancel</button><button type="submit" className="btn-primary">Save Rule</button></div>
        </form>
      </Modal>

      <Modal open={sessionModal} onClose={() => setSessionModal(false)} title="Start Workout Session">
        <form onSubmit={handleCreateSession} className="space-y-3 text-xs">
          <div><label className="block font-semibold mb-1">Session Title</label><input required value={sessionForm.title} onChange={(e) => setSessionForm({ ...sessionForm, title: e.target.value })} className="os-input" /></div>
          <div>
            <label className="block font-semibold mb-1">Program Template (Optional)</label>
            <select value={sessionForm.programId} onChange={(e) => setSessionForm({ ...sessionForm, programId: e.target.value })} className="os-select">
              <option value="">-- Custom Session --</option>
              {programs.map((p) => <option key={p.id} value={p.id}>{p.name}</option>)}
            </select>
          </div>
          <div>
            <label className="block font-semibold mb-1">Select Exercises (Ctrl/Cmd + Click for multiple)</label>
            <select multiple value={sessionForm.exerciseIds} onChange={(e) => setSessionForm({ ...sessionForm, exerciseIds: Array.from(e.target.selectedOptions, (o) => o.value) })} className="os-input h-28">
              {exercises.map((ex) => <option key={ex.id} value={ex.id}>{ex.name} ({ex.category})</option>)}
            </select>
          </div>
          <div className="flex justify-end gap-2 pt-2"><button type="button" onClick={() => setSessionModal(false)} className="btn-secondary">Cancel</button><button type="submit" className="btn-primary">Start Workout</button></div>
        </form>
      </Modal>

      <Modal open={goalModal} onClose={() => setGoalModal(false)} title="Add Fitness Goal">
        <form onSubmit={handleCreateGoal} className="space-y-3 text-xs">
          <div><label className="block font-semibold mb-1">Goal Type</label><input required value={goalForm.goalType} onChange={(e) => setGoalForm({ ...goalForm, goalType: e.target.value })} className="os-input" /></div>
          <div className="grid grid-cols-3 gap-2">
            <div><label className="block font-semibold mb-1">Current</label><input required type="number" value={goalForm.currentValue} onChange={(e) => setGoalForm({ ...goalForm, currentValue: e.target.value })} className="os-input" /></div>
            <div><label className="block font-semibold mb-1">Target</label><input required type="number" value={goalForm.targetValue} onChange={(e) => setGoalForm({ ...goalForm, targetValue: e.target.value })} className="os-input" /></div>
            <div><label className="block font-semibold mb-1">Unit</label><input required value={goalForm.unit} onChange={(e) => setGoalForm({ ...goalForm, unit: e.target.value })} className="os-input" /></div>
          </div>
          <div className="flex justify-end gap-2 pt-2"><button type="button" onClick={() => setGoalModal(false)} className="btn-secondary">Cancel</button><button type="submit" className="btn-primary">Save Goal</button></div>
        </form>
      </Modal>
    </div>
  );
}
