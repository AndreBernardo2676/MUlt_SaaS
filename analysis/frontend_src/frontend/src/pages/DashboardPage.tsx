import { useEffect, useState } from 'react';
import { Users, Calendar, CircleCheck as CheckCircle, TrendingUp, Clock, ArrowRight, MessageSquare, ShoppingBag } from 'lucide-react';
import { useNavigate } from 'react-router-dom';
import {
  AreaChart, Area, XAxis, YAxis, CartesianGrid, Tooltip, ResponsiveContainer,
  PieChart, Pie, Cell,
} from 'recharts';
import { supabase } from '@/lib/supabase';
import { useAuth } from '@/contexts/AuthContext';
import { Header } from '@/components/layout/Header';
import { StatCard } from '@/components/ui/stat-card';
import { formatDate, formatTime, statusColors, statusLabels } from '@/lib/utils';
import { Appointment } from '@/types';

const MONTHS = ['Jan', 'Fev', 'Mar', 'Abr', 'Mai', 'Jun', 'Jul', 'Ago', 'Set', 'Out', 'Nov', 'Dez'];

// Returns today's date in Brazil timezone as 'YYYY-MM-DD'
function brazilToday(): string {
  const parts = new Date()
    .toLocaleDateString('pt-BR', { timeZone: 'America/Sao_Paulo' })
    .split('/');
  const [d, m, y] = parts;
  return `${y}-${m.padStart(2, '0')}-${d.padStart(2, '0')}`;
}

