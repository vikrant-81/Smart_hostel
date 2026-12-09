import React, { useState, useEffect, useCallback } from 'react';
import { ShieldAlert } from 'lucide-react';
import api, { unwrap, errorMsg } from '../api/client';
import { PageHeader, StatusBadge, LoadingSkeleton, ErrorBanner } from '../components/ui';

export default function AuditTrailPage() {
  const [logs, setLogs] = useState([]);
  const [moduleFilter, setModuleFilter] = useState('');
  const [loading, setLoading] = useState(true);
  const [err, setErr] = useState('');

  const load = useCallback(async () => {
    setLoading(true);
    setErr('');
    try {
      const q = moduleFilter ? `&module=${moduleFilter}` : '';
      setLogs(unwrap(await api.get(`/audit-logs?size=50${q}`))?.content || []);
    } catch (e) {
      setErr(errorMsg(e));
    } finally {
      setLoading(false);
    }
  }, [moduleFilter]);

  useEffect(() => { load(); }, [load]);

  return (
    <div className="space-y-6">
      <PageHeader
        title="Security &amp; Audit Trail"
        badge="Immutable Compliance Log"
        subtitle="Actor identification, status transitions, financial verifications and sensitive medical record access"
        actions={
          <select value={moduleFilter} onChange={(e) => setModuleFilter(e.target.value)} className="os-select w-48">
            <option value="">All Modules</option>
            <option value="AUTH">AUTH</option>
            <option value="HOSTEL">HOSTEL</option>
            <option value="MEDICAL">MEDICAL</option>
            <option value="FINANCE">FINANCE</option>
            <option value="GYM">GYM</option>
            <option value="COMPLAINT">COMPLAINT</option>
            <option value="MAINTENANCE">MAINTENANCE</option>
            <option value="OUTPASS">OUTPASS</option>
            <option value="LEAVE">LEAVE</option>
          </select>
        }
      />

      {loading ? <LoadingSkeleton /> : err ? <ErrorBanner message={err} onRetry={load} /> : (
        <div className="erp-panel overflow-hidden">
          <table className="w-full text-left text-xs">
            <thead>
              <tr className="border-b border-[#E5E9E7] text-[#718096] bg-[#F5F7F6]">
                <th className="py-3 px-4">Timestamp</th>
                <th className="py-3 px-4">Actor &amp; Role</th>
                <th className="py-3 px-4">Module / Action</th>
                <th className="py-3 px-4">Affected Entity</th>
                <th className="py-3 px-4">Outcome</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-[#E5E9E7]">
              {logs.map((l) => (
                <tr key={l.id} className="hover:bg-[#F5F7F6]/60">
                  <td className="py-3 px-4 font-mono text-[11px] text-[#718096]">{l.createdAt?.slice(0, 19).replace('T', ' ')}</td>
                  <td className="py-3 px-4">
                    <p className="font-semibold text-[#253238] flex items-center gap-1.5"><ShieldAlert className="w-3.5 h-3.5 text-[#21865B]" /> {l.actorUsername}</p>
                    <p className="font-mono text-[10px] text-[#718096]">{l.actorRole} • {l.ipAddress || 'local'}</p>
                  </td>
                  <td className="py-3 px-4 font-mono"><span className="text-[#21865B] font-semibold">{l.module}</span> • {l.action}</td>
                  <td className="py-3 px-4 font-mono text-[#253238]">{l.entityType} #{l.entityId} <span className="block text-[10px] text-[#718096]">{l.detailsJson}</span></td>
                  <td className="py-3 px-4"><StatusBadge status={l.outcome} /></td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
}
