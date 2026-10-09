import React, { useState, useEffect, useRef } from 'react';
import AppNavbar from '../../components/common/AppNavbar';
import { useAuth } from '../../context/AuthContext';
import api from '../../services/api';
import {
  Briefcase,
  Plus,
  Search,
  FileText,
  Clock,
  GitCompare,
  Sparkles,
  ArrowRight,
  Shield,
  Upload,
  Mic,
  MicOff,
  Music,
  CheckCircle2,
  AlertTriangle,
  AlertCircle,
  Trash2,
  ChevronRight,
  ChevronLeft,
  Calendar,
  User,
  Layers,
  ArrowLeft,
  X,
  Download,
  Edit2,
  Check,
  Filter
} from 'lucide-react';

export const toTitleCase = (str) => {
  if (!str) return '';
  return str
    .toString()
    .trim()
    .split(/\s+/)
    .map((word) => word.charAt(0).toUpperCase() + word.slice(1).toLowerCase())
    .join(' ');
};

export default function InvestigatorDashboard() {
  const { user } = useAuth();

  // Selected case state (if null, showing case list; if set, showing case details)
  const [selectedCase, setSelectedCase] = useState(null);

  // Cases list
  const [cases, setCases] = useState([]);
  const [casesLoading, setCasesLoading] = useState(true);
  const [statusFilter, setStatusFilter] = useState('ALL');
  const [searchQuery, setSearchQuery] = useState('');
  const [currentPage, setCurrentPage] = useState(1);
  const pageSize = 6;

  // New Case Modal
  const [showNewCaseModal, setShowNewCaseModal] = useState(false);
  const [newCaseTitle, setNewCaseTitle] = useState('');
  const [newCaseDesc, setNewCaseDesc] = useState('');
  const [newCaseDate, setNewCaseDate] = useState(new Date().toISOString().split('T')[0]);
  const [creatingCase, setCreatingCase] = useState(false);
  const [caseError, setCaseError] = useState('');

  // Edit Case Modal
  const [showEditCaseModal, setShowEditCaseModal] = useState(false);
  const [editCaseId, setEditCaseId] = useState(null);
  const [editCaseTitle, setEditCaseTitle] = useState('');
  const [editCaseDesc, setEditCaseDesc] = useState('');
  const [editCaseDate, setEditCaseDate] = useState('');
  const [editCaseStatus, setEditCaseStatus] = useState('OPEN');
  const [updatingCase, setUpdatingCase] = useState(false);
  const [editCaseError, setEditCaseError] = useState('');

  // Delete Case Confirmation Modal
  const [showDeleteCaseModal, setShowDeleteCaseModal] = useState(false);
  const [caseToDelete, setCaseToDelete] = useState(null);
  const [deletingCase, setDeletingCase] = useState(false);

  // Active Workspace Sub-Tab (when inside a case)
  const [workspaceTab, setWorkspaceTab] = useState('statements'); // 'statements' | 'contradictions' | 'timeline' | 'consistency' | 'reports'

  // Reports state
  const [caseReports, setCaseReports] = useState([]);
  const [reportsLoading, setReportsLoading] = useState(false);
  const [generatingReport, setGeneratingReport] = useState(false);

  // Statements for selected case
  const [statements, setStatements] = useState([]);
  const [statementsLoading, setStatementsLoading] = useState(false);

  // Add Statement Modal
  const [showAddStatementModal, setShowAddStatementModal] = useState(false);
  const [inputMode, setInputMode] = useState('type'); // 'type' | 'file' | 'audio' | 'voice'
  const [speakerName, setSpeakerName] = useState('');
  const [speakerRole, setSpeakerRole] = useState('WITNESS');
  const [statementDate, setStatementDate] = useState(new Date().toISOString().split('T')[0]);
  const [statementTime, setStatementTime] = useState('17:00');
  const [language, setLanguage] = useState('en');
  const [statementText, setStatementText] = useState('');
  const [statementError, setStatementError] = useState('');
  const [savingStatement, setSavingStatement] = useState(false);

  // Edit Statement Modal
  const [showEditStatementModal, setShowEditStatementModal] = useState(false);
  const [editStatementId, setEditStatementId] = useState(null);
  const [editSpeakerName, setEditSpeakerName] = useState('');
  const [editSpeakerRole, setEditSpeakerRole] = useState('WITNESS');
  const [editStatementDate, setEditStatementDate] = useState('');
  const [editStatementTime, setEditStatementTime] = useState('17:00');
  const [editStatementText, setEditStatementText] = useState('');
  const [editStatementError, setEditStatementError] = useState('');
  const [updatingStatement, setUpdatingStatement] = useState(false);

  // Delete Statement Modal
  const [showDeleteStatementModal, setShowDeleteStatementModal] = useState(false);
  const [statementToDelete, setStatementToDelete] = useState(null);
  const [deletingStatement, setDeletingStatement] = useState(false);

  // Voice recording state
  const [isRecording, setIsRecording] = useState(false);
  const recognitionRef = useRef(null);

  // File / Audio upload indicators
  const [uploadProcessing, setUploadProcessing] = useState(false);
  const [uploadStatus, setUploadStatus] = useState('');
  const [stagedFileName, setStagedFileName] = useState('');

  // Analysis State
  const [analyzing, setAnalyzing] = useState(false);
  const [contradictions, setContradictions] = useState([]);
  const [timelineEvents, setTimelineEvents] = useState([]);
  const [consistencyResults, setConsistencyResults] = useState([]);
  const [analysisNote, setAnalysisNote] = useState('');
  const [engineUsed, setEngineUsed] = useState('Rules + AI');
  const [analysisNotice, setAnalysisNotice] = useState('');

  // Top contradictions sorted by confidence score with duplicate pairs removed
  const deduplicatedContradictions = React.useMemo(() => {
    const seen = new Set();
    const unique = [];
    const sorted = [...contradictions].sort((a, b) => (b.confidenceScore || 0) - (a.confidenceScore || 0));
    for (const item of sorted) {
      const key = (item.explanation || `${item.sourceSentence}_${item.targetSentence}`).trim().toLowerCase();
      if (!seen.has(key)) {
        seen.add(key);
        unique.push(item);
      }
    }
    return unique;
  }, [contradictions]);

  useEffect(() => {
    loadCases();
    const params = new URLSearchParams(window.location.search);
    const tabParam = params.get('tab');
    if (tabParam && ['statements', 'contradictions', 'timeline', 'consistency', 'reports'].includes(tabParam)) {
      setWorkspaceTab(tabParam);
    }
  }, []);

  useEffect(() => {
    if (selectedCase) {
      loadStatements(selectedCase.id);
      loadAnalysisResults(selectedCase.id);
      loadCaseReports(selectedCase.id);
    }
  }, [selectedCase]);

  const loadCaseReports = async (caseId) => {
    try {
      setReportsLoading(true);
      const res = await api.get(`/cases/${caseId}/reports`);
      const list = res?.data?.data || res?.data || [];
      setCaseReports(Array.isArray(list) ? list : []);
    } catch (err) {
      console.error('Failed to load reports:', err);
    } finally {
      setReportsLoading(false);
    }
  };

  const loadCases = async () => {
    try {
      setCasesLoading(true);
      const res = await api.get('/cases');
      if (res?.data) {
        setCases(res.data);
      }
    } catch (e) {
      console.error('Failed to load cases:', e);
    } finally {
      setCasesLoading(false);
    }
  };

  const loadStatements = async (caseId) => {
    try {
      setStatementsLoading(true);
      const res = await api.get(`/cases/${caseId}/statements`);
      if (res?.data) {
        setStatements(res.data);
      }
    } catch (e) {
      console.error('Failed to load statements:', e);
    } finally {
      setStatementsLoading(false);
    }
  };

  const loadAnalysisResults = async (caseId) => {
    try {
      const [cRes, tRes, consRes] = await Promise.all([
        api.get(`/cases/${caseId}/contradictions`).catch(() => ({ data: [] })),
        api.get(`/cases/${caseId}/timeline`).catch(() => ({ data: [] })),
        api.get(`/cases/${caseId}/consistency`).catch(() => ({ data: [] })),
      ]);
      setContradictions(cRes?.data || []);
      setTimelineEvents(tRes?.data || []);
      setConsistencyResults(consRes?.data || []);
    } catch (e) {
      console.error('Failed to load analysis findings:', e);
    }
  };

  const handleCreateCase = async (e) => {
    e.preventDefault();
    setCaseError('');
    if (!newCaseTitle.trim()) {
      setCaseError('Please enter a case title');
      return;
    }

    try {
      setCreatingCase(true);
      const res = await api.post('/cases', {
        title: newCaseTitle.trim(),
        description: newCaseDesc.trim(),
        incidentDate: newCaseDate,
      });

      if (res?.data) {
        setShowNewCaseModal(false);
        setNewCaseTitle('');
        setNewCaseDesc('');
        loadCases();
        setSelectedCase(res.data);
      }
    } catch (err) {
      setCaseError(err?.response?.data?.message || err.message || 'Failed to create case');
    } finally {
      setCreatingCase(false);
    }
  };

  const handleOpenEditCase = (c, e) => {
    if (e) e.stopPropagation();
    setEditCaseId(c.id);
    setEditCaseTitle(c.title || '');
    setEditCaseDesc(c.description || '');
    setEditCaseDate(c.incidentDate || '');
    setEditCaseStatus(c.status || 'OPEN');
    setEditCaseError('');
    setShowEditCaseModal(true);
  };

  const handleSaveEditCase = async (e) => {
    e.preventDefault();
    setEditCaseError('');
    if (!editCaseTitle.trim()) {
      setEditCaseError('Case title is required');
      return;
    }

    try {
      setUpdatingCase(true);
      const res = await api.put(`/cases/${editCaseId}`, {
        title: editCaseTitle.trim(),
        description: editCaseDesc.trim(),
        incidentDate: editCaseDate,
        status: editCaseStatus,
      });

      if (res?.data) {
        setShowEditCaseModal(false);
        loadCases();
        if (selectedCase && selectedCase.id === editCaseId) {
          setSelectedCase(res.data);
        }
      }
    } catch (err) {
      setEditCaseError(err?.response?.data?.message || err.message || 'Failed to update case');
    } finally {
      setUpdatingCase(false);
    }
  };

  const handleCloseCaseDirect = async (c, e) => {
    if (e) e.stopPropagation();
    if (!confirm(`Formally mark case ${c.caseNumber} as CLOSED?`)) return;

    try {
      const res = await api.post(`/cases/${c.id}/close`);
      loadCases();
      if (selectedCase && selectedCase.id === c.id) {
        setSelectedCase(res.data);
      }
    } catch (err) {
      alert(err?.response?.data?.message || err.message || 'Failed to close case');
    }
  };

  const handleOpenDeleteCase = (c, e) => {
    if (e) e.stopPropagation();
    setCaseToDelete(c);
    setShowDeleteCaseModal(true);
  };

  const handleConfirmDeleteCase = async () => {
    if (!caseToDelete) return;
    try {
      setDeletingCase(true);
      await api.delete(`/cases/${caseToDelete.id}`);
      setShowDeleteCaseModal(false);
      setCaseToDelete(null);
      if (selectedCase && selectedCase.id === caseToDelete.id) {
        setSelectedCase(null);
      }
      loadCases();
    } catch (err) {
      alert(err?.response?.data?.message || err.message || 'Failed to delete case');
    } finally {
      setDeletingCase(false);
    }
  };

  const handleSaveStatement = async (e) => {
    e.preventDefault();
    setStatementError('');

    if (!speakerName.trim()) {
      setStatementError('Speaker name is required');
      return;
    }
    if (!statementText.trim()) {
      setStatementError('Statement text cannot be empty');
      return;
    }

    try {
      setSavingStatement(true);
      let transText = null;

      const res = await api.post(`/cases/${selectedCase.id}/statements`, {
        speakerName: speakerName.trim(),
        role: speakerRole,
        statementDate,
        statementTime: statementTime ? `${statementTime}:00` : null,
        language,
        originalText: statementText.trim(),
        translatedText: transText,
      });

      if (res?.data) {
        setShowAddStatementModal(false);
        setStatementText('');
        setSpeakerName('');
        setUploadStatus('');
        setStagedFileName('');
        loadStatements(selectedCase.id);
        loadCases();
      }
    } catch (err) {
      setStatementError(err?.response?.data?.message || err.message || 'Failed to record statement');
    } finally {
      setSavingStatement(false);
    }
  };

  const handleOpenEditStatement = (s) => {
    setEditStatementId(s.id);
    setEditSpeakerName(s.speakerName || '');
    setEditSpeakerRole(s.role || 'WITNESS');
    setEditStatementDate(s.statementDate || '');
    setEditStatementTime(s.statementTime ? s.statementTime.substring(0, 5) : '17:00');
    setEditStatementText(s.originalText || '');
    setEditStatementError('');
    setShowEditStatementModal(true);
  };

  const handleSaveEditStatement = async (e) => {
    e.preventDefault();
    setEditStatementError('');

    if (!editSpeakerName.trim()) {
      setEditStatementError('Speaker name is required');
      return;
    }
    if (!editStatementText.trim()) {
      setEditStatementError('Statement text cannot be empty');
      return;
    }

    try {
      setUpdatingStatement(true);
      await api.put(`/cases/${selectedCase.id}/statements/${editStatementId}`, {
        speakerName: editSpeakerName.trim(),
        role: editSpeakerRole,
        statementDate: editStatementDate,
        statementTime: editStatementTime ? `${editStatementTime}:00` : null,
        originalText: editStatementText.trim(),
      });

      setShowEditStatementModal(false);
      loadStatements(selectedCase.id);
      loadCases();
    } catch (err) {
      setEditStatementError(err?.response?.data?.message || err.message || 'Failed to update statement');
    } finally {
      setUpdatingStatement(false);
    }
  };

  const handleOpenDeleteStatement = (s) => {
    setStatementToDelete(s);
    setShowDeleteStatementModal(true);
  };

  const handleConfirmDeleteStatement = async () => {
    if (!statementToDelete) return;
    try {
      setDeletingStatement(true);
      await api.delete(`/cases/${selectedCase.id}/statements/${statementToDelete.id}`);
      setShowDeleteStatementModal(false);
      setStatementToDelete(null);
      loadStatements(selectedCase.id);
      loadAnalysisResults(selectedCase.id);
      loadCases();
    } catch (e) {
      alert('Failed to delete statement');
    } finally {
      setDeletingStatement(false);
    }
  };

  const handleRunAnalysis = async () => {
    try {
      setAnalyzing(true);
      const res = await api.post(`/cases/${selectedCase.id}/analysis/run`, {});
      if (res?.data) {
        const d = res.data.data || res.data;
        setEngineUsed(d.engineUsed || 'Rules + AI');
        setAnalysisNotice(d.aiServiceNotice || '');
        await loadAnalysisResults(selectedCase.id);
        setWorkspaceTab('contradictions');
        loadCases();
      }
    } catch (e) {
      alert(e?.response?.data?.message || e.message || 'Analysis failed to execute');
    } finally {
      setAnalyzing(false);
    }
  };

  const handleExportPdf = async () => {
    if (!selectedCase) return;
    if (!statements || statements.length === 0) {
      alert('Could not export PDF report. Please ensure analysis has been run.');
      return;
    }
    try {
      setGeneratingReport(true);
      const response = await api.post(`/cases/${selectedCase.id}/reports/download-pdf`, {}, { responseType: 'blob' });
      const blob = response.data instanceof Blob ? response.data : new Blob([response.data], { type: 'application/pdf' });
      const url = window.URL.createObjectURL(blob);
      const link = document.createElement('a');
      link.href = url;
      link.setAttribute('download', `${selectedCase.caseNumber || 'case'}_dossier.pdf`);
      document.body.appendChild(link);
      link.click();
      link.parentNode.removeChild(link);
      window.URL.revokeObjectURL(url);
      await loadCaseReports(selectedCase.id);
    } catch (e) {
      console.error('Failed to export PDF:', e);
      alert(e.message || 'Could not export PDF report. Please ensure analysis has been run.');
    } finally {
      setGeneratingReport(false);
    }
  };

  // Web Speech API Voice Dictation
  const handleToggleVoiceRecording = () => {
    if (isRecording) {
      if (recognitionRef.current) {
        recognitionRef.current.stop();
      }
      setIsRecording(false);
      return;
    }

    const SpeechRecognition = window.SpeechRecognition || window.webkitSpeechRecognition;
    if (!SpeechRecognition) {
      alert('Live speech recognition is not supported in this browser. Please use Chrome or Edge.');
      return;
    }

    const recognition = new SpeechRecognition();
    recognition.lang = language === 'ta' ? 'ta-IN' : 'en-US';
    recognition.continuous = true;
    recognition.interimResults = true;

    recognition.onresult = (event) => {
      let currentTranscript = '';
      for (let i = event.resultIndex; i < event.results.length; i++) {
        currentTranscript += event.results[i][0].transcript;
      }
      setStatementText((prev) => (prev ? prev + ' ' + currentTranscript : currentTranscript));
    };

    recognition.onerror = (e) => {
      console.warn('Speech recognition error:', e.error);
      setIsRecording(false);
    };

    recognition.onend = () => {
      setIsRecording(false);
    };

    recognitionRef.current = recognition;
    recognition.start();
    setIsRecording(true);
  };

  // Document File Upload (.txt, .pdf, .docx with real backend/AI parsing)
  const handleFileUpload = async (e) => {
    const file = e.target.files?.[0];
    if (!file) return;

    setStagedFileName(file.name);
    setStatementError('');
    setUploadStatus('');

    const ext = file.name.split('.').pop().toLowerCase();
    const validExts = ['txt', 'pdf', 'docx', 'doc'];
    if (!validExts.includes(ext)) {
      setStatementError(`Unsupported file format for "${file.name}". Please upload a .txt, .pdf, or .docx document.`);
      return;
    }

    if (file.size > 25 * 1024 * 1024) {
      setStatementError(`File size (${(file.size / (1024 * 1024)).toFixed(1)} MB) exceeds the maximum allowed limit of 25 MB.`);
      return;
    }

    try {
      setUploadProcessing(true);
      setUploadStatus(`Extracting text from ${file.name}...`);

      const formData = new FormData();
      formData.append('file', file);

      const res = await api.post('/evidence/extract-text', formData);
      const extracted = res?.data?.text || res?.text;

      if (extracted && extracted.trim()) {
        setStatementText(extracted.trim());
        setUploadStatus(`Successfully extracted text from ${file.name}`);
      } else {
        setStatementError(`The uploaded document "${file.name}" contains no readable text or is empty.`);
        setUploadStatus('');
      }
    } catch (err) {
      console.error('Document extraction error:', err);
      setStatementError(err?.message || 'Failed to extract text from document. Please ensure the file is not corrupted.');
      setUploadStatus('');
    } finally {
      setUploadProcessing(false);
    }
  };

  // Audio Upload (.mp3, .wav, .m4a with real faster-whisper neural transcription)
  const handleAudioUpload = async (e) => {
    const file = e.target.files?.[0];
    if (!file) return;

    setStagedFileName(file.name);
    setStatementError('');
    setUploadStatus('');

    const ext = file.name.split('.').pop().toLowerCase();
    const validAudioExts = ['mp3', 'wav', 'm4a', 'ogg', 'webm', 'aac', 'flac'];
    if (!validAudioExts.includes(ext)) {
      setStatementError(`Unsupported audio format for "${file.name}". Supported formats are .mp3, .wav, and .m4a.`);
      return;
    }

    if (file.size > 50 * 1024 * 1024) {
      setStatementError(`Audio file size (${(file.size / (1024 * 1024)).toFixed(1)} MB) exceeds the maximum allowed limit of 50 MB.`);
      return;
    }

    try {
      setUploadProcessing(true);
      setUploadStatus('Transcribing audio, this may take a minute...');

      const formData = new FormData();
      formData.append('file', file);
      formData.append('language', language || 'en');

      const res = await api.post('/evidence/transcribe', formData);
      const transcribed = res?.data?.text || res?.text;

      if (transcribed && transcribed.trim()) {
        setStatementText(transcribed.trim());
        setUploadStatus(`Successfully transcribed audio from ${file.name}`);
      } else {
        setStatementError(`No speech could be recognized in "${file.name}".`);
        setUploadStatus('');
      }
    } catch (err) {
      console.error('Audio transcription error:', err);
      setStatementError(err?.message || 'Audio transcription failed. Please verify the audio recording.');
      setUploadStatus('');
    } finally {
      setUploadProcessing(false);
    }
  };

  // Filter and pagination logic
  const filteredCases = cases.filter((c) => {
    const matchesStatus = statusFilter === 'ALL' || c.status === statusFilter;
    const matchesSearch =
      c.title?.toLowerCase().includes(searchQuery.toLowerCase()) ||
      c.caseNumber?.toLowerCase().includes(searchQuery.toLowerCase()) ||
      c.description?.toLowerCase().includes(searchQuery.toLowerCase());
    return matchesStatus && matchesSearch;
  });

  const totalPages = Math.max(1, Math.ceil(filteredCases.length / pageSize));
  const paginatedCases = filteredCases.slice((currentPage - 1) * pageSize, currentPage * pageSize);

  const getStatusBadge = (status) => {
    switch (status) {
      case 'OPEN':
        return <span className="badge bg-emerald-50 text-emerald-700 border border-emerald-200">Open</span>;
      case 'UNDER_REVIEW':
        return <span className="badge bg-amber-50 text-amber-800 border border-amber-200">Under Review</span>;
      case 'CLOSED':
        return <span className="badge bg-slate-100 text-slate-700 border border-slate-300">Closed</span>;
      default:
        return <span className="badge bg-slate-100 text-slate-700">{status}</span>;
    }
  };

  return (
    <div className="min-h-screen bg-slate-50 flex flex-col font-sans">
      <AppNavbar />

      <main className="flex-1 max-w-7xl w-full mx-auto px-4 sm:px-6 lg:px-8 py-8 space-y-6">
        {/* CASE OVERVIEW LIST (When no specific case is active) */}
        {!selectedCase && (
          <div className="space-y-6 animate-fade-in">
            {/* Header with Title and Create Button */}
            <div className="flex flex-col sm:flex-row justify-between items-start sm:items-center gap-4 border-b border-slate-200 pb-5">
              <div>
                <h1 className="text-2xl font-bold text-slate-900 tracking-tight flex items-center space-x-2.5">
                  <Briefcase className="w-6 h-6 text-brand-900" />
                  <span>Investigation Cases</span>
                </h1>
                <p className="text-xs text-slate-500 mt-1">
                  Active inquiries, witness testimonies, and cross-statement contradiction dossiers
                </p>
              </div>

              <button
                onClick={() => {
                  setCaseError('');
                  setNewCaseTitle('');
                  setNewCaseDesc('');
                  setShowNewCaseModal(true);
                }}
                className="btn-primary text-xs space-x-1.5 shadow-subtle"
                id="create-new-case-btn"
              >
                <Plus className="w-4 h-4" />
                <span>New Case File</span>
              </button>
            </div>

            {/* Filter and Search Bar */}
            <div className="flex flex-col sm:flex-row justify-between items-center gap-4 bg-white p-4 rounded-xl border border-slate-200 shadow-subtle">
              {/* Search Box */}
              <div className="relative w-full sm:w-80">
                <Search className="w-4 h-4 text-slate-400 absolute left-3 top-1/2 -translate-y-1/2" />
                <input
                  type="text"
                  placeholder="Search case #, title or details..."
                  value={searchQuery}
                  onChange={(e) => {
                    setSearchQuery(e.target.value);
                    setCurrentPage(1);
                  }}
                  className="input-field pl-9 text-xs"
                  id="search-cases-input"
                />
              </div>

              {/* Status Filter Buttons */}
              <div className="flex items-center space-x-1.5 w-full sm:w-auto overflow-x-auto">
                <Filter className="w-3.5 h-3.5 text-slate-400 mr-1 shrink-0" />
                {['ALL', 'OPEN', 'UNDER_REVIEW', 'CLOSED'].map((st) => (
                  <button
                    key={st}
                    onClick={() => {
                      setStatusFilter(st);
                      setCurrentPage(1);
                    }}
                    className={`px-3 py-1.5 rounded-lg text-xs font-semibold whitespace-nowrap transition-colors ${
                      statusFilter === st
                        ? 'bg-brand-900 text-white'
                        : 'bg-slate-100 text-slate-600 hover:bg-slate-200'
                    }`}
                  >
                    {st === 'ALL' ? 'All Cases' : st === 'UNDER_REVIEW' ? 'Under Review' : toTitleCase(st)}
                  </button>
                ))}
              </div>
            </div>

            {/* Cases Grid */}
            <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-5">
              {casesLoading ? (
                Array.from({ length: 6 }).map((_, i) => (
                  <div key={i} className="card p-5 bg-white border border-slate-200 space-y-4">
                    <div className="h-4 skeleton w-1/3"></div>
                    <div className="h-6 skeleton w-3/4"></div>
                    <div className="h-12 skeleton w-full"></div>
                    <div className="h-4 skeleton w-1/2"></div>
                  </div>
                ))
              ) : filteredCases.length === 0 ? (
                <div className="col-span-full card p-12 bg-white text-center space-y-3">
                  <Briefcase className="w-10 h-10 text-slate-400 mx-auto" />
                  <h4 className="text-base font-bold text-slate-900">No Cases Found</h4>
                  <p className="text-xs text-slate-500 max-w-sm mx-auto">
                    {searchQuery || statusFilter !== 'ALL'
                      ? 'No cases match your filter criteria. Try adjusting your search term.'
                      : 'No investigation cases have been registered yet. Open a new case file to begin recording testimonies.'}
                  </p>
                  <button
                    onClick={() => setShowNewCaseModal(true)}
                    className="btn-primary text-xs mt-2"
                  >
                    Open New Case
                  </button>
                </div>
              ) : (
                paginatedCases.map((c) => (
                  <div
                    key={c.id}
                    onClick={() => setSelectedCase(c)}
                    className="card p-5 bg-white hover:border-brand-900/50 hover:shadow-elevated transition-all cursor-pointer flex flex-col justify-between border border-slate-200 group"
                  >
                    <div className="space-y-3">
                      <div className="flex justify-between items-start">
                        <span className="font-mono text-xs font-bold text-brand-900 bg-brand-50 px-2.5 py-1 rounded-md">
                          {c.caseNumber}
                        </span>
                        <div className="flex items-center space-x-2">
                          {getStatusBadge(c.status)}
                          {/* Quick Action Menu */}
                          <button
                            onClick={(e) => handleOpenEditCase(c, e)}
                            className="p-1 rounded text-slate-400 hover:text-brand-900 hover:bg-slate-100 transition-colors"
                            title="Edit case details"
                          >
                            <Edit2 className="w-3.5 h-3.5" />
                          </button>
                          <button
                            onClick={(e) => handleOpenDeleteCase(c, e)}
                            className="p-1 rounded text-slate-400 hover:text-red-600 hover:bg-red-50 transition-colors"
                            title="Delete case file"
                          >
                            <Trash2 className="w-3.5 h-3.5" />
                          </button>
                        </div>
                      </div>

                      <div>
                        <h3 className="font-bold text-base text-slate-900 group-hover:text-brand-900 transition-colors line-clamp-1">
                          {c.title}
                        </h3>
                        <p className="text-xs text-slate-500 mt-0.5 flex items-center space-x-1.5">
                          <Calendar className="w-3 h-3 text-slate-400" />
                          <span>Incident: {c.incidentDate || 'Unspecified'}</span>
                        </p>
                      </div>

                      <p className="text-xs text-slate-600 line-clamp-2 leading-relaxed">
                        {c.description || 'No case overview recorded.'}
                      </p>
                    </div>

                    <div className="pt-4 mt-3 border-t border-slate-100 flex items-center justify-between text-xs text-slate-500">
                      <div className="flex items-center space-x-3">
                        <span>{c.statementCount} Testimonies</span>
                        {c.contradictionCount > 0 ? (
                          <span className="font-bold text-contradiction bg-red-50 px-2 py-0.5 rounded">
                            {c.contradictionCount} Conflict{c.contradictionCount === 1 ? '' : 's'}
                          </span>
                        ) : (
                          <span className="text-emerald-700">0 Conflicts</span>
                        )}
                      </div>
                      <ArrowRight className="w-4 h-4 text-brand-900 group-hover:translate-x-1 transition-transform" />
                    </div>
                  </div>
                ))
              )}
            </div>

            {/* Pagination Controls */}
            {filteredCases.length > pageSize && (
              <div className="flex items-center justify-between border-t border-slate-200 pt-4 text-xs text-slate-600">
                <div>
                  Showing {(currentPage - 1) * pageSize + 1} to{' '}
                  {Math.min(currentPage * pageSize, filteredCases.length)} of {filteredCases.length} cases
                </div>
                <div className="flex items-center space-x-2">
                  <button
                    onClick={() => setCurrentPage((p) => Math.max(1, p - 1))}
                    disabled={currentPage === 1}
                    className="p-1.5 rounded-lg border border-slate-200 bg-white hover:bg-slate-50 disabled:opacity-40 disabled:cursor-not-allowed"
                    id="cases-prev-page-btn"
                  >
                    <ChevronLeft className="w-4 h-4" />
                  </button>
                  {Array.from({ length: totalPages }).map((_, idx) => (
                    <button
                      key={idx}
                      onClick={() => setCurrentPage(idx + 1)}
                      className={`px-3 py-1 rounded-lg font-semibold ${
                        currentPage === idx + 1
                          ? 'bg-brand-900 text-white'
                          : 'bg-white border border-slate-200 hover:bg-slate-50 text-slate-700'
                      }`}
                    >
                      {idx + 1}
                    </button>
                  ))}
                  <button
                    onClick={() => setCurrentPage((p) => Math.min(totalPages, p + 1))}
                    disabled={currentPage === totalPages}
                    className="p-1.5 rounded-lg border border-slate-200 bg-white hover:bg-slate-50 disabled:opacity-40 disabled:cursor-not-allowed"
                    id="cases-next-page-btn"
                  >
                    <ChevronRight className="w-4 h-4" />
                  </button>
                </div>
              </div>
            )}
          </div>
        )}

        {/* DETAILED CASE WORKSPACE (When a case is selected) */}
        {selectedCase && (
          <div className="space-y-6 animate-fade-in">
            {/* Top Return & Case Summary */}
            <div className="flex flex-col sm:flex-row justify-between items-start sm:items-center gap-4 border-b border-slate-200 pb-4">
              <div className="flex items-center space-x-3">
                <button
                  onClick={() => setSelectedCase(null)}
                  className="p-1.5 rounded-lg border border-slate-200 bg-white hover:bg-slate-50 text-slate-600 transition-colors"
                  title="Return to case list"
                  id="return-to-cases-btn"
                >
                  <ArrowLeft className="w-4 h-4" />
                </button>
                <div>
                  <div className="flex items-center space-x-2">
                    <span className="font-mono text-xs font-bold text-brand-900 bg-brand-50 px-2 py-0.5 rounded">
                      {selectedCase.caseNumber}
                    </span>
                    <h2 className="text-xl font-bold text-slate-900">{selectedCase.title}</h2>
                    {getStatusBadge(selectedCase.status)}
                  </div>
                  <p className="text-xs text-slate-500 mt-0.5">
                    Incident Date: {selectedCase.incidentDate || 'Unspecified'} &bull; Lead Investigator: {toTitleCase(selectedCase.leadInvestigatorName)}
                  </p>
                </div>
              </div>

              {/* Action Buttons */}
              <div className="flex items-center space-x-2.5">
                <button
                  onClick={() => handleOpenEditCase(selectedCase)}
                  className="btn-secondary text-xs space-x-1.5"
                  title="Edit case metadata"
                >
                  <Edit2 className="w-3.5 h-3.5 text-slate-600" />
                  <span>Edit Case</span>
                </button>

                {selectedCase.status !== 'CLOSED' && (
                  <button
                    onClick={() => handleCloseCaseDirect(selectedCase)}
                    className="btn-secondary text-xs space-x-1.5 hover:text-emerald-700"
                    title="Close this case"
                  >
                    <Check className="w-3.5 h-3.5 text-emerald-600" />
                    <span>Close Case</span>
                  </button>
                )}

                <button
                  onClick={handleExportPdf}
                  className="btn-secondary text-xs space-x-1.5"
                  id="export-pdf-btn"
                  title="Download Case Dossier PDF"
                >
                  <Download className="w-3.5 h-3.5 text-slate-600" />
                  <span>Export PDF</span>
                </button>

                <button
                  onClick={() => {
                    setStatementError('');
                    setStatementText('');
                    setSpeakerName('');
                    setUploadStatus('');
                    setStagedFileName('');
                    setShowAddStatementModal(true);
                  }}
                  className="btn-secondary text-xs space-x-1.5"
                  id="add-statement-btn"
                >
                  <Plus className="w-3.5 h-3.5" />
                  <span>Add Statement</span>
                </button>

                <button
                  onClick={handleRunAnalysis}
                  disabled={analyzing || statements.length < 2}
                  className="btn-primary text-xs space-x-1.5"
                  id="run-analysis-btn"
                  title={statements.length < 2 ? 'Requires at least 2 statements to analyze' : ''}
                >
                  <Sparkles className="w-3.5 h-3.5 text-brand-300" />
                  <span>{analyzing ? 'Analyzing Evidentiary Claims...' : 'Run Analysis'}</span>
                </button>
              </div>
            </div>

            {/* CASE EXECUTIVE OVERVIEW WIDGETS (Dynamic from Real Database State) */}
            <div className="grid grid-cols-2 lg:grid-cols-4 gap-4">
              <div className="card p-4 bg-white border border-slate-200">
                <span className="text-[11px] font-semibold uppercase tracking-wider text-slate-500">
                  Recorded Testimonies
                </span>
                <div className="text-2xl font-extrabold text-slate-900 mt-1">{statements.length}</div>
                <div className="text-[11px] text-slate-500 mt-0.5">
                  {statements.filter(s => s.role === 'WITNESS').length} Witnesses &bull; {statements.filter(s => s.role === 'ACCUSED').length} Accused
                </div>
              </div>

              <div className="card p-4 bg-white border border-slate-200">
                <span className="text-[11px] font-semibold uppercase tracking-wider text-slate-500">
                  Flagged Discrepancies
                </span>
                <div className="text-2xl font-extrabold text-contradiction mt-1">
                  {deduplicatedContradictions.filter(c => c.classification === 'CONTRADICTION').length}
                </div>
                <div className="text-[11px] text-slate-500 mt-0.5">
                  {deduplicatedContradictions.filter(c => c.classification === 'ENTAILMENT').length} Corroborating / Supporting
                </div>
              </div>

              <div className="card p-4 bg-white border border-slate-200">
                <span className="text-[11px] font-semibold uppercase tracking-wider text-slate-500">
                  Chronological Events
                </span>
                <div className="text-2xl font-extrabold text-amber-600 mt-1">{timelineEvents.length}</div>
                <div className="text-[11px] text-slate-500 mt-0.5">
                  {timelineEvents.filter(t => t.hasConflict).length} Conflict tags &bull; {timelineEvents.filter(t => t.isTimeUnclear).length} Time alerts
                </div>
              </div>

              <div className="card p-4 bg-white border border-slate-200">
                <span className="text-[11px] font-semibold uppercase tracking-wider text-slate-500">
                  Witness Consistency
                </span>
                <div className="text-2xl font-extrabold text-brand-900 mt-1">
                  {consistencyResults.length > 0
                    ? `${Math.round(consistencyResults.reduce((acc, c) => acc + (c.consistencyScore || 0), 0) / consistencyResults.length)}%`
                    : '100%'}
                </div>
                <div className="text-[11px] text-slate-500 mt-0.5">
                  {consistencyResults.length} Multi-interview witness{consistencyResults.length === 1 ? '' : 'es'} profiled
                </div>
              </div>
            </div>

            {/* Workspace Sub-Tabs */}
            <div className="border-b border-slate-200">
              <nav className="flex space-x-8 -mb-px">
                <button
                  onClick={() => setWorkspaceTab('statements')}
                  className={`pb-3 px-1 text-sm font-semibold border-b-2 transition-colors flex items-center space-x-2 ${
                    workspaceTab === 'statements'
                      ? 'border-brand-900 text-brand-900'
                      : 'border-transparent text-slate-500 hover:text-slate-700'
                  }`}
                  id="tab-statements"
                >
                  <FileText className="w-4 h-4" />
                  <span>Statements ({statements.length})</span>
                </button>

                <button
                  onClick={() => setWorkspaceTab('contradictions')}
                  className={`pb-3 px-1 text-sm font-semibold border-b-2 transition-colors flex items-center space-x-2 ${
                    workspaceTab === 'contradictions'
                      ? 'border-brand-900 text-brand-900'
                      : 'border-transparent text-slate-500 hover:text-slate-700'
                  }`}
                  id="tab-contradictions"
                >
                  <AlertTriangle className="w-4 h-4 text-contradiction" />
                  <span>Contradictions ({deduplicatedContradictions.filter(c => c.classification === 'CONTRADICTION').length})</span>
                </button>

                <button
                  onClick={() => setWorkspaceTab('timeline')}
                  className={`pb-3 px-1 text-sm font-semibold border-b-2 transition-colors flex items-center space-x-2 ${
                    workspaceTab === 'timeline'
                      ? 'border-brand-900 text-brand-900'
                      : 'border-transparent text-slate-500 hover:text-slate-700'
                  }`}
                  id="tab-timeline"
                >
                  <Clock className="w-4 h-4 text-amber-600" />
                  <span>Timeline ({timelineEvents.length})</span>
                </button>

                <button
                  onClick={() => setWorkspaceTab('consistency')}
                  className={`pb-3 px-1 text-sm font-semibold border-b-2 transition-colors flex items-center space-x-2 ${
                    workspaceTab === 'consistency'
                      ? 'border-brand-900 text-brand-900'
                      : 'border-transparent text-slate-500 hover:text-slate-700'
                  }`}
                  id="tab-consistency"
                >
                  <GitCompare className="w-4 h-4 text-purple-600" />
                  <span>Consistency ({consistencyResults.length})</span>
                </button>

                <button
                  onClick={() => {
                    setWorkspaceTab('reports');
                    loadCaseReports(selectedCase.id);
                  }}
                  className={`pb-3 px-1 text-sm font-semibold border-b-2 transition-colors flex items-center space-x-2 ${
                    workspaceTab === 'reports'
                      ? 'border-brand-900 text-brand-900'
                      : 'border-transparent text-slate-500 hover:text-slate-700'
                  }`}
                  id="tab-reports"
                >
                  <FileText className="w-4 h-4 text-emerald-600" />
                  <span>Reports ({caseReports.length})</span>
                </button>
              </nav>
            </div>

            {/* TAB 1: STATEMENTS LIST */}
            {workspaceTab === 'statements' && (
              <div className="space-y-4 animate-fade-in">
                {statementsLoading ? (
                  Array.from({ length: 3 }).map((_, i) => (
                    <div key={i} className="card p-5 bg-white space-y-3 border border-slate-200">
                      <div className="h-4 skeleton w-1/4"></div>
                      <div className="h-10 skeleton w-full"></div>
                    </div>
                  ))
                ) : statements.length === 0 ? (
                  <div className="card p-12 bg-white text-center space-y-3 border border-slate-200">
                    <FileText className="w-10 h-10 text-slate-400 mx-auto" />
                    <h4 className="text-base font-bold text-slate-900">No Testimonies Recorded</h4>
                    <p className="text-xs text-slate-500 max-w-sm mx-auto">
                      Add witness or accused testimonies using direct typing, document file upload, voice dictation, or recorded audio.
                    </p>
                    <button
                      onClick={() => setShowAddStatementModal(true)}
                      className="btn-primary text-xs mt-2"
                    >
                      Add First Statement
                    </button>
                  </div>
                ) : (
                  statements.map((s) => (
                    <div key={s.id} className="card p-5 bg-white space-y-3 border border-slate-200 hover:border-slate-300 transition-colors">
                      <div className="flex justify-between items-start">
                        <div className="flex items-center space-x-2">
                          <User className="w-4 h-4 text-brand-900" />
                          <span className="font-bold text-sm text-slate-900">{toTitleCase(s.speakerName)}</span>
                          <span className="badge bg-slate-100 text-slate-700 text-[10px] font-semibold">
                            {s.role}
                          </span>
                          {s.language === 'ta' && (
                            <span className={`badge text-[10px] ${s.translatedText ? 'bg-blue-100 text-blue-800' : 'bg-amber-100 text-amber-800'}`}>
                              {s.translatedText ? 'Tamil (Translated)' : 'Tamil (Untranslated)'}
                            </span>
                          )}
                        </div>
                        <div className="flex items-center space-x-3 text-xs text-slate-400">
                          <span>{s.statementDate || 'Recorded'} {s.statementTime || ''}</span>
                          <span>&bull;</span>
                          <span>{s.wordCount} words</span>
                          <button
                            onClick={() => handleOpenEditStatement(s)}
                            className="text-slate-400 hover:text-brand-900 transition-colors p-1"
                            title="Edit statement"
                          >
                            <Edit2 className="w-3.5 h-3.5" />
                          </button>
                          <button
                            onClick={() => handleOpenDeleteStatement(s)}
                            className="text-slate-400 hover:text-red-600 transition-colors p-1"
                            title="Delete statement"
                          >
                            <Trash2 className="w-3.5 h-3.5" />
                          </button>
                        </div>
                      </div>

                      <div className="p-3 bg-slate-50 rounded-lg text-xs text-slate-800 leading-relaxed font-normal whitespace-pre-wrap border border-slate-100">
                        {s.originalText}
                      </div>

                      {s.translatedText ? (
                        <div className="p-3 bg-blue-50/50 rounded-lg text-xs text-blue-950 leading-relaxed border border-blue-100">
                          <span className="font-semibold block mb-1 text-[11px] text-blue-800">
                            English Neural Translation ({Math.round((s.translationConfidence || 0.92) * 100)}% Confidence):
                          </span>
                          {s.translatedText}
                        </div>
                      ) : s.language === 'ta' ? (
                        <div className="p-3 bg-amber-50/60 rounded-lg text-xs text-amber-900 leading-relaxed border border-amber-200">
                          <span className="font-semibold block mb-1 text-[11px] text-amber-800">
                            Translation unavailable &mdash; original Tamil testimony preserved for downstream contradiction analysis.
                          </span>
                        </div>
                      ) : null}
                    </div>
                  ))
                )}
              </div>
            )}

            {/* TAB 2: CONTRADICTIONS & SUPPORTING FINDINGS */}
            {workspaceTab === 'contradictions' && (
              <div className="space-y-5 animate-fade-in">
                {/* SUMMARY BOX AT TOP */}
                <div className="card p-5 bg-white border border-brand-200/90 shadow-subtle space-y-3">
                  <div className="flex flex-col sm:flex-row justify-between items-start sm:items-center gap-3">
                    <div className="flex items-center space-x-3">
                      <div className="w-10 h-10 rounded-xl bg-brand-50 border border-brand-200 flex items-center justify-center text-brand-900 shrink-0">
                        <Shield className="w-5 h-5" />
                      </div>
                      <div>
                        <h4 className="text-sm font-bold text-slate-900">Summary</h4>
                        {/* Human review disclaimer */}
                        <p className="text-xs text-slate-600 mt-0.5">
                          Statements flagged for human review. No conclusion is made about who is truthful.
                        </p>
                      </div>
                    </div>

                    <div className="flex items-center space-x-3">
                      <div className="px-3.5 py-1.5 rounded-lg bg-red-50 border border-red-200 text-center min-w-[110px]">
                        <div className="text-xs text-slate-500 font-medium">Contradictions</div>
                        <div className="text-lg font-extrabold text-contradiction leading-tight">
                          {deduplicatedContradictions.filter(c => c.classification === 'CONTRADICTION').length}
                        </div>
                      </div>

                      <div className="px-3.5 py-1.5 rounded-lg bg-emerald-50 border border-emerald-200 text-center min-w-[110px]">
                        <div className="text-xs text-slate-500 font-medium">Supporting Pairs</div>
                        <div className="text-lg font-extrabold text-emerald-700 leading-tight">
                          {deduplicatedContradictions.filter(c => c.classification === 'ENTAILMENT').length}
                        </div>
                      </div>
                    </div>
                  </div>

                  {analysisNotice && (
                    <div className="p-3 bg-amber-50 border border-amber-200 rounded-lg text-xs text-amber-900 flex items-center space-x-2">
                      <AlertTriangle className="w-4 h-4 text-amber-600 shrink-0" />
                      <span>{analysisNotice}</span>
                    </div>
                  )}

                  <div className="pt-2 border-t border-slate-100 flex items-center justify-between text-[11px] text-slate-500">
                    <div className="flex items-center space-x-1.5">
                      <Sparkles className="w-3.5 h-3.5 text-brand-900" />
                      <span>Engine: <strong>{engineUsed}</strong></span>
                    </div>
                    <span>Showing top contradictions sorted by confidence</span>
                  </div>
                </div>

                {/* Contradictions List */}
                {deduplicatedContradictions.filter(c => c.classification === 'CONTRADICTION').length === 0 ? (
                  <div className="card p-10 bg-white text-center space-y-3 border border-slate-200">
                    <CheckCircle2 className="w-10 h-10 text-emerald-600 mx-auto" />
                    <h4 className="text-base font-bold text-slate-900">No Direct Contradictions Detected</h4>
                    <p className="text-xs text-slate-500 max-w-sm mx-auto">
                      {deduplicatedContradictions.filter(c => c.classification === 'ENTAILMENT').length > 0
                        ? `No direct conflicts detected between statements. Found ${deduplicatedContradictions.filter(c => c.classification === 'ENTAILMENT').length} corroborating / supporting observation${deduplicatedContradictions.filter(c => c.classification === 'ENTAILMENT').length === 1 ? '' : 's'} detailed below.`
                        : 'All compared statements are mutually supportive or neutral based on temporal and subject rules.'}
                    </p>
                  </div>
                ) : (
                  deduplicatedContradictions
                    .filter(c => c.classification === 'CONTRADICTION')
                    .map((c, idx) => (
                    <div
                      key={c.id || idx}
                      className="card p-5 bg-white border border-red-200 shadow-subtle space-y-4"
                    >
                      {/* Badge & Confidence Bar */}
                      <div className="flex flex-col sm:flex-row justify-between items-start sm:items-center gap-2 border-b border-slate-100 pb-3">
                        <div className="flex items-center space-x-2">
                          <span className="w-2.5 h-2.5 rounded-full bg-contradiction"></span>
                          <span className="text-xs font-bold uppercase tracking-wider text-contradiction">
                            Contradiction #{idx + 1}
                          </span>
                          <span className="text-[10px] font-semibold bg-slate-100 text-slate-700 px-2 py-0.5 rounded border border-slate-200">
                            {c.engineUsed || 'Rules'}
                          </span>
                        </div>

                        {/* Dynamic Progress Bar Confidence */}
                        <div className="flex items-center space-x-3 w-full sm:w-auto">
                          <div className="w-32 bg-slate-100 h-2.5 rounded-full overflow-hidden">
                            <div
                              className="bg-red-600 h-full rounded-full transition-all duration-500"
                              style={{ width: `${Math.round(c.confidenceScore * 100)}%` }}
                            ></div>
                          </div>
                          <span className="text-xs font-extrabold text-red-700 whitespace-nowrap">
                            {Math.round(c.confidenceScore * 100)}% Confidence
                          </span>
                        </div>
                      </div>

                      {/* Stacked Conflicting Statements with VS Divider */}
                      <div className="grid grid-cols-1 md:grid-cols-11 gap-3 items-center text-xs">
                        {/* Sentence 1 */}
                        <div className="md:col-span-5 p-3.5 bg-red-50/60 rounded-xl border border-red-200/80 space-y-1">
                          <span className="font-semibold text-slate-900 block text-[11px]">Statement Claim A</span>
                          <p className="text-slate-800 leading-relaxed font-medium">"{c.sourceSentence}"</p>
                        </div>

                        {/* VS Divider */}
                        <div className="md:col-span-1 text-center font-extrabold text-xs text-slate-400 py-1">
                          <span className="bg-slate-100 border border-slate-200 px-2 py-1 rounded-full">VS</span>
                        </div>

                        {/* Sentence 2 */}
                        <div className="md:col-span-5 p-3.5 bg-red-50/60 rounded-xl border border-red-200/80 space-y-1">
                          <span className="font-semibold text-slate-900 block text-[11px]">Statement Claim B</span>
                          <p className="text-slate-800 leading-relaxed font-medium">"{c.targetSentence}"</p>
                        </div>
                      </div>

                      {/* Plain English Explanation Box */}
                      <div className="p-3 bg-slate-50 border border-slate-200/90 rounded-lg text-xs space-y-1">
                        <span className="text-[11px] font-bold uppercase tracking-wider text-slate-500 block">
                          Plain-English Explanation:
                        </span>
                        <p className="text-slate-700 leading-relaxed">{c.explanation}</p>
                      </div>
                    </div>
                  ))
                )}

                {/* Supporting / Corroborating Observations */}
                {deduplicatedContradictions.filter(c => c.classification === 'ENTAILMENT').length > 0 && (
                  <div className="pt-4 space-y-3">
                    <div className="flex items-center space-x-2 text-xs font-bold text-slate-700 uppercase tracking-wider">
                      <CheckCircle2 className="w-4 h-4 text-emerald-600" />
                      <span>Supporting & Corroborating Observations</span>
                    </div>

                    {deduplicatedContradictions
                      .filter(c => c.classification === 'ENTAILMENT')
                      .map((s, idx) => (
                        <div key={s.id || idx} className="card p-4 bg-emerald-50/40 border border-emerald-200/80 space-y-2 text-xs">
                          <div className="flex justify-between items-center text-emerald-900 font-bold">
                            <div className="flex items-center space-x-2">
                              <span>Corroboration #{idx + 1}</span>
                              <span className="text-[10px] font-semibold bg-emerald-100/90 text-emerald-800 px-2 py-0.5 rounded border border-emerald-200">
                                {s.engineUsed || 'Rules'}
                              </span>
                            </div>
                            <span className="text-[11px] bg-emerald-100 px-2 py-0.5 rounded text-emerald-800">
                              {Math.round(s.confidenceScore * 100)}% Confidence
                            </span>
                          </div>
                          <p className="text-slate-700">{s.explanation}</p>
                        </div>
                      ))}
                  </div>
                )}
              </div>
            )}

            {/* TAB 3: TIMELINE */}
            {workspaceTab === 'timeline' && (
              <div className="space-y-6 animate-fade-in">
                {timelineEvents.length === 0 ? (
                  <div className="card p-10 bg-white text-center space-y-3 border border-slate-200">
                    <Clock className="w-10 h-10 text-slate-400 mx-auto" />
                    <h4 className="text-base font-bold text-slate-900">No Timeline Events Extracted</h4>
                    <p className="text-xs text-slate-500 max-w-sm mx-auto">
                      Run analysis to automatically reconstruct the chronological event sequence from witness testimonies.
                    </p>
                  </div>
                ) : (
                  <div className="card p-6 bg-white border border-slate-200">
                    <div className="relative border-l-2 border-slate-200 ml-4 pl-6 space-y-6">
                      {timelineEvents.map((t, idx) => (
                        <div key={t.id || idx} className="relative group">
                          {/* Dot on vertical line */}
                          <div
                            className={`absolute -left-[31px] top-1 w-4 h-4 rounded-full border-2 bg-white ${
                              t.hasConflict
                                ? 'border-contradiction bg-red-500 ring-4 ring-red-100'
                                : 'border-brand-900 bg-brand-900'
                            }`}
                          ></div>

                          <div className="space-y-1">
                            <div className="flex flex-wrap items-center gap-2">
                              <span className="font-mono text-xs font-extrabold text-slate-900 bg-slate-100 px-2 py-0.5 rounded">
                                {t.eventTime}
                              </span>
                              <span className="text-xs font-semibold text-slate-700">{toTitleCase(t.speakerName)}</span>
                              <span className="text-xs text-slate-400">&bull; {t.location}</span>

                              {t.hasConflict && (
                                <span className="badge bg-contradiction text-white font-bold text-[10px] animate-pulse">
                                  Conflict
                                </span>
                              )}

                              {t.isTimeUnclear && (
                                <span className="badge bg-amber-100 text-amber-900 border border-amber-300 font-semibold text-[10px]">
                                  Warning: Time Unspecified
                                </span>
                              )}
                            </div>

                            <p className="text-xs text-slate-600 leading-relaxed font-normal">{t.description}</p>

                            {t.conflictNotes && (
                              <p className="text-[11px] font-semibold text-contradiction bg-red-50 p-2 rounded border border-red-200">
                                {t.conflictNotes}
                              </p>
                            )}
                          </div>
                        </div>
                      ))}
                    </div>
                  </div>
                )}
              </div>
            )}

            {/* TAB 4: CONSISTENCY */}
            {workspaceTab === 'consistency' && (
              <div className="space-y-6 animate-fade-in">
                {consistencyResults.length === 0 ? (
                  <div className="card p-10 bg-white text-center space-y-3 border border-slate-200">
                    <GitCompare className="w-10 h-10 text-slate-400 mx-auto" />
                    <h4 className="text-base font-bold text-slate-900">No Multi-Statement Witnesses</h4>
                    <p className="text-xs text-slate-500 max-w-sm mx-auto">
                      Consistency analysis requires at least 2 statements recorded from the same speaker to evaluate testimony drift.
                    </p>
                  </div>
                ) : (
                  consistencyResults.map((cr, idx) => {
                    const changed = JSON.parse(cr.changedDetailsJson || '[]');
                    const introduced = JSON.parse(cr.newFactsJson || '[]');
                    const omitted = JSON.parse(cr.omittedFactsJson || '[]');

                    return (
                      <div key={cr.id || idx} className="card p-6 bg-white border border-slate-200 space-y-6">
                        {/* Header & Gauge */}
                        <div className="flex flex-col sm:flex-row justify-between items-start sm:items-center gap-4 border-b border-slate-100 pb-4">
                          <div>
                            <h3 className="text-lg font-bold text-slate-900">
                              {toTitleCase(cr.speakerName)}'s statements show {Math.round(cr.consistencyScore)}% consistency
                            </h3>
                            <p className="text-xs text-slate-500 mt-0.5">
                              Synthesized across {cr.statementCount} testimonies recorded at different intervals.
                            </p>
                          </div>

                          {/* Large Bar Gauge */}
                          <div className="w-full sm:w-48 space-y-1">
                            <div className="flex justify-between text-xs font-bold">
                              <span>Consistency</span>
                              <span className="text-brand-900">{Math.round(cr.consistencyScore)}%</span>
                            </div>
                            <div className="w-full bg-slate-100 h-3 rounded-full overflow-hidden">
                              <div
                                className="bg-brand-900 h-full rounded-full transition-all duration-700"
                                style={{ width: `${cr.consistencyScore}%` }}
                              ></div>
                            </div>
                          </div>
                        </div>

                        {/* Three Simple Bullet Lists */}
                        <div className="grid grid-cols-1 md:grid-cols-3 gap-6 text-xs">
                          {/* List 1: Changed */}
                          <div className="p-4 bg-amber-50/70 border border-amber-200/80 rounded-xl space-y-2">
                            <h4 className="font-bold text-amber-900 text-xs uppercase tracking-wider">
                              Changed Details
                            </h4>
                            <ul className="space-y-1.5 text-slate-700 list-disc list-inside">
                              {changed.map((item, i) => (
                                <li key={i}>{item}</li>
                              ))}
                            </ul>
                          </div>

                          {/* List 2: New Facts */}
                          <div className="p-4 bg-blue-50/70 border border-blue-200/80 rounded-xl space-y-2">
                            <h4 className="font-bold text-blue-900 text-xs uppercase tracking-wider">
                              Newly Introduced Facts
                            </h4>
                            <ul className="space-y-1.5 text-slate-700 list-disc list-inside">
                              {introduced.map((item, i) => (
                                <li key={i}>{item}</li>
                              ))}
                            </ul>
                          </div>

                          {/* List 3: Omitted */}
                          <div className="p-4 bg-slate-50 border border-slate-200 rounded-xl space-y-2">
                            <h4 className="font-bold text-slate-900 text-xs uppercase tracking-wider">
                              Omitted Facts
                            </h4>
                            <ul className="space-y-1.5 text-slate-700 list-disc list-inside">
                              {omitted.map((item, i) => (
                                <li key={i}>{item}</li>
                              ))}
                            </ul>
                          </div>
                        </div>
                      </div>
                    );
                  })
                )}
              </div>
            )}

            {/* TAB 5: CASE REPORTS & DOSSIER */}
            {workspaceTab === 'reports' && (
              <div className="space-y-6 animate-fade-in">
                {/* Generation Card */}
                <div className="card p-6 bg-white border border-slate-200 flex flex-col sm:flex-row justify-between items-start sm:items-center gap-4">
                  <div className="space-y-1">
                    <div className="flex items-center space-x-2">
                      <FileText className="w-5 h-5 text-brand-900" />
                      <h3 className="text-base font-bold text-slate-900">Evidentiary Case Dossier (PDF)</h3>
                      <span className="px-2 py-0.5 rounded text-[10px] font-semibold bg-emerald-100 text-emerald-800">
                        Court-Ready
                      </span>
                    </div>
                    <p className="text-xs text-slate-600 max-w-xl leading-relaxed">
                      Generates a formal, unalterable PDF dossier containing case metadata, dual-language witness testimonies (with neural translations), contradiction matrices, chronological timeline, longitudinal consistency analysis, and formal supervisory sign-off fields.
                    </p>
                  </div>

                  <button
                    onClick={handleExportPdf}
                    disabled={generatingReport || statements.length === 0}
                    className="btn-primary text-xs space-x-2 shrink-0 py-2.5 px-4 shadow-sm"
                    id="generate-pdf-report-btn"
                  >
                    <Download className="w-4 h-4 text-brand-200" />
                    <span>{generatingReport ? 'Compiling Dossier...' : 'Generate New PDF Dossier'}</span>
                  </button>
                </div>

                {/* Generated Reports Ledger */}
                <div className="card bg-white border border-slate-200 overflow-hidden">
                  <div className="p-4 border-b border-slate-100 flex items-center justify-between">
                    <div>
                      <h4 className="text-sm font-bold text-slate-900">Archived Case Reports</h4>
                      <p className="text-xs text-slate-500">Every exported dossier is cryptographically registered and permanently logged.</p>
                    </div>
                    <button
                      onClick={() => loadCaseReports(selectedCase.id)}
                      className="text-xs font-semibold text-brand-900 hover:text-brand-700"
                    >
                      Refresh
                    </button>
                  </div>

                  {reportsLoading ? (
                    <div className="p-8 text-center space-y-3">
                      <div className="h-6 skeleton w-1/3 mx-auto"></div>
                      <div className="h-4 skeleton w-1/2 mx-auto"></div>
                    </div>
                  ) : caseReports.length === 0 ? (
                    <div className="p-10 text-center space-y-3">
                      <FileText className="w-10 h-10 text-slate-300 mx-auto" />
                      <h5 className="text-sm font-bold text-slate-800">No Reports Generated Yet</h5>
                      <p className="text-xs text-slate-500 max-w-md mx-auto">
                        Click "Generate New PDF Dossier" above to compile the full analysis into a court-admissible PDF document.
                      </p>
                    </div>
                  ) : (
                    <div className="overflow-x-auto">
                      <table className="w-full text-left text-xs">
                        <thead className="bg-slate-50 text-slate-700 font-semibold border-b border-slate-200">
                          <tr>
                            <th className="px-4 py-3">Report Title</th>
                            <th className="px-4 py-3">File Name</th>
                            <th className="px-4 py-3">Generated By</th>
                            <th className="px-4 py-3">Timestamp</th>
                            <th className="px-4 py-3">Size</th>
                            <th className="px-4 py-3 text-right">Action</th>
                          </tr>
                        </thead>
                        <tbody className="divide-y divide-slate-100 text-slate-600">
                          {caseReports.map((r) => (
                            <tr key={r.id} className="hover:bg-slate-50/70 transition-colors">
                              <td className="px-4 py-3 font-semibold text-slate-900">{r.reportTitle}</td>
                              <td className="px-4 py-3 font-mono text-[11px] text-brand-900">{r.fileName}</td>
                              <td className="px-4 py-3">{toTitleCase(r.generatedByName || 'Investigator')}</td>
                              <td className="px-4 py-3">
                                {r.createdAt ? new Date(r.createdAt).toLocaleString() : 'Just now'}
                              </td>
                              <td className="px-4 py-3">
                                {r.fileSizeBytes ? `${Math.round(r.fileSizeBytes / 1024)} KB` : 'N/A'}
                              </td>
                              <td className="px-4 py-3 text-right">
                                <button
                                  onClick={handleExportPdf}
                                  className="inline-flex items-center space-x-1 px-2.5 py-1 text-xs font-semibold text-brand-900 bg-brand-50 hover:bg-brand-100 rounded border border-brand-200 transition-colors"
                                  title="Download this PDF dossier"
                                >
                                  <Download className="w-3.5 h-3.5" />
                                  <span>Download</span>
                                </button>
                              </td>
                            </tr>
                          ))}
                        </tbody>
                      </table>
                    </div>
                  )}
                </div>
              </div>
            )}
          </div>
        )}
      </main>

      {/* NEW CASE MODAL */}
      {showNewCaseModal && (
        <div className="fixed inset-0 z-50 bg-slate-900/60 backdrop-blur-sm flex items-center justify-center p-4 animate-fade-in">
          <div className="card bg-white max-w-md w-full p-6 space-y-5 shadow-elevated border border-slate-200">
            <div className="flex justify-between items-center border-b border-slate-100 pb-3">
              <h3 className="text-base font-bold text-slate-900">Create New Case File</h3>
              <button
                onClick={() => setShowNewCaseModal(false)}
                className="text-slate-400 hover:text-slate-600"
              >
                <X className="w-4 h-4" />
              </button>
            </div>

            {caseError && (
              <div className="p-3 bg-red-50 border border-red-200 rounded-lg text-xs text-red-800">
                {caseError}
              </div>
            )}

            <form onSubmit={handleCreateCase} className="space-y-4">
              <div>
                <label className="block text-xs font-semibold uppercase tracking-wider text-slate-700 mb-1">
                  Case Title
                </label>
                <input
                  type="text"
                  required
                  placeholder="e.g. Unauthorized Access to Finance Server Room"
                  value={newCaseTitle}
                  onChange={(e) => setNewCaseTitle(e.target.value)}
                  className="input-field"
                  id="case-title-input"
                />
              </div>

              <div>
                <label className="block text-xs font-semibold uppercase tracking-wider text-slate-700 mb-1">
                  Incident Date
                </label>
                <input
                  type="date"
                  value={newCaseDate}
                  onChange={(e) => setNewCaseDate(e.target.value)}
                  className="input-field"
                />
              </div>

              <div>
                <label className="block text-xs font-semibold uppercase tracking-wider text-slate-700 mb-1">
                  Description / Overview
                </label>
                <textarea
                  rows={3}
                  placeholder="Provide incident context and background facts..."
                  value={newCaseDesc}
                  onChange={(e) => setNewCaseDesc(e.target.value)}
                  className="input-field"
                ></textarea>
              </div>

              <button
                type="submit"
                disabled={creatingCase}
                className="btn-primary w-full py-2.5 text-sm"
                id="save-case-btn"
              >
                {creatingCase ? 'Creating Case Record...' : 'Open Case File'}
              </button>
            </form>
          </div>
        </div>
      )}

      {/* EDIT CASE MODAL */}
      {showEditCaseModal && (
        <div className="fixed inset-0 z-50 bg-slate-900/60 backdrop-blur-sm flex items-center justify-center p-4 animate-fade-in">
          <div className="card bg-white max-w-md w-full p-6 space-y-5 shadow-elevated border border-slate-200">
            <div className="flex justify-between items-center border-b border-slate-100 pb-3">
              <h3 className="text-base font-bold text-slate-900">Edit Case Information</h3>
              <button
                onClick={() => setShowEditCaseModal(false)}
                className="text-slate-400 hover:text-slate-600"
              >
                <X className="w-4 h-4" />
              </button>
            </div>

            {editCaseError && (
              <div className="p-3 bg-red-50 border border-red-200 rounded-lg text-xs text-red-800">
                {editCaseError}
              </div>
            )}

            <form onSubmit={handleSaveEditCase} className="space-y-4">
              <div>
                <label className="block text-xs font-semibold uppercase tracking-wider text-slate-700 mb-1">
                  Case Title
                </label>
                <input
                  type="text"
                  required
                  value={editCaseTitle}
                  onChange={(e) => setEditCaseTitle(e.target.value)}
                  className="input-field"
                  id="edit-case-title-input"
                />
              </div>

              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="block text-xs font-semibold uppercase tracking-wider text-slate-700 mb-1">
                    Incident Date
                  </label>
                  <input
                    type="date"
                    value={editCaseDate}
                    onChange={(e) => setEditCaseDate(e.target.value)}
                    className="input-field"
                  />
                </div>

                <div>
                  <label className="block text-xs font-semibold uppercase tracking-wider text-slate-700 mb-1">
                    Case Status
                  </label>
                  <select
                    value={editCaseStatus}
                    onChange={(e) => setEditCaseStatus(e.target.value)}
                    className="input-field"
                    id="edit-case-status-select"
                  >
                    <option value="OPEN">Open</option>
                    <option value="UNDER_REVIEW">Under Review</option>
                    <option value="CLOSED">Closed</option>
                  </select>
                </div>
              </div>

              <div>
                <label className="block text-xs font-semibold uppercase tracking-wider text-slate-700 mb-1">
                  Description / Overview
                </label>
                <textarea
                  rows={3}
                  value={editCaseDesc}
                  onChange={(e) => setEditCaseDesc(e.target.value)}
                  className="input-field"
                ></textarea>
              </div>

              <button
                type="submit"
                disabled={updatingCase}
                className="btn-primary w-full py-2.5 text-sm"
                id="update-case-btn"
              >
                {updatingCase ? 'Saving Changes...' : 'Save Case Updates'}
              </button>
            </form>
          </div>
        </div>
      )}

      {/* DELETE CASE CONFIRMATION MODAL */}
      {showDeleteCaseModal && caseToDelete && (
        <div className="fixed inset-0 z-50 bg-slate-900/60 backdrop-blur-sm flex items-center justify-center p-4 animate-fade-in">
          <div className="card bg-white max-w-sm w-full p-6 space-y-4 shadow-elevated border border-slate-200">
            <div className="w-12 h-12 rounded-full bg-red-100 text-red-600 flex items-center justify-center mx-auto">
              <AlertTriangle className="w-6 h-6" />
            </div>
            <div className="text-center space-y-1">
              <h3 className="text-base font-bold text-slate-900">Delete Case File?</h3>
              <p className="text-xs text-slate-600 leading-relaxed">
                Are you sure you want to permanently delete <strong className="text-slate-900">{caseToDelete.caseNumber}</strong> ({caseToDelete.title})? All recorded testimonies, contradictions, and timeline events will be removed.
              </p>
            </div>
            <div className="flex space-x-3 pt-2">
              <button
                type="button"
                onClick={() => setShowDeleteCaseModal(false)}
                className="btn-secondary w-1/2 py-2 text-xs"
              >
                Cancel
              </button>
              <button
                type="button"
                disabled={deletingCase}
                onClick={handleConfirmDeleteCase}
                className="btn-danger w-1/2 py-2 text-xs"
                id="confirm-delete-case-btn"
              >
                {deletingCase ? 'Deleting...' : 'Delete Case'}
              </button>
            </div>
          </div>
        </div>
      )}

      {/* ADD STATEMENT MODAL (FOUR CLEAR ICON BUTTONS & ONE-LINE HINTS) */}
      {showAddStatementModal && (
        <div className="fixed inset-0 z-50 bg-slate-900/60 backdrop-blur-sm flex items-center justify-center p-4 animate-fade-in">
          <div className="card bg-white max-w-2xl w-full p-6 space-y-5 shadow-elevated border border-slate-200">
            <div className="flex justify-between items-center border-b border-slate-100 pb-3">
              <h3 className="text-base font-bold text-slate-900">Add Testimony Statement</h3>
              <button
                onClick={() => setShowAddStatementModal(false)}
                className="text-slate-400 hover:text-slate-600"
              >
                <X className="w-4 h-4" />
              </button>
            </div>

            {/* FOUR CLEARLY LABELED ICON BUTTONS AT TOP PER USER SPEC */}
            <div className="grid grid-cols-2 sm:grid-cols-4 gap-2.5">
              {/* Option 1: Type */}
              <button
                type="button"
                onClick={() => setInputMode('type')}
                className={`p-3 rounded-xl border text-left transition-all ${
                  inputMode === 'type'
                    ? 'border-brand-900 bg-brand-50/60 ring-2 ring-brand-900/20'
                    : 'border-slate-200 hover:border-slate-300 bg-white'
                }`}
                id="input-mode-type"
              >
                <FileText className={`w-5 h-5 mb-1 ${inputMode === 'type' ? 'text-brand-900' : 'text-slate-500'}`} />
                <div className="text-xs font-bold text-slate-900">Type</div>
                <div className="text-[10px] text-slate-500 mt-0.5 leading-tight">Type or paste text</div>
              </button>

              {/* Option 2: Upload File */}
              <button
                type="button"
                onClick={() => setInputMode('file')}
                className={`p-3 rounded-xl border text-left transition-all ${
                  inputMode === 'file'
                    ? 'border-brand-900 bg-brand-50/60 ring-2 ring-brand-900/20'
                    : 'border-slate-200 hover:border-slate-300 bg-white'
                }`}
                id="input-mode-file"
              >
                <Upload className={`w-5 h-5 mb-1 ${inputMode === 'file' ? 'text-brand-900' : 'text-slate-500'}`} />
                <div className="text-xs font-bold text-slate-900">Upload File</div>
                <div className="text-[10px] text-slate-500 mt-0.5 leading-tight">Upload PDF, Word or text file</div>
              </button>

              {/* Option 3: Upload Audio */}
              <button
                type="button"
                onClick={() => setInputMode('audio')}
                className={`p-3 rounded-xl border text-left transition-all ${
                  inputMode === 'audio'
                    ? 'border-brand-900 bg-brand-50/60 ring-2 ring-brand-900/20'
                    : 'border-slate-200 hover:border-slate-300 bg-white'
                }`}
                id="input-mode-audio"
              >
                <Music className={`w-5 h-5 mb-1 ${inputMode === 'audio' ? 'text-brand-900' : 'text-slate-500'}`} />
                <div className="text-xs font-bold text-slate-900">Upload Audio</div>
                <div className="text-[10px] text-slate-500 mt-0.5 leading-tight">Upload a recorded audio file</div>
              </button>

              {/* Option 4: Record Voice */}
              <button
                type="button"
                onClick={() => setInputMode('voice')}
                className={`p-3 rounded-xl border text-left transition-all ${
                  inputMode === 'voice'
                    ? 'border-brand-900 bg-brand-50/60 ring-2 ring-brand-900/20'
                    : 'border-slate-200 hover:border-slate-300 bg-white'
                }`}
                id="input-mode-voice"
              >
                <Mic className={`w-5 h-5 mb-1 ${inputMode === 'voice' ? 'text-brand-900' : 'text-slate-500'}`} />
                <div className="text-xs font-bold text-slate-900">Record Voice</div>
                <div className="text-[10px] text-slate-500 mt-0.5 leading-tight">Speak now and we'll transcribe it live</div>
              </button>
            </div>

            {/* Input Action Banners for File/Audio/Voice */}
            {inputMode === 'file' && (
              <div className="p-3.5 bg-slate-50 border border-slate-200 rounded-lg text-xs space-y-2">
                <span className="font-semibold block text-slate-700">Choose Document (.txt, .pdf, .docx):</span>
                <input
                  type="file"
                  accept=".txt,.pdf,.docx,.doc"
                  onChange={handleFileUpload}
                  disabled={uploadProcessing}
                  className="block w-full text-xs text-slate-500 file:mr-4 file:py-1.5 file:px-3 file:rounded-lg file:border-0 file:text-xs file:font-semibold file:bg-brand-900 file:text-white hover:file:bg-brand-950 cursor-pointer disabled:opacity-50"
                  id="file-upload-input"
                />
                {uploadProcessing && (
                  <div className="flex items-center space-x-2 text-[11px] text-brand-900 bg-brand-50 p-2 rounded border border-brand-200">
                    <div className="w-3.5 h-3.5 border-2 border-brand-900 border-t-transparent rounded-full animate-spin shrink-0"></div>
                    <span className="font-semibold">{uploadStatus || 'Extracting text from document...'}</span>
                  </div>
                )}
                {!uploadProcessing && uploadStatus && (
                  <div className="text-[11px] text-emerald-800 font-semibold bg-emerald-50 p-2 rounded border border-emerald-200 flex items-center space-x-1.5">
                    <CheckCircle2 className="w-3.5 h-3.5 text-emerald-600 shrink-0" />
                    <span>{uploadStatus}</span>
                  </div>
                )}
              </div>
            )}

            {inputMode === 'audio' && (
              <div className="p-3.5 bg-slate-50 border border-slate-200 rounded-lg text-xs space-y-2">
                <span className="font-semibold block text-slate-700">Choose Audio Recording (.mp3, .wav, .m4a):</span>
                <input
                  type="file"
                  accept=".mp3,.wav,.m4a"
                  onChange={handleAudioUpload}
                  disabled={uploadProcessing}
                  className="block w-full text-xs text-slate-500 file:mr-4 file:py-1.5 file:px-3 file:rounded-lg file:border-0 file:text-xs file:font-semibold file:bg-brand-900 file:text-white hover:file:bg-brand-950 cursor-pointer disabled:opacity-50"
                  id="audio-upload-input"
                />
                {uploadProcessing && (
                  <div className="flex items-center space-x-2 text-[11px] text-amber-900 bg-amber-50 p-2 rounded border border-amber-200">
                    <div className="w-3.5 h-3.5 border-2 border-amber-800 border-t-transparent rounded-full animate-spin shrink-0"></div>
                    <span className="font-semibold">Transcribing audio, this may take a minute...</span>
                  </div>
                )}
                {!uploadProcessing && uploadStatus && (
                  <div className="text-[11px] text-emerald-800 font-semibold bg-emerald-50 p-2 rounded border border-emerald-200 flex items-center space-x-1.5">
                    <CheckCircle2 className="w-3.5 h-3.5 text-emerald-600 shrink-0" />
                    <span>{uploadStatus}</span>
                  </div>
                )}
              </div>
            )}

            {inputMode === 'voice' && (
              <div className="p-3.5 bg-slate-50 border border-slate-200 rounded-lg text-xs flex items-center justify-between">
                <div>
                  <span className="font-semibold text-slate-900 block">Microphone Dictation:</span>
                  <p className="text-[11px] text-slate-500">Transcribes continuously into the textarea below</p>
                </div>
                <button
                  type="button"
                  onClick={handleToggleVoiceRecording}
                  className={`inline-flex items-center space-x-1.5 px-3 py-1.5 rounded-lg text-xs font-semibold ${
                    isRecording
                      ? 'bg-red-600 text-white animate-pulse'
                      : 'bg-brand-900 text-white hover:bg-brand-950'
                  }`}
                  id="voice-dictate-btn"
                >
                  {isRecording ? <MicOff className="w-3.5 h-3.5" /> : <Mic className="w-3.5 h-3.5" />}
                  <span>{isRecording ? 'Stop Recording' : 'Start Speaking'}</span>
                </button>
              </div>
            )}

            {statementError && (
              <div className="p-3 bg-red-50 border border-red-200 rounded-lg text-xs text-red-800">
                {statementError}
              </div>
            )}

            {/* Metadata Fields */}
            <form onSubmit={handleSaveStatement} className="space-y-4">
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
                <div>
                  <label className="block text-xs font-semibold uppercase tracking-wider text-slate-700 mb-1">
                    Speaker Full Name
                  </label>
                  <input
                    type="text"
                    required
                    placeholder="e.g. henry / Officer Henderson"
                    value={speakerName}
                    onChange={(e) => setSpeakerName(e.target.value)}
                    className="input-field"
                    id="speaker-name-input"
                  />
                  <p className="text-[10px] text-slate-400 mt-0.5">
                    Saved raw as typed; automatically displayed in Title Case across the UI and PDF.
                  </p>
                </div>

                <div>
                  <label className="block text-xs font-semibold uppercase tracking-wider text-slate-700 mb-1">
                    Speaker Role
                  </label>
                  <select
                    value={speakerRole}
                    onChange={(e) => setSpeakerRole(e.target.value)}
                    className="input-field"
                    id="speaker-role-select"
                  >
                    <option value="WITNESS">Witness</option>
                    <option value="ACCUSED">Accused</option>
                    <option value="COMPLAINANT">Complainant</option>
                    <option value="OTHER">Other</option>
                  </select>
                </div>
              </div>

              <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
                <div>
                  <label className="block text-xs font-semibold uppercase tracking-wider text-slate-700 mb-1">
                    Statement Date
                  </label>
                  <input
                    type="date"
                    value={statementDate}
                    onChange={(e) => setStatementDate(e.target.value)}
                    className="input-field"
                  />
                </div>

                <div>
                  <label className="block text-xs font-semibold uppercase tracking-wider text-slate-700 mb-1">
                    Statement Time
                  </label>
                  <input
                    type="time"
                    value={statementTime}
                    onChange={(e) => setStatementTime(e.target.value)}
                    className="input-field"
                  />
                </div>

                <div>
                  <label className="block text-xs font-semibold uppercase tracking-wider text-slate-700 mb-1">
                    Language
                  </label>
                  <select
                    value={language}
                    onChange={(e) => setLanguage(e.target.value)}
                    className="input-field"
                    id="statement-lang-select"
                  >
                    <option value="en">English</option>
                    <option value="ta">Tamil</option>
                  </select>
                </div>
              </div>

              {/* Textarea for Review */}
              <div>
                <div className="flex justify-between items-center mb-1">
                  <label className="block text-xs font-semibold uppercase tracking-wider text-slate-700">
                    Statement Testimony Text (Review Before Saving)
                  </label>
                  <span className="text-[11px] text-slate-400 font-mono">
                    {statementText ? statementText.trim().split(/\s+/).filter(Boolean).length : 0} words
                  </span>
                </div>
                <textarea
                  rows={4}
                  required
                  placeholder="Review or edit testimony text here before saving..."
                  value={statementText}
                  onChange={(e) => setStatementText(e.target.value)}
                  className="input-field font-sans"
                  id="statement-text-input"
                ></textarea>
              </div>

              <div className="pt-2">
                <button
                  type="submit"
                  disabled={savingStatement || !statementText.trim() || uploadProcessing}
                  className="btn-primary w-full py-2.5 text-sm"
                  id="save-statement-btn"
                >
                  {savingStatement
                    ? 'Recording Statement to Case...'
                    : uploadProcessing
                    ? 'Processing Media File...'
                    : 'Save Statement to Evidence'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* EDIT STATEMENT MODAL */}
      {showEditStatementModal && (
        <div className="fixed inset-0 z-50 bg-slate-900/60 backdrop-blur-sm flex items-center justify-center p-4 animate-fade-in">
          <div className="card bg-white max-w-xl w-full p-6 space-y-5 shadow-elevated border border-slate-200">
            <div className="flex justify-between items-center border-b border-slate-100 pb-3">
              <h3 className="text-base font-bold text-slate-900">Edit Testimony Statement</h3>
              <button
                onClick={() => setShowEditStatementModal(false)}
                className="text-slate-400 hover:text-slate-600"
              >
                <X className="w-4 h-4" />
              </button>
            </div>

            {editStatementError && (
              <div className="p-3 bg-red-50 border border-red-200 rounded-lg text-xs text-red-800">
                {editStatementError}
              </div>
            )}

            <form onSubmit={handleSaveEditStatement} className="space-y-4">
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
                <div>
                  <label className="block text-xs font-semibold uppercase tracking-wider text-slate-700 mb-1">
                    Speaker Full Name
                  </label>
                  <input
                    type="text"
                    required
                    value={editSpeakerName}
                    onChange={(e) => setEditSpeakerName(e.target.value)}
                    className="input-field"
                    id="edit-speaker-name-input"
                  />
                </div>

                <div>
                  <label className="block text-xs font-semibold uppercase tracking-wider text-slate-700 mb-1">
                    Speaker Role
                  </label>
                  <select
                    value={editSpeakerRole}
                    onChange={(e) => setEditSpeakerRole(e.target.value)}
                    className="input-field"
                    id="edit-speaker-role-select"
                  >
                    <option value="WITNESS">Witness</option>
                    <option value="ACCUSED">Accused</option>
                    <option value="COMPLAINANT">Complainant</option>
                    <option value="OTHER">Other</option>
                  </select>
                </div>
              </div>

              <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
                <div>
                  <label className="block text-xs font-semibold uppercase tracking-wider text-slate-700 mb-1">
                    Statement Date
                  </label>
                  <input
                    type="date"
                    value={editStatementDate}
                    onChange={(e) => setEditStatementDate(e.target.value)}
                    className="input-field"
                  />
                </div>

                <div>
                  <label className="block text-xs font-semibold uppercase tracking-wider text-slate-700 mb-1">
                    Statement Time
                  </label>
                  <input
                    type="time"
                    value={editStatementTime}
                    onChange={(e) => setEditStatementTime(e.target.value)}
                    className="input-field"
                  />
                </div>
              </div>

              <div>
                <label className="block text-xs font-semibold uppercase tracking-wider text-slate-700 mb-1">
                  Testimony Statement Text
                </label>
                <textarea
                  rows={4}
                  required
                  value={editStatementText}
                  onChange={(e) => setEditStatementText(e.target.value)}
                  className="input-field font-sans"
                  id="edit-statement-text-input"
                ></textarea>
              </div>

              <div className="pt-2">
                <button
                  type="submit"
                  disabled={updatingStatement || !editStatementText.trim()}
                  className="btn-primary w-full py-2.5 text-sm"
                  id="update-statement-btn"
                >
                  {updatingStatement ? 'Saving Updates...' : 'Update Statement Record'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* DELETE STATEMENT CONFIRMATION MODAL */}
      {showDeleteStatementModal && statementToDelete && (
        <div className="fixed inset-0 z-50 bg-slate-900/60 backdrop-blur-sm flex items-center justify-center p-4 animate-fade-in">
          <div className="card bg-white max-w-sm w-full p-6 space-y-4 shadow-elevated border border-slate-200">
            <div className="w-12 h-12 rounded-full bg-red-100 text-red-600 flex items-center justify-center mx-auto">
              <Trash2 className="w-6 h-6" />
            </div>
            <div className="text-center space-y-1">
              <h3 className="text-base font-bold text-slate-900">Remove Testimony?</h3>
              <p className="text-xs text-slate-600 leading-relaxed">
                Remove statement by <strong className="text-slate-900">{toTitleCase(statementToDelete.speakerName)}</strong> from case evidence?
              </p>
            </div>
            <div className="flex space-x-3 pt-2">
              <button
                type="button"
                onClick={() => setShowDeleteStatementModal(false)}
                className="btn-secondary w-1/2 py-2 text-xs"
              >
                Cancel
              </button>
              <button
                type="button"
                disabled={deletingStatement}
                onClick={handleConfirmDeleteStatement}
                className="btn-danger w-1/2 py-2 text-xs"
                id="confirm-delete-statement-btn"
              >
                {deletingStatement ? 'Deleting...' : 'Delete'}
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
