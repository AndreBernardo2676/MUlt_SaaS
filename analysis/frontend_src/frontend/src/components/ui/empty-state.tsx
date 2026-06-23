import { ReactNode } from 'react';

interface EmptyStateProps {
  icon: ReactNode;
  title: string;
  description?: string;
  action?: ReactNode;
}

export function EmptyState({ icon, title, description, action }: EmptyStateProps) {
  return (
    <div className="flex flex-col items-center justify-center py-16 px-4 text-center">
      <div className="w-16 h-16 rounded-full bg-[#F5EDE0] flex items-center justify-center text-[#C9A96E] mb-4">
        {icon}
      </div>
      <h3 className="text-lg font-semibold text-[#3D2E22] mb-1" style={{ fontFamily: 'Cormorant Garamond, serif' }}>{title}</h3>
      {description && <p className="text-sm text-[#9A8170] mb-4 max-w-xs">{description}</p>}
      {action}
    </div>
  );
}
