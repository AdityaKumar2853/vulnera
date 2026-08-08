import React, { useEffect, useState } from 'react';
import { useParams, Link } from 'react-router-dom';
import { Sidebar } from '../components/Sidebar';
import { Header } from '../components/Header';
import api from '../services/api';
import { 
  Play, 
  ArrowLeft, 
  Bug, 
  ShieldCheck, 
  AlertTriangle, 
  Clock, 
  Eye, 
  Code 
} from 'lucide-react';

interface Finding {
  id: string;
  ruleId: string;
  filePath: string;
  startLine: number;
  endLine: number;
  message: string;
  severity: string;
  explanation: string;
}

interface ScanRun {
  id: string;
  targetPath: string;
  status: string;
  totalFilesScanned: number;
  totalFindings: number;
  createdAt: string;
  findings?: Finding[];
}

interface Project {
  id: string;
  name: string;
  type: string;
  sourcePath: string | null;
  gitUrl: string | null;
  scanRuns: ScanRun[];
}

export const ProjectDetails: React.FC = () => {
  const { id } = useParams<{ id: string }>();
  const [project, setProject] = useState<Project | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');
  
  const [scanning, setScanning] = useState(false);

  const [selectedScan, setSelectedScan] = useState<ScanRun | null>(null);
  const [selectedFinding, setSelectedFinding] = useState<Finding | null>(null);
  const [severityFilter, setSeverityFilter] = useState<string>('ALL');

  const fetchProjectDetails = async (selectLatestScan = false) => {
    try {
      const res = await api.get(`/api/projects/${id}`);
      setProject(res.data);
      if (res.data.scanRuns && res.data.scanRuns.length > 0) {
        if (selectLatestScan || !selectedScan) {
          const sorted = [...res.data.scanRuns].sort((a, b) => new Date(b.createdAt).getTime() - new Date(a.createdAt).getTime());
          const scanDetailRes = await api.get(`/api/scans/${sorted[0].id}`);
          setSelectedScan(scanDetailRes.data);
        } else {
          const currentScan = res.data.scanRuns.find((s: ScanRun) => s.id === selectedScan.id);
          if (currentScan) {
            const scanDetailRes = await api.get(`/api/scans/${currentScan.id}`);
            setSelectedScan(scanDetailRes.data);
          }
        }
      }
    } catch (err) {
      setError('Failed to load project details.');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchProjectDetails();
  }, [id]);

  const handleSelectScan = async (scanId: string) => {
    setLoading(true);
    try {
      const res = await api.get(`/api/scans/${scanId}`);
      setSelectedScan(res.data);
      setSelectedFinding(null);
    } catch (err) {
      setError('Failed to load scan findings.');
    } finally {
      setLoading(false);
    }
  };

  const handleTriggerScan = async () => {
    setScanning(true);
    setError('');
    setSuccess('');
    try {
      await api.post(`/api/projects/${id}/scans`);
      setSuccess('Scan executed successfully!');
      await fetchProjectDetails(true);
    } catch (err: any) {
      setError(err.response?.data?.message || 'Scan trigger failed.');
    } finally {
      setScanning(false);
    }
  };

  if (loading && !project) {
    return (
      <div className="flex h-screen bg-slate-950">
        <Sidebar />
        <div className="flex-1 flex flex-col">
          <Header title="Project Details" />
          <div className="flex-1 flex items-center justify-center text-emerald-500 font-mono">
            <div className="flex flex-col items-center gap-3">
              <div className="h-8 w-8 animate-spin rounded-full border-4 border-slate-800 border-t-emerald-500"></div>
              <span>Querying database AST parser...</span>
            </div>
          </div>
        </div>
      </div>
    );
  }

  const findings = selectedScan?.findings || [];
  const filteredFindings = findings.filter(f => {
    if (severityFilter === 'ALL') return true;
    return f.severity === severityFilter;
  });

  return (
    <div className="flex h-screen bg-slate-950 overflow-hidden">
      <Sidebar />
      <div className="flex-1 flex flex-col overflow-y-auto">
        <Header title={project?.name || 'Project Details'} />

        <main className="p-8 space-y-8">
          <div className="flex items-center justify-between">
            <Link to="/projects" className="flex items-center gap-2 text-xs font-semibold text-slate-500 hover:text-slate-300 transition-colors">
              <ArrowLeft className="h-4 w-4" />
              <span>Back to Projects</span>
            </Link>

            <button
              onClick={handleTriggerScan}
              disabled={scanning || !project?.sourcePath}
              className="flex items-center gap-2 bg-emerald-500 hover:bg-emerald-600 disabled:bg-slate-800 disabled:text-slate-600 px-4 py-2.5 rounded-lg text-sm font-bold text-slate-950 shadow-md shadow-emerald-500/10 cursor-pointer transition-all"
            >
              {scanning ? (
                <>
                  <div className="h-4 w-4 animate-spin rounded-full border-2 border-slate-950 border-t-transparent"></div>
                  <span>Running SAST Analyzer...</span>
                </>
              ) : (
                <>
                  <Play className="h-4 w-4 fill-slate-950" />
                  <span>Launch Scan</span>
                </>
              )}
            </button>
          </div>

          {error && (
            <div className="flex items-center gap-3 rounded-lg border border-rose-500/20 bg-rose-500/5 p-4 text-sm text-rose-400">
              <AlertTriangle className="h-5 w-5 shrink-0" />
              <span>{error}</span>
            </div>
          )}

          {success && (
            <div className="flex items-center gap-3 rounded-lg border border-emerald-500/20 bg-emerald-500/5 p-4 text-sm text-emerald-400">
              <ShieldCheck className="h-5 w-5 shrink-0" />
              <span>{success}</span>
            </div>
          )}

          <div className="grid grid-cols-1 lg:grid-cols-4 gap-8">
            <div className="bg-slate-900 border border-slate-800 rounded-xl p-5 shadow-lg space-y-4">
              <h3 className="text-sm font-bold text-slate-300 uppercase tracking-wider flex items-center gap-2">
                <Clock className="h-4 w-4 text-emerald-400" />
                <span>Scan History</span>
              </h3>
              
              {!project?.scanRuns || project.scanRuns.length === 0 ? (
                <p className="text-xs text-slate-500 italic">No scans run yet.</p>
              ) : (
                <div className="space-y-2 max-h-[400px] overflow-y-auto pr-1">
                  {[...project.scanRuns]
                    .sort((a, b) => new Date(b.createdAt).getTime() - new Date(a.createdAt).getTime())
                    .map((scan) => (
                      <button
                        key={scan.id}
                        onClick={() => handleSelectScan(scan.id)}
                        className={`w-full text-left p-3 rounded-lg border text-xs transition-all cursor-pointer ${
                          selectedScan?.id === scan.id
                            ? 'border-emerald-500/30 bg-emerald-500/5 text-emerald-400'
                            : 'border-slate-800 hover:border-slate-700 bg-slate-950 text-slate-400 hover:text-slate-200'
                        }`}
                      >
                        <div className="flex justify-between items-center mb-1">
                          <span className="font-bold font-mono">
                            {new Date(scan.createdAt).toLocaleDateString()}
                          </span>
                          <span className={`px-1.5 py-0.5 rounded text-[10px] font-bold font-mono ${
                            scan.totalFindings > 0 ? 'bg-rose-500/10 text-rose-400' : 'bg-emerald-500/10 text-emerald-400'
                          }`}>
                            {scan.totalFindings}
                          </span>
                        </div>
                        <p className="text-[10px] text-slate-500 font-mono">Files: {scan.totalFilesScanned}</p>
                      </button>
                    ))}
                </div>
              )}
            </div>

            <div className="lg:col-span-3 space-y-6">
              {selectedScan ? (
                <div className="space-y-6">
                  <div className="bg-slate-900 border border-slate-800 rounded-xl p-5 flex flex-col md:flex-row md:items-center justify-between gap-4 shadow-lg">
                    <div>
                      <h3 className="text-md font-bold text-slate-100 font-mono">Scan Result Detail</h3>
                      <p className="text-xs text-slate-500 font-mono mt-1">ID: {selectedScan.id}</p>
                    </div>

                    <div className="flex items-center gap-2">
                      <span className="text-xs text-slate-400 font-semibold">Severity:</span>
                      <select
                        value={severityFilter}
                        onChange={(e) => setSeverityFilter(e.target.value)}
                        className="bg-slate-950 border border-slate-800 rounded px-2.5 py-1 text-xs text-slate-300 focus:border-emerald-500 focus:outline-none font-semibold"
                      >
                        <option value="ALL">All Severities</option>
                        <option value="CRITICAL">Critical</option>
                        <option value="HIGH">High</option>
                        <option value="MEDIUM">Medium</option>
                        <option value="LOW">Low</option>
                      </select>
                    </div>
                  </div>

                  <div className="grid grid-cols-1 md:grid-cols-2 gap-6 items-start">
                    <div className="space-y-3 max-h-[600px] overflow-y-auto pr-1">
                      {filteredFindings.length === 0 ? (
                        <div className="bg-slate-900/40 border border-dashed border-slate-800 rounded-xl p-8 text-center text-slate-500">
                          <ShieldCheck className="h-12 w-12 text-emerald-500/20 mx-auto mb-3" />
                          <p className="text-sm font-semibold text-emerald-400">Zero Findings</p>
                          <p className="text-xs">No vulnerabilities matched this filter criteria.</p>
                        </div>
                      ) : (
                        filteredFindings.map((finding) => (
                          <button
                            key={finding.id}
                            onClick={() => setSelectedFinding(finding)}
                            className={`w-full text-left p-4 rounded-xl border transition-all cursor-pointer ${
                              selectedFinding?.id === finding.id
                                ? 'border-emerald-500 bg-emerald-500/5'
                                : 'border-slate-800 hover:border-slate-700 bg-slate-900'
                            }`}
                          >
                            <div className="flex justify-between items-center mb-2">
                              <span className="text-xs font-mono font-bold text-slate-500">{finding.ruleId}</span>
                              <span className={`px-2 py-0.5 rounded text-[10px] font-bold font-mono ${
                                finding.severity === 'CRITICAL' ? 'bg-rose-600/10 text-rose-500' :
                                finding.severity === 'HIGH' ? 'bg-rose-500/10 text-rose-400' :
                                finding.severity === 'MEDIUM' ? 'bg-amber-500/10 text-amber-400' : 'bg-blue-500/10 text-blue-400'
                              }`}>
                                {finding.severity}
                              </span>
                            </div>
                            <h4 className="text-sm font-bold text-slate-200 mb-2">{finding.message}</h4>
                            <p className="text-[10px] font-mono text-slate-500 truncate" title={finding.filePath}>
                              {finding.filePath.split('/').pop()}:{finding.startLine}
                            </p>
                          </button>
                        ))
                      )}
                    </div>

                    <div className="bg-slate-900 border border-slate-800 rounded-xl p-6 shadow-lg min-h-[300px]">
                      {selectedFinding ? (
                        <div className="space-y-6">
                          <div>
                            <div className="flex justify-between items-center mb-2">
                              <span className="text-xs font-mono font-bold text-slate-400">{selectedFinding.ruleId}</span>
                              <span className={`px-2 py-0.5 rounded text-xs font-bold font-mono ${
                                selectedFinding.severity === 'CRITICAL' ? 'bg-rose-600/10 text-rose-500' :
                                selectedFinding.severity === 'HIGH' ? 'bg-rose-500/10 text-rose-400' :
                                selectedFinding.severity === 'MEDIUM' ? 'bg-amber-500/10 text-amber-400' : 'bg-blue-500/10 text-blue-400'
                              }`}>
                                {selectedFinding.severity}
                              </span>
                            </div>
                            <h3 className="text-md font-bold text-slate-100">{selectedFinding.message}</h3>
                          </div>

                          <div className="space-y-1 text-xs">
                            <p className="text-slate-500 font-semibold">Location:</p>
                            <p className="font-mono text-slate-300 break-all bg-slate-950 p-2.5 rounded border border-slate-800">
                              {selectedFinding.filePath} : Line {selectedFinding.startLine}
                            </p>
                          </div>

                          <div className="space-y-1.5 text-xs">
                            <p className="text-slate-500 font-semibold flex items-center gap-1.5">
                              <Eye className="h-4 w-4" />
                              <span>Vulnerability Details:</span>
                            </p>
                            <p className="text-slate-300 leading-relaxed bg-slate-950 p-3.5 rounded border border-slate-800">
                              {selectedFinding.explanation || 'No detailed vulnerability description was generated.'}
                            </p>
                          </div>

                          <div className="space-y-1.5 text-xs">
                            <p className="text-slate-500 font-semibold flex items-center gap-1.5">
                              <Code className="h-4 w-4" />
                              <span>Remediation Advice:</span>
                            </p>
                            <p className="text-slate-300 leading-relaxed bg-slate-950 p-3.5 rounded border border-slate-800 font-mono text-[10px]">
                              For secure resolution, parameterize inputs or restrict file paths within bounds. Do not use dynamic variable concatenation.
                            </p>
                          </div>
                        </div>
                      ) : (
                        <div className="h-full flex flex-col items-center justify-center text-slate-500 py-12">
                          <Bug className="h-12 w-12 text-slate-800 mb-3" />
                          <p className="text-sm">Select a finding to inspect its AST taint logs and code remedies.</p>
                        </div>
                      )}
                    </div>
                  </div>
                </div>
              ) : (
                <div className="bg-slate-900 border border-slate-800 rounded-xl p-12 text-center text-slate-500">
                  <ShieldCheck className="h-16 w-16 text-emerald-500/20 mx-auto mb-4" />
                  <p className="font-semibold text-slate-400">No Scan Data Selected</p>
                  <p className="text-xs mt-1">Select a past run from the timeline history or click 'Launch Scan' to trigger a new AST analysis.</p>
                </div>
              )}
            </div>
          </div>
        </main>
      </div>
    </div>
  );
};
