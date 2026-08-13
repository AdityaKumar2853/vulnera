import React, { useEffect, useState } from 'react';
import { useParams, Link } from 'react-router-dom';
import { Sidebar } from '../components/Sidebar';
import { Header } from '../components/Header';
import api from '../services/api';
import { VulnerabilityFlowGraph } from '../components/VulnerabilityFlowGraph';
import Editor from '@monaco-editor/react';
import type { Monaco } from '@monaco-editor/react';
import { 
  Play, 
  ArrowLeft, 
  Bug, 
  ShieldCheck, 
  AlertTriangle, 
  Clock, 
  Eye, 
  Code,
  Search,
  Download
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
  const [searchTerm, setSearchTerm] = useState('');

  interface AiExplanation {
    explanation: string;
    risk: string;
    remediation: string;
    secureExample: string;
    owaspReference: string;
    exploitationScenario: string;
    reproductionSteps: string;
  }

  // Inspector tabs: 'code' or 'flow' or 'ai'
  const [inspectorTab, setInspectorTab] = useState<'code' | 'flow' | 'ai'>('code');
  const [fileContent, setFileContent] = useState<string>('');
  const [fileLoading, setFileLoading] = useState(false);

  const [aiAdvice, setAiAdvice] = useState<AiExplanation | null>(null);
  const [aiLoading, setAiLoading] = useState(false);
  const [aiError, setAiError] = useState('');

  const [downloading, setDownloading] = useState<string | null>(null);

  const handleDownloadReport = async (format: string) => {
    if (!selectedScan) return;
    setDownloading(format);
    try {
      const res = await api.get(`/api/scans/${selectedScan.id}/report`, {
        params: { format },
        responseType: 'blob'
      });
      
      const blob = new Blob([res.data], { type: (res.headers['content-type'] as string) || undefined });
      const url = window.URL.createObjectURL(blob);
      const link = document.createElement('a');
      link.href = url;
      
      const contentDisposition = res.headers['content-disposition'] as string;
      let filename = `vulnera-report-${selectedScan.id}.${format.toLowerCase()}`;
      if (contentDisposition) {
        const filenameMatch = contentDisposition.match(/filename="(.+)"/);
        if (filenameMatch && filenameMatch.length > 1) {
          filename = filenameMatch[1];
        }
      }
      
      link.setAttribute('download', filename);
      document.body.appendChild(link);
      link.click();
      link.remove();
      window.URL.revokeObjectURL(url);
    } catch (err) {
      console.error('Failed to download report', err);
      setError('Failed to download security report.');
    } finally {
      setDownloading(null);
    }
  };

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

  // Fetch file content when selected finding changes
  useEffect(() => {
    const fetchFile = async () => {
      if (!selectedFinding) return;
      setFileLoading(true);
      try {
        const res = await api.get(`/api/projects/${id}/file-content`, {
          params: { filePath: selectedFinding.filePath }
        });
        setFileContent(res.data);
      } catch (err) {
        setFileContent('// Failed to read source file from server filesystem.');
      } finally {
        setFileLoading(false);
      }
    };
    fetchFile();
  }, [selectedFinding, id]);

  // Reset AI Advisor state when selected finding changes
  useEffect(() => {
    setAiAdvice(null);
    setAiError('');
  }, [selectedFinding]);

  // Fetch AI Advice when 'ai' tab is active and advice is empty
  useEffect(() => {
    const fetchAi = async () => {
      if (inspectorTab !== 'ai' || !selectedFinding || aiAdvice) return;
      setAiLoading(true);
      setAiError('');
      try {
        const res = await api.get(`/api/scans/findings/${selectedFinding.id}/ai-explanation`);
        setAiAdvice(res.data);
      } catch (err: any) {
        setAiError(err.response?.data?.message || 'Failed to fetch AI security recommendations.');
      } finally {
        setAiLoading(false);
      }
    };
    fetchAi();
  }, [inspectorTab, selectedFinding, aiAdvice]);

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

  const handleEditorBeforeMount = (monaco: Monaco) => {
    monaco.editor.defineTheme('dark-modern', {
      base: 'vs-dark',
      inherit: true,
      rules: [
        { token: 'comment', foreground: '6a9955', fontStyle: 'italic' },
        { token: 'keyword', foreground: '569cd6' },
        { token: 'string', foreground: 'ce9178' },
        { token: 'number', foreground: 'b5cea8' },
        { token: 'type', foreground: '4ec9b0' },
        { token: 'class', foreground: '4ec9b0' },
        { token: 'function', foreground: 'dcdcaa' },
        { token: 'variable', foreground: '9cdcfe' },
      ],
      colors: {
        'editor.background': '#1f1f1f',
        'editor.foreground': '#cccccc',
        'editor.lineHighlightBackground': '#2d2d2d',
        'editorLineNumber.foreground': '#858585',
        'editorLineNumber.activeForeground': '#c6c6c6',
        'editor.selectionBackground': '#264f78',
      }
    });
  };

  const handleEditorDidMount = (editor: any, monaco: Monaco) => {
    if (selectedFinding) {
      editor.revealLineInCenter(selectedFinding.startLine);
      
      // Add custom line highlights inside editor
      editor.deltaDecorations([], [
        {
          range: new monaco.Range(
            selectedFinding.startLine,
            1,
            selectedFinding.endLine,
            100
          ),
          options: {
            isWholeLine: true,
            className: 'bg-rose-500/20 border-l-4 border-rose-500',
          }
        }
      ]);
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
  const filteredFindings = findings
    .filter(f => severityFilter === 'ALL' || f.severity === severityFilter)
    .filter(f => f.message.toLowerCase().includes(searchTerm.toLowerCase()) || f.ruleId.toLowerCase().includes(searchTerm.toLowerCase()));

  return (
    <div className="flex h-screen bg-slate-950 overflow-hidden font-sans">
      <Sidebar />
      <div className="flex-1 flex flex-col overflow-y-auto">
        <Header title={project?.name || 'Project Details'} />

        <main className="p-8 space-y-8">
          <div className="flex items-center justify-between">
            <Link to="/projects" className="flex items-center gap-2 text-xs font-semibold text-slate-500 hover:text-slate-300 transition-colors font-mono">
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
            {/* Scan History sidebar */}
            <div className="bg-slate-900 border border-slate-800 rounded-xl p-5 shadow-lg space-y-4">
              <h3 className="text-xs font-bold text-slate-400 uppercase tracking-wider flex items-center gap-2 font-mono">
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

            {/* Main content grid */}
            <div className="lg:col-span-3 space-y-6">
              {selectedScan ? (
                <div className="space-y-6">
                  {/* Filters Header toolbar */}
                  <div className="bg-slate-900 border border-slate-800 rounded-xl p-5 flex flex-col md:flex-row md:items-center justify-between gap-4 shadow-lg">
                    <div>
                      <h3 className="text-md font-bold text-slate-100 font-mono">Scan Result Findings</h3>
                      <p className="text-xs text-slate-500 font-mono mt-1">ID: {selectedScan.id}</p>
                    </div>

                    <div className="flex flex-wrap items-center gap-3">
                      <div className="relative">
                        <Search className="h-4 w-4 text-slate-500 absolute left-3 top-2.5" />
                        <input
                          type="text"
                          placeholder="Search findings..."
                          value={searchTerm}
                          onChange={(e) => setSearchTerm(e.target.value)}
                          className="bg-slate-950 border border-slate-800 rounded-lg pl-9 pr-4 py-1.5 text-xs text-slate-200 focus:border-emerald-500 focus:outline-none placeholder-slate-600 font-semibold"
                        />
                      </div>

                      <select
                        value={severityFilter}
                        onChange={(e) => setSeverityFilter(e.target.value)}
                        className="bg-slate-950 border border-slate-800 rounded-lg px-2.5 py-1.5 text-xs text-slate-300 focus:border-emerald-500 focus:outline-none font-semibold"
                      >
                        <option value="ALL">All Severities</option>
                        <option value="CRITICAL">Critical</option>
                        <option value="HIGH">High</option>
                        <option value="MEDIUM">Medium</option>
                        <option value="LOW">Low</option>
                      </select>

                      <div className="flex items-center gap-1.5 border border-slate-800 bg-slate-950 rounded-lg px-2 py-1.5 text-xs text-slate-300 font-semibold">
                        <Download className="h-3.5 w-3.5 text-emerald-400" />
                        <span className="text-[10px] text-slate-500 uppercase tracking-wider mr-1">
                          {downloading ? 'Preparing...' : 'Report:'}
                        </span>
                        <button
                          disabled={downloading !== null}
                          onClick={() => handleDownloadReport('PDF')}
                          className="hover:text-emerald-400 cursor-pointer disabled:text-slate-600 transition-colors px-1"
                        >
                          PDF
                        </button>
                        <span className="text-slate-700">|</span>
                        <button
                          disabled={downloading !== null}
                          onClick={() => handleDownloadReport('HTML')}
                          className="hover:text-emerald-400 cursor-pointer disabled:text-slate-600 transition-colors px-1"
                        >
                          HTML
                        </button>
                        <span className="text-slate-700">|</span>
                        <button
                          disabled={downloading !== null}
                          onClick={() => handleDownloadReport('CSV')}
                          className="hover:text-emerald-400 cursor-pointer disabled:text-slate-600 transition-colors px-1"
                        >
                          CSV
                        </button>
                        <span className="text-slate-700">|</span>
                        <button
                          disabled={downloading !== null}
                          onClick={() => handleDownloadReport('JSON')}
                          className="hover:text-emerald-400 cursor-pointer disabled:text-slate-600 transition-colors px-1"
                        >
                          JSON
                        </button>
                      </div>
                    </div>
                  </div>

                  <div className="grid grid-cols-1 md:grid-cols-2 gap-6 items-start">
                    {/* Findings list */}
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
                            onClick={() => {
                              setSelectedFinding(finding);
                              setInspectorTab('code');
                            }}
                            className={`w-full text-left p-4 rounded-xl border transition-all cursor-pointer ${
                              selectedFinding?.id === finding.id
                                ? 'border-emerald-500 bg-emerald-500/5 shadow-md shadow-emerald-500/5'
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
                    {/* Details and Visual panel */}
                    <div className="space-y-6">
                      {selectedFinding ? (
                        <>
                           {/* Tabs selector */}
                           <div className="border-b border-slate-800 flex gap-6 px-1 mb-2">
                             <button
                               onClick={() => setInspectorTab('code')}
                               className={`pb-3 text-xs font-bold transition-all cursor-pointer border-b-2 -mb-[1px] ${
                                 inspectorTab === 'code'
                                   ? 'border-emerald-500 text-slate-100'
                                   : 'border-transparent text-slate-500 hover:text-slate-300'
                               }`}
                             >
                               <span>Code Viewer</span>
                             </button>
                             <button
                               onClick={() => setInspectorTab('flow')}
                               className={`pb-3 text-xs font-bold transition-all cursor-pointer border-b-2 -mb-[1px] ${
                                 inspectorTab === 'flow'
                                   ? 'border-emerald-500 text-slate-100'
                                   : 'border-transparent text-slate-500 hover:text-slate-300'
                               }`}
                             >
                               <span>Flow Graph</span>
                             </button>
                             <button
                               onClick={() => setInspectorTab('ai')}
                               className={`pb-3 text-xs font-bold transition-all cursor-pointer border-b-2 -mb-[1px] ${
                                 inspectorTab === 'ai'
                                   ? 'border-emerald-500 text-slate-100'
                                   : 'border-transparent text-slate-500 hover:text-slate-300'
                               }`}
                             >
                               <span>AI Advisor</span>
                             </button>
                           </div>

                           {/* Tab Content 1: Code Viewer */}
                           {inspectorTab === 'code' && (
                             <div className="bg-slate-900 border border-slate-800 rounded-xl p-6 space-y-4">
                               <h3 className="text-sm font-bold text-slate-100 flex items-center gap-2">
                                 <Code className="h-4 w-4 text-emerald-400" />
                                 <span>Source Inspector</span>
                               </h3>

                               <div className="h-96 w-full border border-slate-800 rounded-lg overflow-hidden relative">
                                 {fileLoading ? (
                                   <div className="absolute inset-0 flex items-center justify-center bg-slate-950 text-slate-500 text-xs font-mono">
                                     Loading file content...
                                   </div>
                                 ) : (
                                   <Editor
                                     key={selectedFinding.id} // Forces re-mount to trigger auto-scroll
                                     height="100%"
                                     defaultLanguage="java"
                                     theme="dark-modern"
                                     value={fileContent}
                                     beforeMount={handleEditorBeforeMount}
                                     onMount={handleEditorDidMount}
                                     options={{
                                       readOnly: true,
                                       minimap: { enabled: false },
                                       lineNumbers: 'on',
                                       scrollBeyondLastLine: false,
                                       fontSize: 15,
                                       lineHeight: 24,
                                       fontFamily: "'Geist Mono', Consolas, monospace",
                                       fontLigatures: true,
                                       stickyScroll: { enabled: true },
                                       bracketPairColorization: { enabled: true },
                                       guides: { indentation: true },
                                       smoothScrolling: true,
                                     }}
                                   />
                                 )}
                               </div>
                             </div>
                           )}

                           {/* Tab Content 2: React Flow Graph */}
                           {inspectorTab === 'flow' && (
                             <VulnerabilityFlowGraph
                               ruleId={selectedFinding.ruleId}
                               message={selectedFinding.message}
                               filePath={selectedFinding.filePath}
                               line={selectedFinding.startLine}
                             />
                           )}

                           {/* Tab Content 3: AI Advisor */}
                           {inspectorTab === 'ai' && (
                             <div className="bg-slate-900 border border-slate-800 rounded-xl p-6 space-y-6">
                               <div className="flex items-center justify-between border-b border-slate-800 pb-3">
                                 <h3 className="text-sm font-bold text-slate-100 flex items-center gap-2">
                                   <ShieldCheck className="h-4 w-4 text-emerald-400" />
                                   <span>AI Security Advisor</span>
                                 </h3>
                                 <span className="text-[10px] font-mono text-emerald-400 bg-slate-950 px-2 py-0.5 rounded border border-slate-800 uppercase">
                                   Pluggable LLM
                                 </span>
                               </div>

                               {aiLoading && (
                                 <div className="py-12 flex flex-col items-center justify-center text-slate-500 font-mono text-xs gap-3">
                                   <div className="h-6 w-6 animate-spin rounded-full border-2 border-slate-800 border-t-emerald-500"></div>
                                   <span>Consulting secure coding guidelines...</span>
                                 </div>
                               )}

                               {aiError && (
                                 <div className="flex items-center gap-3 rounded-lg border border-rose-500/20 bg-rose-500/5 p-4 text-xs text-rose-400 font-mono">
                                   <AlertTriangle className="h-5 w-5 shrink-0" />
                                   <span>{aiError}</span>
                                 </div>
                               )}

                               {!aiLoading && !aiError && aiAdvice && (
                                 <div className="space-y-6">
                                   <div className="space-y-1.5 text-xs">
                                     <p className="text-slate-500 font-semibold uppercase font-mono tracking-wider text-[10px]">Vulnerability Analysis</p>
                                     <p className="text-slate-300 leading-relaxed bg-slate-950 p-3.5 rounded border border-slate-800">
                                       {aiAdvice.explanation}
                                     </p>
                                   </div>

                                   <div className="space-y-1.5 text-xs">
                                     <p className="text-slate-500 font-semibold uppercase font-mono tracking-wider text-[10px]">Risk Assessment</p>
                                     <p className="text-rose-400 bg-rose-500/5 p-3 rounded border border-rose-500/10 font-medium">
                                       {aiAdvice.risk}
                                     </p>
                                   </div>

                                   <div className="space-y-1.5 text-xs">
                                     <p className="text-slate-500 font-semibold uppercase font-mono tracking-wider text-[10px]">Theoretical Exploit Scenario</p>
                                     <p className="text-amber-400 bg-amber-500/5 p-3.5 rounded border border-amber-500/10 leading-relaxed font-sans">
                                       {aiAdvice.exploitationScenario}
                                     </p>
                                   </div>

                                   <div className="space-y-1.5 text-xs">
                                     <p className="text-slate-500 font-semibold uppercase font-mono tracking-wider text-[10px]">Remediation Strategy</p>
                                     <p className="text-slate-300 leading-relaxed bg-slate-950 p-3.5 rounded border border-slate-800">
                                       {aiAdvice.remediation}
                                     </p>
                                   </div>

                                   <div className="space-y-1.5 text-xs">
                                     <p className="text-slate-500 font-semibold uppercase font-mono tracking-wider text-[10px]">Local Sandbox Reproduction</p>
                                     <p className="text-slate-300 leading-relaxed bg-slate-950 p-3.5 rounded border border-slate-800 font-mono whitespace-pre-line">
                                       {aiAdvice.reproductionSteps}
                                     </p>
                                   </div>

                                   <div className="space-y-2 text-xs">
                                     <p className="text-slate-500 font-semibold uppercase font-mono tracking-wider text-[10px]">Secure Code Pattern</p>
                                     <div className="h-64 w-full border border-slate-800 rounded-lg overflow-hidden relative">
                                       <Editor
                                         height="100%"
                                         defaultLanguage="java"
                                         theme="dark-modern"
                                         value={aiAdvice.secureExample}
                                         options={{
                                           readOnly: true,
                                           minimap: { enabled: false },
                                           lineNumbers: 'on',
                                           scrollBeyondLastLine: false,
                                           fontSize: 14,
                                           lineHeight: 22,
                                           fontFamily: "'Geist Mono', Consolas, monospace",
                                           fontLigatures: true,
                                           stickyScroll: { enabled: false },
                                           bracketPairColorization: { enabled: true },
                                           guides: { indentation: true },
                                           smoothScrolling: true,
                                         }}
                                       />
                                     </div>
                                   </div>

                                   <div className="space-y-1.5 text-xs">
                                     <p className="text-slate-500 font-semibold uppercase font-mono tracking-wider text-[10px]">Reference Specifications</p>
                                     <p className="text-slate-400 bg-slate-950 p-3 rounded border border-slate-800 font-mono text-[10px]">
                                       {aiAdvice.owaspReference}
                                     </p>
                                   </div>
                                 </div>
                               )}
                             </div>
                           )}

                          {/* Vulnerability Meta Info */}
                          <div className="bg-slate-900 border border-slate-800 rounded-xl p-6 shadow-lg space-y-5">
                            <div>
                              <div className="flex justify-between items-center mb-1">
                                <span className="text-xs font-mono font-bold text-slate-400">{selectedFinding.ruleId}</span>
                                <span className="text-xs font-bold text-slate-500 font-mono">CWE-89 / CWE-78 / CWE-22</span>
                              </div>
                              <h3 className="text-sm font-bold text-slate-100">{selectedFinding.message}</h3>
                            </div>

                            <div className="space-y-1.5 text-xs">
                              <p className="text-slate-500 font-semibold flex items-center gap-1.5">
                                <Eye className="h-4 w-4" />
                                <span>Vulnerability Details:</span>
                              </p>
                              <p className="text-slate-300 leading-relaxed bg-slate-950 p-3.5 rounded border border-slate-800">
                                {selectedFinding.explanation || 'Constructing dynamic parameters via concatenation allows user parameters to manipulate command statements, leading to potential Injection exploits.'}
                              </p>
                            </div>
                          </div>
                        </>
                      ) : (
                        <div className="bg-slate-900 border border-slate-800 rounded-xl p-12 text-center text-slate-500 min-h-[300px] flex flex-col items-center justify-center">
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
