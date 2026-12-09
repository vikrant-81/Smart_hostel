import React, { useState, useEffect, useCallback } from 'react';
import { Building2, BedDouble, ArrowLeftRight, LogOut as VacateIcon, Plus, Layers } from 'lucide-react';
import api, { unwrap, errorMsg } from '../api/client';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import { formatHostelLabel } from '../utils/hostels';
import { PageHeader, StatusBadge, LoadingSkeleton, ErrorBanner, Modal, EmptyState } from '../components/ui';

export default function HostelMapPage() {
  const { hasPermission, selectedHostel } = useAuth();
  const toast = useToast();
  const [hostels, setHostels] = useState([]);
  const [selectedHostelId, setSelectedHostelId] = useState(null);
  const [mapData, setMapData] = useState(null);
  const [allocations, setAllocations] = useState([]);
  const [residents, setResidents] = useState([]);
  const [loading, setLoading] = useState(true);
  const [err, setErr] = useState('');

  const [allocateBed, setAllocateBed] = useState(null);
  const [allocateResidentId, setAllocateResidentId] = useState('');
  const [transferModal, setTransferModal] = useState(null);
  const [availableBeds, setAvailableBeds] = useState([]);
  const [newBedId, setNewBedId] = useState('');
  const [transferReason, setTransferReason] = useState('');
  const [createRoomModal, setCreateRoomModal] = useState(false);
  const [roomForm, setRoomForm] = useState({ floorId: '', roomNumber: '', roomType: 'DOUBLE', capacity: 2, amenities: 'Wi-Fi, Study Desk' });

  const canManage = hasPermission('HOSTEL:MANAGE');
  const canAllocate = hasPermission('ALLOCATION:MANAGE');

  const loadHostels = useCallback(async () => {
    setLoading(true);
    setErr('');
    try {
      const h = unwrap(await api.get('/hostels')) || [];
      setHostels(h);
      if (h.length > 0 && !selectedHostelId) {
        const preferred = selectedHostel
          ? h.find((item) => item.code === selectedHostel.code || item.name === selectedHostel.name)
          : null;
        setSelectedHostelId((preferred || h[0]).id);
      }
      if (canAllocate) {
        const [resPage, allocPage] = await Promise.all([
          api.get('/residents?size=100'),
          api.get('/allocations?status=ACTIVE&size=100')
        ]);
        setResidents(unwrap(resPage)?.content || []);
        setAllocations(unwrap(allocPage)?.content || []);
      }
    } catch (e) {
      setErr(errorMsg(e));
    } finally {
      setLoading(false);
    }
  }, [selectedHostelId, canAllocate, selectedHostel]);

  const loadMap = useCallback(async (id) => {
    if (!id) return;
    try {
      setMapData(unwrap(await api.get(`/hostels/${id}/map`)));
    } catch (e) {
      toast.error(errorMsg(e));
    }
  }, [toast]);

  useEffect(() => { loadHostels(); }, [loadHostels]);
  useEffect(() => { if (selectedHostelId) loadMap(selectedHostelId); }, [selectedHostelId, loadMap]);

  const handleAllocate = async (e) => {
    e.preventDefault();
    try {
      await api.post('/allocations', { residentId: Number(allocateResidentId), bedId: allocateBed.id });
      toast.success('Bed allocated inside atomic transaction');
      setAllocateBed(null);
      setAllocateResidentId('');
      loadHostels();
      loadMap(selectedHostelId);
    } catch (err) {
      toast.error(errorMsg(err));
    }
  };

  const openTransfer = async (alloc) => {
    setTransferModal(alloc);
    try {
      setAvailableBeds(unwrap(await api.get('/beds/available')) || []);
    } catch (err) {
      toast.error(errorMsg(err));
    }
  };

  const handleTransfer = async (e) => {
    e.preventDefault();
    try {
      await api.post('/allocations/transfer', {
        residentId: transferModal.residentId,
        newBedId: Number(newBedId),
        reason: transferReason
      });
      toast.success('Resident transferred and previous bed freed');
      setTransferModal(null);
      setNewBedId('');
      setTransferReason('');
      loadHostels();
      loadMap(selectedHostelId);
    } catch (err) {
      toast.error(errorMsg(err));
    }
  };

  const handleVacate = async (allocId) => {
    try {
      await api.post(`/allocations/${allocId}/vacate`, { reason: 'Checked out / vacated by staff' });
      toast.success('Bed vacated and returned to AVAILABLE pool');
      loadHostels();
      loadMap(selectedHostelId);
    } catch (err) {
      toast.error(errorMsg(err));
    }
  };

  const handleCreateRoom = async (e) => {
    e.preventDefault();
    try {
      await api.post('/rooms', { ...roomForm, floorId: Number(roomForm.floorId), capacity: Number(roomForm.capacity), autoCreateBeds: true });
      toast.success('Room and beds created');
      setCreateRoomModal(false);
      loadHostels();
      loadMap(selectedHostelId);
    } catch (err) {
      toast.error(errorMsg(err));
    }
  };

  if (loading) return <LoadingSkeleton rows={6} />;
  if (err) return <ErrorBanner message={err} onRetry={loadHostels} />;

  const allFloors = (mapData?.buildings || []).flatMap((b) =>
    (b.floors || []).map((f) => ({ id: f.id, label: `${b.name} — ${f.name}` }))
  );

  return (
    <div className="space-y-6">
      <PageHeader
        title="Hostel Map &amp; Bed Allotment"
        badge="Building → Floor → Room → Bed"
        subtitle="Visual residential hierarchy with transactional allocation, transfer, and vacancy management"
        actions={
          canManage && allFloors.length > 0 && (
            <button onClick={() => { setRoomForm((f) => ({ ...f, floorId: allFloors[0].id })); setCreateRoomModal(true); }} className="btn-primary">
              <Plus className="w-4 h-4" /> Add Room + Beds
            </button>
          )
        }
      />

      {/* Hostel Selector Cards */}
      <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
        {hostels.map((h) => {
          const isSel = selectedHostelId === h.id;
          return (
            <button
              key={h.id}
              onClick={() => setSelectedHostelId(h.id)}
              className={`text-left rounded-xl p-4 border transition-colors ${
                isSel ? 'bg-[#EAF5F0] border-[#21865B]' : 'bg-white border-[#E5E9E7] hover:border-[#CBD5D2]'
              }`}
            >
              <div className="flex items-center justify-between gap-2">
                <div className="flex items-center gap-2.5 min-w-0">
                  <Building2 className={`w-5 h-5 shrink-0 ${isSel ? 'text-[#21865B]' : 'text-[#172B35]'}`} />
                  <div className="min-w-0">
                    <p className="text-sm font-bold text-[#253238] truncate">{h.name}</p>
                    <p className="text-[11px] text-[#718096] truncate">{formatHostelLabel(h.name, h.hostelType)}</p>
                  </div>
                </div>
                <StatusBadge status={h.status} />
              </div>
              <div className="mt-4 grid grid-cols-3 gap-2 text-center text-xs">
                <div className="p-2 rounded-lg bg-white border border-[#E5E9E7]">
                  <p className="text-[#718096] text-[10px]">Occupied</p>
                  <p className="font-mono font-bold text-[#172B35]">{h.occupiedBeds}</p>
                </div>
                <div className="p-2 rounded-lg bg-white border border-[#E5E9E7]">
                  <p className="text-[#718096] text-[10px]">Available</p>
                  <p className="font-mono font-bold text-[#21865B]">{h.availableBeds}</p>
                </div>
                <div className="p-2 rounded-lg bg-white border border-[#E5E9E7]">
                  <p className="text-[#718096] text-[10px]">Occupancy</p>
                  <p className="font-mono font-bold text-[#253238]">{h.occupancyPercentage}%</p>
                </div>
              </div>
            </button>
          );
        })}
      </div>

      {/* Visual Map */}
      {!mapData ? (
        <EmptyState title="Select a hostel" description="Choose a hostel above to inspect buildings, floors, rooms and beds." />
      ) : (
        <div className="space-y-5">
          {(mapData.buildings || []).map((b) => (
            <div key={b.id} className="erp-panel p-5 space-y-4">
              <div className="flex items-center justify-between border-b border-[#E5E9E7] pb-3 flex-wrap gap-2">
                <div className="flex items-center gap-2.5">
                  <Layers className="w-5 h-5 text-[#21865B]" />
                  <h3 className="text-base font-bold text-[#253238]">{b.name} ({b.code})</h3>
                </div>
                <div className="flex items-center gap-4 text-xs">
                  <span className="flex items-center gap-1.5 text-[#21865B] font-medium"><span className="w-2.5 h-2.5 rounded-full bg-[#21865B]" /> Available</span>
                  <span className="flex items-center gap-1.5 text-[#172B35] font-medium"><span className="w-2.5 h-2.5 rounded-full bg-[#172B35]" /> Occupied</span>
                  <span className="flex items-center gap-1.5 text-[#8D6910] font-medium"><span className="w-2.5 h-2.5 rounded-full bg-[#E6B94D]" /> Maintenance</span>
                </div>
              </div>

              {(b.floors || []).map((fl) => (
                <div key={fl.id} className="space-y-3">
                  <p className="text-xs font-semibold uppercase tracking-wider text-[#718096]">{fl.name} (Floor {fl.floorNumber})</p>
                  <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-3">
                    {(fl.rooms || []).map((room) => (
                      <div key={room.id} className="erp-card-muted p-3.5 space-y-2.5">
                        <div className="flex items-center justify-between">
                          <span className="text-sm font-bold text-[#253238] font-mono">Room {room.roomNumber}</span>
                          <span className="text-[10px] px-2 py-0.5 rounded bg-white border border-[#E5E9E7] text-[#718096] font-medium">{room.roomType}</span>
                        </div>
                        <p className="text-[11px] text-[#718096] truncate">{room.amenities || 'Standard hostel room'}</p>
                        <div className="grid grid-cols-2 gap-2 pt-1">
                          {(room.beds || []).map((bed) => {
                            const isAvail = bed.status === 'AVAILABLE';
                            const isOcc = bed.status === 'OCCUPIED';
                            return (
                              <button
                                key={bed.id}
                                type="button"
                                disabled={!isAvail || !canAllocate}
                                onClick={() => isAvail && canAllocate && setAllocateBed(bed)}
                                className={`p-2 rounded-lg border text-left transition-colors ${
                                  isAvail
                                    ? 'bg-[#EAF5F0] border-[#21865B]/35 hover:border-[#21865B] text-[#21865B]'
                                    : isOcc
                                    ? 'bg-white border-[#172B35]/25 text-[#253238] cursor-default'
                                    : 'bg-[#FDF7E7] border-[#E6B94D]/45 text-[#8D6910] cursor-default'
                                }`}
                              >
                                <div className="flex items-center gap-1 text-[11px] font-mono font-bold">
                                  <BedDouble className="w-3 h-3" /> {bed.bedNumber}
                                </div>
                                <p className="text-[10px] truncate mt-1">
                                  {isOcc ? bed.activeResidentName : bed.status}
                                </p>
                              </button>
                            );
                          })}
                        </div>
                      </div>
                    ))}
                  </div>
                </div>
              ))}
            </div>
          ))}
        </div>
      )}

      {/* Active Allocations Table */}
      {canAllocate && (
        <div className="erp-panel overflow-hidden">
          <div className="px-5 py-3.5 border-b border-[#E5E9E7] bg-[#F5F7F6]">
            <h3 className="text-sm font-semibold text-[#253238]">Active Bed Allocations</h3>
          </div>
          <div className="overflow-x-auto">
            <table className="w-full text-left text-xs">
              <thead>
                <tr className="border-b border-[#E5E9E7] text-[#718096] bg-white">
                  <th className="py-3 px-4">Resident</th>
                  <th className="py-3 px-4">Hostel / Room / Bed</th>
                  <th className="py-3 px-4">Status</th>
                  <th className="py-3 px-4 text-right">Actions</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-[#E5E9E7]">
                {allocations.map((a) => (
                  <tr key={a.id} className="hover:bg-[#F5F7F6]/60">
                    <td className="py-3 px-4">
                      <p className="font-semibold text-[#253238]">{a.residentName}</p>
                      <p className="text-[11px] font-mono text-[#718096]">{a.residentCode}</p>
                    </td>
                    <td className="py-3 px-4 font-mono text-[#253238]">
                      {formatHostelLabel(a.hostelName)} • {a.roomNumber} / {a.bedNumber}
                    </td>
                    <td className="py-3 px-4"><StatusBadge status={a.status} /></td>
                    <td className="py-3 px-4 text-right space-x-2">
                      <button onClick={() => openTransfer(a)} className="btn-secondary py-1.5 px-2.5 text-[11px]">
                        <ArrowLeftRight className="w-3 h-3" /> Transfer
                      </button>
                      <button onClick={() => handleVacate(a.id)} className="btn-danger py-1.5 px-2.5 text-[11px]">
                        <VacateIcon className="w-3 h-3" /> Vacate
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}

      {/* Modals */}
      <Modal open={Boolean(allocateBed)} onClose={() => setAllocateBed(null)} title={`Allocate Bed ${allocateBed?.roomNumber} / ${allocateBed?.bedNumber}`}>
        <form onSubmit={handleAllocate} className="space-y-4">
          <div>
            <label className="block text-xs font-semibold text-[#253238] mb-1.5">Select Eligible Resident</label>
            <select required value={allocateResidentId} onChange={(e) => setAllocateResidentId(e.target.value)} className="os-select">
              <option value="">-- Choose resident --</option>
              {residents.map((r) => (
                <option key={r.id} value={r.id}>
                  {r.residentCode} — {r.fullName} (Yr {r.academicYear}) {r.activeRoomNumber ? `[Currently ${r.activeRoomNumber}]` : '[Unassigned]'}
                </option>
              ))}
            </select>
          </div>
          <div className="flex justify-end gap-2">
            <button type="button" onClick={() => setAllocateBed(null)} className="btn-secondary">Cancel</button>
            <button type="submit" className="btn-primary">Confirm Allocation</button>
          </div>
        </form>
      </Modal>

      <Modal open={Boolean(transferModal)} onClose={() => setTransferModal(null)} title={`Transfer ${transferModal?.residentName}`}>
        <form onSubmit={handleTransfer} className="space-y-4">
          <div>
            <label className="block text-xs font-semibold text-[#253238] mb-1.5">Target Available Bed</label>
            <select required value={newBedId} onChange={(e) => setNewBedId(e.target.value)} className="os-select">
              <option value="">-- Select available bed --</option>
              {availableBeds.map((b) => (
                <option key={b.id} value={b.id}>{formatHostelLabel(b.hostelName)} — Room {b.roomNumber} / Bed {b.bedNumber}</option>
              ))}
            </select>
          </div>
          <div>
            <label className="block text-xs font-semibold text-[#253238] mb-1.5">Transfer Reason</label>
            <input required value={transferReason} onChange={(e) => setTransferReason(e.target.value)} placeholder="e.g. Academic batch grouping" className="os-input" />
          </div>
          <div className="flex justify-end gap-2">
            <button type="button" onClick={() => setTransferModal(null)} className="btn-secondary">Cancel</button>
            <button type="submit" className="btn-primary">Execute Transfer</button>
          </div>
        </form>
      </Modal>

      <Modal open={createRoomModal} onClose={() => setCreateRoomModal(false)} title="Create Room &amp; Auto-Generate Beds">
        <form onSubmit={handleCreateRoom} className="space-y-3.5 text-xs">
          <div>
            <label className="block text-[#253238] font-semibold mb-1">Floor</label>
            <select required value={roomForm.floorId} onChange={(e) => setRoomForm({ ...roomForm, floorId: e.target.value })} className="os-select">
              {allFloors.map((f) => <option key={f.id} value={f.id}>{f.label}</option>)}
            </select>
          </div>
          <div className="grid grid-cols-2 gap-3">
            <div><label className="block text-[#253238] font-semibold mb-1">Room Number</label><input required value={roomForm.roomNumber} onChange={(e) => setRoomForm({ ...roomForm, roomNumber: e.target.value })} placeholder="e.g. A-301" className="os-input" /></div>
            <div><label className="block text-[#253238] font-semibold mb-1">Capacity</label><input required type="number" min="1" max="10" value={roomForm.capacity} onChange={(e) => setRoomForm({ ...roomForm, capacity: e.target.value })} className="os-input" /></div>
          </div>
          <div>
            <label className="block text-[#253238] font-semibold mb-1">Room Type</label>
            <select value={roomForm.roomType} onChange={(e) => setRoomForm({ ...roomForm, roomType: e.target.value })} className="os-select">
              <option value="SINGLE">SINGLE</option><option value="DOUBLE">DOUBLE</option><option value="TRIPLE">TRIPLE</option><option value="DORMITORY">DORMITORY</option>
            </select>
          </div>
          <div><label className="block text-[#253238] font-semibold mb-1">Amenities</label><input value={roomForm.amenities} onChange={(e) => setRoomForm({ ...roomForm, amenities: e.target.value })} className="os-input" /></div>
          <div className="flex justify-end gap-2 pt-2">
            <button type="button" onClick={() => setCreateRoomModal(false)} className="btn-secondary">Cancel</button>
            <button type="submit" className="btn-primary">Create Room</button>
          </div>
        </form>
      </Modal>
    </div>
  );
}
