import React, { useState, useEffect, useMemo } from 'react';
import { Outlet, NavLink, useNavigate, useLocation } from 'react-router-dom';
import {
  LayoutDashboard, Building2, Users, CalendarCheck, FileClock, ShieldCheck,
  Utensils, Stethoscope, Trophy, Dumbbell, CalendarDays, MessageSquareWarning,
  Wrench, Package, Zap, Wallet, Bell, ShieldAlert, Settings, LogOut,
  Search, ChevronLeft, ChevronRight, Plus, Clock, Menu, X, UserCircle2
} from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import api, { unwrap } from '../api/client';

const ROUTE_TITLES = {
  '/dashboard': 'Smart Overview',
  '/resident-hub': 'Resident Command',
  '/hostels': 'Hostel Map',
  '/residents': 'Residents',
  '/attendance': 'Attendance',
  '/leaves': 'Leave Requests',
  '/outpasses': 'Outpass & Gate',
  '/mess': 'MessMate',
  '/medical': 'Dispensary / Medical',
  '/sports': 'Sports Arena',
  '/gym': 'Gym & Fitness',
  '/events': 'Events Hub',
  '/complaints': 'Complaints',
  '/maintenance': 'Maintenance',
  '/assets': 'Inventory & Assets',
  '/utilities': 'Utilities',
  '/finance': 'Finance',
  '/notifications': 'Notifications',
  '/admin': 'Role Administration',
  '/audit': 'Audit Trail'
};

