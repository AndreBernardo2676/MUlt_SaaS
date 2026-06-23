import { useState, useEffect } from 'react';
import { Building2, Clock, Users, User, Save, Loader as Loader2, Plus, Trash2, Shield } from 'lucide-react';
import { supabase } from '@/lib/supabase';
import { useAuth } from '@/contexts/AuthContext';
import { Header } from '@/components/layout/Header';
import { Professional } from '@/types';
import { cn } from '@/lib/utils';
import { isAdmin } from '@/lib/rbac';
import { useToast } from '@/hooks/use-toast';
import { Toaster } from '@/components/ui/toaster';

type Tab = 'clinic' | 'schedule' | 'professionals' | 'account';

const DAYS = ['Domingo', 'Segunda-feira', 'Terça-feira', 'Quarta-feira', 'Quinta-feira', 'Sexta-feira', 'Sábado'];

const DEFAULT_SCHEDULE = DAYS.map((day, i) => ({
  day,
  enabled: i >= 1 && i <= 5,
  open: '08:00',
  close: '18:00',
}));

export function SettingsPage() {
  const { profile, clinic, updateProfile, refreshProfile } = useAuth();
  const { toast } = useToast();
  const userIsAdmin = isAdmin(profile?.role);
  const [activeTab, setActiveTab] = useState<Tab>(userIsAdmin ? 'clinic' : 'account');
  const [clinicForm, setClinicForm] = useState({ name: '', phone: '', email: '', address: '' });
  const [schedule, setSchedule] = useState(DEFAULT_SCHEDULE);
  const [professionals, setProfessionals] = useState<Professional[]>([]);
  const [profileForm, setProfileForm] = useState({ full_name: '', phone: '' });
  const [newProfModal, setNewProfModal] = useState(false);
  const [newProf, setNewProf] = useState({ name: '', specialty: '', color: '#C9A96E' });
  const [savingClinic, setSavingClinic] = useState(false);
  const [savingProfile, setSavingProfile] = useState(false);

  useEffect(() => {
    if (clinic) setClinicForm({ name: clinic.name, phone: clinic.phone, email: clinic.email, address: clinic.address });
    if (profile) setProfileForm({ full_name: profile.full_name, phone: profile.phone });
    if (profile?.clinic_id) loadProfessionals();
  }, [clinic, profile]);

  async function loadProfessionals() {
    const { data } = await supabase.from('professionals').select('*').eq('clinic_id', profile!.clinic_id!).order('name');
    setProfessionals(data as Professional[] || []);
  }

  async function saveClinic() {
    if (!clinic) return;
    setSavingClinic(true);
    await supabase.from('clinics').update(clinicForm).eq('id', clinic.id);
    await refreshProfile();
    setSavingClinic(false);
    toast({ title: 'Clínica atualizada!', description: 'As informações foram salvas.' });
  }

  async function saveProfile() {
    setSavingProfile(true);
    await updateProfile(profileForm);
    setSavingProfile(false);
    toast({ title: 'Perfil atualizado!' });
  }

  async function addProfessional() {
    if (!newProf.name.trim() || !profile?.clinic_id) return;
    await supabase.from('professionals').insert({ ...newProf, clinic_id: profile.clinic_id });
    setNewProf({ name: '', specialty: '', color: '#C9A96E' });
    setNewProfModal(false);
    loadProfessionals();
    toast({ title: 'Profissional adicionado!' });
  }

  async function removeProfessional(id: string) {
    if (!confirm('Deseja inativar este profissional?')) return;
    await supabase.from('professionals').update({ active: false }).eq('id', id);
    loadProfessionals();
    toast({ title: 'Profissional removido.' });
  }

  type TabDef = { id: Tab; label: string; icon: typeof Building2; adminOnly?: boolean };
  const allTabs: TabDef[] = [
    { id: 'clinic', label: 'Clínica', icon: Building2, adminOnly: true },
    { id: 'schedule', label: 'Horários', icon: Clock, adminOnly: true },
    { id: 'professionals', label: 'Profissionais', icon: Users, adminOnly: true },
    { id: 'account', label: 'Minha Conta', icon: User },
  ];
  const tabs = allTabs.filter(t => !t.adminOnly || userIsAdmin);

  return (
    <div>
      <Toaster />
      <Header title="Configurações" subtitle="Personalize sua clínica" />

      <div className="p-6">
        <div className="flex gap-1 bg-[#F5EDE0] p-1 rounded-xl w-fit mb-6">
          {tabs.map(({ id, label, icon: Icon }) => (
            <button
              key={id}
              onClick={() => setActiveTab(id)}
              className={cn(
                'flex items-center gap-2 px-4 py-2 rounded-lg text-sm font-medium transition-all',
                activeTab === id ? 'bg-white text-[#A8834A] shadow-sm' : 'text-[#9A8170] hover:text-[#5A4535]'
              )}
            >
              <Icon className="w-4 h-4" />{label}
            </button>
          ))}
        </div>

        {/* Clinic */}
        {activeTab === 'clinic' && (
          <div className="max-w-xl bg-white rounded-2xl shadow-sm border border-[#F0E8DA] p-6 space-y-4">
            <h3 className="font-semibold text-[#3D2E22]" style={{ fontFamily: 'Cormorant Garamond, serif' }}>Informações da Clínica</h3>
            <div>
              <label className="block text-sm font-medium text-[#5A4535] mb-1.5">Nome da clínica</label>
              <input
                type="text" value={clinicForm.name} onChange={(e) => setClinicForm(f => ({ ...f, name: e.target.value }))}
                className="w-full px-4 py-2.5 rounded-xl border border-[#E8DDD0] bg-white text-[#3D2E22] focus:outline-none focus:border-[#C9A96E] focus:ring-2 focus:ring-[#C9A96E]/20 transition-all text-sm"
              />
            </div>
            <div className="grid grid-cols-2 gap-4">
              <div>
                <label className="block text-sm font-medium text-[#5A4535] mb-1.5">Telefone</label>
                <input
                  type="tel" value={clinicForm.phone} onChange={(e) => setClinicForm(f => ({ ...f, phone: e.target.value }))}
                  placeholder="(00) 00000-0000"
                  className="w-full px-4 py-2.5 rounded-xl border border-[#E8DDD0] bg-white text-[#3D2E22] placeholder-[#BBA898] focus:outline-none focus:border-[#C9A96E] focus:ring-2 focus:ring-[#C9A96E]/20 transition-all text-sm"
                />
              </div>
              <div>
                <label className="block text-sm font-medium text-[#5A4535] mb-1.5">E-mail</label>
                <input
                  type="email" value={clinicForm.email} onChange={(e) => setClinicForm(f => ({ ...f, email: e.target.value }))}
                  placeholder="clinica@email.com"
                  className="w-full px-4 py-2.5 rounded-xl border border-[#E8DDD0] bg-white text-[#3D2E22] placeholder-[#BBA898] focus:outline-none focus:border-[#C9A96E] focus:ring-2 focus:ring-[#C9A96E]/20 transition-all text-sm"
                />
              </div>
            </div>
            <div>
              <label className="block text-sm font-medium text-[#5A4535] mb-1.5">Endereço</label>
              <input
                type="text" value={clinicForm.address} onChange={(e) => setClinicForm(f => ({ ...f, address: e.target.value }))}
                placeholder="Rua, número, bairro, cidade"
                className="w-full px-4 py-2.5 rounded-xl border border-[#E8DDD0] bg-white text-[#3D2E22] placeholder-[#BBA898] focus:outline-none focus:border-[#C9A96E] focus:ring-2 focus:ring-[#C9A96E]/20 transition-all text-sm"
              />
            </div>
            <button
              onClick={saveClinic} disabled={savingClinic}
              className="flex items-center gap-2 px-4 py-2.5 rounded-xl bg-gradient-to-r from-[#C9A96E] to-[#A8834A] text-white text-sm font-medium hover:from-[#B8985D] hover:to-[#976F39] disabled:opacity-60 transition-all"
            >
              {savingClinic ? <Loader2 className="w-4 h-4 animate-spin" /> : <Save className="w-4 h-4" />}
              Salvar alterações
            </button>
          </div>
        )}

        {/* Schedule */}
        {activeTab === 'schedule' && (
          <div className="max-w-xl bg-white rounded-2xl shadow-sm border border-[#F0E8DA] p-6 space-y-4">
            <h3 className="font-semibold text-[#3D2E22]" style={{ fontFamily: 'Cormorant Garamond, serif' }}>Horário de Funcionamento</h3>
            <div className="space-y-3">
              {schedule.map((day, i) => (
                <div key={day.day} className="flex items-center gap-4">
                  <button
                    onClick={() => setSchedule(s => s.map((d, j) => j === i ? { ...d, enabled: !d.enabled } : d))}
                    className={cn('w-10 h-5 rounded-full transition-colors flex-shrink-0 relative', day.enabled ? 'bg-[#C9A96E]' : 'bg-gray-200')}
                  >
                    <span className={cn('absolute top-0.5 w-4 h-4 rounded-full bg-white shadow transition-transform', day.enabled ? 'translate-x-5' : 'translate-x-0.5')} />
                  </button>
                  <span className="text-sm text-[#3D2E22] w-28 font-medium">{day.day}</span>
                  {day.enabled ? (
                    <div className="flex items-center gap-2 flex-1">
                      <input type="time" value={day.open}
                        onChange={(e) => setSchedule(s => s.map((d, j) => j === i ? { ...d, open: e.target.value } : d))}
                        className="px-2 py-1.5 rounded-lg border border-[#E8DDD0] text-sm text-[#3D2E22] focus:outline-none focus:border-[#C9A96E]"
                      />
                      <span className="text-[#9A8170] text-sm">até</span>
                      <input type="time" value={day.close}
                        onChange={(e) => setSchedule(s => s.map((d, j) => j === i ? { ...d, close: e.target.value } : d))}
                        className="px-2 py-1.5 rounded-lg border border-[#E8DDD0] text-sm text-[#3D2E22] focus:outline-none focus:border-[#C9A96E]"
                      />
                    </div>
                  ) : (
                    <span className="text-xs text-[#9A8170] italic">Fechado</span>
                  )}
                </div>
              ))}
            </div>
            <button
              onClick={() => toast({ title: 'Horários salvos!' })}
              className="flex items-center gap-2 px-4 py-2.5 rounded-xl bg-gradient-to-r from-[#C9A96E] to-[#A8834A] text-white text-sm font-medium hover:from-[#B8985D] hover:to-[#976F39] transition-all"
            >
              <Save className="w-4 h-4" /> Salvar horários
            </button>
          </div>
        )}

        {/* Professionals */}
        {activeTab === 'professionals' && (
          <div className="max-w-xl space-y-4">
            <div className="bg-white rounded-2xl shadow-sm border border-[#F0E8DA] overflow-hidden">
              <div className="px-6 py-4 border-b border-[#F0E8DA] flex items-center justify-between">
                <h3 className="font-semibold text-[#3D2E22]" style={{ fontFamily: 'Cormorant Garamond, serif' }}>Equipe</h3>
                <button
                  onClick={() => setNewProfModal(true)}
                  className="flex items-center gap-1.5 px-3 py-1.5 rounded-xl bg-[#F5EDE0] text-[#A8834A] text-sm font-medium hover:bg-[#EDE0CC] transition-colors"
                >
                  <Plus className="w-3.5 h-3.5" /> Adicionar
                </button>
              </div>
              {professionals.length === 0 ? (
                <div className="py-10 text-center">
                  <Users className="w-10 h-10 text-[#E8D5B7] mx-auto mb-3" />
                  <p className="text-sm text-[#9A8170]">Nenhum profissional cadastrado</p>
                </div>
              ) : (
                <div className="divide-y divide-[#F8F3ED]">
                  {professionals.map((prof) => (
                    <div key={prof.id} className="px-6 py-3.5 flex items-center gap-3 hover:bg-[#FAF7F2] transition-colors group">
                      <div className="w-9 h-9 rounded-full flex items-center justify-center text-white text-sm font-semibold flex-shrink-0" style={{ backgroundColor: prof.color }}>
                        {prof.name.charAt(0)}
                      </div>
                      <div className="flex-1 min-w-0">
                        <p className="text-sm font-medium text-[#3D2E22]">{prof.name}</p>
                        {prof.specialty && <p className="text-xs text-[#9A8170]">{prof.specialty}</p>}
                      </div>
                      <button
                        onClick={() => removeProfessional(prof.id)}
                        className="p-1.5 rounded-lg text-[#9A8170] hover:text-red-500 hover:bg-red-50 transition-colors opacity-0 group-hover:opacity-100"
                      >
                        <Trash2 className="w-3.5 h-3.5" />
                      </button>
                    </div>
                  ))}
                </div>
              )}
            </div>

            {newProfModal && (
              <div className="bg-white rounded-2xl shadow-sm border border-[#F0E8DA] p-5 space-y-3">
                <h4 className="font-semibold text-[#3D2E22] text-sm">Novo Profissional</h4>
                <input
                  type="text" placeholder="Nome *" value={newProf.name}
                  onChange={(e) => setNewProf(p => ({ ...p, name: e.target.value }))}
                  className="w-full px-4 py-2.5 rounded-xl border border-[#E8DDD0] bg-white text-sm text-[#3D2E22] placeholder-[#BBA898] focus:outline-none focus:border-[#C9A96E] transition-all"
                />
                <input
                  type="text" placeholder="Especialidade" value={newProf.specialty}
                  onChange={(e) => setNewProf(p => ({ ...p, specialty: e.target.value }))}
                  className="w-full px-4 py-2.5 rounded-xl border border-[#E8DDD0] bg-white text-sm text-[#3D2E22] placeholder-[#BBA898] focus:outline-none focus:border-[#C9A96E] transition-all"
                />
                <div className="flex items-center gap-3">
                  <label className="text-sm text-[#5A4535] font-medium">Cor:</label>
                  <input type="color" value={newProf.color} onChange={(e) => setNewProf(p => ({ ...p, color: e.target.value }))} className="w-10 h-8 rounded cursor-pointer" />
                </div>
                <div className="flex gap-2">
                  <button onClick={() => setNewProfModal(false)} className="flex-1 py-2 rounded-xl border border-[#E8DDD0] text-[#7A6A5A] text-sm hover:bg-[#FAF7F2] transition-colors">Cancelar</button>
                  <button onClick={addProfessional} className="flex-1 py-2 rounded-xl bg-gradient-to-r from-[#C9A96E] to-[#A8834A] text-white text-sm font-medium hover:from-[#B8985D] hover:to-[#976F39] transition-all">Adicionar</button>
                </div>
              </div>
            )}
          </div>
        )}

        {/* Account */}
        {activeTab === 'account' && (
          <div className="max-w-xl space-y-4">
            <div className="bg-white rounded-2xl shadow-sm border border-[#F0E8DA] p-6 space-y-4">
              <h3 className="font-semibold text-[#3D2E22]" style={{ fontFamily: 'Cormorant Garamond, serif' }}>Meu Perfil</h3>
              <div>
                <label className="block text-sm font-medium text-[#5A4535] mb-1.5">Nome completo</label>
                <input
                  type="text" value={profileForm.full_name} onChange={(e) => setProfileForm(f => ({ ...f, full_name: e.target.value }))}
                  className="w-full px-4 py-2.5 rounded-xl border border-[#E8DDD0] bg-white text-[#3D2E22] focus:outline-none focus:border-[#C9A96E] focus:ring-2 focus:ring-[#C9A96E]/20 transition-all text-sm"
                />
              </div>
              <div>
                <label className="block text-sm font-medium text-[#5A4535] mb-1.5">Telefone</label>
                <input
                  type="tel" value={profileForm.phone} onChange={(e) => setProfileForm(f => ({ ...f, phone: e.target.value }))}
                  placeholder="(00) 00000-0000"
                  className="w-full px-4 py-2.5 rounded-xl border border-[#E8DDD0] bg-white text-[#3D2E22] placeholder-[#BBA898] focus:outline-none focus:border-[#C9A96E] focus:ring-2 focus:ring-[#C9A96E]/20 transition-all text-sm"
                />
              </div>
              <div className="flex items-center gap-3 p-3 bg-[#FAF7F2] rounded-xl">
                <Shield className="w-4 h-4 text-[#C9A96E]" />
                <div>
                  <p className="text-xs font-medium text-[#3D2E22]">E-mail</p>
                  <p className="text-sm text-[#5A4535]">{profile?.email || '—'}</p>
                </div>
              </div>
              <div className="flex items-center gap-3 p-3 bg-[#FAF7F2] rounded-xl">
                <User className="w-4 h-4 text-[#C9A96E]" />
                <div>
                  <p className="text-xs font-medium text-[#3D2E22]">Função</p>
                  <p className="text-sm text-[#5A4535] capitalize">{profile?.role === 'admin' ? 'Administrador' : profile?.role === 'professional' ? 'Profissional' : 'Recepcionista'}</p>
                </div>
              </div>
              <button
                onClick={saveProfile} disabled={savingProfile}
                className="flex items-center gap-2 px-4 py-2.5 rounded-xl bg-gradient-to-r from-[#C9A96E] to-[#A8834A] text-white text-sm font-medium hover:from-[#B8985D] hover:to-[#976F39] disabled:opacity-60 transition-all"
              >
                {savingProfile ? <Loader2 className="w-4 h-4 animate-spin" /> : <Save className="w-4 h-4" />}
                Salvar perfil
              </button>
            </div>
          </div>
        )}
      </div>
    </div>
  );
}
