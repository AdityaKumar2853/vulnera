import React from 'react';
import { useAuth } from '../context/AuthContext';
import { ShieldCheck, User } from 'lucide-react';

interface HeaderProps {
  title: string;
}

export const Header: React.FC<HeaderProps> = ({ title }) => {
  const { user } = useAuth();

  return (
    <header className="h-16 bg-slate-900 border-b border-slate-800 flex items-center justify-between px-8 text-slate-200">
      <div className="flex items-center gap-3">
        <h1 className="text-xl font-bold text-slate-100">{title}</h1>
        <div className="flex items-center gap-1.5 bg-emerald-500/10 text-emerald-400 text-xs px-2.5 py-1 rounded-full border border-emerald-500/20 font-medium">
          <ShieldCheck className="h-3.5 w-3.5" />
          <span>Secured Sandbox</span>
        </div>
      </div>

      <div className="flex items-center gap-3">
        <div className="text-right">
          <p className="text-sm font-semibold text-slate-200">{user?.username}</p>
          <p className="text-xs text-slate-500 truncate max-w-[180px]">{user?.email}</p>
        </div>
        <div className="h-10 w-10 rounded-lg bg-slate-800 border border-slate-700 flex items-center justify-center text-emerald-400 shadow-md">
          <User className="h-5 w-5" />
        </div>
      </div>
    </header>
  );
};
