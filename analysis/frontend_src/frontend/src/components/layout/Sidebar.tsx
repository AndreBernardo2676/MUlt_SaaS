import { NavLink, useLocation } from 'react-router-dom';
import {
  LayoutDashboard, Users, Calendar, MessageSquare,
  Settings, LogOut, Sparkles, ChevronRight, Bell, ShoppingBag,
} from 'lucide-react';
import { useAuth } from '@/contexts/AuthContext';
import { cn, getInitials } from '@/lib/utils';

const navItems = [
  { to: '/dashboard',  icon: LayoutDashboard, label: 'Dashboard' },
  { to: '/patients',   icon: Users,           label: 'Pacientes' },
  { to: '/appointments', icon: Calendar,      label: 'Agendamentos' },
  { to: '/whatsapp',   icon: MessageSquare,   label: 'WhatsApp' },
  { to: '/products',   icon: ShoppingBag,     label: 'Produtos & Vendas' },
  { to: '/settings',   icon: Settings,        label: 'Configurações' },
];

export function Sidebar() {
  const { profile, clinic, signOut } = useAuth();
  const location = useLocation();

  return (
    <aside className="fixed left-0 top-0 h-full w-64 bg-white border-r border-[#F0E8DA] flex flex-col z-30">
      {/* Logo */}
      <div className="px-6 py-6 border-b border-[#F0E8DA]">
        <div className="flex items-center gap-3">
          <div className="w-9 h-9 rounded-xl bg-gradient-to-br from-[#C9A96E] to-[#A8834A] flex items-center justify-center shadow-sm">
            <Sparkles className="w-5 h-5 text-white" />
          </div>
          <div>
            <h1 className="text-base font-semibold text-[#3D2E22] leading-tight" style={{ fontFamily: 'Cormorant Garamond, serif' }}>
              {clinic?.name || 'Clínica'}
            </h1>
            <p className="text-[10px] text-[#C9A96E] uppercase tracking-widest font-medium">Premium Aesthetics</p>
          </div>
        </div>
      </div>

      {/* Navigation */}
      <nav className="flex-1 px-3 py-4 space-y-1 overflow-y-auto">
        {navItems.map(({ to, icon: Icon, label }) => {
          const isActive = location.pathname.startsWith(to);
          return (
            <NavLink
              key={to}
              to={to}
              className={cn(
                'flex items-center gap-3 px-3 py-2.5 rounded-xl text-sm font-medium transition-all duration-200 group',
                isActive
                  ? 'bg-gradient-to-r from-[#F5EDE0] to-[#EDE0CC] text-[#A8834A]'
                  : 'text-[#7A6A5A] hover:bg-[#FAF7F2] hover:text-[#3D2E22]'
              )}
            >
              <Icon className={cn('w-4.5 h-4.5 flex-shrink-0', isActive ? 'text-[#C9A96E]' : 'text-current')} size={18} />
              <span className="flex-1">{label}</span>
              {isActive && <ChevronRight className="w-3.5 h-3.5 text-[#C9A96E]" />}
            </NavLink>
          );
        })}
      </nav>

      {/* Notification hint */}
      <div className="px-4 py-3 mx-3 mb-3 bg-gradient-to-r from-[#F5EDE0] to-[#EDE0CC] rounded-xl">
        <div className="flex items-start gap-3">
          <Bell className="w-4 h-4 text-[#C9A96E] mt-0.5 flex-shrink-0" />
          <div>
            <p className="text-xs font-semibold text-[#7A5A2A]">Lembretes ativos</p>
            <p className="text-[10px] text-[#9A7A4A] mt-0.5">Envio automático 24h antes</p>
          </div>
        </div>
      </div>

      {/* User */}
      <div className="px-3 pb-4 border-t border-[#F0E8DA] pt-3">
        <div className="flex items-center gap-3 px-3 py-2.5 rounded-xl hover:bg-[#FAF7F2] transition-colors group cursor-default">
          <div className="w-8 h-8 rounded-full bg-gradient-to-br from-[#C9A96E] to-[#A8834A] flex items-center justify-center flex-shrink-0">
            {profile?.avatar_url ? (
              <img src={profile.avatar_url} alt="" className="w-full h-full rounded-full object-cover" />
            ) : (
              <span className="text-white text-xs font-semibold">{getInitials(profile?.full_name || 'U')}</span>
            )}
          </div>
          <div className="flex-1 min-w-0">
            <p className="text-sm font-medium text-[#3D2E22] truncate">{profile?.full_name || 'Usuário'}</p>
            <p className="text-[10px] text-[#9A8170] truncate">{profile?.role === 'admin' ? 'Administrador' : profile?.role === 'professional' ? 'Profissional' : 'Recepcionista'}</p>
          </div>
          <button
            onClick={signOut}
            title="Sair"
            className="p-1.5 rounded-lg text-[#9A8170] hover:text-red-500 hover:bg-red-50 transition-colors opacity-0 group-hover:opacity-100"
          >
            <LogOut className="w-3.5 h-3.5" />
          </button>
        </div>
      </div>
    </aside>
  );
}
