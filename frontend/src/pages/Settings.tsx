import React from 'react';
import { Sidebar } from '../components/Sidebar';
import { Header } from '../components/Header';
import { useAuth } from '../context/AuthContext';
import { Settings as SettingsIcon, User, Key } from 'lucide-react';

export const Settings: React.FC = () => {
  const { user } = useAuth();
  
  const accessToken = localStorage.getItem('accessToken') || '';
  const refreshToken = localStorage.getItem('refreshToken') || '';

  return (
    <div className="flex h-screen bg-slate-950 overflow-hidden">
      <Sidebar />
      <div className="flex-1 flex flex-col overflow-y-auto">
        <Header title="Settings" />

        <main className="p-8 space-y-8 max-w-4xl">
          <div className="flex items-center gap-3">
            <SettingsIcon className="h-6 w-6 text-emerald-500" />
            <div>
              <h2 className="text-xl font-bold text-slate-100">System Preferences</h2>
              <p className="text-xs text-slate-500">Configure profile preferences and audit authentication configurations.</p>
            </div>
          </div>

          <div className="bg-slate-900 border border-slate-800 rounded-xl p-6 shadow-lg space-y-6">
            <h3 className="text-sm font-bold text-slate-300 uppercase tracking-wider flex items-center gap-2 border-b border-slate-800/60 pb-3">
              <User className="h-4 w-4 text-emerald-400" />
              <span>User Account Profile</span>
            </h3>

            <div className="grid grid-cols-1 md:grid-cols-2 gap-6 text-xs">
              <div className="space-y-1">
                <p className="text-slate-500 font-semibold">Account Username</p>
                <p className="text-slate-200 font-bold text-sm bg-slate-950 p-2.5 rounded border border-slate-800 font-mono">
                  {user?.username}
                </p>
              </div>

              <div className="space-y-1">
                <p className="text-slate-500 font-semibold">Email Address</p>
                <p className="text-slate-200 font-bold text-sm bg-slate-950 p-2.5 rounded border border-slate-800 font-mono">
                  {user?.email}
                </p>
              </div>

              <div className="space-y-1">
                <p className="text-slate-500 font-semibold">Authorized Roles</p>
                <div className="flex gap-1.5 mt-1">
                  {user?.roles.map((role) => (
                    <span key={role} className="bg-emerald-500/10 text-emerald-400 font-bold border border-emerald-500/20 px-2 py-1 rounded font-mono text-[10px]">
                      {role}
                    </span>
                  ))}
                </div>
              </div>
            </div>
          </div>

          <div className="bg-slate-900 border border-slate-800 rounded-xl p-6 shadow-lg space-y-6">
            <h3 className="text-sm font-bold text-slate-300 uppercase tracking-wider flex items-center gap-2 border-b border-slate-800/60 pb-3">
              <Key className="h-4 w-4 text-emerald-400" />
              <span>Developer API Tokens</span>
            </h3>

            <div className="space-y-4 text-xs">
              <div className="space-y-1">
                <p className="text-slate-500 font-semibold">Active JWT Access Token</p>
                <p className="font-mono text-slate-400 bg-slate-950 p-3 rounded border border-slate-800/60 break-all select-all">
                  {accessToken || 'None'}
                </p>
              </div>

              <div className="space-y-1">
                <p className="text-slate-500 font-semibold">Active JWT Refresh Token</p>
                <p className="font-mono text-slate-400 bg-slate-950 p-3 rounded border border-slate-800/60 break-all select-all">
                  {refreshToken || 'None'}
                </p>
              </div>
            </div>
          </div>
        </main>
      </div>
    </div>
  );
};