export default function AppLayout() {
  const { user, selectedHostel, logout, hasAnyPermission } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const [collapsed, setCollapsed] = useState(false);
  const [mobileOpen, setMobileOpen] = useState(false);
  const [unreadCount, setUnreadCount] = useState(0);
  const [notifications, setNotifications] = useState([]);
  const [notifOpen, setNotifOpen] = useState(false);
  const [quickOpen, setQuickOpen] = useState(false);
  const [searchQuery, setSearchQuery] = useState('');
  const [now, setNow] = useState(new Date());

  useEffect(() => {
    const t = setInterval(() => setNow(new Date()), 1000);
    return () => clearInterval(t);
  }, []);

  const loadUnread = async () => {
    try {
      const res = unwrap(await api.get('/notifications/unread-count'));
      setUnreadCount(res?.unreadCount || 0);
    } catch {
      // ignore
    }
  };

  useEffect(() => {
    loadUnread();
    const poll = setInterval(loadUnread, 30000);
    return () => clearInterval(poll);
  }, []);

  const openNotifications = async () => {
    const next = !notifOpen;
    setNotifOpen(next);
    setQuickOpen(false);
    if (next) {
      try {
        const res = unwrap(await api.get('/notifications?size=8'));
        setNotifications(res?.content || []);
      } catch {
        // ignore
      }
    }
  };

  const markRead = async (id) => {
    try {
      await api.patch(`/notifications/${id}/read`);
      setNotifications((prev) => prev.map((n) => (n.id === id ? { ...n, read: true } : n)));
      setUnreadCount((c) => Math.max(0, c - 1));
    } catch {
      // ignore
    }
  };

  const navGroups = useMemo(() => [
    {
      label: 'Overview',
      items: [
        { to: '/dashboard', label: 'Smart Overview', icon: LayoutDashboard, perms: ['REPORT:ADMIN', 'REPORT:DEPT'] },
        { to: '/resident-hub', label: 'Resident Command', icon: UserCircle2, perms: ['RESIDENT:SELF'] }
      ]
    },
    {
      label: 'Accommodation & Ops',
      items: [
        { to: '/hostels', label: 'Hostel Map', icon: Building2, perms: ['HOSTEL:VIEW', 'HOSTEL:MANAGE', 'ALLOCATION:MANAGE'] },
        { to: '/residents', label: 'Residents', icon: Users, perms: ['RESIDENT:VIEW', 'RESIDENT:MANAGE'] },
        { to: '/attendance', label: 'Attendance', icon: CalendarCheck, perms: ['ATTENDANCE:MANAGE', 'ATTENDANCE:VIEW'] },
        { to: '/leaves', label: 'Leave Requests', icon: FileClock, perms: ['LEAVE:APPLY', 'LEAVE:APPROVE', 'LEAVE:VIEW'] },
        { to: '/outpasses', label: 'Outpass & Gate', icon: ShieldCheck, perms: ['OUTPASS:APPLY', 'OUTPASS:APPROVE', 'OUTPASS:VERIFY_GATE'] }
      ]
    },
    {
      label: 'Campus Services',
      items: [
        { to: '/mess', label: 'MessMate', icon: Utensils, perms: ['MESS:VIEW', 'MESS:SELECT', 'MESS:MANAGE'] },
        { to: '/medical', label: 'Dispensary / Medical', icon: Stethoscope, perms: ['MEDICAL:MANAGE', 'MEDICAL:VIEW_SUMMARY'] },
        { to: '/sports', label: 'Sports Arena', icon: Trophy, perms: ['SPORTS:MANAGE', 'SPORTS:PARTICIPATE'] },
        { to: '/gym', label: 'Gym & Fitness', icon: Dumbbell, perms: ['GYM:CHECK', 'GYM:MANAGE_RULES', 'WORKOUT:TRACK'] },
        { to: '/events', label: 'Events Hub', icon: CalendarDays, perms: ['EVENT:MANAGE', 'EVENT:REGISTER'] }
      ]
    },
    {
      label: 'Facilities & Assets',
      items: [
        { to: '/complaints', label: 'Complaints', icon: MessageSquareWarning, perms: ['COMPLAINT:CREATE', 'COMPLAINT:MANAGE'] },
        { to: '/maintenance', label: 'Maintenance', icon: Wrench, perms: ['WORK_ORDER:MANAGE', 'WORK_ORDER:EXECUTE'] },
        { to: '/assets', label: 'Inventory & Assets', icon: Package, perms: ['ASSET:MANAGE', 'ASSET:VIEW'] },
        { to: '/utilities', label: 'Utilities', icon: Zap, perms: ['UTILITY:MANAGE', 'UTILITY:VIEW'] }
      ]
    },
    {
      label: 'Finance & Admin',
      items: [
        { to: '/finance', label: 'Finance', icon: Wallet, perms: ['FINANCE:MANAGE', 'FINANCE:VIEW_SUMMARY', 'FINANCE:VIEW_OWN'] },
        { to: '/notifications', label: 'Notifications', icon: Bell, perms: ['NOTIFICATION:READ', 'NOTICE:PUBLISH'] },
        { to: '/admin', label: 'Role Administration', icon: Settings, perms: ['USER:MANAGE', 'ROLE:MANAGE', 'SETTINGS:MANAGE'] },
        { to: '/audit', label: 'Audit Trail', icon: ShieldAlert, perms: ['AUDIT:VIEW'] }
      ]
    }
  ], []);

  const visibleItems = useMemo(() => {
    return navGroups.flatMap((g) => g.items).filter((item) => hasAnyPermission(item.perms));
  }, [navGroups, hasAnyPermission]);

  const searchMatches = useMemo(() => {
    if (!searchQuery.trim()) return [];
    const q = searchQuery.toLowerCase();
    return visibleItems.filter((i) => i.label.toLowerCase().includes(q)).slice(0, 6);
  }, [searchQuery, visibleItems]);

  const primaryRole = user?.roles?.[0] || 'USER';
  const currentTitle = ROUTE_TITLES[location.pathname] || 'Hostel ERP';

  return (
    <div className="min-h-screen flex bg-white text-[#253238]">
      {mobileOpen && (
        <div onClick={() => setMobileOpen(false)} className="fixed inset-0 bg-[#172B35]/50 z-30 lg:hidden" />
      )}

      {/* Left Dark Navy Sidebar */}
      <aside
        className={`fixed lg:sticky top-0 left-0 z-40 h-screen flex flex-col bg-[#172B35] text-white border-r border-[#203844] transition-all duration-200 ${
          collapsed ? 'w-20' : 'w-64'
        } ${mobileOpen ? 'translate-x-0' : '-translate-x-full lg:translate-x-0'}`}
      >
        {/* Brand */}
        <div className="h-16 px-4 flex items-center justify-between border-b border-white/10 shrink-0">
          <div className="flex items-center gap-3 overflow-hidden">
            <div className="w-9 h-9 rounded-lg bg-[#21865B] flex items-center justify-center shrink-0">
              <Building2 className="w-5 h-5 text-white" />
            </div>
            {!collapsed && (
              <div className="truncate">
                <p className="text-sm font-bold tracking-wide text-white">SMART CAMPUS OS</p>
                <p className="text-[11px] text-slate-300 truncate">
                  {selectedHostel ? selectedHostel.name : 'HCST Hostel ERP'}
                </p>
              </div>
            )}
          </div>
          <button
            onClick={() => setCollapsed((c) => !c)}
            className="hidden lg:flex p-1.5 rounded-lg text-slate-300 hover:text-white hover:bg-white/10 transition-colors"
            title={collapsed ? 'Expand sidebar' : 'Collapse sidebar'}
          >
            {collapsed ? <ChevronRight className="w-4 h-4" /> : <ChevronLeft className="w-4 h-4" />}
          </button>
          <button onClick={() => setMobileOpen(false)} className="lg:hidden p-1.5 text-slate-300 hover:text-white">
            <X className="w-5 h-5" />
          </button>
        </div>

        {/* Navigation Groups */}
        <nav className="flex-1 overflow-y-auto px-3 py-4 space-y-4">
          {navGroups.map((group, idx) => {
            const items = group.items.filter((i) => hasAnyPermission(i.perms));
            if (items.length === 0) return null;
            return (
              <div key={group.label} className={idx > 0 ? 'pt-3 border-t border-white/10' : ''}>
                {!collapsed && (
                  <p className="px-3 mb-2 text-[10px] font-semibold uppercase tracking-wider text-slate-400">
                    {group.label}
                  </p>
                )}
                <div className="space-y-1">
                  {items.map((item) => {
                    const Icon = item.icon;
                    return (
                      <NavLink
                        key={item.to}
                        to={item.to}
                        onClick={() => setMobileOpen(false)}
                        title={collapsed ? item.label : undefined}
                        className={({ isActive }) =>
                          `flex items-center gap-3 px-3 py-2 rounded-lg text-sm font-medium transition-colors ${
                            isActive
                              ? 'bg-[#21865B] text-white'
                              : 'text-slate-200 hover:text-white hover:bg-[#203844]'
                          }`
                        }
                      >
                        <Icon className="w-4 h-4 shrink-0 text-white" />
                        {!collapsed && <span className="truncate">{item.label}</span>}
                      </NavLink>
                    );
                  })}
                </div>
              </div>
            );
          })}
        </nav>

        {/* Sidebar Footer */}
        <div className="p-3 border-t border-white/10 shrink-0">
          <div className={`flex items-center gap-3 p-2 rounded-lg bg-[#203844] ${collapsed ? 'justify-center' : ''}`}>
            <div className="w-8 h-8 rounded-lg bg-[#21865B] flex items-center justify-center text-xs font-bold text-white shrink-0">
              {user?.fullName?.charAt(0) || 'U'}
            </div>
            {!collapsed && (
              <div className="flex-1 min-w-0">
                <p className="text-xs font-semibold text-white truncate">{user?.fullName}</p>
                <p className="text-[10px] font-mono text-slate-300 truncate">{primaryRole.replace(/_/g, ' ')}</p>
              </div>
            )}
            <button
              onClick={async () => {
                await logout();
                navigate('/select-hostel');
              }}
              className="p-1.5 rounded-lg text-slate-300 hover:text-white hover:bg-white/10 transition-colors"
              title="Sign Out"
            >
              <LogOut className="w-4 h-4" />
            </button>
          </div>
        </div>
      </aside>

      {/* Main Content */}
      <div className="flex-1 flex flex-col min-w-0 bg-white">
        {/* Top Header */}
        <header className="sticky top-0 z-20 h-16 px-4 lg:px-7 flex items-center justify-between gap-4 bg-white border-b border-[#E5E9E7]">
          <div className="flex items-center gap-3 min-w-0">
            <button onClick={() => setMobileOpen(true)} className="lg:hidden p-2 rounded-lg bg-[#F5F7F6] border border-[#E5E9E7] text-[#253238]">
              <Menu className="w-5 h-5" />
            </button>
            <div className="hidden sm:block truncate">
              <div className="flex items-center gap-2 text-xs text-[#718096]">
                <span>SMART CAMPUS OS</span>
                <span>/</span>
                <span className="font-semibold text-[#253238]">{currentTitle}</span>
              </div>
              {selectedHostel && (
                <p className="text-[11px] text-[#21865B] font-medium truncate">
                  {selectedHostel.displayLabel}
                </p>
              )}
            </div>
          </div>

          <div className="flex items-center gap-2.5 flex-1 justify-end">
            {/* Search */}
            <div className="relative max-w-xs w-full hidden md:block">
              <Search className="w-4 h-4 text-[#718096] absolute left-3 top-1/2 -translate-y-1/2" />
              <input
                value={searchQuery}
                onChange={(e) => setSearchQuery(e.target.value)}
                placeholder="Search modules..."
                className="w-full bg-[#F5F7F6] border border-[#E5E9E7] rounded-lg pl-9 pr-3 py-1.5 text-xs text-[#253238] placeholder-[#718096] focus:outline-none focus:border-[#21865B] focus:bg-white"
              />
              {searchMatches.length > 0 && (
                <div className="absolute left-0 right-0 mt-1.5 bg-white border border-[#E5E9E7] rounded-lg shadow-lg p-1 z-50">
                  {searchMatches.map((m) => {
                    const Icon = m.icon;
                    return (
                      <button
                        key={m.to}
                        onClick={() => {
                          navigate(m.to);
                          setSearchQuery('');
                        }}
                        className="w-full flex items-center gap-2.5 px-3 py-2 rounded-md text-xs text-[#253238] hover:bg-[#F5F7F6] text-left"
                      >
                        <Icon className="w-4 h-4 text-[#21865B]" />
                        <span>{m.label}</span>
                      </button>
                    );
                  })}
                </div>
              )}
            </div>

            {/* Date & Time */}
            <div className="hidden xl:flex items-center gap-2 px-3 py-1.5 rounded-lg bg-[#F5F7F6] border border-[#E5E9E7] text-xs font-mono text-[#253238]">
              <Clock className="w-3.5 h-3.5 text-[#21865B]" />
              <span>{now.toLocaleDateString('en-IN', { day: '2-digit', month: 'short', year: 'numeric' })}</span>
              <span className="text-[#CBD5D2]">|</span>
              <span>{now.toLocaleTimeString('en-IN', { hour: '2-digit', minute: '2-digit' })}</span>
            </div>

            {/* Quick Actions */}
            <div className="relative">
              <button
                onClick={() => {
                  setQuickOpen((v) => !v);
                  setNotifOpen(false);
                }}
                className="btn-secondary py-1.5 px-3 text-xs"
              >
                <Plus className="w-3.5 h-3.5 text-[#21865B]" />
                <span className="hidden sm:inline">Quick Actions</span>
              </button>
              {quickOpen && (
                <div className="absolute right-0 mt-2 w-56 bg-white border border-[#E5E9E7] rounded-lg shadow-lg p-1.5 z-50 space-y-0.5">
                  {hasAnyPermission(['COMPLAINT:CREATE']) && (
                    <button onClick={() => { navigate('/complaints'); setQuickOpen(false); }} className="w-full text-left px-3 py-2 rounded-md text-xs text-[#253238] hover:bg-[#F5F7F6]">Raise Service Complaint</button>
                  )}
                  {hasAnyPermission(['LEAVE:APPLY']) && (
                    <button onClick={() => { navigate('/leaves'); setQuickOpen(false); }} className="w-full text-left px-3 py-2 rounded-md text-xs text-[#253238] hover:bg-[#F5F7F6]">Apply for Leave</button>
                  )}
                  {hasAnyPermission(['OUTPASS:APPLY']) && (
                    <button onClick={() => { navigate('/outpasses'); setQuickOpen(false); }} className="w-full text-left px-3 py-2 rounded-md text-xs text-[#253238] hover:bg-[#F5F7F6]">Request Outpass</button>
                  )}
                  {hasAnyPermission(['GYM:CHECK']) && (
                    <button onClick={() => { navigate('/gym'); setQuickOpen(false); }} className="w-full text-left px-3 py-2 rounded-md text-xs text-[#253238] hover:bg-[#F5F7F6]">Check Gym Access (Free)</button>
                  )}
                  {hasAnyPermission(['ALLOCATION:MANAGE']) && (
                    <button onClick={() => { navigate('/hostels'); setQuickOpen(false); }} className="w-full text-left px-3 py-2 rounded-md text-xs text-[#253238] hover:bg-[#F5F7F6]">Allocate Hostel Bed</button>
                  )}
                  {hasAnyPermission(['FINANCE:MANAGE']) && (
                    <button onClick={() => { navigate('/finance'); setQuickOpen(false); }} className="w-full text-left px-3 py-2 rounded-md text-xs text-[#253238] hover:bg-[#F5F7F6]">Record Verified Payment</button>
                  )}
                </div>
              )}
            </div>

            {/* Notifications */}
            <div className="relative">
              <button
                onClick={openNotifications}
                className="relative p-2 rounded-lg bg-[#F5F7F6] hover:bg-[#EAEFED] border border-[#E5E9E7] text-[#253238] transition-colors"
                aria-label="Notifications"
              >
                <Bell className="w-4 h-4" />
                {unreadCount > 0 && (
                  <span className="absolute -top-1 -right-1 min-w-[18px] h-[18px] px-1 rounded-full bg-[#21865B] text-[10px] font-bold text-white flex items-center justify-center">
                    {unreadCount}
                  </span>
                )}
              </button>
              {notifOpen && (
                <div className="absolute right-0 mt-2 w-80 bg-white border border-[#E5E9E7] rounded-xl shadow-lg p-3 z-50">
                  <div className="flex items-center justify-between mb-2 pb-2 border-b border-[#E5E9E7]">
                    <span className="text-xs font-semibold text-[#253238]">Notification Center</span>
                    <button
                      onClick={() => {
                        setNotifOpen(false);
                        navigate('/notifications');
                      }}
                      className="text-[11px] font-semibold text-[#21865B] hover:underline"
                    >
                      View all
                    </button>
                  </div>
                  <div className="space-y-2 max-h-72 overflow-y-auto">
                    {notifications.length === 0 ? (
                      <p className="text-xs text-[#718096] py-4 text-center">No notifications yet.</p>
                    ) : (
                      notifications.map((n) => (
                        <div
                          key={n.id}
                          onClick={() => !n.read && markRead(n.id)}
                          className={`p-2.5 rounded-lg border text-xs cursor-pointer transition-colors ${
                            n.read ? 'bg-[#F5F7F6] border-[#E5E9E7] text-[#718096]' : 'bg-[#EAF5F0] border-[#21865B]/30 text-[#253238]'
                          }`}
                        >
                          <div className="flex justify-between gap-2 font-semibold">
                            <span>{n.title}</span>
                            {!n.read && <span className="w-2 h-2 rounded-full bg-[#21865B] mt-1 shrink-0" />}
                          </div>
                          <p className="mt-1 text-[11px]">{n.message}</p>
                        </div>
                      ))
                    )}
                  </div>
                </div>
              )}
            </div>

            {/* User Profile + Role */}
            <div className="hidden sm:flex items-center gap-2 pl-2 border-l border-[#E5E9E7]">
              <div className="text-right">
                <p className="text-xs font-semibold text-[#253238] leading-tight">{user?.fullName}</p>
                <p className="text-[10px] font-semibold text-[#21865B] uppercase tracking-wide">{primaryRole.replace(/_/g, ' ')}</p>
              </div>
            </div>
          </div>
        </header>

        {/* Main Workspace */}
        <main className="flex-1 p-4 lg:p-7 max-w-[1600px] w-full mx-auto bg-white">
          <Outlet />
        </main>
      </div>
    </div>
  );
}
