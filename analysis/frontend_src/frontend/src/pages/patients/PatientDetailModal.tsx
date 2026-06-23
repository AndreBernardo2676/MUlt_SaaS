import { useEffect, useState } from 'react';
import { X, CreditCard as Edit2, Phone, Mail, Calendar, FileText, MessageSquare } from 'lucide-react';
import { supabase } from '@/lib/supabase';
import { Patient, Appointment } from '@/types';
import { formatDate, formatPhone, formatCPF, getAge, getInitials, statusColors, statusLabels } from '@/lib/utils';

interface PatientDetailModalProps {
  open: boolean;
  onClose: () => void;
  patient: Patient | null;
  onEdit: (p: Patient) => void;
}

export function PatientDetailModal({ open, onClose, patient, onEdit }: PatientDetailModalProps) {
  const [appointments, setAppointments] = useState<Appointment[]>([]);

  useEffect(() => {
    if (patient) loadHistory();
  }, [patient]);

  async function loadHistory() {
    const { data } = await supabase
      .from('appointments')
      .select('*, professional:professionals(name)')
      .eq('patient_id', patient!.id)
      .order('appointment_date', { ascending: false })
      .limit(5);
    setAppointments(data as Appointment[] || []);
  }

  if (!open || !patient) return null;

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-4">
      <div className="absolute inset-0 bg-black/40 backdrop-blur-sm" onClick={onClose} />
      <div className="relative bg-white rounded-2xl shadow-2xl w-full max-w-lg max-h-[90vh] overflow-y-auto animate-fade-in">
        <div className="sticky top-0 bg-white px-6 py-4 border-b border-[#F0E8DA] flex items-center justify-between z-10">
          <h2 className="text-lg font-semibold text-[#3D2E22]" style={{ fontFamily: 'Cormorant Garamond, serif' }}>Perfil da Paciente</h2>
          <div className="flex gap-2">
            <button onClick={() => onEdit(patient)} className="p-2 rounded-xl text-[#C9A96E] hover:bg-[#F5EDE0] transition-colors">
              <Edit2 className="w-4 h-4" />
            </button>
            <button onClick={onClose} className="p-2 rounded-xl text-[#9A8170] hover:bg-[#F5EDE0] transition-colors">
              <X className="w-5 h-5" />
            </button>
          </div>
        </div>

        <div className="p-6">
          {/* Header */}
          <div className="flex items-center gap-4 mb-6">
            <div className="w-16 h-16 rounded-full bg-gradient-to-br from-[#E8D5B7] to-[#C9A96E] flex items-center justify-center flex-shrink-0">
              {patient.photo_url ? (
                <img src={patient.photo_url} alt="" className="w-full h-full rounded-full object-cover" />
              ) : (
                <span className="text-white text-xl font-semibold">{getInitials(patient.full_name)}</span>
              )}
            </div>
            <div>
              <h3 className="text-xl font-semibold text-[#3D2E22]" style={{ fontFamily: 'Cormorant Garamond, serif' }}>{patient.full_name}</h3>
              {patient.birth_date && (
                <p className="text-sm text-[#9A8170]">{getAge(patient.birth_date)} anos · {formatDate(patient.birth_date)}</p>
              )}
              {patient.cpf && <p className="text-xs text-[#BBA898] mt-0.5">{formatCPF(patient.cpf)}</p>}
            </div>
          </div>

          {/* Contact */}
          <div className="grid grid-cols-2 gap-3 mb-6">
            {patient.phone && (
              <div className="flex items-center gap-2.5 p-3 rounded-xl bg-[#FAF7F2]">
                <Phone className="w-4 h-4 text-[#C9A96E] flex-shrink-0" />
                <div>
                  <p className="text-[10px] text-[#9A8170] uppercase tracking-wide">Telefone</p>
                  <p className="text-sm text-[#3D2E22] font-medium">{formatPhone(patient.phone)}</p>
                </div>
              </div>
            )}
            {patient.whatsapp && (
              <div className="flex items-center gap-2.5 p-3 rounded-xl bg-[#FAF7F2]">
                <MessageSquare className="w-4 h-4 text-[#C9A96E] flex-shrink-0" />
                <div>
                  <p className="text-[10px] text-[#9A8170] uppercase tracking-wide">WhatsApp</p>
                  <p className="text-sm text-[#3D2E22] font-medium">{formatPhone(patient.whatsapp)}</p>
                </div>
              </div>
            )}
            {patient.email && (
              <div className="col-span-2 flex items-center gap-2.5 p-3 rounded-xl bg-[#FAF7F2]">
                <Mail className="w-4 h-4 text-[#C9A96E] flex-shrink-0" />
                <div>
                  <p className="text-[10px] text-[#9A8170] uppercase tracking-wide">E-mail</p>
                  <p className="text-sm text-[#3D2E22] font-medium">{patient.email}</p>
                </div>
              </div>
            )}
          </div>

          {/* Observations */}
          {patient.observations && (
            <div className="mb-6">
              <div className="flex items-center gap-2 mb-2">
                <FileText className="w-4 h-4 text-[#C9A96E]" />
                <h4 className="text-sm font-semibold text-[#3D2E22]">Observações</h4>
              </div>
              <p className="text-sm text-[#5A4535] bg-[#FAF7F2] rounded-xl p-3 leading-relaxed">{patient.observations}</p>
            </div>
          )}

          {/* Appointment history */}
          <div>
            <div className="flex items-center gap-2 mb-3">
              <Calendar className="w-4 h-4 text-[#C9A96E]" />
              <h4 className="text-sm font-semibold text-[#3D2E22]">Histórico de Consultas</h4>
            </div>
            {appointments.length === 0 ? (
              <p className="text-sm text-[#9A8170] text-center py-4">Nenhuma consulta registrada</p>
            ) : (
              <div className="space-y-2">
                {appointments.map((appt) => (
                  <div key={appt.id} className="flex items-center gap-3 p-3 rounded-xl bg-[#FAF7F2]">
                    <div className="text-center w-12 flex-shrink-0">
                      <p className="text-xs text-[#9A8170]">{formatDate(appt.appointment_date, { day: '2-digit', month: 'short' })}</p>
                    </div>
                    <div className="flex-1 min-w-0">
                      <p className="text-sm font-medium text-[#3D2E22] truncate">{appt.service || 'Consulta'}</p>
                      {(appt.professional as any)?.name && (
                        <p className="text-xs text-[#9A8170]">{(appt.professional as any).name}</p>
                      )}
                    </div>
                    <span className={`text-xs px-2 py-0.5 rounded-full font-medium ${statusColors[appt.status]}`}>
                      {statusLabels[appt.status]}
                    </span>
                  </div>
                ))}
              </div>
            )}
          </div>
        </div>
      </div>
    </div>
  );
}
