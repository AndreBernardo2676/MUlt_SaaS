import { useEffect, useState } from 'react';
import { X, Loader as Loader2, User } from 'lucide-react';
import { supabase } from '@/lib/supabase';
import { useAuth } from '@/contexts/AuthContext';
import { Patient } from '@/types';
import { useToast } from '@/hooks/use-toast';

interface PatientModalProps {
  open: boolean;
  onClose: () => void;
  patient: Patient | null;
  onSaved: () => void;
}

const INITIAL: Omit<Patient, 'id' | 'clinic_id' | 'created_by' | 'active' | 'created_at' | 'updated_at'> = {
  full_name: '', cpf: '', phone: '', whatsapp: '', email: '', birth_date: null, observations: '', photo_url: '',
};

export function PatientModal({ open, onClose, patient, onSaved }: PatientModalProps) {
  const { profile } = useAuth();
  const { toast } = useToast();
  const [form, setForm] = useState(INITIAL);
  const [loading, setLoading] = useState(false);

  useEffect(() => {
    if (patient) {
      setForm({
        full_name: patient.full_name, cpf: patient.cpf, phone: patient.phone,
        whatsapp: patient.whatsapp, email: patient.email,
        birth_date: patient.birth_date, observations: patient.observations, photo_url: patient.photo_url,
      });
    } else {
      setForm(INITIAL);
    }
  }, [patient, open]);

  function set(key: string, value: string) {
    setForm(prev => ({ ...prev, [key]: value }));
  }

  async function handleSubmit(e: React.FormEvent) {
    e.preventDefault();
    if (!profile?.clinic_id) return;
    setLoading(true);

    const payload = { ...form, clinic_id: profile.clinic_id };

    let error;
    if (patient) {
      ({ error } = await supabase.from('patients').update(payload).eq('id', patient.id));
    } else {
      ({ error } = await supabase.from('patients').insert({ ...payload, created_by: profile.id }));
    }

    setLoading(false);
    if (error) {
      toast({ title: 'Erro ao salvar', description: error.message, variant: 'destructive' });
    } else {
      toast({ title: patient ? 'Paciente atualizado!' : 'Paciente cadastrado!', description: `${form.full_name} foi salvo com sucesso.` });
      onSaved();
    }
  }

  if (!open) return null;

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-4">
      <div className="absolute inset-0 bg-black/40 backdrop-blur-sm" onClick={onClose} />
      <div className="relative bg-white rounded-2xl shadow-2xl w-full max-w-2xl max-h-[90vh] overflow-y-auto animate-fade-in">
        <div className="sticky top-0 bg-white px-6 py-4 border-b border-[#F0E8DA] flex items-center justify-between z-10">
          <div>
            <h2 className="text-lg font-semibold text-[#3D2E22]" style={{ fontFamily: 'Cormorant Garamond, serif' }}>
              {patient ? 'Editar Paciente' : 'Nova Paciente'}
            </h2>
            <p className="text-xs text-[#9A8170]">Preencha os dados abaixo</p>
          </div>
          <button onClick={onClose} className="p-2 rounded-xl text-[#9A8170] hover:text-[#3D2E22] hover:bg-[#F5EDE0] transition-colors">
            <X className="w-5 h-5" />
          </button>
        </div>

        <form onSubmit={handleSubmit} className="p-6 space-y-5">
          {/* Avatar preview */}
          <div className="flex items-center gap-4">
            <div className="w-16 h-16 rounded-full bg-gradient-to-br from-[#E8D5B7] to-[#C9A96E] flex items-center justify-center flex-shrink-0">
              {form.photo_url ? (
                <img src={form.photo_url} alt="" className="w-full h-full rounded-full object-cover" />
              ) : (
                <User className="w-8 h-8 text-white" />
              )}
            </div>
            <div className="flex-1">
              <label className="block text-xs font-medium text-[#5A4535] mb-1">URL da foto (opcional)</label>
              <input
                type="url"
                value={form.photo_url}
                onChange={(e) => set('photo_url', e.target.value)}
                placeholder="https://..."
                className="w-full px-3 py-2 rounded-xl border border-[#E8DDD0] bg-white text-[#3D2E22] placeholder-[#BBA898] focus:outline-none focus:border-[#C9A96E] focus:ring-2 focus:ring-[#C9A96E]/20 transition-all text-sm"
              />
            </div>
          </div>

          <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
            <div className="md:col-span-2">
              <label className="block text-sm font-medium text-[#5A4535] mb-1.5">Nome completo *</label>
              <input
                type="text" value={form.full_name} onChange={(e) => set('full_name', e.target.value)}
                required placeholder="Nome completo da paciente"
                className="w-full px-4 py-2.5 rounded-xl border border-[#E8DDD0] bg-white text-[#3D2E22] placeholder-[#BBA898] focus:outline-none focus:border-[#C9A96E] focus:ring-2 focus:ring-[#C9A96E]/20 transition-all text-sm"
              />
            </div>
            <div>
              <label className="block text-sm font-medium text-[#5A4535] mb-1.5">CPF</label>
              <input
                type="text" value={form.cpf} onChange={(e) => set('cpf', e.target.value)}
                placeholder="000.000.000-00" maxLength={14}
                className="w-full px-4 py-2.5 rounded-xl border border-[#E8DDD0] bg-white text-[#3D2E22] placeholder-[#BBA898] focus:outline-none focus:border-[#C9A96E] focus:ring-2 focus:ring-[#C9A96E]/20 transition-all text-sm"
              />
            </div>
            <div>
              <label className="block text-sm font-medium text-[#5A4535] mb-1.5">Data de nascimento</label>
              <input
                type="date" value={form.birth_date || ''} onChange={(e) => set('birth_date', e.target.value)}
                className="w-full px-4 py-2.5 rounded-xl border border-[#E8DDD0] bg-white text-[#3D2E22] focus:outline-none focus:border-[#C9A96E] focus:ring-2 focus:ring-[#C9A96E]/20 transition-all text-sm"
              />
            </div>
            <div>
              <label className="block text-sm font-medium text-[#5A4535] mb-1.5">Telefone</label>
              <input
                type="tel" value={form.phone} onChange={(e) => set('phone', e.target.value)}
                placeholder="(00) 00000-0000"
                className="w-full px-4 py-2.5 rounded-xl border border-[#E8DDD0] bg-white text-[#3D2E22] placeholder-[#BBA898] focus:outline-none focus:border-[#C9A96E] focus:ring-2 focus:ring-[#C9A96E]/20 transition-all text-sm"
              />
            </div>
            <div>
              <label className="block text-sm font-medium text-[#5A4535] mb-1.5">WhatsApp</label>
              <input
                type="tel" value={form.whatsapp} onChange={(e) => set('whatsapp', e.target.value)}
                placeholder="(00) 00000-0000"
                className="w-full px-4 py-2.5 rounded-xl border border-[#E8DDD0] bg-white text-[#3D2E22] placeholder-[#BBA898] focus:outline-none focus:border-[#C9A96E] focus:ring-2 focus:ring-[#C9A96E]/20 transition-all text-sm"
              />
            </div>
            <div className="md:col-span-2">
              <label className="block text-sm font-medium text-[#5A4535] mb-1.5">E-mail</label>
              <input
                type="email" value={form.email} onChange={(e) => set('email', e.target.value)}
                placeholder="paciente@email.com"
                className="w-full px-4 py-2.5 rounded-xl border border-[#E8DDD0] bg-white text-[#3D2E22] placeholder-[#BBA898] focus:outline-none focus:border-[#C9A96E] focus:ring-2 focus:ring-[#C9A96E]/20 transition-all text-sm"
              />
            </div>
            <div className="md:col-span-2">
              <label className="block text-sm font-medium text-[#5A4535] mb-1.5">Observações</label>
              <textarea
                value={form.observations} onChange={(e) => set('observations', e.target.value)}
                placeholder="Histórico, alergias, observações importantes..."
                rows={3}
                className="w-full px-4 py-2.5 rounded-xl border border-[#E8DDD0] bg-white text-[#3D2E22] placeholder-[#BBA898] focus:outline-none focus:border-[#C9A96E] focus:ring-2 focus:ring-[#C9A96E]/20 transition-all text-sm resize-none"
              />
            </div>
          </div>

          <div className="flex gap-3 pt-2">
            <button type="button" onClick={onClose} className="flex-1 py-2.5 rounded-xl border border-[#E8DDD0] text-[#7A6A5A] text-sm font-medium hover:bg-[#FAF7F2] transition-colors">
              Cancelar
            </button>
            <button
              type="submit" disabled={loading}
              className="flex-1 py-2.5 rounded-xl bg-gradient-to-r from-[#C9A96E] to-[#A8834A] text-white text-sm font-medium hover:from-[#B8985D] hover:to-[#976F39] disabled:opacity-60 transition-all flex items-center justify-center gap-2"
            >
              {loading && <Loader2 className="w-4 h-4 animate-spin" />}
              {loading ? 'Salvando...' : (patient ? 'Atualizar' : 'Cadastrar')}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
