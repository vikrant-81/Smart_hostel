import React, { useState, useEffect, useCallback } from 'react';
import { Settings, Shield, Users, Plus, Save } from 'lucide-react';
import api, { unwrap, errorMsg } from '../api/client';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import { PageHeader, StatusBadge, LoadingSkeleton, ErrorBanner, Modal } from '../components/ui';

export default function AdminGovernancePage() {
  const { hasPermission } = useAuth();
  const toast = useToast();
  const canRoles = hasPermission('ROLE:MANAGE');
  const canSettings = hasPermission('SETTINGS:MANAGE');

  const [tab, setTab] = useState('users');
  const [users, setUsers] = useState([]);
  const [roles, setRoles] = useState([]);
  const [permissions, setPermissions] = useState([]);
  const [settings, setSettings] = useState([]);
  const [loading, setLoading] = useState(true);
  const [err, setErr] = useState('');
  const [userModal, setUserModal] = useState(false);
  const [userForm, setUserForm] = useState({ username: '', email: '', password: '', fullName: '', phone: '', roleCode: 'WARDEN' });

  const load = useCallback(async () => {
    setLoading(true);
    setErr('');
    try {
      const [uRes, rRes, pRes] = await Promise.all([
        api.get('/users?size=100'),
        api.get('/roles'),
        api.get('/roles/permissions')
      ]);
      setUsers(unwrap(uRes)?.content || []);
      setRoles(unwrap(rRes) || []);
      setPermissions(unwrap(pRes) || []);
      if (canSettings) {
        setSettings(unwrap(await api.get('/settings')) || []);
      }
    } catch (e) {
      setErr(errorMsg(e));
    } finally {
      setLoading(false);
    }
  }, [canSettings]);

  useEffect(() => { load(); }, [load]);

  const handleCreateUser = async (e) => {
    e.preventDefault();
    try {
      await api.post('/users', { ...userForm, roleCodes: [userForm.roleCode] });
      toast.success('User created');
      setUserModal(false);
      load();
    } catch (e) {
      toast.error(errorMsg(e));
    }
  };

  const toggleRolePermission = async (role, permCode) => {
    if (!canRoles) return;
    const current = new Set(role.permissionCodes || []);
    if (current.has(permCode)) current.delete(permCode);
    else current.add(permCode);
    try {
      await api.put(`/roles/${role.id}/permissions`, { permissionCodes: Array.from(current) });
      toast.success(`Updated ${role.code} permissions`);
      load();
    } catch (e) {
      toast.error(errorMsg(e));
    }
  };

  const updateSetting = async (s, nextVal) => {
    try {
      await api.put(`/settings/${s.settingKey}`, { value: nextVal });
      toast.success(`Updated ${s.settingKey}`);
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
        title="Users, RBAC &amp; Institutional Rules"
        badge="Configurable Access Control"
        subtitle="Manage user accounts, role-permission matrix, and configurable institutional policies"
        actions={
          <button onClick={() => setUserModal(true)} className="btn-primary">
            <Plus className="w-4 h-4" /> New User
          </button>
        }
      />

      <div className="flex gap-2">
        <button onClick={() => setTab('users')} className={tab === 'users' ? 'btn-primary py-2' : 'btn-secondary py-2'}><Users className="w-4 h-4" /> Users ({users.length})</button>
        <button onClick={() => setTab('rbac')} className={tab === 'rbac' ? 'btn-primary py-2' : 'btn-secondary py-2'}><Shield className="w-4 h-4" /> Role-Permission Matrix</button>
        {canSettings && <button onClick={() => setTab('settings')} className={tab === 'settings' ? 'btn-primary py-2' : 'btn-secondary py-2'}><Settings className="w-4 h-4" /> Institutional Rules</button>}
      </div>

      {tab === 'users' && (
        <div className="erp-panel overflow-hidden">
          <table className="w-full text-left text-xs">
            <thead>
              <tr className="border-b border-[#E5E9E7] text-[#718096] bg-[#F5F7F6]">
                <th className="py-3 px-4">User</th>
                <th className="py-3 px-4">Email</th>
                <th className="py-3 px-4">Roles</th>
                <th className="py-3 px-4">Status</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-[#E5E9E7]">
              {users.map((u) => (
                <tr key={u.id} className="hover:bg-[#F5F7F6]/60">
                  <td className="py-3 px-4"><p className="font-semibold text-[#253238]">{u.fullName}</p><p className="font-mono text-[11px] text-[#21865B]">@{u.username}</p></td>
                  <td className="py-3 px-4 text-[#718096]">{u.email}</td>
                  <td className="py-3 px-4 space-x-1">{(u.roles || []).map((r) => <span key={r} className="px-2 py-0.5 rounded bg-[#F5F7F6] border border-[#E5E9E7] text-[#253238] font-mono text-[10px]">{r}</span>)}</td>
                  <td className="py-3 px-4"><StatusBadge status={u.status} /></td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      {tab === 'rbac' && (
        <div className="erp-panel p-5 overflow-x-auto">
          <p className="text-xs text-[#718096] mb-4">Click a toggle to grant/revoke backend permission on a role (enforced immediately via Spring Security).</p>
          <table className="w-full text-left text-[11px]">
            <thead>
              <tr className="border-b border-[#E5E9E7] text-[#718096]">
                <th className="py-2 pr-4 sticky left-0 bg-white">Permission</th>
                {roles.map((r) => <th key={r.id} className="py-2 px-2 text-center font-mono text-[#253238]">{r.code}</th>)}
              </tr>
            </thead>
            <tbody className="divide-y divide-[#E5E9E7]">
              {permissions.map((p) => (
                <tr key={p.id} className="hover:bg-[#F5F7F6]/60">
                  <td className="py-2 pr-4 font-mono text-[#253238] sticky left-0 bg-white">{p.code}</td>
                  {roles.map((r) => {
                    const has = r.permissionCodes?.includes(p.code);
                    return (
                      <td key={r.id} className="py-2 px-2 text-center">
                        <button
                          disabled={!canRoles}
                          onClick={() => toggleRolePermission(r, p.code)}
                          className={`w-6 h-6 rounded-md text-[10px] font-bold transition-colors ${
                            has ? 'bg-[#EAF5F0] text-[#21865B] border border-[#21865B]/40' : 'bg-[#F5F7F6] text-[#718096] border border-[#E5E9E7]'
                          }`}
                        >
                          {has ? '✓' : '—'}
                        </button>
                      </td>
                    );
                  })}
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      {tab === 'settings' && (
        <div className="grid gap-3">
          {settings.map((s) => (
            <div key={s.settingKey} className="erp-card p-4 flex flex-col sm:flex-row sm:items-center justify-between gap-3 text-xs">
              <div>
                <p className="font-mono font-bold text-[#21865B]">{s.settingKey}</p>
                <p className="text-[#718096] mt-0.5">{s.description}</p>
              </div>
              <div className="flex items-center gap-2 shrink-0">
                <input
                  defaultValue={s.settingValue}
                  id={`set-${s.settingKey}`}
                  className="os-input w-40 font-mono"
                />
                <button
                  onClick={() => updateSetting(s, document.getElementById(`set-${s.settingKey}`).value)}
                  className="btn-primary py-2 px-3 text-xs"
                >
                  <Save className="w-3.5 h-3.5" /> Save
                </button>
              </div>
            </div>
          ))}
        </div>
      )}

      <Modal open={userModal} onClose={() => setUserModal(false)} title="Create User Account">
        <form onSubmit={handleCreateUser} className="space-y-3 text-xs">
          <div className="grid grid-cols-2 gap-3">
            <div><label className="block font-semibold mb-1">Username</label><input required value={userForm.username} onChange={(e) => setUserForm({ ...userForm, username: e.target.value })} className="os-input" /></div>
            <div><label className="block font-semibold mb-1">Full Name</label><input required value={userForm.fullName} onChange={(e) => setUserForm({ ...userForm, fullName: e.target.value })} className="os-input" /></div>
          </div>
          <div className="grid grid-cols-2 gap-3">
            <div><label className="block font-semibold mb-1">Email</label><input required type="email" value={userForm.email} onChange={(e) => setUserForm({ ...userForm, email: e.target.value })} className="os-input" /></div>
            <div><label className="block font-semibold mb-1">Password</label><input required type="password" value={userForm.password} onChange={(e) => setUserForm({ ...userForm, password: e.target.value })} className="os-input" /></div>
          </div>
          <div>
            <label className="block font-semibold mb-1">Role</label>
            <select value={userForm.roleCode} onChange={(e) => setUserForm({ ...userForm, roleCode: e.target.value })} className="os-select">
              {roles.map((r) => <option key={r.id} value={r.code}>{r.name} ({r.code})</option>)}
            </select>
          </div>
          <div className="flex justify-end gap-2 pt-2"><button type="button" onClick={() => setUserModal(false)} className="btn-secondary">Cancel</button><button type="submit" className="btn-primary">Create User</button></div>
        </form>
      </Modal>
    </div>
  );
}
