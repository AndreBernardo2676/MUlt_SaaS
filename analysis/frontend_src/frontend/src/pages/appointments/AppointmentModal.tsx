import { useEffect, useState } from 'react';
import { X, Loader as Loader2 } from 'lucide-react';
import { supabase } from '@/lib/supabase';
import { useAuth } from '@/contexts/AuthContext';
import { Appointment, Patient, Professional } from '@/types';
import { useToast } from '@/hooks/use-toast';

interface AppointmentModalProps {
  open: boolean;
  onClose: () => void;
  appointment: Appointment | null;
  defaultDate?: string;
  onSaved: () => void;
}

const SERVICES = [
  'Limpeza de Pele', 'Botox', 'Preenchimento', 'Peeling', 'Microagulhamento',
  'Laser', 'Drenagem Linfática', 'Massagem Modeladora', 'Radiofrequência',
  'Design de Sobrancelha', 'Extensão de Cílios', 'Depilação a Laser', 'Consulta',
];

const STATUS_OPTIONS = [
  { value: 'scheduled', label: 'Agendado' },
  { value: 'confirmed', label: 'Confirmado' },
  { value: 'completed', label: 'Realizado' },
  { value: 'cancelled', label: 'Cancelado' },
  { value: 'no_show', label: 'Não compareceu' },
];

const HOURS = Array.from({ length: 13 }, (_, i) => {
  const h = i + 7;
  return [`${String(h).padStart(2, '0')}:00`, `${String(h).padStart(2, '0')}:30`];
}).flat();

