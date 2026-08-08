import React, { useEffect, useState } from 'react';
import { Sidebar } from '../components/Sidebar';
import { Header } from '../components/Header';
import api from '../services/api';
import { 
  Folder, 
  Play, 
  Bug, 
  ShieldAlert, 
  ShieldCheck, 
  FileText 
} from 'lucide-react';
import { Link } from 'react-router-dom';

interface ScanRun {
  id: string;
  targetPath: string;
  status: string;
  totalFilesScanned: number;
  totalFindings: number;
  createdAt: string;
}

interface Project {
  id: string;
  name: string;
  type: string;
  scanRuns: ScanRun[];
}

export const Dashboard: React.FC = () => {
  const [projects, setProjects] = useState<Project[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    const fetchData = async () => {
      try {
        const res = await api.get('/api/projects');
        setProjects(res.data);
      } catch (err) {
        setError('Failed to fetch dashboard data. Please try again later.');
      } finally {
        setLoading(false);
      }
    };
    fetchData();
  }, []);

  const totalProjects = projects.length;
  
  const allScans: ScanRun[] = [];
  projects.forEach(p => {
    if (p.scanRuns) {
      p.scanRuns.forEach(r => {
        allScans.push({ ...r, targetPath: p.name });
      });
    }
  });

  const totalScans = allScans.length;
  const totalFindings = allScans.reduce((sum, s) => sum + s.totalFindings, 0);

  const recentScans = [...allScans]
    .sort((a, b) => new Date(b.createdAt).getTime() - new Date(a.createdAt).getTime())
    .slice(0, 5);

  if (loading) {
    return (
      <div className="flex h-screen bg-slate-950">
        <Sidebar />
        <div className="flex-1 flex flex-col">
          <Header title="Dashboard" />
          <div className="flex-1 flex items-center justify-center text-emerald-500 font-mono">
            <div className="flex flex-col items-center gap-3">
              <div className="h-8 w-8 animate-spin rounded-full border-4 border-slate-800 border-t-emerald-500"></div>
              <span>Loading metrics dashboard...</span>
            </div>
          </div>
        </div>
      </div>
    );
  }

  return (
    <div className="flex h-screen bg-slate-950 overflow-hidden">
      <Sidebar />
      <div className="flex-1 flex flex-col overflow-y-auto">
        <Header title="Dashboard" />
        
        <main className="p-8 space-y-8">
          {error && (
            <div className="flex items-center gap-3 rounded-lg border border-rose-500/20 bg-rose-500/5 p-4 text-sm text-rose-400">
              <ShieldAlert className="h-5 w-5 shrink-0" />
              <span>{error}</span>
            </div>
          )}

          <div className="grid grid-cols-1 md:grid-cols-3 gap-6">
            <div className="bg-slate-900 border border-slate-800 rounded-xl p-6 flex items-center justify-between shadow-lg">
              <div>
                <p className="text-sm font-semibold text-slate-500 uppercase tracking-wider">Total Projects</p>
                <h3 className="text-3xl font-bold text-slate-100 mt-2 font-mono">{totalProjects}</h3>
              </div>
              <div className="h-12 w-12 rounded-lg bg-emerald-500/10 text-emerald-400 flex items-center justify-center border border-emerald-500/20">
                <Folder className="h-6 w-6" />
              </div>
            </div>

            <div className="bg-slate-900 border border-slate-800 rounded-xl p-6 flex items-center justify-between shadow-lg">
              <div>
                <p className="text-sm font-semibold text-slate-500 uppercase tracking-wider">Scans Run</p>
                <h3 className="text-3xl font-bold text-slate-100 mt-2 font-mono">{totalScans}</h3>
              </div>
              <div className="h-12 w-12 rounded-lg bg-violet-500/10 text-violet-400 flex items-center justify-center border border-violet-500/20">
                <Play className="h-6 w-6" />
              </div>
            </div>

            <div className="bg-slate-900 border border-slate-800 rounded-xl p-6 flex items-center justify-between shadow-lg">
              <div>
                <p className="text-sm font-semibold text-slate-500 uppercase tracking-wider">Total Findings</p>
                <h3 className="text-3xl font-bold text-slate-100 mt-2 font-mono">{totalFindings}</h3>
              </div>
              <div className="h-12 w-12 rounded-lg bg-rose-500/10 text-rose-400 flex items-center justify-center border border-rose-500/20">
                <Bug className="h-6 w-6" />
              </div>
            </div>
          </div>

          <div className="grid grid-cols-1 lg:grid-cols-3 gap-8">
            <div className="lg:col-span-2 bg-slate-900 border border-slate-800 rounded-xl p-6 shadow-lg flex flex-col">
              <h2 className="text-lg font-bold text-slate-100 mb-6 flex items-center gap-2">
                <FileText className="h-5 w-5 text-emerald-500" />
                <span>Recent Scan Executions</span>
              </h2>

              <div className="flex-1 overflow-x-auto">
                {recentScans.length === 0 ? (
                  <div className="h-full flex flex-col items-center justify-center text-slate-500 py-12">
                    <ShieldCheck className="h-12 w-12 text-slate-700 mb-3" />
                    <p className="text-sm">No recent scans triggered.</p>
                    <Link to="/projects" className="text-emerald-400 hover:text-emerald-500 text-xs mt-2 font-semibold">
                      Configure a project to start &rarr;
                    </Link>
                  </div>
                ) : (
                  <table className="w-full text-left text-sm border-collapse">
                    <thead>
                      <tr className="border-b border-slate-800 text-slate-500">
                        <th className="pb-3 font-semibold">Project</th>
                        <th className="pb-3 font-semibold">Date</th>
                        <th className="pb-3 font-semibold">Files</th>
                        <th className="pb-3 font-semibold">Findings</th>
                        <th className="pb-3 font-semibold text-right">Status</th>
                      </tr>
                    </thead>
                    <tbody className="divide-y divide-slate-800/40">
                      {recentScans.map((scan) => (
                        <tr key={scan.id} className="text-slate-300">
                          <td className="py-4 font-semibold text-slate-200">{scan.targetPath}</td>
                          <td className="py-4 text-xs font-mono text-slate-500">
                            {new Date(scan.createdAt).toLocaleDateString()} {new Date(scan.createdAt).toLocaleTimeString()}
                          </td>
                          <td className="py-4 font-mono text-xs">{scan.totalFilesScanned}</td>
                          <td className="py-4">
                            <span className={`px-2 py-0.5 rounded text-xs font-bold font-mono ${
                              scan.totalFindings > 0 ? 'bg-rose-500/10 text-rose-400' : 'bg-emerald-500/10 text-emerald-400'
                            }`}>
                              {scan.totalFindings}
                            </span>
                          </td>
                          <td className="py-4 text-right">
                            <span className="text-xs font-bold font-mono text-emerald-400 bg-emerald-500/5 px-2 py-0.5 rounded border border-emerald-500/15">
                              {scan.status}
                            </span>
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                )}
              </div>
            </div>

            <div className="bg-slate-900 border border-slate-800 rounded-xl p-6 shadow-lg flex flex-col justify-between">
              <div>
                <h2 className="text-lg font-bold text-slate-100 mb-2">Security Posture</h2>
                <p className="text-xs text-slate-500 mb-6">Aggregated vulnerability analysis findings representation.</p>
                
                {totalFindings === 0 ? (
                  <div className="flex flex-col items-center justify-center py-12 text-slate-500">
                    <ShieldCheck className="h-16 w-16 text-emerald-500/20 mb-4" />
                    <p className="text-sm font-semibold text-emerald-400">Sandbox Clean</p>
                    <p className="text-xs text-center mt-1">No security injection alerts found in codebases.</p>
                  </div>
                ) : (
                  <div className="space-y-4">
                    <div className="flex justify-center py-4">
                      <svg width="160" height="160" viewBox="0 0 160 160">
                        <circle cx="80" cy="80" r="60" fill="transparent" stroke="#1e293b" strokeWidth="12" />
                        <circle cx="80" cy="80" r="60" fill="transparent" stroke="#ef4444" strokeWidth="12"
                                strokeDasharray="270 377" strokeDashoffset="0" strokeLinecap="round" transform="rotate(-90 80 80)" />
                      </svg>
                    </div>

                    <div className="space-y-2.5">
                      <div className="flex justify-between items-center text-xs">
                        <span className="flex items-center gap-2 text-slate-400">
                          <span className="h-2.5 w-2.5 rounded-full bg-rose-500"></span>
                          <span>Critical / High Severity</span>
                        </span>
                        <span className="font-bold text-slate-200 font-mono">{totalFindings}</span>
                      </div>
                      <div className="flex justify-between items-center text-xs">
                        <span className="flex items-center gap-2 text-slate-400">
                          <span className="h-2.5 w-2.5 rounded-full bg-amber-500"></span>
                          <span>Medium Severity</span>
                        </span>
                        <span className="font-bold text-slate-200 font-mono">0</span>
                      </div>
                    </div>
                  </div>
                )}
              </div>

              <div className="pt-6 border-t border-slate-800">
                <Link 
                  to="/projects" 
                  className="w-full flex items-center justify-center py-2.5 bg-slate-800 hover:bg-slate-700/80 border border-slate-700/50 rounded-lg text-sm text-slate-200 hover:text-slate-100 transition-all font-semibold"
                >
                  Manage Project Scanners
                </Link>
              </div>
            </div>
          </div>
        </main>
      </div>
    </div>
  );
};
