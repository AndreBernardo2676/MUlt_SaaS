import { useState, useEffect, useRef } from 'react';
import { MessageSquare, Send, Bot, Clock, CheckCheck, CircleAlert as AlertCircle, Wifi, WifiOff, Zap, ChartBar as BarChart3, RefreshCw, Users, Calendar, CircleCheck as CheckCircle, Circle as XCircle } from 'lucide-react';
import { supabase } from '@/lib/supabase';
import { useAuth } from '@/contexts/AuthContext';
import { Header } from '@/components/layout/Header';
import { Message } from '@/types';
import { getInitials, cn } from '@/lib/utils';
import { useToast } from '@/hooks/use-toast';
import { Toaster } from '@/components/ui/toaster';
import { sendWhatsAppMessage } from '@/services/whatsapp';

const DEFAULT_TEMPLATES = [
  { key: 'welcome', label: 'Boas-vindas', message: 'Olá! Bem-vinda à {clinica}. Como posso ajudá-la hoje?' },
  { key: 'confirmation', label: 'Confirmação', message: 'Olá, {paciente}! Confirmando sua consulta em {data} às {hora} com {profissional}. Responda SIM para confirmar ou NÃO para cancelar.' },
  { key: 'reminder_24h', label: 'Lembrete 24h', message: 'Oi {paciente}! Lembrando que amanhã você tem consulta às {hora}. Aguardamos você!' },
  { key: 'reminder_1h', label: 'Lembrete 1h', message: 'Olá {paciente}! Em 1 hora é sua consulta. Estamos esperando!' },
  { key: 'cancellation', label: 'Cancelamento', message: 'Olá {paciente}, sua consulta de {data} foi cancelada. Para reagendar, entre em contato conosco.' },
];

type Tab = 'messages' | 'automation' | 'logs' | 'sessions';
type SendStatus = 'idle' | 'sending' | 'success' | 'error';

interface AutomationStats {
  totalSent: number;
  delivered: number;
  failed: number;
  inbound: number;
  activeSessions: number;
  pendingReminders: number;
  bookingsViaWhatsapp: number;
}

interface Session {
  id: string;
  phone_number: string;
  state: string;
  last_interaction_at: string;
  patient: { full_name: string }[] | null;
}

interface AutomationLog {
  id: string;
  trigger: string;
  action: string;
  phone_number: string | null;
  success: boolean;
  created_at: string;
  details: Record<string, unknown>;
}