export function AppointmentModal({ open, onClose, appointment, defaultDate, onSaved }: AppointmentModalProps) {
  const { profile } = useAuth();
  const { toast } = useToast();
  const [patients, setPatients] = useState<Patient[]>([]);
  const [professionals, setProfessionals] = useState<Professional[]>([]);
  const [loading, setLoading] = useState(false);
  const [form, setForm] = useState({
    patient_id: '',
    professional_id: '',
    appointment_date: defaultDate || new Date().toISOString().split('T')[0],
    appointment_time: '09:00',
    duration_minutes: 60,
    service: '',
    status: 'scheduled',
    notes: '',
  });

  useEffect(() => {
    if (open && profile?.clinic_id) {
      loadOptions();
    }
  }, [open]);

  useEffect(() => {
    if (appointment) {
      setForm({
        patient_id: appointment.patient_id,
        professional_id: appointment.professional_id || '',
        appointment_date: appointment.appointment_date,
        appointment_time: appointment.appointment_time.slice(0, 5),
        duration_minutes: appointment.duration_minutes,
        service: appointment.service,
        status: appointment.status,
        notes: appointment.notes,
      });
    } else {
      setForm(f => ({
        ...f,
        patient_id: '',
        professional_id: '',
        appointment_date: defaultDate || new Date().toISOString().split('T')[0],
        appointment_time: '09:00',
        duration_minutes: 60,
        service: '',
        status: 'scheduled',
        notes: '',
      }));
    }
  }, [appointment, open, defaultDate]);

  async function loadOptions() {
    const [pRes, prRes] = await Promise.all([
      supabase.from('patients').select('id, full_name').eq('clinic_id', profile!.clinic_id!).eq('active', true).order('full_name'),
      supabase.from('professionals').select('id, name, color').eq('clinic_id', profile!.clinic_id!).eq('active', true).order('name'),
    ]);
    setPatients(pRes.data as Patient[] || []);
    setProfessionals(prRes.data as Professional[] || []);
  }

  function set(key: string, value: string | number) {
    setForm(prev => ({ ...prev, [key]: value }));
  }

  async function handleSubmit(e: React.FormEvent) {
    e.preventDefault();
    if (!form.patient_id) {
      toast({ title: 'Selecione uma paciente', variant: 'destructive' });
      return;
    }
    setLoading(true);

    const payload = {
      ...form,
      clinic_id: profile!.clinic_id,
      professional_id: form.professional_id || null,
    };

    let error;
    if (appointment) {
      ({ error } = await supabase.from('appointments').update(payload).eq('id', appointment.id));
    } else {
      ({ error } = await supabase.from('appointments').insert({ ...payload, created_by: profile!.id }));
    }

    setLoading(false);
    if (error) {
      toast({ title: 'Erro ao salvar', description: error.message, variant: 'destructive' });
    } else {
      toast({ title: appointment ? 'Agendamento atualizado!' : 'Consulta agendada!', description: 'Salvo com sucesso.' });
      onSaved();
    }
  }

  if (!open) return null;

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-4">
      <div className="absolute inset-0 bg-black/40 backdrop-blur-sm" onClick={onClose} />
      <div className="relative bg-white rounded-2xl shadow-2xl w-full max-w-lg max-h-[90vh] overflow-y-auto animate-fade-in">
        <div className="sticky top-0 bg-white px-6 py-4 border-b border-[#F0E8DA] flex items-center justify-between z-10">
          <div>
            <h2 className="text-lg font-semibold text-[#3D2E22]" style={{ fontFamily: 'Cormorant Garamond, serif' }}>
              {appointment ? 'Editar Agendamento' : 'Novo Agendamento'}
            </h2>
            <p className="text-xs text-[#9A8170]">Preencha os dados da consulta</p>
          </div>
          <button onClick={onClose} className="p-2 rounded-xl text-[#9A8170] hover:text-[#3D2E22] hover:bg-[#F5EDE0] transition-colors">
            <X className="w-5 h-5" />
          </button>
        </div>

        <form onSubmit={handleSubmit} className="p-6 space-y-4">
          <div>
            <label className="block text-sm font-medium text-[#5A4535] mb-1.5">Paciente *</label>
            <select
              value={form.patient_id} onChange={(e) => set('patient_id', e.target.value)} required
              className="w-full px-4 py-2.5 rounded-xl border border-[#E8DDD0] bg-white text-[#3D2E22] focus:outline-none focus:border-[#C9A96E] focus:ring-2 focus:ring-[#C9A96E]/20 transition-all text-sm"
            >
              <option value="">Selecione a paciente</option>
              {patients.map(p => <option key={p.id} value={p.id}>{p.full_name}</option>)}
            </select>
          </div>

          <div>
            <label className="block text-sm font-medium text-[#5A4535] mb-1.5">Profissional</label>
            <select
              value={form.professional_id} onChange={(e) => set('professional_id', e.target.value)}
              className="w-full px-4 py-2.5 rounded-xl border border-[#E8DDD0] bg-white text-[#3D2E22] focus:outline-none focus:border-[#C9A96E] focus:ring-2 focus:ring-[#C9A96E]/20 transition-all text-sm"
            >
              <option value="">Sem profissional</option>
              {professionals.map(p => <option key={p.id} value={p.id}>{p.name}</option>)}
            </select>
          </div>

          <div className="grid grid-cols-2 gap-4">
            <div>
              <label className="block text-sm font-medium text-[#5A4535] mb-1.5">Data *</label>
              <input
                type="date" value={form.appointment_date} onChange={(e) => set('appointment_date', e.target.value)} required
                className="w-full px-4 py-2.5 rounded-xl border border-[#E8DDD0] bg-white text-[#3D2E22] focus:outline-none focus:border-[#C9A96E] focus:ring-2 focus:ring-[#C9A96E]/20 transition-all text-sm"
              />
            </div>
            <div>
              <label className="block text-sm font-medium text-[#5A4535] mb-1.5">Horário *</label>
              <select
                value={form.appointment_time} onChange={(e) => set('appointment_time', e.target.value)} required
                className="w-full px-4 py-2.5 rounded-xl border border-[#E8DDD0] bg-white text-[#3D2E22] focus:outline-none focus:border-[#C9A96E] focus:ring-2 focus:ring-[#C9A96E]/20 transition-all text-sm"
              >
                {HOURS.map(h => <option key={h} value={h}>{h}</option>)}
              </select>
            </div>
          </div>

          <div className="grid grid-cols-2 gap-4">
            <div>
              <label className="block text-sm font-medium text-[#5A4535] mb-1.5">Serviço</label>
              <select
                value={form.service} onChange={(e) => set('service', e.target.value)}
                className="w-full px-4 py-2.5 rounded-xl border border-[#E8DDD0] bg-white text-[#3D2E22] focus:outline-none focus:border-[#C9A96E] focus:ring-2 focus:ring-[#C9A96E]/20 transition-all text-sm"
              >
                <option value="">Selecionar serviço</option>
                {SERVICES.map(s => <option key={s} value={s}>{s}</option>)}
              </select>
            </div>
            <div>
              <label className="block text-sm font-medium text-[#5A4535] mb-1.5">Duração (min)</label>
              <select
                value={form.duration_minutes} onChange={(e) => set('duration_minutes', Number(e.target.value))}
                className="w-full px-4 py-2.5 rounded-xl border border-[#E8DDD0] bg-white text-[#3D2E22] focus:outline-none focus:border-[#C9A96E] focus:ring-2 focus:ring-[#C9A96E]/20 transition-all text-sm"
              >
                {[30, 45, 60, 90, 120].map(d => <option key={d} value={d}>{d} min</option>)}
              </select>
            </div>
          </div>

          {appointment && (
            <div>
              <label className="block text-sm font-medium text-[#5A4535] mb-1.5">Status</label>
              <select
                value={form.status} onChange={(e) => set('status', e.target.value)}
                className="w-full px-4 py-2.5 rounded-xl border border-[#E8DDD0] bg-white text-[#3D2E22] focus:outline-none focus:border-[#C9A96E] focus:ring-2 focus:ring-[#C9A96E]/20 transition-all text-sm"
              >
                {STATUS_OPTIONS.map(s => <option key={s.value} value={s.value}>{s.label}</option>)}
              </select>
            </div>
          )}

          <div>
            <label className="block text-sm font-medium text-[#5A4535] mb-1.5">Observações</label>
            <textarea
              value={form.notes} onChange={(e) => set('notes', e.target.value)}
              placeholder="Observações sobre a consulta..."
              rows={2}
              className="w-full px-4 py-2.5 rounded-xl border border-[#E8DDD0] bg-white text-[#3D2E22] placeholder-[#BBA898] focus:outline-none focus:border-[#C9A96E] focus:ring-2 focus:ring-[#C9A96E]/20 transition-all text-sm resize-none"
            />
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
              {loading ? 'Salvando...' : (appointment ? 'Atualizar' : 'Agendar')}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