export function DashboardPage() {
  const { profile } = useAuth();
  const navigate = useNavigate();
  const [loading, setLoading] = useState(true);
  const [stats, setStats] = useState({
    totalPatients: 0, todayAppointments: 0, confirmedToday: 0, cancelledToday: 0,
    monthlyTotal: 0, newPatients: 0, whatsappMessages: 0, whatsappBookings: 0,
    monthlySalesRevenue: 0,
  });
  const [todayAppointments, setTodayAppointments] = useState<Appointment[]>([]);
  const [monthlyData, setMonthlyData] = useState<{ name: string; agendamentos: number }[]>([]);
  const [serviceData, setServiceData] = useState<{ name: string; value: number }[]>([]);

  const today = brazilToday();
  const currentMonth = new Date().getMonth();
  const currentYear = new Date().getFullYear();

  useEffect(() => {
    if (profile?.clinic_id) loadData();
  }, [profile]);

  async function loadData() {
    setLoading(true);
    const clinicId = profile!.clinic_id!;

    const monthStart = `${currentYear}-${String(currentMonth + 1).padStart(2, '0')}-01`;

    const [patientsRes, todayRes, monthRes, msgsRes, bookingsRes, salesRes] = await Promise.all([
      supabase
        .from('patients')
        .select('id, created_at', { count: 'exact' })
        .eq('clinic_id', clinicId)
        .eq('active', true),
      supabase
        .from('appointments')
        .select('*, patient:patients(full_name, name, phone)')
        .eq('clinic_id', clinicId)
        .or(`appointment_date.eq.${today},date.eq.${today}`)
        .order('appointment_time'),
      supabase
        .from('appointments')
        .select('id, status, service, appointment_date')
        .eq('clinic_id', clinicId),
      supabase
        .from('messages')
        .select('id', { count: 'exact' })
        .eq('clinic_id', clinicId),
      supabase
        .from('automation_logs')
        .select('id', { count: 'exact' })
        .eq('clinic_id', clinicId)
        .eq('action', 'appointment_created'),
      supabase
        .from('product_sales')
        .select('total_price')
        .eq('clinic_id', clinicId)
        .gte('sale_date', monthStart),
    ]);

    const allAppts   = monthRes.data  || [];
    const todayAppts = (todayRes.data || []) as Appointment[];

    const monthlyAppts   = allAppts.filter(a => a.appointment_date >= monthStart);
    const newPatientsArr = patientsRes.data?.filter(p => p.created_at >= monthStart) || [];
    const monthlySalesRevenue = (salesRes.data || []).reduce((sum, s) => sum + Number(s.total_price ?? 0), 0);

    const chartData = Array.from({ length: 6 }, (_, i) => {
      const d = new Date(currentYear, currentMonth - 5 + i, 1);
      const monthStr = `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}`;
      const count = allAppts.filter(a => a.appointment_date.startsWith(monthStr)).length;
      return { name: MONTHS[d.getMonth()], agendamentos: count };
    });

    const serviceCount: Record<string, number> = {};
    allAppts.forEach(a => { if (a.service) serviceCount[a.service] = (serviceCount[a.service] || 0) + 1; });
    const svcData = Object.entries(serviceCount)
      .sort((a, b) => b[1] - a[1]).slice(0, 5)
      .map(([name, value]) => ({ name, value }));

    setStats({
      totalPatients:       patientsRes.count ?? 0,
      todayAppointments:   todayAppts.length,
      confirmedToday:      todayAppts.filter(a => a.status === 'confirmed').length,
      cancelledToday:      todayAppts.filter(a => a.status === 'cancelled').length,
      monthlyTotal:        monthlyAppts.length,
      newPatients:         newPatientsArr.length,
      whatsappMessages:    msgsRes.count ?? 0,
      whatsappBookings:    bookingsRes.count ?? 0,
      monthlySalesRevenue,
    });
    setTodayAppointments(todayAppts.slice(0, 6));
    setMonthlyData(chartData);
    setServiceData(svcData.length ? svcData : [{ name: 'Sem dados', value: 1 }]);
    setLoading(false);
  }

  const PIE_COLORS = ['#C9A96E', '#E8C99A', '#A8834A', '#D4B48A', '#8A6A3A'];

  const greeting = () => {
    const h = new Date().getHours();
    if (h < 12) return 'Bom dia';
    if (h < 18) return 'Boa tarde';
    return 'Boa noite';
  };

  return (
    <div>
      <Header
        title={`${greeting()}, ${profile?.full_name?.split(' ')[0] || 'Usuária'}`}
        subtitle={`${formatDate(today)} · Visão geral da clínica`}
      />

      <div className="p-6 space-y-6">
        {/* Primary stats */}
        <div className="grid grid-cols-2 lg:grid-cols-5 gap-4">
          <StatCard
            title="Total de pacientes"
            value={loading ? '—' : stats.totalPatients}
            icon={<Users className="w-5 h-5" />}
            trend={{ value: stats.newPatients, label: 'novos este mês' }}
          />
          <StatCard
            title="Consultas hoje"
            value={loading ? '—' : stats.todayAppointments}
            icon={<Calendar className="w-5 h-5" />}
            iconClassName="bg-blue-50 text-blue-500"
          />
          <StatCard
            title="Confirmadas hoje"
            value={loading ? '—' : stats.confirmedToday}
            icon={<CheckCircle className="w-5 h-5" />}
            iconClassName="bg-emerald-50 text-emerald-500"
          />
          <StatCard
            title="Este mês"
            value={loading ? '—' : stats.monthlyTotal}
            icon={<TrendingUp className="w-5 h-5" />}
            iconClassName="bg-amber-50 text-amber-500"
          />
          <StatCard
            title="Mensagens WhatsApp"
            value={loading ? '—' : stats.whatsappMessages}
            icon={<MessageSquare className="w-5 h-5" />}
            iconClassName="bg-emerald-50 text-emerald-500"
            trend={{ value: stats.whatsappBookings, label: 'agend. automáticos' }}
          />
        </div>

        {/* Secondary metric strip */}
        <div className="grid grid-cols-1 lg:grid-cols-3 gap-4">
          <div className="bg-white rounded-2xl p-5 shadow-sm border border-[#F0E8DA] flex items-center gap-4">
            <div className="w-11 h-11 rounded-xl bg-amber-50 flex items-center justify-center flex-shrink-0">
              <ShoppingBag className="w-5 h-5 text-amber-600" />
            </div>
            <div>
              <p className="text-xs text-[#9A8170]">Vendas de produtos este mês</p>
              <p className="text-xl font-semibold text-[#3D2E22]" style={{ fontFamily: 'Cormorant Garamond, serif' }}>
                {loading ? '—' : `R$ ${stats.monthlySalesRevenue.toLocaleString('pt-BR', { minimumFractionDigits: 2 })}`}
              </p>
            </div>
          </div>
          <div className="bg-white rounded-2xl p-5 shadow-sm border border-[#F0E8DA] flex items-center gap-4">
            <div className="w-11 h-11 rounded-xl bg-red-50 flex items-center justify-center flex-shrink-0">
              <Calendar className="w-5 h-5 text-red-400" />
            </div>
            <div>
              <p className="text-xs text-[#9A8170]">Cancelamentos hoje</p>
              <p className="text-xl font-semibold text-[#3D2E22]" style={{ fontFamily: 'Cormorant Garamond, serif' }}>
                {loading ? '—' : stats.cancelledToday}
              </p>
            </div>
          </div>
          <div className="bg-gradient-to-br from-[#3D2E22] to-[#5A4030] rounded-2xl p-5 shadow-sm flex items-center gap-4">
            <div className="w-11 h-11 rounded-xl bg-white/10 flex items-center justify-center flex-shrink-0">
              <TrendingUp className="w-5 h-5 text-[#C9A96E]" />
            </div>
            <div>
              <p className="text-xs text-[#C9A96E]/70">Novos pacientes</p>
              <p className="text-xl font-semibold text-white" style={{ fontFamily: 'Cormorant Garamond, serif' }}>
                {loading ? '—' : `+${stats.newPatients} este mês`}
              </p>
            </div>
          </div>
        </div>

        {/* Charts row */}
        <div className="grid grid-cols-1 lg:grid-cols-3 gap-4">
          <div className="lg:col-span-2 bg-white rounded-2xl p-6 shadow-sm border border-[#F0E8DA]">
            <div className="flex items-center justify-between mb-6">
              <div>
                <h3 className="font-semibold text-[#3D2E22]" style={{ fontFamily: 'Cormorant Garamond, serif' }}>
                  Agendamentos por Mês
                </h3>
                <p className="text-xs text-[#9A8170] mt-0.5">Últimos 6 meses</p>
              </div>
            </div>
            <ResponsiveContainer width="100%" height={200}>
              <AreaChart data={monthlyData}>
                <defs>
                  <linearGradient id="colorAppts" x1="0" y1="0" x2="0" y2="1">
                    <stop offset="5%"  stopColor="#C9A96E" stopOpacity={0.3} />
                    <stop offset="95%" stopColor="#C9A96E" stopOpacity={0} />
                  </linearGradient>
                </defs>
                <CartesianGrid strokeDasharray="3 3" stroke="#F5EDE0" />
                <XAxis dataKey="name" tick={{ fontSize: 11, fill: '#9A8170' }} axisLine={false} tickLine={false} />
                <YAxis tick={{ fontSize: 11, fill: '#9A8170' }} axisLine={false} tickLine={false} />
                <Tooltip contentStyle={{ borderRadius: '12px', border: '1px solid #F0E8DA', boxShadow: '0 4px 16px rgba(0,0,0,0.08)' }} />
                <Area type="monotone" dataKey="agendamentos" stroke="#C9A96E" strokeWidth={2} fill="url(#colorAppts)" />
              </AreaChart>
            </ResponsiveContainer>
          </div>

          <div className="bg-white rounded-2xl p-6 shadow-sm border border-[#F0E8DA]">
            <h3 className="font-semibold text-[#3D2E22] mb-1" style={{ fontFamily: 'Cormorant Garamond, serif' }}>Serviços</h3>
            <p className="text-xs text-[#9A8170] mb-4">Distribuição por tipo</p>
            <ResponsiveContainer width="100%" height={160}>
              <PieChart>
                <Pie data={serviceData} cx="50%" cy="50%" innerRadius={45} outerRadius={70} paddingAngle={3} dataKey="value">
                  {serviceData.map((_, index) => (
                    <Cell key={index} fill={PIE_COLORS[index % PIE_COLORS.length]} />
                  ))}
                </Pie>
                <Tooltip contentStyle={{ borderRadius: '12px', border: '1px solid #F0E8DA' }} />
              </PieChart>
            </ResponsiveContainer>
            <div className="space-y-1.5 mt-2">
              {serviceData.slice(0, 3).map((item, i) => (
                <div key={i} className="flex items-center gap-2">
                  <div className="w-2.5 h-2.5 rounded-full flex-shrink-0" style={{ backgroundColor: PIE_COLORS[i % PIE_COLORS.length] }} />
                  <span className="text-xs text-[#7A6A5A] flex-1 truncate">{item.name}</span>
                  <span className="text-xs font-medium text-[#3D2E22]">{item.value}</span>
                </div>
              ))}
            </div>
          </div>
        </div>

        {/* Today's appointments */}
        <div className="bg-white rounded-2xl shadow-sm border border-[#F0E8DA] overflow-hidden">
          <div className="px-6 py-4 border-b border-[#F0E8DA] flex items-center justify-between">
            <div>
              <h3 className="font-semibold text-[#3D2E22]" style={{ fontFamily: 'Cormorant Garamond, serif' }}>
                Consultas de Hoje
              </h3>
              <p className="text-xs text-[#9A8170] mt-0.5">
                {stats.todayAppointments} agendamento{stats.todayAppointments !== 1 ? 's' : ''}
              </p>
            </div>
            <button
              onClick={() => navigate('/appointments')}
              className="text-xs text-[#C9A96E] hover:text-[#A8834A] flex items-center gap-1 transition-colors"
            >
              Ver todos <ArrowRight className="w-3 h-3" />
            </button>
          </div>

          {todayAppointments.length === 0 ? (
            <div className="py-12 text-center">
              <Clock className="w-10 h-10 text-[#E8D5B7] mx-auto mb-3" />
              <p className="text-sm text-[#9A8170]">Nenhuma consulta agendada para hoje</p>
            </div>
          ) : (
            <div className="divide-y divide-[#F8F3ED]">
              {todayAppointments.map((appt) => {
                const pat = appt.patient as any;
                const displayName = pat?.full_name || pat?.name || 'Paciente';
                return (
                  <div key={appt.id} className="px-6 py-3.5 flex items-center gap-4 hover:bg-[#FAF7F2] transition-colors">
                    <div className="w-14 text-center">
                      <span className="text-sm font-semibold text-[#C9A96E]">{formatTime(appt.appointment_time)}</span>
                    </div>
                    <div className="w-8 h-8 rounded-full bg-gradient-to-br from-[#E8D5B7] to-[#C9A96E] flex items-center justify-center flex-shrink-0">
                      <span className="text-white text-xs font-semibold">{displayName.charAt(0).toUpperCase()}</span>
                    </div>
                    <div className="flex-1 min-w-0">
                      <p className="text-sm font-medium text-[#3D2E22] truncate">{displayName}</p>
                      <p className="text-xs text-[#9A8170] truncate">{appt.service || 'Consulta'}</p>
                    </div>
                    <span className={`text-xs px-2.5 py-1 rounded-full font-medium ${statusColors[appt.status]}`}>
                      {statusLabels[appt.status]}
                    </span>
                  </div>
                );
              })}
            </div>
          )}
        </div>
      </div>
    </div>
  );
}
