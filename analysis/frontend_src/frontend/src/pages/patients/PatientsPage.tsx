import { useState, useEffect, useCallback } from 'react';
import { Plus, Search, CreditCard as Edit2, Trash2, User, Phone, Mail, ChevronRight } from 'lucide-react';
import { supabase } from '@/lib/supabase';
import { useAuth } from '@/contexts/AuthContext';
import { Header } from '@/components/layout/Header';
import { EmptyState } from '@/components/ui/empty-state';
import { PatientModal } from './PatientModal';
import { PatientDetailModal } from './PatientDetailModal';
import { Patient } from '@/types';
import { formatPhone, formatDate, getInitials } from '@/lib/utils';
import { canDeleteRecords } from '@/lib/rbac';
import { useToast } from '@/hooks/use-toast';
import { Toaster } from '@/components/ui/toaster';

export function PatientsPage() {
  const { profile } = useAuth();
  const canDelete = canDeleteRecords(profile?.role);
  const { toast } = useToast();
  const [patients, setPatients] = useState<Patient[]>([]);
  const [filtered, setFiltered] = useState<Patient[]>([]);
  const [search, setSearch] = useState('');
  const [loading, setLoading] = useState(true);
  const [modalOpen, setModalOpen] = useState(false);
  const [detailModalOpen, setDetailModalOpen] = useState(false);
  const [editingPatient, setEditingPatient] = useState<Patient | null>(null);
  const [selectedPatient, setSelectedPatient] = useState<Patient | null>(null);

  const loadPatients = useCallback(async () => {
    if (!profile?.clinic_id) return;
    setLoading(true);
    const { data } = await supabase
      .from('patients')
      .select('*')
      .eq('clinic_id', profile.clinic_id)
      .eq('active', true)
      .order('full_name');
    setPatients(data as Patient[] || []);
    setLoading(false);
  }, [profile?.clinic_id]);

  useEffect(() => { loadPatients(); }, [loadPatients]);

  useEffect(() => {
    const q = search.toLowerCase();
    setFiltered(patients.filter(p =>
      p.full_name.toLowerCase().includes(q) ||
      p.email.toLowerCase().includes(q) ||
      p.phone.includes(q) ||
      p.cpf.includes(q)
    ));
  }, [search, patients]);

  function openNew() { setEditingPatient(null); setModalOpen(true); }
  function openEdit(p: Patient) { setEditingPatient(p); setModalOpen(true); }
  function openDetail(p: Patient) { setSelectedPatient(p); setDetailModalOpen(true); }

  async function handleDelete(patient: Patient) {
    if (!confirm(`Deseja inativar ${patient.full_name}?`)) return;
    await supabase.from('patients').update({ active: false }).eq('id', patient.id);
    toast({ title: 'Paciente removido', description: `${patient.full_name} foi inativado.` });
    loadPatients();
  }

  const list = search ? filtered : patients;

  return (
    <div>
      <Toaster />
      <Header
        title="Pacientes"
        subtitle={`${patients.length} paciente${patients.length !== 1 ? 's' : ''} cadastrado${patients.length !== 1 ? 's' : ''}`}
        actions={
          <button
            onClick={openNew}
            className="flex items-center gap-2 px-4 py-2 rounded-xl bg-gradient-to-r from-[#C9A96E] to-[#A8834A] text-white text-sm font-medium hover:from-[#B8985D] hover:to-[#976F39] transition-all shadow-sm hover:shadow-md"
          >
            <Plus className="w-4 h-4" /> Nova Paciente
          </button>
        }
      />

      <div className="p-6">
        {/* Search */}
        <div className="relative mb-4">
          <Search className="absolute left-3.5 top-1/2 -translate-y-1/2 w-4 h-4 text-[#BBA898]" />
          <input
            type="text"
            placeholder="Buscar por nome, e-mail, telefone ou CPF..."
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            className="w-full pl-10 pr-4 py-3 rounded-xl border border-[#E8DDD0] bg-white text-[#3D2E22] placeholder-[#BBA898] focus:outline-none focus:border-[#C9A96E] focus:ring-2 focus:ring-[#C9A96E]/20 transition-all text-sm"
          />
        </div>

        {/* Table */}
        <div className="bg-white rounded-2xl shadow-sm border border-[#F0E8DA] overflow-hidden">
          {loading ? (
            <div className="p-6 space-y-3">
              {Array.from({ length: 5 }).map((_, i) => (
                <div key={i} className="h-14 rounded-xl skeleton-shimmer" />
              ))}
            </div>
          ) : list.length === 0 ? (
            <EmptyState
              icon={<User className="w-7 h-7" />}
              title={search ? 'Nenhum paciente encontrado' : 'Nenhum paciente cadastrado'}
              description={search ? 'Tente outros termos de busca.' : 'Comece cadastrando sua primeira paciente.'}
              action={
                !search ? (
                  <button onClick={openNew} className="px-4 py-2 rounded-xl bg-[#C9A96E] text-white text-sm font-medium hover:bg-[#A8834A] transition-colors">
                    Cadastrar paciente
                  </button>
                ) : undefined
              }
            />
          ) : (
            <>
              <div className="hidden md:grid grid-cols-[2fr_1.5fr_1.5fr_1fr_auto] gap-4 px-6 py-3 border-b border-[#F0E8DA] text-xs font-semibold text-[#9A8170] uppercase tracking-wide">
                <span>Paciente</span>
                <span>Telefone</span>
                <span>E-mail</span>
                <span>Cadastro</span>
                <span>Ações</span>
              </div>
              <div className="divide-y divide-[#F8F3ED]">
                {list.map((patient) => (
                  <div
                    key={patient.id}
                    className="px-6 py-4 flex items-center gap-4 hover:bg-[#FAF7F2] transition-colors cursor-pointer group"
                    onClick={() => openDetail(patient)}
                  >
                    <div className="flex items-center gap-3 flex-1 min-w-0">
                      <div className="w-9 h-9 rounded-full bg-gradient-to-br from-[#E8D5B7] to-[#C9A96E] flex items-center justify-center flex-shrink-0">
                        {patient.photo_url ? (
                          <img src={patient.photo_url} alt="" className="w-full h-full rounded-full object-cover" />
                        ) : (
                          <span className="text-white text-xs font-semibold">{getInitials(patient.full_name)}</span>
                        )}
                      </div>
                      <div className="min-w-0">
                        <p className="text-sm font-medium text-[#3D2E22] truncate">{patient.full_name}</p>
                        {patient.cpf && <p className="text-xs text-[#9A8170]">{patient.cpf}</p>}
                      </div>
                    </div>
                    <div className="hidden md:flex items-center gap-1.5 w-36">
                      {patient.phone && (
                        <>
                          <Phone className="w-3 h-3 text-[#C9A96E] flex-shrink-0" />
                          <span className="text-sm text-[#5A4535] truncate">{formatPhone(patient.phone)}</span>
                        </>
                      )}
                    </div>
                    <div className="hidden md:flex items-center gap-1.5 flex-1 min-w-0">
                      {patient.email && (
                        <>
                          <Mail className="w-3 h-3 text-[#C9A96E] flex-shrink-0" />
                          <span className="text-sm text-[#5A4535] truncate">{patient.email}</span>
                        </>
                      )}
                    </div>
                    <div className="hidden md:block w-24 text-xs text-[#9A8170]">
                      {formatDate(patient.created_at)}
                    </div>
                    <div className="flex items-center gap-1 opacity-0 group-hover:opacity-100 transition-opacity" onClick={(e) => e.stopPropagation()}>
                      <button
                        onClick={() => openEdit(patient)}
                        className="p-1.5 rounded-lg text-[#9A8170] hover:text-[#C9A96E] hover:bg-[#F5EDE0] transition-colors"
                      >
                        <Edit2 className="w-3.5 h-3.5" />
                      </button>
                      {canDelete && (
                        <button
                          onClick={() => handleDelete(patient)}
                          className="p-1.5 rounded-lg text-[#9A8170] hover:text-red-500 hover:bg-red-50 transition-colors"
                        >
                          <Trash2 className="w-3.5 h-3.5" />
                        </button>
                      )}
                      <ChevronRight className="w-3.5 h-3.5 text-[#C9A96E]" />
                    </div>
                  </div>
                ))}
              </div>
            </>
          )}
        </div>
      </div>

      <PatientModal
        open={modalOpen}
        onClose={() => setModalOpen(false)}
        patient={editingPatient}
        onSaved={() => { setModalOpen(false); loadPatients(); }}
      />
      <PatientDetailModal
        open={detailModalOpen}
        onClose={() => setDetailModalOpen(false)}
        patient={selectedPatient}
        onEdit={(p) => { setDetailModalOpen(false); openEdit(p); }}
      />
    </div>
  );
}
