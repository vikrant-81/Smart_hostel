import React, { useState } from 'react';
import { useNavigate, Link, Navigate } from 'react-router-dom';
import {
  Building2, ArrowLeft, Lock, User, Eye, EyeOff, ArrowRight, ChevronDown, ChevronUp
} from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { errorMsg } from '../api/client';

const DEV_DEMO_ACCOUNTS = [
  { role: 'Super Admin', username: 'superadmin' },
  { role: 'Hostel Admin', username: 'hosteladmin' },
  { role: 'Warden', username: 'warden' },
  { role: 'Resident (Yr 4)', username: 'resident1' },
  { role: 'Resident (Yr 1)', username: 'resident2' },
  { role: 'Mess Manager', username: 'mess' },
  { role: 'Medical Staff', username: 'medical' },
  { role: 'Security Staff', username: 'security' },
  { role: 'Maintenance', username: 'maintenance' },
  { role: 'Sports / Gym', username: 'sports' },
  { role: 'Inventory Mgr', username: 'inventory' },
  { role: 'Finance Staff', username: 'finance' }
];

export default function LoginPage() {
  const { login, selectedHostel } = useAuth();
  const navigate = useNavigate();

  const [username, setUsername] = useState('');
  const [password, setPassword] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [error, setError] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [demoOpen, setDemoOpen] = useState(false);

  if (!selectedHostel) {
    return <Navigate to="/select-hostel" replace />;
  }

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setSubmitting(true);
    try {
      const res = await login(username.trim(), password);
      navigate(res.dashboardRoute || '/dashboard', { replace: true });
    } catch (err) {
      setError(errorMsg(err));
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="min-h-screen bg-[#F5F7F6] flex flex-col justify-between">
      {/* Top Institutional Bar */}
      <header className="bg-[#172B35] text-white border-b border-[#203844]">
        <div className="max-w-5xl mx-auto px-6 py-4 flex items-center justify-between gap-4">
          <div className="flex items-center gap-3">
            <div className="w-8 h-8 rounded-lg bg-[#21865B] flex items-center justify-center">
              <Building2 className="w-4 h-4 text-white" />
            </div>
            <div>
              <p className="text-sm font-bold tracking-wide">SMART CAMPUS OS</p>
              <p className="text-xs text-slate-300">HCST Hostel Management ERP</p>
            </div>
          </div>
          <Link
            to="/select-hostel"
            className="inline-flex items-center gap-1.5 text-xs font-medium text-slate-200 hover:text-white px-3 py-1.5 rounded-lg bg-white/10 hover:bg-white/15 transition-colors"
          >
            <ArrowLeft className="w-3.5 h-3.5" />
            Back to Hostel Selection
          </Link>
        </div>
      </header>

      {/* Centered Login Card */}
      <main className="flex-1 flex items-center justify-center p-6">
        <div className="w-full max-w-md bg-white border border-[#E5E9E7] rounded-xl shadow-sm p-7 sm:p-8">
          {/* Selected Hostel Banner */}
          <div className="p-3.5 rounded-lg bg-[#EAF5F0] border border-[#21865B]/25 mb-6 flex items-start justify-between gap-3">
            <div>
              <p className="text-[11px] font-semibold uppercase tracking-wider text-[#21865B]">
                Selected Hostel
              </p>
              <p className="text-sm font-bold text-[#253238] mt-0.5">{selectedHostel.name}</p>
              <p className="text-xs text-[#718096]">{selectedHostel.category} • {selectedHostel.eligibility}</p>
            </div>
            <Link
              to="/select-hostel"
              className="text-xs font-semibold text-[#21865B] hover:underline shrink-0"
            >
              Change
            </Link>
          </div>

          <h1 className="text-xl font-bold text-[#253238]">Portal Sign In</h1>
          <p className="text-xs text-[#718096] mt-1">
            Enter your institutional username or email and password to continue.
          </p>

          {error && (
            <div className="mt-4 p-3 rounded-lg bg-red-50 border border-red-200 text-xs text-red-700 font-medium">
              {error}
            </div>
          )}

          <form onSubmit={handleSubmit} className="mt-5 space-y-4">
            <div>
              <label className="block text-xs font-semibold text-[#253238] mb-1.5">
                Username or Email
              </label>
              <div className="relative">
                <User className="w-4 h-4 text-[#718096] absolute left-3.5 top-1/2 -translate-y-1/2" />
                <input
                  required
                  autoComplete="username"
                  value={username}
                  onChange={(e) => setUsername(e.target.value)}
                  placeholder="Enter username or email"
                  className="os-input pl-10"
                />
              </div>
            </div>

            <div>
              <label className="block text-xs font-semibold text-[#253238] mb-1.5">
                Password
              </label>
              <div className="relative">
                <Lock className="w-4 h-4 text-[#718096] absolute left-3.5 top-1/2 -translate-y-1/2" />
                <input
                  required
                  type={showPassword ? 'text' : 'password'}
                  autoComplete="current-password"
                  value={password}
                  onChange={(e) => setPassword(e.target.value)}
                  placeholder="Enter password"
                  className="os-input pl-10 pr-10"
                />
                <button
                  type="button"
                  onClick={() => setShowPassword((v) => !v)}
                  aria-label={showPassword ? 'Hide password' : 'Show password'}
                  className="absolute right-3 top-1/2 -translate-y-1/2 text-[#718096] hover:text-[#253238] p-1"
                >
                  {showPassword ? <EyeOff className="w-4 h-4" /> : <Eye className="w-4 h-4" />}
                </button>
              </div>
            </div>

            <button type="submit" disabled={submitting} className="btn-primary w-full py-2.5">
              <span>{submitting ? 'Signing In...' : 'Sign In'}</span>
              <ArrowRight className="w-4 h-4" />
            </button>
          </form>

          <div className="mt-5 pt-4 border-t border-[#E5E9E7] flex items-center justify-between text-xs">
            <Link to="/select-hostel" className="inline-flex items-center gap-1 text-[#718096] hover:text-[#253238] font-medium">
              <ArrowLeft className="w-3.5 h-3.5" />
              Back to Hostel Selection
            </Link>
            <span className="text-[#718096]">JWT Protected</span>
          </div>

          {/* Development-Only Collapsible Demo Access (never rendered in production builds) */}
          {import.meta.env.DEV && (
            <div className="mt-4 pt-3 border-t border-[#E5E9E7]">
              <button
                type="button"
                onClick={() => setDemoOpen((o) => !o)}
                className="w-full flex items-center justify-between text-xs font-medium text-[#718096] hover:text-[#253238] py-1"
              >
                <span>Development Demo Access</span>
                {demoOpen ? <ChevronUp className="w-4 h-4" /> : <ChevronDown className="w-4 h-4" />}
              </button>
              {demoOpen && (
                <div className="mt-2.5 p-3 rounded-lg bg-[#F5F7F6] border border-[#E5E9E7] space-y-2">
                  <p className="text-[11px] text-[#718096]">
                    Development seed helper — select a username to prefill (enter local dev seed password):
                  </p>
                  <div className="grid grid-cols-2 gap-1.5">
                    {DEV_DEMO_ACCOUNTS.map((acc) => (
                      <button
                        key={acc.username}
                        type="button"
                        onClick={() => setUsername(acc.username)}
                        className="text-left px-2.5 py-1.5 rounded-md bg-white border border-[#E5E9E7] hover:border-[#21865B] text-[11px] text-[#253238] transition-colors truncate"
                      >
                        <span className="font-medium">{acc.role}</span>
                        <span className="text-[#718096] ml-1 font-mono">({acc.username})</span>
                      </button>
                    ))}
                  </div>
                </div>
              )}
            </div>
          )}
        </div>
      </main>

      <footer className="bg-white border-t border-[#E5E9E7] py-3.5 px-6 text-center text-xs text-[#718096]">
        Hindustan College of Science &amp; Technology, Farah, Mathura
      </footer>
    </div>
  );
}
