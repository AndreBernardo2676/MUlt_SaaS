import { useState, useEffect, useCallback } from 'react';
import { Plus, ChevronLeft, ChevronRight, Calendar, User } from 'lucide-react';
import { supabase } from '@/lib/supabase';
import { useAuth } from '@/contexts/AuthContext';
import { Header } from '@/components/layout/Header';
import { Appointment } from '@/types';
import { formatDate, formatTime, statusColors, statusLabels, cn } from '@/lib/utils';
import { AppointmentModal } from './AppointmentModal';
import { useToast } from '@/hooks/use-toast';
import { Toaster } from '@/components/ui/toaster';

const WEEKDAYS = ['Dom', 'Seg', 'Ter', 'Qua', 'Qui', 'Sex', 'Sáb'];
const MONTHS_PT = ['Janeiro','Fevereiro','Março','Abril','Maio','Junho','Julho','Agosto','Setembro','Outubro','Novembro','Dezembro'];

export function AppointmentsPage() {
  const { profile } = useAuth();
  const { toast } = useToast();
  const [currentDate, setCurrentDate] = useState(new Date());
  const [selectedDate, setSelectedDate] = useState(new Date().toISOString().split('T')[0]);
  const [appointments, setAppointments] = useState<Appointment[]>([]);
  const [dayAppointments, setDayAppointments] = useState<Appointment[]>([]);
  const [loading, setLoading] = useState(true);
  const [modalOpen, setModalOpen] = useState(false);
  const [editingAppt, setEditingAppt] = useState<Appointment | null>(null);

  const loadAppointments = useCallback(async () => {
    if (!profile?.clinic_id) return;
    setLoading(true);
    const startOfMonth = new Date(currentDate.getFullYear(), currentDate.getMonth(), 1).toISOString().split('T')[0];
    const endOfMonth = new Date(currentDate.getFullYear(), currentDate.getMonth() + 1, 0).toISOString().split('T')[0];

    const { data } = await supabase
      .from('appointments')
      .select('*, patient:patients(full_name, phone), professional:professionals(name, color)')
      .eq('clinic_id', profile.clinic_id)
      .gte('appointment_date', startOfMonth)
      .lte('appointment_date', endOfMonth)
      .order('appointment_time');

    setAppointments(data as Appointment[] || []);
    setLoading(false);
  }, [profile?.clinic_id, currentDate]);

  useEffect(() => { loadAppointments(); }, [loadAppointments]);

  useEffect(() => {
    setDayAppointments(appointments.filter(a => a.appointment_date === selectedDate));
  }, [appointments, selectedDate]);

  function getDaysInMonth() {
    const year = currentDate.getFullYear();
    const month = currentDate.getMonth();
    const firstDay = new Date(year, month, 1).getDay();
    const daysInMonth = new Date(year, month + 1, 0).getDate();
    const days: (number | null)[] = Array(firstDay).fill(null);
    for (let i = 1; i <= daysInMonth; i++) days.push(i);
    return days;
  }

  function getDateStr(day: number) {
    const y = currentDate.getFullYear();
    const m = String(currentDate.getMonth() + 1).padStart(2, '0');
    return `${y}-${m}-${String(day).padStart(2, '0')}`;
  }

  function hasAppointments(day: number) {
    return appointments.some(a => a.appointment_date === getDateStr(day));
  }

  async function handleStatusChange(apptId: string, status: string) {
    await supabase.from('appointments').update({ status }).eq('id', apptId);
    toast({ title: 'Status atualizado!' });
    loadAppointments();
  }

  async function handleDelete(appt: Appointment) {
    if (!confirm('Deseja cancelar esta consulta?')) return;
    await supabase.from('appointments').update({ status: 'cancelled' }).eq('id', appt.id);
    toast({ title: 'Consulta cancelada.' });
    loadAppointments();
  }

  const today = new Date().toISOString().split('T')[0];

  return (
    <div>
      <Toaster />
      <Header
        title="Agendamentos"
        subtitle={`${MONTHS_PT[currentDate.getMonth()]} ${currentDate.getFullYear()}`}
        actions={
          <button
            onClick={() => { setEditingAppt(null); setModalOpen(true); }}
            className="flex items-center gap-2 px-4 py-2 rounded-xl bg-gradient-to-r from-[#C9A96E] to-[#A8834A] text-white text-sm font-medium hover:from-[#B8985D] hover:to-[#976F39] transition-all shadow-sm"
          >
            <Plus className="w-4 h-4" /> Novo Agendamento
          </button>
        }
      />

      <div className="p-6 grid grid-cols-1 lg:grid-cols-[340px_1fr] gap-6">
        {/* Calendar */}
        <div className="bg-white rounded-2xl shadow-sm border border-[#F0E8DA] p-5">
          <div className="flex items-center justify-between mb-4">
            <h3 className="font-semibold text-[#3D2E22]" style={{ fontFamily: 'Cormorant Garamond, serif' }}>
              {MONTHS_PT[currentDate.getMonth()]} {currentDate.getFullYear()}
            </h3>
            <div className="flex gap-1">
              <button
                onClick={() => setCurrentDate(new Date(currentDate.getFullYear(), currentDate.getMonth() - 1))}
                className="p-1.5 rounded-lg text-[#9A8170] hover:text-[#C9A96E] hover:bg-[#F5EDE0] transition-colors"
              >
                <ChevronLeft className="w-4 h-4" />
              </button>
              <button
                onClick={() => setCurrentDate(new Date(currentDate.getFullYear(), currentDate.getMonth() + 1))}
                className="p-1.5 rounded-lg text-[#9A8170] hover:text-[#C9A96E] hover:bg-[#F5EDE0] transition-colors"
              >
                <ChevronRight className="w-4 h-4" />
              </button>
            </div>
          </div>

          <div className="grid grid-cols-7 mb-2">
            {WEEKDAYS.map(d => (
              <div key={d} className="text-center text-[10px] font-semibold text-[#9A8170] uppercase tracking-wide py-1">{d}</div>
            ))}
          </div>

          <div className="grid grid-cols-7 gap-0.5">
            {getDaysInMonth().map((day, i) => {
              if (!day) return <div key={i} />;
              const dateStr = getDateStr(day);
              const isSelected = dateStr === selectedDate;
              const isToday = dateStr === today;
              const hasDot = hasAppointments(day);
              return (
                <button
                  key={i}
                  onClick={() => setSelectedDate(dateStr)}
                  className={cn(
                    'relative flex flex-col items-center justify-center h-9 rounded-lg text-sm transition-all',
                    isSelected ? 'bg-gradient-to-br from-[#C9A96E] to-[#A8834A] text-white font-semibold shadow-sm'
                      : isToday ? 'bg-[#F5EDE0] text-[#A8834A] font-semibold'
                      : 'text-[#5A4535] hover:bg-[#FAF7F2]'
                  )}
                >
                  {day}
                  {hasDot && !isSelected && (
                    <span className="absolute bottom-1 w-1 h-1 rounded-full bg-[#C9A96E]" />
                  )}
                </button>
              );
            })}
          </div>

          <div className="mt-4 pt-4 border-t border-[#F0E8DA]">
            <p className="text-xs text-[#9A8170] mb-2 font-medium">Resumo do mês</p>
            <div className="grid grid-cols-2 gap-2">
              {[
                { label: 'Total', value: appointments.length, color: 'text-[#3D2E22]' },
                { label: 'Confirmados', value: appointments.filter(a => a.status === 'confirmed').length, color: 'text-emerald-600' },
                { label: 'Agendados', value: appointments.filter(a => a.status === 'scheduled').length, color: 'text-blue-600' },
                { label: 'Cancelados', value: appointments.filter(a => a.status === 'cancelled').length, color: 'text-red-500' },
              ].map(item => (
                <div key={item.label} className="bg-[#FAF7F2] rounded-xl p-2.5 text-center">
                  <p className={`text-lg font-semibold ${item.color}`} style={{ fontFamily: 'Cormorant Garamond, serif' }}>{item.value}</p>
                  <p className="text-[10px] text-[#9A8170] uppercase tracking-wide">{item.label}</p>
                </div>
              ))}
            </div>
          </div>
        </div>

        {/* Day view */}
        <div className="bg-white rounded-2xl shadow-sm border border-[#F0E8DA] overflow-hidden">
          <div className="px-6 py-4 border-b border-[#F0E8DA]">
            <h3 className="font-semibold text-[#3D2E22]" style={{ fontFamily: 'Cormorant Garamond, serif' }}>
              {selectedDate === today ? 'Hoje, ' : ''}{formatDate(selectedDate, { weekday: 'long', day: '2-digit', month: 'long' })}
            </h3>
            <p className="text-xs text-[#9A8170] mt-0.5">{dayAppointments.length} consulta{dayAppointments.length !== 1 ? 's' : ''}</p>
          </div>

          {loading ? (
            <div className="p-6 space-y-3">{Array.from({ length: 3 }).map((_, i) => <div key={i} className="h-20 rounded-xl skeleton-shimmer" />)}</div>
          ) : dayAppointments.length === 0 ? (
            <div className="flex flex-col items-center justify-center py-16 text-center">
              <Calendar className="w-10 h-10 text-[#E8D5B7] mb-3" />
              <p className="text-sm text-[#9A8170]">Nenhuma consulta para este dia</p>
              <button
                onClick={() => { setEditingAppt(null); setModalOpen(true); }}
                className="mt-3 text-sm text-[#C9A96E] hover:text-[#A8834A] font-medium transition-colors"
              >
                + Agendar consulta
              </button>
            </div>
          ) : (
            <div className="divide-y divide-[#F8F3ED]">
              {dayAppointments.map((appt) => (
                <div key={appt.id} className="px-6 py-4 hover:bg-[#FAF7F2] transition-colors group">
                  <div className="flex items-start gap-4">
                    <div className="text-center w-14 flex-shrink-0">
                      <span className="text-sm font-semibold text-[#C9A96E]">{formatTime(appt.appointment_time)}</span>
                      <p className="text-[10px] text-[#BBA898]">{appt.duration_minutes}min</p>
                    </div>
                    <div
                      className="w-0.5 self-stretch rounded-full flex-shrink-0"
                      style={{ backgroundColor: (appt.professional as any)?.color || '#C9A96E' }}
                    />
                    <div className="flex-1 min-w-0">
                      <div className="flex items-start justify-between gap-2">
                        <div>
                          <p className="text-sm font-semibold text-[#3D2E22]">{(appt.patient as any)?.full_name || 'Paciente'}</p>
                          <p className="text-xs text-[#9A8170] mt-0.5">{appt.service || 'Consulta'}</p>
                          {(appt.professional as any)?.name && (
                            <div className="flex items-center gap-1 mt-1">
                              <User className="w-3 h-3 text-[#C9A96E]" />
                              <p className="text-xs text-[#7A6A5A]">{(appt.professional as any).name}</p>
                            </div>
                          )}
                        </div>
                        <div className="flex items-center gap-2">
                          <span className={`text-xs px-2.5 py-1 rounded-full font-medium ${statusColors[appt.status]}`}>
                            {statusLabels[appt.status]}
                          </span>
                        </div>
                      </div>
                      {appt.notes && <p className="text-xs text-[#9A8170] mt-2 italic">"{appt.notes}"</p>}
                      <div className="flex gap-2 mt-3 opacity-0 group-hover:opacity-100 transition-opacity">
                        {appt.status === 'scheduled' && (
                          <button onClick={() => handleStatusChange(appt.id, 'confirmed')} className="text-xs px-3 py-1 rounded-lg bg-emerald-50 text-emerald-700 hover:bg-emerald-100 transition-colors font-medium">
                            Confirmar
                          </button>
                        )}
                        {['scheduled', 'confirmed'].includes(appt.status) && (
                          <button onClick={() => handleStatusChange(appt.id, 'completed')} className="text-xs px-3 py-1 rounded-lg bg-gray-100 text-gray-700 hover:bg-gray-200 transition-colors font-medium">
                            Concluir
                          </button>
                        )}
                        <button onClick={() => { setEditingAppt(appt); setModalOpen(true); }} className="text-xs px-3 py-1 rounded-lg bg-[#F5EDE0] text-[#A8834A] hover:bg-[#EDE0CC] transition-colors font-medium">
                          Editar
                        </button>
                        {appt.status !== 'cancelled' && (
                          <button onClick={() => handleDelete(appt)} className="text-xs px-3 py-1 rounded-lg bg-red-50 text-red-600 hover:bg-red-100 transition-colors font-medium">
                            Cancelar
                          </button>
                        )}
                      </div>
                    </div>
                  </div>
                </div>
              ))}
            </div>
          )}
        </div>
      </div>

      <AppointmentModal
        open={modalOpen}
        onClose={() => setModalOpen(false)}
        appointment={editingAppt}
        defaultDate={selectedDate}
        onSaved={() => { setModalOpen(false); loadAppointments(); }}
      />
    </div>
  );
}
