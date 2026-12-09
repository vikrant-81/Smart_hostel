import React from 'react';
import { useNavigate } from 'react-router-dom';
import { Building2, ShieldCheck, Users, GraduationCap, ArrowRight } from 'lucide-react';
import { INSTITUTIONAL_HOSTELS } from '../utils/hostels';
import { useAuth } from '../context/AuthContext';

const HALL_ICONS = {
  SWAMI_VIVEKANAND: GraduationCap,
  VIKRAM_SARABHAI: Building2,
  KALPANA_CHAWLA: ShieldCheck
};

export default function HostelSelectionPage() {
  const { selectHostel } = useAuth();
  const navigate = useNavigate();

  const handleSelect = (hostel) => {
    selectHostel(hostel);
    navigate('/login');
  };

  return (
    <div className="min-h-screen bg-[#F5F7F6] flex flex-col justify-between">
      {/* Institutional Header Strip */}
      <header className="bg-[#172B35] text-white border-b border-[#203844]">
        <div className="max-w-6xl mx-auto px-6 py-4 flex items-center justify-between gap-4">
          <div className="flex items-center gap-3">
            <div className="w-9 h-9 rounded-lg bg-[#21865B] flex items-center justify-center shrink-0">
              <Building2 className="w-5 h-5 text-white" />
            </div>
            <div>
              <p className="text-sm font-bold tracking-wide text-white">SMART CAMPUS OS</p>
              <p className="text-xs text-slate-300">Hindustan College of Science &amp; Technology, Farah, Mathura</p>
            </div>
          </div>
          <span className="hidden sm:inline-flex items-center px-3 py-1 rounded-md bg-white/10 text-xs font-medium text-slate-200">
            Academic Session 2026–2027
          </span>
        </div>
      </header>

      {/* Main Hostel Selection Content */}
      <main className="flex-1 max-w-6xl w-full mx-auto px-6 py-12 flex flex-col justify-center">
        <div className="text-center max-w-2xl mx-auto mb-10">
          <p className="text-xs font-semibold uppercase tracking-widest text-[#21865B] mb-2">
            Institutional Residential Portal
          </p>
          <h1 className="text-3xl sm:text-4xl font-bold tracking-tight text-[#253238]">
            SMART CAMPUS OS
          </h1>
          <p className="text-base font-medium text-[#253238] mt-2">
            Integrated Hostel Management System
          </p>
          <p className="text-sm text-[#718096] mt-1">
            Hindustan College of Science &amp; Technology, Farah, Mathura
          </p>
          <p className="text-sm text-[#718096] mt-4">
            Select your residential hall below to proceed to secure authentication.
          </p>
        </div>

        {/* Three Balanced Institutional Hostel Cards */}
        <div className="grid grid-cols-1 md:grid-cols-3 gap-6">
          {INSTITUTIONAL_HOSTELS.map((hostel) => {
            const Icon = HALL_ICONS[hostel.key] || Building2;
            return (
              <div
                key={hostel.key}
                className="bg-white border border-[#E5E9E7] rounded-xl p-6 flex flex-col justify-between shadow-sm hover:border-[#21865B]/50 transition-colors"
              >
                <div>
                  <div className="flex items-center justify-between gap-3 mb-5">
                    <div className="w-11 h-11 rounded-lg bg-[#EAF5F0] border border-[#21865B]/20 flex items-center justify-center text-[#21865B]">
                      <Icon className="w-6 h-6" />
                    </div>
                    <span className="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-md bg-[#F5F7F6] border border-[#E5E9E7] text-xs font-medium text-[#253238]">
                      <Users className="w-3.5 h-3.5 text-[#718096]" />
                      {hostel.eligibility}
                    </span>
                  </div>

                  <p className="text-xs font-semibold uppercase tracking-wider text-[#21865B]">
                    {hostel.category}
                  </p>
                  <h2 className="text-xl font-bold text-[#253238] mt-1">
                    {hostel.name}
                  </h2>
                  <p className="text-sm text-[#718096] mt-3 leading-relaxed">
                    {hostel.description}
                  </p>
                </div>

                <div className="mt-6 pt-5 border-t border-[#E5E9E7]">
                  <button
                    type="button"
                    onClick={() => handleSelect(hostel)}
                    className="btn-primary w-full py-2.5"
                  >
                    <span>Select Hostel</span>
                    <ArrowRight className="w-4 h-4" />
                  </button>
                </div>
              </div>
            );
          })}
        </div>
      </main>

      {/* Institutional Footer */}
      <footer className="bg-white border-t border-[#E5E9E7] py-4 px-6 text-center text-xs text-[#718096]">
        SMART CAMPUS OS • Department of Computer Science &amp; Engineering • HCST Farah, Mathura
      </footer>
    </div>
  );
}