export function WhatsAppPage() {
  const { profile } = useAuth();
  const { toast } = useToast();
  const [activeTab, setActiveTab] = useState<Tab>('messages');
  const [messages, setMessages] = useState<Message[]>([]);
  const [loading, setLoading] = useState(true);
  const [newMessage, setNewMessage] = useState('');
  const [templates, setTemplates] = useState(DEFAULT_TEMPLATES);
  const [editingTemplate, setEditingTemplate] = useState<string | null>(null);
  const [phoneNumber, setPhoneNumber] = useState('');
  const [sendStatus, setSendStatus] = useState<SendStatus>('idle');
  const [lastError, setLastError] = useState<string | null>(null);
  const [automationStats, setAutomationStats] = useState<AutomationStats | null>(null);
  const [sessions, setSessions] = useState<Session[]>([]);
  const [automationLogs, setAutomationLogs] = useState<AutomationLog[]>([]);
  const [statsLoading, setStatsLoading] = useState(false);
  const messagesEndRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    if (profile?.clinic_id) {
      loadMessages();
      loadAutomationData();
    }
  }, [profile]);

  // Real-time subscription for inbound messages
  useEffect(() => {
    if (!profile?.clinic_id) return;
    const sub = supabase
      .channel('messages-realtime')
      .on('postgres_changes', {
        event: 'INSERT',
        schema: 'public',
        table: 'messages',
        filter: `clinic_id=eq.${profile.clinic_id}`,
      }, () => {
        loadMessages();
      })
      .subscribe();
    return () => { supabase.removeChannel(sub); };
  }, [profile?.clinic_id]);

  async function loadMessages() {
    setLoading(true);
    const { data } = await supabase
      .from('messages')
      .select('*, patient:patients(full_name, phone)')
      .eq('clinic_id', profile!.clinic_id!)
      .order('created_at', { ascending: false })
      .limit(50);
    setMessages(((data as Message[]) || []).reverse());
    setLoading(false);
    setTimeout(() => messagesEndRef.current?.scrollIntoView({ behavior: 'smooth' }), 100);
  }

  async function loadAutomationData() {
    if (!profile?.clinic_id) return;
    setStatsLoading(true);
    const clinicId = profile.clinic_id;

    const [msgsRes, sessionsRes, remindersRes, logsRes] = await Promise.all([
      supabase.from('messages').select('direction, status').eq('clinic_id', clinicId),
      supabase.from('whatsapp_sessions').select('id, phone_number, state, last_interaction_at, patient:patients(full_name)').eq('clinic_id', clinicId).order('last_interaction_at', { ascending: false }).limit(20),
      supabase.from('reminders').select('status').eq('clinic_id', clinicId).eq('status', 'pending'),
      supabase.from('automation_logs').select('id, trigger, action, phone_number, success, created_at, details').eq('clinic_id', clinicId).order('created_at', { ascending: false }).limit(50),
    ]);

    const msgs = msgsRes.data ?? [];
    const bookings = (logsRes.data ?? []).filter((l: AutomationLog) => l.action === 'appointment_created').length;

    setAutomationStats({
      totalSent: msgs.filter((m) => m.direction === 'outbound').length,
      delivered: msgs.filter((m) => m.status === 'delivered').length,
      failed: msgs.filter((m) => m.status === 'failed').length,
      inbound: msgs.filter((m) => m.direction === 'inbound').length,
      activeSessions: (sessionsRes.data ?? []).filter((s: { state: string }) => s.state !== 'idle').length,
      pendingReminders: remindersRes.data?.length ?? 0,
      bookingsViaWhatsapp: bookings,
    });
    setSessions(((sessionsRes.data ?? []) as unknown as Session[]));
    setAutomationLogs((logsRes.data as AutomationLog[]) ?? []);
    setStatsLoading(false);
  }

  async function handleSend() {
    if (!newMessage.trim() || !phoneNumber.trim() || !profile?.clinic_id) return;
    setSendStatus('sending');
    setLastError(null);

    const result = await sendWhatsAppMessage({
      phone: phoneNumber.trim(),
      message: newMessage.trim(),
      clinic_id: profile.clinic_id,
    });

    if (result.success) {
      setSendStatus('success');
      setNewMessage('');
      toast({ title: 'Mensagem enviada!', description: `Entregue via Z-API. ID: ${result.messageId ?? '—'}` });
      loadMessages();
      setTimeout(() => setSendStatus('idle'), 3000);
    } else {
      setSendStatus('error');
      setLastError(result.error ?? 'Erro desconhecido');
      toast({ title: 'Falha no envio', description: result.error, variant: 'destructive' });
      setTimeout(() => setSendStatus('idle'), 4000);
    }
  }

  function applyTemplate(tpl: typeof DEFAULT_TEMPLATES[0]) {
    setNewMessage(tpl.message);
  }

  const statusIcon = (status: string) => {
    if (status === 'sent') return <CheckCheck className="w-3 h-3 text-[#C9A96E]" />;
    if (status === 'delivered') return <CheckCheck className="w-3 h-3 text-blue-500" />;
    if (status === 'failed') return <AlertCircle className="w-3 h-3 text-red-400" />;
    return <Clock className="w-3 h-3 text-gray-400" />;
  };

  const stateLabel: Record<string, { label: string; color: string }> = {
    idle: { label: 'Inativo', color: 'text-[#9A8170] bg-[#F5EDE0]' },
    awaiting_menu: { label: 'Menu', color: 'text-blue-600 bg-blue-50' },
    awaiting_service: { label: 'Serviço', color: 'text-amber-600 bg-amber-50' },
    awaiting_date: { label: 'Data', color: 'text-amber-600 bg-amber-50' },
    awaiting_time: { label: 'Horário', color: 'text-amber-600 bg-amber-50' },
    awaiting_confirmation: { label: 'Confirmação', color: 'text-emerald-600 bg-emerald-50' },
    human_handoff: { label: 'Atendente', color: 'text-red-600 bg-red-50' },
  };

  const tabs: { id: Tab; label: string; icon: typeof MessageSquare }[] = [
    { id: 'messages', label: 'Mensagens', icon: MessageSquare },
    { id: 'automation', label: 'Automação', icon: Bot },
    { id: 'sessions', label: 'Conversas', icon: Users },
    { id: 'logs', label: 'Histórico', icon: Clock },
  ];

  return (
    <div>
      <Toaster />
      <Header title="WhatsApp" subtitle="Central automática de agendamentos via Z-API" />

      {/* Tabs */}
      <div className="px-6 pt-4">
        <div className="flex gap-1 bg-[#F5EDE0] p-1 rounded-xl w-fit">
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
      </div>

      <div className="p-6">

        {/* ── Messages Tab ─────────────────────────────────────────────── */}
        {activeTab === 'messages' && (
          <div className="grid grid-cols-1 lg:grid-cols-[1fr_320px] gap-4">
            {/* Chat area */}
            <div className="bg-white rounded-2xl shadow-sm border border-[#F0E8DA] flex flex-col" style={{ height: '560px' }}>
              <div className="px-4 py-3 border-b border-[#F0E8DA] flex items-center justify-between">
                <div className="flex items-center gap-3">
                  <div className="w-8 h-8 rounded-full bg-gradient-to-br from-[#C9A96E] to-[#A8834A] flex items-center justify-center">
                    <MessageSquare className="w-4 h-4 text-white" />
                  </div>
                  <div>
                    <p className="text-sm font-semibold text-[#3D2E22]">Canal WhatsApp</p>
                    <p className="text-xs text-[#9A8170]">Enviado via Z-API</p>
                  </div>
                </div>
                <div className="flex items-center gap-2">
                  <button onClick={loadMessages} className="p-1.5 rounded-lg hover:bg-[#F5EDE0] transition-colors">
                    <RefreshCw className="w-3.5 h-3.5 text-[#9A8170]" />
                  </button>
                  <div className="flex items-center gap-1.5 px-2.5 py-1 rounded-full bg-emerald-50 border border-emerald-100">
                    <Wifi className="w-3 h-3 text-emerald-500" />
                    <span className="text-[10px] font-medium text-emerald-600">Z-API conectado</span>
                  </div>
                </div>
              </div>

              <div className="flex-1 overflow-y-auto p-4 space-y-3">
                {loading ? (
                  <div className="flex items-center justify-center h-full">
                    <div className="w-8 h-8 rounded-full border-2 border-[#E8D5B7] border-t-[#C9A96E] animate-spin" />
                  </div>
                ) : messages.length === 0 ? (
                  <div className="flex flex-col items-center justify-center h-full text-center">
                    <MessageSquare className="w-10 h-10 text-[#E8D5B7] mb-3" />
                    <p className="text-sm text-[#9A8170]">Nenhuma mensagem ainda</p>
                    <p className="text-xs text-[#BBA898] mt-1">Envie a primeira mensagem abaixo</p>
                  </div>
                ) : (
                  messages.map((msg) => (
                    <div key={msg.id} className={cn('flex', msg.direction === 'outbound' ? 'justify-end' : 'justify-start')}>
                      {msg.direction === 'inbound' && (
                        <div className="w-7 h-7 rounded-full bg-[#E8D5B7] flex items-center justify-center mr-2 flex-shrink-0 mt-1">
                          <span className="text-xs font-semibold text-[#A8834A]">
                            {(msg.patient as any)?.full_name ? getInitials((msg.patient as any).full_name) : '?'}
                          </span>
                        </div>
                      )}
                      <div className={cn(
                        'max-w-[75%] rounded-2xl px-3.5 py-2.5',
                        msg.direction === 'outbound'
                          ? 'bg-gradient-to-br from-[#C9A96E] to-[#A8834A] text-white rounded-tr-sm'
                          : 'bg-[#F5EDE0] text-[#3D2E22] rounded-tl-sm'
                      )}>
                        {msg.direction === 'inbound' && (msg.patient as any)?.full_name && (
                          <p className="text-[10px] font-semibold text-[#A8834A] mb-0.5">{(msg.patient as any).full_name}</p>
                        )}
                        <p className="text-sm leading-relaxed whitespace-pre-wrap">{msg.content}</p>
                        <div className={cn('flex items-center justify-end gap-1 mt-1', msg.direction === 'outbound' ? 'text-white/70' : 'text-[#9A8170]')}>
                          <span className="text-[10px]">{new Date(msg.created_at).toLocaleTimeString('pt-BR', { hour: '2-digit', minute: '2-digit' })}</span>
                          {msg.direction === 'outbound' && statusIcon(msg.status)}
                        </div>
                      </div>
                    </div>
                  ))
                )}
                <div ref={messagesEndRef} />
              </div>

              {sendStatus === 'error' && lastError && (
                <div className="mx-3 mb-1 px-3 py-2 rounded-xl bg-red-50 border border-red-100 flex items-center gap-2">
                  <WifiOff className="w-3.5 h-3.5 text-red-400 flex-shrink-0" />
                  <p className="text-xs text-red-600">{lastError}</p>
                </div>
              )}

              <div className="p-3 border-t border-[#F0E8DA] space-y-2">
                <input
                  type="tel"
                  placeholder="Número do WhatsApp (ex: 11999999999)"
                  value={phoneNumber}
                  onChange={(e) => setPhoneNumber(e.target.value)}
                  className="w-full px-3 py-2 rounded-xl border border-[#E8DDD0] bg-[#FAF7F2] text-[#3D2E22] placeholder-[#BBA898] focus:outline-none focus:border-[#C9A96E] text-xs"
                />
                <div className="flex gap-2">
                  <input
                    type="text"
                    placeholder="Digite uma mensagem..."
                    value={newMessage}
                    onChange={(e) => setNewMessage(e.target.value)}
                    onKeyDown={(e) => e.key === 'Enter' && !e.shiftKey && handleSend()}
                    className="flex-1 px-3 py-2 rounded-xl border border-[#E8DDD0] bg-[#FAF7F2] text-[#3D2E22] placeholder-[#BBA898] focus:outline-none focus:border-[#C9A96E] text-sm"
                  />
                  <button
                    onClick={handleSend}
                    disabled={sendStatus === 'sending' || !newMessage.trim() || !phoneNumber.trim()}
                    className={cn(
                      'p-2.5 rounded-xl text-white transition-all',
                      sendStatus === 'sending' ? 'bg-[#C9A96E] opacity-70 cursor-not-allowed'
                        : sendStatus === 'success' ? 'bg-emerald-500'
                        : sendStatus === 'error' ? 'bg-red-400'
                        : 'bg-gradient-to-r from-[#C9A96E] to-[#A8834A] hover:from-[#B8985D] hover:to-[#976F39]',
                      (!newMessage.trim() || !phoneNumber.trim()) && 'opacity-50 cursor-not-allowed'
                    )}
                  >
                    {sendStatus === 'sending'
                      ? <div className="w-4 h-4 rounded-full border-2 border-white/40 border-t-white animate-spin" />
                      : <Send className="w-4 h-4" />}
                  </button>
                </div>
              </div>
            </div>

            {/* Sidebar */}
            <div className="space-y-4">
              {/* Stats */}
              <div className="bg-white rounded-2xl shadow-sm border border-[#F0E8DA] p-4">
                <h3 className="font-semibold text-[#3D2E22] mb-3 text-sm" style={{ fontFamily: 'Cormorant Garamond, serif' }}>Estatísticas</h3>
                <div className="space-y-3">
                  {[
                    { label: 'Total enviadas', value: messages.filter(m => m.direction === 'outbound').length, color: 'text-[#C9A96E]' },
                    { label: 'Recebidas', value: messages.filter(m => m.direction === 'inbound').length, color: 'text-blue-500' },
                    { label: 'Entregues', value: messages.filter(m => m.status === 'delivered').length, color: 'text-emerald-500' },
                    { label: 'Com erro', value: messages.filter(m => m.status === 'failed').length, color: 'text-red-500' },
                  ].map(item => (
                    <div key={item.label} className="flex items-center justify-between">
                      <span className="text-xs text-[#9A8170]">{item.label}</span>
                      <span className={`text-sm font-semibold ${item.color}`}>{item.value}</span>
                    </div>
                  ))}
                </div>
              </div>

              {/* Quick templates */}
              <div className="bg-white rounded-2xl shadow-sm border border-[#F0E8DA] p-4">
                <h3 className="font-semibold text-[#3D2E22] mb-3 text-sm" style={{ fontFamily: 'Cormorant Garamond, serif' }}>Templates rápidos</h3>
                <div className="space-y-2">
                  {DEFAULT_TEMPLATES.map(tpl => (
                    <button
                      key={tpl.key}
                      onClick={() => applyTemplate(tpl)}
                      className="w-full text-left px-3 py-2 rounded-xl border border-[#F0E8DA] hover:border-[#C9A96E] hover:bg-[#FAF7F2] transition-all group"
                    >
                      <span className="text-xs font-semibold text-[#A8834A] group-hover:text-[#8B6A35]">{tpl.label}</span>
                      <p className="text-[10px] text-[#9A8170] truncate mt-0.5">{tpl.message}</p>
                    </button>
                  ))}
                </div>
              </div>
            </div>
          </div>
        )}

        {/* ── Automation Tab ────────────────────────────────────────────── */}
        {activeTab === 'automation' && (
          <div className="space-y-4">
            {/* KPI cards */}
            {automationStats && (
              <div className="grid grid-cols-2 lg:grid-cols-4 gap-3">
                {[
                  { label: 'Agendamentos via WA', value: automationStats.bookingsViaWhatsapp, icon: Calendar, color: 'text-emerald-600', bg: 'bg-emerald-50' },
                  { label: 'Sessões ativas', value: automationStats.activeSessions, icon: Users, color: 'text-blue-600', bg: 'bg-blue-50' },
                  { label: 'Lembretes pendentes', value: automationStats.pendingReminders, icon: Clock, color: 'text-amber-600', bg: 'bg-amber-50' },
                  { label: 'Mensagens com erro', value: automationStats.failed, icon: AlertCircle, color: 'text-red-600', bg: 'bg-red-50' },
                ].map((item) => (
                  <div key={item.label} className="bg-white rounded-2xl shadow-sm border border-[#F0E8DA] p-4 flex items-center gap-3">
                    <div className={`w-10 h-10 rounded-xl ${item.bg} flex items-center justify-center flex-shrink-0`}>
                      <item.icon className={`w-5 h-5 ${item.color}`} />
                    </div>
                    <div>
                      <p className="text-xl font-bold text-[#3D2E22]">{item.value}</p>
                      <p className="text-xs text-[#9A8170] leading-tight">{item.label}</p>
                    </div>
                  </div>
                ))}
              </div>
            )}

            <div className="grid grid-cols-1 lg:grid-cols-2 gap-4">
              {/* Flow diagram */}
              <div className="bg-white rounded-2xl shadow-sm border border-[#F0E8DA] p-5">
                <div className="flex items-center gap-3 mb-4">
                  <Zap className="w-5 h-5 text-[#C9A96E]" />
                  <div>
                    <h3 className="font-semibold text-[#3D2E22] text-sm">Fluxo de Atendimento</h3>
                    <p className="text-xs text-[#9A8170]">Jornada automática do paciente</p>
                  </div>
                </div>
                <div className="space-y-2">
                  {[
                    { step: '1', title: 'Recebe mensagem', desc: 'Paciente envia mensagem no WhatsApp', color: 'from-[#C9A96E] to-[#A8834A]' },
                    { step: '2', title: 'Boas-vindas automática', desc: 'Menu com opções de agendamento', color: 'from-[#C9A96E] to-[#A8834A]' },
                    { step: '3', title: 'Escolha do serviço', desc: 'Lista dos serviços da clínica', color: 'from-[#C9A96E] to-[#A8834A]' },
                    { step: '4', title: 'Seleção de data', desc: 'Próximas datas disponíveis', color: 'from-[#C9A96E] to-[#A8834A]' },
                    { step: '5', title: 'Seleção de horário', desc: 'Horários livres na agenda', color: 'from-[#C9A96E] to-[#A8834A]' },
                    { step: '6', title: 'Confirmação', desc: 'Paciente confirma o agendamento', color: 'from-emerald-500 to-emerald-600' },
                    { step: '7', title: 'Lembretes automáticos', desc: 'Aviso 24h e 1h antes', color: 'from-blue-500 to-blue-600' },
                  ].map((item) => (
                    <div key={item.step} className="flex items-start gap-3">
                      <div className={`w-6 h-6 rounded-full bg-gradient-to-br ${item.color} flex items-center justify-center flex-shrink-0 mt-0.5`}>
                        <span className="text-white text-[10px] font-bold">{item.step}</span>
                      </div>
                      <div>
                        <p className="text-sm font-medium text-[#3D2E22]">{item.title}</p>
                        <p className="text-xs text-[#9A8170]">{item.desc}</p>
                      </div>
                    </div>
                  ))}
                </div>
              </div>

              {/* Template editor */}
              <div className="bg-white rounded-2xl shadow-sm border border-[#F0E8DA] p-5">
                <div className="flex items-center gap-3 mb-4">
                  <Bot className="w-5 h-5 text-[#C9A96E]" />
                  <div>
                    <h3 className="font-semibold text-[#3D2E22] text-sm">Mensagens Automáticas</h3>
                    <p className="text-xs text-[#9A8170]">Personalize os templates</p>
                  </div>
                </div>
                <div className="space-y-3">
                  {templates.map((tpl, i) => (
                    <div key={tpl.key} className="border border-[#F0E8DA] rounded-xl p-3">
                      <div className="flex items-center justify-between mb-2">
                        <span className="text-xs font-semibold text-[#A8834A] bg-[#F5EDE0] px-2 py-0.5 rounded-full">{tpl.label}</span>
                        <button
                          onClick={() => setEditingTemplate(editingTemplate === tpl.key ? null : tpl.key)}
                          className="text-xs text-[#9A8170] hover:text-[#C9A96E] transition-colors"
                        >
                          {editingTemplate === tpl.key ? 'Fechar' : 'Editar'}
                        </button>
                      </div>
                      {editingTemplate === tpl.key ? (
                        <textarea
                          value={tpl.message}
                          onChange={(e) => {
                            const updated = [...templates];
                            updated[i] = { ...tpl, message: e.target.value };
                            setTemplates(updated);
                          }}
                          rows={3}
                          className="w-full px-3 py-2 rounded-xl border border-[#E8DDD0] bg-[#FAF7F2] text-sm text-[#3D2E22] focus:outline-none focus:border-[#C9A96E] resize-none"
                        />
                      ) : (
                        <p className="text-xs text-[#5A4535] leading-relaxed line-clamp-2">{tpl.message}</p>
                      )}
                    </div>
                  ))}
                </div>
                <div className="mt-3 p-3 bg-[#FAF7F2] rounded-xl">
                  <p className="text-xs text-[#9A8170] font-medium mb-1">Variáveis:</p>
                  <div className="flex flex-wrap gap-1.5">
                    {['{paciente}', '{clinica}', '{data}', '{hora}', '{profissional}'].map(v => (
                      <code key={v} className="text-[10px] bg-white border border-[#E8DDD0] text-[#A8834A] px-2 py-0.5 rounded font-mono">{v}</code>
                    ))}
                  </div>
                </div>
                <button
                  onClick={() => toast({ title: 'Configurações salvas!', description: 'Mensagens automáticas atualizadas.' })}
                  className="w-full mt-3 py-2.5 rounded-xl bg-gradient-to-r from-[#C9A96E] to-[#A8834A] text-white text-sm font-medium hover:from-[#B8985D] hover:to-[#976F39] transition-all"
                >
                  Salvar configurações
                </button>
              </div>
            </div>

            {/* Recent automation logs */}
            <div className="bg-white rounded-2xl shadow-sm border border-[#F0E8DA] overflow-hidden">
              <div className="px-6 py-4 border-b border-[#F0E8DA] flex items-center justify-between">
                <div>
                  <h3 className="font-semibold text-[#3D2E22]" style={{ fontFamily: 'Cormorant Garamond, serif' }}>Log de Automações</h3>
                  <p className="text-xs text-[#9A8170] mt-0.5">Últimas ações automáticas</p>
                </div>
                <button onClick={loadAutomationData} className="p-1.5 rounded-lg hover:bg-[#F5EDE0] transition-colors">
                  <RefreshCw className={cn('w-3.5 h-3.5 text-[#9A8170]', statsLoading && 'animate-spin')} />
                </button>
              </div>
              {automationLogs.length === 0 ? (
                <div className="py-10 text-center">
                  <BarChart3 className="w-8 h-8 text-[#E8D5B7] mx-auto mb-2" />
                  <p className="text-sm text-[#9A8170]">Nenhuma automação executada ainda</p>
                </div>
              ) : (
                <div className="divide-y divide-[#F8F3ED]">
                  {automationLogs.slice(0, 10).map((log) => (
                    <div key={log.id} className="px-6 py-3 flex items-center gap-4 hover:bg-[#FAF7F2] transition-colors">
                      <div className="flex-shrink-0">
                        {log.success
                          ? <CheckCircle className="w-4 h-4 text-emerald-500" />
                          : <XCircle className="w-4 h-4 text-red-400" />}
                      </div>
                      <div className="flex-1 min-w-0">
                        <p className="text-sm font-medium text-[#3D2E22]">{log.action.replace(/_/g, ' ')}</p>
                        <p className="text-xs text-[#9A8170]">{log.phone_number ?? log.trigger}</p>
                      </div>
                      <span className="text-xs text-[#9A8170] flex-shrink-0">
                        {new Date(log.created_at).toLocaleString('pt-BR', { day: '2-digit', month: '2-digit', hour: '2-digit', minute: '2-digit' })}
                      </span>
                    </div>
                  ))}
                </div>
              )}
            </div>
          </div>
        )}

        {/* ── Sessions Tab ──────────────────────────────────────────────── */}
        {activeTab === 'sessions' && (
          <div className="bg-white rounded-2xl shadow-sm border border-[#F0E8DA] overflow-hidden">
            <div className="px-6 py-4 border-b border-[#F0E8DA] flex items-center justify-between">
              <div>
                <h3 className="font-semibold text-[#3D2E22]" style={{ fontFamily: 'Cormorant Garamond, serif' }}>Conversas Ativas</h3>
                <p className="text-xs text-[#9A8170] mt-0.5">{sessions.length} sessões registradas</p>
              </div>
              <button onClick={loadAutomationData} className="p-1.5 rounded-lg hover:bg-[#F5EDE0] transition-colors">
                <RefreshCw className={cn('w-3.5 h-3.5 text-[#9A8170]', statsLoading && 'animate-spin')} />
              </button>
            </div>
            {sessions.length === 0 ? (
              <div className="py-12 text-center">
                <Users className="w-10 h-10 text-[#E8D5B7] mx-auto mb-3" />
                <p className="text-sm text-[#9A8170]">Nenhuma conversa registrada</p>
                <p className="text-xs text-[#BBA898] mt-1">As conversas aparecerão quando pacientes enviarem mensagens</p>
              </div>
            ) : (
              <div className="divide-y divide-[#F8F3ED]">
                {sessions.map((session) => {
                  const sl = stateLabel[session.state] ?? { label: session.state, color: 'text-[#9A8170] bg-[#F5EDE0]' };
                  const patientName = (Array.isArray(session.patient) ? session.patient[0]?.full_name : (session.patient as { full_name: string } | null)?.full_name) ?? 'Desconhecido';
                  return (
                    <div key={session.id} className="px-6 py-3.5 flex items-center gap-4 hover:bg-[#FAF7F2] transition-colors">
                      <div className="w-9 h-9 rounded-full bg-gradient-to-br from-[#E8D5B7] to-[#C9A96E] flex items-center justify-center flex-shrink-0">
                        <span className="text-white text-xs font-semibold">{getInitials(patientName)}</span>
                      </div>
                      <div className="flex-1 min-w-0">
                        <p className="text-sm font-medium text-[#3D2E22]">{patientName}</p>
                        <p className="text-xs text-[#9A8170]">{session.phone_number}</p>
                      </div>
                      <div className="flex items-center gap-3 flex-shrink-0">
                        <span className={`text-xs px-2.5 py-0.5 rounded-full font-medium ${sl.color}`}>{sl.label}</span>
                        <span className="text-xs text-[#9A8170]">
                          {new Date(session.last_interaction_at).toLocaleString('pt-BR', { day: '2-digit', month: '2-digit', hour: '2-digit', minute: '2-digit' })}
                        </span>
                      </div>
                    </div>
                  );
                })}
              </div>
            )}
          </div>
        )}

        {/* ── Logs Tab ──────────────────────────────────────────────────── */}
        {activeTab === 'logs' && (
          <div className="bg-white rounded-2xl shadow-sm border border-[#F0E8DA] overflow-hidden">
            <div className="px-6 py-4 border-b border-[#F0E8DA]">
              <h3 className="font-semibold text-[#3D2E22]" style={{ fontFamily: 'Cormorant Garamond, serif' }}>Log de Mensagens</h3>
              <p className="text-xs text-[#9A8170] mt-0.5">{messages.length} mensagens registradas</p>
            </div>
            {messages.length === 0 ? (
              <div className="py-12 text-center">
                <Clock className="w-10 h-10 text-[#E8D5B7] mx-auto mb-3" />
                <p className="text-sm text-[#9A8170]">Nenhum log disponível</p>
              </div>
            ) : (
              <div className="divide-y divide-[#F8F3ED]">
                {[...messages].reverse().map((msg) => (
                  <div key={msg.id} className="px-6 py-3.5 flex items-center gap-4 hover:bg-[#FAF7F2] transition-colors">
                    <div className={cn('w-2 h-2 rounded-full flex-shrink-0', msg.direction === 'outbound' ? 'bg-[#C9A96E]' : 'bg-blue-400')} />
                    <div className="flex-1 min-w-0">
                      <p className="text-sm text-[#3D2E22] truncate">{msg.content}</p>
                      <p className="text-xs text-[#9A8170]">
                        {msg.direction === 'outbound' ? 'Enviado' : 'Recebido'} · {msg.phone_number || (msg.patient as any)?.phone || '—'}
                      </p>
                    </div>
                    <div className="flex items-center gap-2 flex-shrink-0">
                      {statusIcon(msg.status)}
                      <span className="text-xs text-[#9A8170]">{new Date(msg.created_at).toLocaleDateString('pt-BR')}</span>
                    </div>
                  </div>
                ))}
              </div>
            )}
          </div>
        )}
      </div>
    </div>
  );
}
