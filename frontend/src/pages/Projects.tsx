import React, { useEffect, useState } from 'react';
import { Sidebar } from '../components/Sidebar';
import { Header } from '../components/Header';
import api from '../services/api';
import { 
  FolderPlus, 
  Trash2, 
  Settings, 
  FolderOpen, 
  GitBranch, 
  FileArchive, 
  ShieldCheck, 
  AlertTriangle 
} from 'lucide-react';
import { Link } from 'react-router-dom';

interface Project {
  id: string;
  name: string;
  type: string;
  sourcePath: string | null;
  gitUrl: string | null;
  createdAt: string;
}

export const Projects: React.FC = () => {
  const [projects, setProjects] = useState<Project[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');

  const [newProjectName, setNewProjectName] = useState('');
  const [showCreateModal, setShowCreateModal] = useState(false);

  const [activeProject, setActiveProject] = useState<Project | null>(null);
  const [sourceType, setSourceType] = useState<'local' | 'git' | 'zip' | null>(null);
  
  const [localPath, setLocalPath] = useState('');
  const [gitUrl, setGitUrl] = useState('');
  const [zipFile, setZipFile] = useState<File | null>(null);
  const [actionLoading, setActionLoading] = useState(false);

  const fetchProjects = async () => {
    try {
      const res = await api.get('/api/projects');
      setProjects(res.data);
    } catch (err) {
      setError('Failed to load projects list.');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchProjects();
  }, []);

  const handleCreateProject = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!newProjectName) return;

    setActionLoading(true);
    setError('');
    setSuccess('');

    try {
      await api.post('/api/projects', { name: newProjectName });
      setSuccess('Project initialized successfully!');
      setNewProjectName('');
      setShowCreateModal(false);
      fetchProjects();
    } catch (err: any) {
      setError(err.response?.data?.message || 'Failed to create project.');
    } finally {
      setActionLoading(false);
    }
  };

  const handleDeleteProject = async (id: string) => {
    if (!confirm('Are you sure you want to delete this project? This will permanently wipe all local files and scan history.')) return;

    setActionLoading(true);
    setError('');
    setSuccess('');

    try {
      await api.delete(`/api/projects/${id}`);
      setSuccess('Project removed successfully.');
      fetchProjects();
    } catch (err: any) {
      setError(err.response?.data?.message || 'Failed to delete project.');
    } finally {
      setActionLoading(false);
    }
  };

  const handleConfigureSource = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!activeProject || !sourceType) return;

    setActionLoading(true);
    setError('');
    setSuccess('');

    try {
      let url = `/api/projects/${activeProject.id}`;
      if (sourceType === 'local') {
        await api.post(`${url}/register-local`, { sourcePath: localPath });
      } else if (sourceType === 'git') {
        await api.post(`${url}/clone`, { gitUrl });
      } else if (sourceType === 'zip') {
        if (!zipFile) {
          setError('Please select a ZIP file to upload.');
          setActionLoading(false);
          return;
        }
        const formData = new FormData();
        formData.append('file', zipFile);
        await api.post(`${url}/upload-zip`, formData, {
          headers: { 'Content-Type': 'multipart/form-data' },
        });
      }

      setSuccess('Project source configured successfully!');
      setActiveProject(null);
      setSourceType(null);
      setLocalPath('');
      setGitUrl('');
      setZipFile(null);
      fetchProjects();
    } catch (err: any) {
      setError(err.response?.data?.message || 'Failed to configure project source.');
    } finally {
      setActionLoading(false);
    }
  };

  if (loading) {
    return (
      <div className="flex h-screen bg-slate-950">
        <Sidebar />
        <div className="flex-1 flex flex-col">
          <Header title="Projects" />
          <div className="flex-1 flex items-center justify-center text-emerald-500 font-mono">
            <div className="flex flex-col items-center gap-3">
              <div className="h-8 w-8 animate-spin rounded-full border-4 border-slate-800 border-t-emerald-500"></div>
              <span>Loading scanner directories...</span>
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
        <Header title="Projects" />

        <main className="p-8 space-y-8">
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

          <div className="flex justify-between items-center">
            <div>
              <h2 className="text-xl font-bold text-slate-100">Scanning Codebases</h2>
              <p className="text-xs text-slate-500">Create target projects and associate local paths, Git repos, or ZIP uploads.</p>
            </div>
            <button
              onClick={() => setShowCreateModal(true)}
              className="flex items-center gap-2 bg-emerald-500 hover:bg-emerald-600 px-4 py-2.5 rounded-lg text-sm font-bold text-slate-950 shadow-md shadow-emerald-500/10 cursor-pointer"
            >
              <FolderPlus className="h-4.5 w-4.5" />
              <span>New Project</span>
            </button>
          </div>

          {projects.length === 0 ? (
            <div className="flex flex-col items-center justify-center border border-dashed border-slate-800 rounded-xl p-12 text-slate-500 bg-slate-900/10">
              <FolderOpen className="h-16 w-16 text-slate-800 mb-4" />
              <p className="font-semibold text-slate-400">No Projects Configured</p>
              <p className="text-xs mt-1 text-center max-w-sm">Create a new project container and bind the code repository you wish to inspect.</p>
            </div>
          ) : (
            <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-6">
              {projects.map((project) => (
                <div key={project.id} className="bg-slate-900 border border-slate-800 hover:border-slate-700/80 rounded-xl p-6 flex flex-col justify-between shadow-md transition-all duration-150 relative group">
                  <div>
                    <div className="flex justify-between items-start mb-4">
                      <span className={`px-2 py-0.5 rounded text-xs font-bold uppercase tracking-wider font-mono ${
                        project.type === 'PENDING' ? 'bg-amber-500/10 text-amber-400' :
                        project.type === 'GIT_REPO' ? 'bg-violet-500/10 text-violet-400' :
                        project.type === 'ZIP_UPLOAD' ? 'bg-blue-500/10 text-blue-400' : 'bg-emerald-500/10 text-emerald-400'
                      }`}>
                        {project.type.replace('_', ' ')}
                      </span>
                      <button
                        onClick={() => handleDeleteProject(project.id)}
                        disabled={actionLoading}
                        className="text-slate-600 hover:text-rose-400 transition-colors p-1 rounded hover:bg-slate-800"
                        title="Delete Project"
                      >
                        <Trash2 className="h-4.5 w-4.5" />
                      </button>
                    </div>

                    <h3 className="text-lg font-bold text-slate-100 mb-2 truncate">{project.name}</h3>
                    
                    <div className="space-y-1.5 mb-6 text-xs">
                      {project.sourcePath ? (
                        <p className="text-slate-400 truncate" title={project.sourcePath}>
                          <span className="font-semibold text-slate-500">Root:</span> {project.sourcePath}
                        </p>
                      ) : (
                        <p className="text-amber-400 italic">No source directory bound yet</p>
                      )}
                      {project.gitUrl && (
                        <p className="text-slate-400 truncate" title={project.gitUrl}>
                          <span className="font-semibold text-slate-500">Git:</span> {project.gitUrl}
                        </p>
                      )}
                    </div>
                  </div>

                  <div className="flex gap-2">
                    <button
                      onClick={() => {
                        setActiveProject(project);
                        setSourceType(null);
                      }}
                      className="flex-1 flex items-center justify-center gap-1.5 py-2 bg-slate-800 hover:bg-slate-700/80 border border-slate-700/60 rounded-lg text-xs font-semibold text-slate-200 hover:text-slate-100 transition-colors cursor-pointer"
                    >
                      <Settings className="h-3.5 w-3.5" />
                      <span>Configure Source</span>
                    </button>
                    
                    <Link
                      to={`/projects/${project.id}`}
                      className="flex-1 flex items-center justify-center gap-1.5 py-2 bg-emerald-500/10 hover:bg-emerald-500/20 border border-emerald-500/20 hover:border-emerald-500/35 rounded-lg text-xs font-bold text-emerald-400 hover:text-emerald-300 transition-colors text-center"
                    >
                      <span>Analyze AST</span>
                    </Link>
                  </div>
                </div>
              ))}
            </div>
          )}

          {showCreateModal && (
            <div className="fixed inset-0 bg-slate-950/80 backdrop-blur-sm z-50 flex items-center justify-center p-4">
              <div className="bg-slate-900 border border-slate-800 rounded-xl p-6 w-full max-w-md shadow-2xl relative">
                <h3 className="text-lg font-bold text-slate-100 mb-2">Initialize New Project</h3>
                <p className="text-xs text-slate-500 mb-6">Give your project container a name. You can configure the directory sources afterwards.</p>

                <form onSubmit={handleCreateProject} className="space-y-4">
                  <div>
                    <label className="block text-xs font-semibold text-slate-400 mb-1">Project Name</label>
                    <input
                      type="text"
                      required
                      value={newProjectName}
                      onChange={(e) => setNewProjectName(e.target.value)}
                      className="w-full rounded-lg border border-slate-800 bg-slate-950 px-3.5 py-2.5 text-sm text-slate-100 placeholder-slate-600 focus:border-emerald-500 focus:outline-none focus:ring-1 focus:ring-emerald-500 transition-all font-semibold"
                      placeholder="e.g. My Secure WebApp"
                    />
                  </div>

                  <div className="flex gap-3 justify-end pt-4">
                    <button
                      type="button"
                      onClick={() => setShowCreateModal(false)}
                      className="px-4 py-2 border border-slate-800 text-slate-400 hover:text-slate-200 rounded-lg text-xs font-semibold"
                    >
                      Cancel
                    </button>
                    <button
                      type="submit"
                      disabled={actionLoading}
                      className="bg-emerald-500 hover:bg-emerald-600 px-4 py-2 text-xs font-bold text-slate-950 rounded-lg shadow-md"
                    >
                      Initialize
                    </button>
                  </div>
                </form>
              </div>
            </div>
          )}

          {activeProject && (
            <div className="fixed inset-0 bg-slate-950/80 backdrop-blur-sm z-50 flex items-center justify-center p-4">
              <div className="bg-slate-900 border border-slate-800 rounded-xl p-6 w-full max-w-lg shadow-2xl relative">
                <h3 className="text-lg font-bold text-slate-100 mb-2">Configure Project Source</h3>
                <p className="text-xs text-slate-500 mb-6">Select a connection source to bind code files for project: <span className="font-bold text-slate-300">"{activeProject.name}"</span></p>

                <div className="grid grid-cols-3 gap-3 mb-6">
                  <button
                    onClick={() => setSourceType('local')}
                    className={`flex flex-col items-center gap-2 p-3 rounded-lg border text-xs font-semibold transition-all ${
                      sourceType === 'local' 
                        ? 'border-emerald-500 bg-emerald-500/5 text-emerald-400' 
                        : 'border-slate-800 bg-slate-950 text-slate-400 hover:text-slate-200'
                    }`}
                  >
                    <FolderOpen className="h-5 w-5" />
                    <span>Local Folder</span>
                  </button>

                  <button
                    onClick={() => setSourceType('git')}
                    className={`flex flex-col items-center gap-2 p-3 rounded-lg border text-xs font-semibold transition-all ${
                      sourceType === 'git' 
                        ? 'border-violet-500 bg-violet-500/5 text-violet-400' 
                        : 'border-slate-800 bg-slate-950 text-slate-400 hover:text-slate-200'
                    }`}
                  >
                    <GitBranch className="h-5 w-5" />
                    <span>Git Clone</span>
                  </button>

                  <button
                    onClick={() => setSourceType('zip')}
                    className={`flex flex-col items-center gap-2 p-3 rounded-lg border text-xs font-semibold transition-all ${
                      sourceType === 'zip' 
                        ? 'border-blue-500 bg-blue-500/5 text-blue-400' 
                        : 'border-slate-800 bg-slate-950 text-slate-400 hover:text-slate-200'
                    }`}
                  >
                    <FileArchive className="h-5 w-5" />
                    <span>ZIP Upload</span>
                  </button>
                </div>

                <form onSubmit={handleConfigureSource} className="space-y-4">
                  {sourceType === 'local' && (
                    <div className="space-y-2">
                      <p className="text-xs text-amber-400 bg-amber-500/5 border border-amber-500/20 p-2.5 rounded-lg">
                        Input an existing directory path located on the host server environment filesystem.
                      </p>
                      <label className="block text-xs font-semibold text-slate-400">Local Folder Path</label>
                      <input
                        type="text"
                        required
                        value={localPath}
                        onChange={(e) => setLocalPath(e.target.value)}
                        className="w-full rounded-lg border border-slate-800 bg-slate-950 px-3.5 py-2.5 text-sm text-slate-100 focus:border-emerald-500 focus:outline-none"
                        placeholder="e.g. C:/myprojects/myapp"
                      />
                    </div>
                  )}

                  {sourceType === 'git' && (
                    <div className="space-y-2">
                      <label className="block text-xs font-semibold text-slate-400">Git Clone URL (HTTPS)</label>
                      <input
                        type="url"
                        required
                        value={gitUrl}
                        onChange={(e) => setGitUrl(e.target.value)}
                        className="w-full rounded-lg border border-slate-800 bg-slate-950 px-3.5 py-2.5 text-sm text-slate-100 focus:border-emerald-500 focus:outline-none"
                        placeholder="https://github.com/user/repo.git"
                      />
                    </div>
                  )}

                  {sourceType === 'zip' && (
                    <div className="space-y-2">
                      <label className="block text-xs font-semibold text-slate-400">Codebase ZIP Archive</label>
                      <input
                        type="file"
                        accept=".zip"
                        required
                        onChange={(e) => {
                          if (e.target.files) setZipFile(e.target.files[0]);
                        }}
                        className="w-full rounded-lg border border-slate-800 bg-slate-950 px-3.5 py-2.5 text-sm text-slate-400 focus:border-emerald-500 focus:outline-none"
                      />
                    </div>
                  )}

                  <div className="flex gap-3 justify-end pt-4">
                    <button
                      type="button"
                      onClick={() => {
                        setActiveProject(null);
                        setSourceType(null);
                      }}
                      className="px-4 py-2 border border-slate-800 text-slate-400 hover:text-slate-200 rounded-lg text-xs font-semibold"
                    >
                      Cancel
                    </button>
                    <button
                      type="submit"
                      disabled={actionLoading || !sourceType}
                      className="bg-emerald-500 hover:bg-emerald-600 px-4 py-2 text-xs font-bold text-slate-950 rounded-lg disabled:opacity-50"
                    >
                      {actionLoading ? 'Connecting...' : 'Save Configuration'}
                    </button>
                  </div>
                </form>
              </div>
            </div>
          )}
        </main>
      </div>
    </div>
  );
};
