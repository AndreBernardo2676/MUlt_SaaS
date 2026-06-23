import { ReactNode } from 'react';
import { cn } from '@/lib/utils';

interface StatCardProps {
  title: string;
  value: string | number;
  icon: ReactNode;
  trend?: { value: number; label: string };
  className?: string;
  iconClassName?: string;
}

export function StatCard({ title, value, icon, trend, className, iconClassName }: StatCardProps) {
  return (
    <div className={cn('bg-white rounded-2xl p-6 shadow-sm border border-[#F0E8DA] hover:shadow-md transition-shadow duration-300', className)}>
      <div className="flex items-start justify-between">
        <div>
          <p className="text-sm text-[#9A8170] font-medium tracking-wide uppercase">{title}</p>
          <p className="text-3xl font-semibold text-[#3D2E22] mt-1" style={{ fontFamily: 'Cormorant Garamond, serif' }}>{value}</p>
          {trend && (
            <p className={cn('text-xs mt-2 font-medium', trend.value >= 0 ? 'text-emerald-600' : 'text-red-500')}>
              {trend.value >= 0 ? '▲' : '▼'} {Math.abs(trend.value)}% {trend.label}
            </p>
          )}
        </div>
        <div className={cn('w-12 h-12 rounded-xl flex items-center justify-center', iconClassName || 'bg-[#F5EDE0] text-[#C9A96E]')}>
          {icon}
        </div>
      </div>
    </div>
  );
}
