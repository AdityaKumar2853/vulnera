import React, { useEffect, useState } from 'react';
import { Sidebar } from '../components/Sidebar';
import { Header } from '../components/Header';
import api from '../services/api';
import { Clock, ExternalLink, ShieldCheck } from 'lucide-react';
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
  scanRuns: ScanRun[];
}

export const History: React.FC = () => {
  const [scans, setScans] = useState<ScanRun[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    const fetchHistory = async () => {
      try {
        const res = await api.get('/api/projects');
        const projects: Project[] = res.data;
        const allScans: ScanRun[] = [];

        projects.forEach(proj => {
          if (proj.scanRuns) {
            proj.scanRuns.forEach(run => {
              allScans.push({
                ...run,
                targetPath: proj.name,
                id: run.id,
                status: proj.id
              });
            });
          }
        });

        allScans.sort((a, b) => new Date(b.createdAt).getTime() - new Date(a.createdAt).getTime());
        setScans(allScans);
      } catch (err) {
        setError('Failed to load scan history logs.');
      } finally {
        setLoading(false);
      }
    };

    fetchHistory();
  }, []);

  if (loading) {
    return (
      <div className="flex h-screen bg-slate-950">
        <Sidebar />
        <div className="flex-1 flex flex-col">
          <Header title="Scan History" />
          <div className="flex-1 flex items-center justify-center text-emerald-500 font-mono">
            <div className="flex flex-col items-center gap-3">
              <div className="h-8 w-8 animate-spin rounded-full border-4 border-slate-800 border-t-emerald-500"></div>
              <span>Querying scan records database...</span>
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
        <Header title="Scan History" />

        <main className="p-8 space-y-8">
          <div className="flex items-center gap-3">
            <Clock className="h-6 w-6 text-emerald-500" />
            <div>
              <h2 className="text-xl font-bold text-slate-100">Audit Logs</h2>
              <p className="text-xs text-slate-500">Audit timeline of all static analysis sweeps executed under your workspace.</p>
            </div>
          </div>

          {error && (
            <div className="flex items-center gap-3 rounded-lg border border-rose-500/20 bg-rose-500/5 p-4 text-sm text-rose-400">
              <span>{error}</span>
            </div>
          )}

          <div className="bg-slate-900 border border-slate-800 rounded-xl p-6 shadow-lg">
            {scans.length === 0 ? (
              <div className="text-center py-12 text-slate-500">
                <ShieldCheck className="h-16 w-16 text-emerald-500/20 mx-auto mb-4" />
                <p className="font-semibold text-slate-400">No Audit Runs</p>
                <p className="text-xs">Configure a project codebase and run a scan to generate execution history.</p>
              </div>
            ) : (
              <table className="w-full text-left text-sm border-collapse">
                <thead>
                  <tr className="border-b border-slate-800 text-slate-500">
                    <th className="pb-3 font-semibold">Project</th>
                    <th className="pb-3 font-semibold">Date & Time</th>
                    <th className="pb-3 font-semibold">Scan ID</th>
                    <th className="pb-3 font-semibold">Files Scanned</th>
                    <th className="pb-3 font-semibold">Vulnerabilities</th>
                    <th className="pb-3 font-semibold text-right">Action</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-800/40">
                  {scans.map((scan) => (
                    <tr key={scan.id} className="text-slate-300">
                      <td className="py-4 font-semibold text-slate-200">{scan.targetPath}</td>
                      <td className="py-4 text-xs font-mono text-slate-500">
                        {new Date(scan.createdAt).toLocaleDateString()} {new Date(scan.createdAt).toLocaleTimeString()}
                      </td>
                      <td className="py-4 font-mono text-xs text-slate-500">{scan.id}</td>
                      <td className="py-4 font-mono text-xs">{scan.totalFilesScanned}</td>
                      <td className="py-4">
                        <span className={`px-2 py-0.5 rounded text-xs font-bold font-mono ${
                          scan.totalFindings > 0 ? 'bg-rose-500/10 text-rose-400' : 'bg-emerald-500/10 text-emerald-400'
                        }`}>
                          {scan.totalFindings}
                        </span>
                      </td>
                      <td className="py-4 text-right">
                        <Link
                          to={`/projects/${scan.status}`}
                          className="inline-flex items-center gap-1 text-emerald-400 hover:text-emerald-300 text-xs font-bold font-mono transition-colors"
                        >
                          <span>Inspect</span>
                          <ExternalLink className="h-3 w-3" />
                        </Link>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            )}
          </div>
        </main>
      </div>
    </div>
  );
};
