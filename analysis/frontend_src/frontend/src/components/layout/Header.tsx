import { ReactNode } from 'react';
import { Bell } from 'lucide-react';

interface HeaderProps {
  title: string;
  subtitle?: string;
  actions?: ReactNode;
}

export function Header({ title, subtitle, actions }: HeaderProps) {
  return (
    <header className="bg-white border-b border-[#F0E8DA] px-6 py-4 flex items-center justify-between sticky top-0 z-20">
      <div>
        <h2 className="text-xl font-semibold text-[#3D2E22]" style={{ fontFamily: 'Cormorant Garamond, serif' }}>{title}</h2>
        {subtitle && <p className="text-xs text-[#9A8170] mt-0.5">{subtitle}</p>}
      </div>
      <div className="flex items-center gap-3">
        {actions}
        <button className="w-9 h-9 rounded-xl border border-[#F0E8DA] flex items-center justify-center text-[#9A8170] hover:border-[#C9A96E] hover:text-[#C9A96E] transition-colors">
          <Bell className="w-4 h-4" />
        </button>
      </div>
    </header>
  );
}
