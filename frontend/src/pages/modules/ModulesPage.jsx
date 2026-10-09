import React, { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import {
  Shield,
  CheckCircle2,
  Clock,
  ArrowRight,
  Sparkles,
  GitBranch,
  Languages,
  Calendar,
  UserCheck,
  Mic,
  FileText,
  Users,
  ScrollText,
  FileSpreadsheet,
  HelpCircle,
  Activity,
  Globe2,
  BarChart3,
  X,
  ExternalLink
} from 'lucide-react';
import { useAuth } from '../../context/AuthContext';
import AppNavbar from '../../components/common/AppNavbar';
import Navbar from '../../components/common/Navbar';

export default function ModulesPage() {
  const { isAuthenticated, isAdmin } = useAuth();
  const navigate = useNavigate();

  const [selectedUpcoming, setSelectedUpcoming] = useState(null);

  const availableModules = [
    {
      id: 'contradiction',
      title: 'Contradiction Detection',
      category: 'Core Engine',
      icon: GitBranch,
      desc: 'Deep syntactic, temporal, and spatial rule engine paired with multilingual transformer NLI for discrepancy arbitration.',
      path: '/investigator?tab=contradictions',
      actionLabel: 'Open Analysis Engine'
    },
    {
      id: 'translation',
      title: 'Multilingual Translation',
      category: 'Intelligence',
      icon: Languages,
      desc: 'Automatic neural translation from vernacular regional languages (Tamil) into English with dual original/translated testimony tracking.',
      path: '/investigator?tab=statements',
      actionLabel: 'View Testimonies'
    },
    {
      id: 'timeline',
      title: 'Timeline Builder',
      category: 'Reconstruction',
      icon: Calendar,
      desc: 'Multi-statement chronological event sequencing with automatic conflict tagging and unspecified time alerts.',
      path: '/investigator?tab=timeline',
      actionLabel: 'Open Chronology'
    },
    {
      id: 'consistency',
      title: 'Consistency Analysis',
      category: 'Witness Profiling',
      icon: UserCheck,
      desc: 'Longitudinal factual tracking of multi-interview testimonies with score computation, shifted claims, and omitted facts.',
      path: '/investigator?tab=consistency',
      actionLabel: 'View Consistency'
    },
    {
      id: 'input-modes',
      title: 'Voice and File Input',
      category: 'Data Intake',
      icon: Mic,
      desc: 'Direct audio testimony upload with Whisper transcription, Web Speech voice dictation, and PDF/DOCX document text extraction.',
      path: '/investigator?tab=statements',
      actionLabel: 'Intake Statement'
    },
    {
      id: 'reports',
      title: 'PDF Reports',
      category: 'Evidentiary Output',
      icon: FileText,
      desc: 'Court-admissible PDF investigative dossiers with full contradiction matrices, chronological timeline, and formal sign-offs.',
      path: '/investigator?tab=reports',
      actionLabel: 'Generate Dossier'
    },
    {
      id: 'user-management',
      title: 'User Management',
      category: 'Access Control',
      icon: Users,
      desc: 'Role-based access control (Admin & Investigator), secure investigator provisioning, temporary password issuance, and forced rotation.',
      path: isAdmin ? '/admin?tab=users' : '/admin',
      actionLabel: 'Manage Officers'
    },
    {
      id: 'audit-log',
      title: 'Audit Log',
      category: 'Compliance',
      icon: ScrollText,
      desc: 'Cryptographically consistent, tamper-evident log capturing logins, case modifications, analysis runs, and report exports.',
      path: isAdmin ? '/admin?tab=logs' : '/admin',
      actionLabel: 'View Audit Records'
    }
  ];

  const upcomingModules = [
    {
      id: 'evidence-cross-ref',
      title: 'Evidence Cross-Referencing',
      icon: FileSpreadsheet,
      badge: 'Future Phase',
      tagline: 'Physical and Digital Evidence Synthesis',
      description:
        'SLATED FOR FUTURE RELEASE: Automated linking between physical exhibits (CCTV footage, access badge logs, forensic digital artifacts) and witness statement timestamps. This module is intentionally decoupled from core verbal contradiction detection to maintain strict evidentiary chain-of-custody standards.'
    },
    {
      id: 'cross-exam-suggestions',
      title: 'Cross-Examination Suggestions',
      icon: HelpCircle,
      badge: 'Future Phase',
      tagline: 'Algorithmic Question Formulation',
      description:
        'SLATED FOR FUTURE RELEASE: Generative formulation of targeted interrogation questions based on detected discrepancies and shifted timelines. In accordance with ethical decision-support guidelines, this module requires specialized supervisory clearance before activation.'
    },
    {
      id: 'stress-tone',
      title: 'Stress and Tone Indicators',
      icon: Activity,
      badge: 'Future Phase',
      tagline: 'Acoustic Paralinguistic Evaluation',
      description:
        'SLATED FOR FUTURE RELEASE: Pitch variation, jitter, shimmer, and vocal hesitation markers extracted during audio testimony. To prevent behavioral bias in judicial proceedings, paralinguistic scoring is held in reserve pending formal validation protocols.'
    },
    {
      id: 'additional-languages',
      title: 'Additional Languages',
      icon: Globe2,
      badge: 'Future Phase',
      tagline: 'Expanded Indic Dialect Coverage',
      description:
        'SLATED FOR FUTURE RELEASE: Extension of the vernacular translation engine from Tamil to Hindi, Telugu, Kannada, Malayalam, and Bengali using scaled IndicTrans2 architectures.'
    },
    {
      id: 'advanced-analytics',
      title: 'Advanced Analytics',
      icon: BarChart3,
      badge: 'Future Phase',
      tagline: 'Cross-Case Behavioral Analytics',
      description:
        'SLATED FOR FUTURE RELEASE: Cross-jurisdictional syndicate mapping, longitudinal officer case resolution performance tracking, and macroscopic discrepancy heatmaps across multi-year institutional archives.'
    }
  ];

  return (
    <div className="min-h-screen bg-slate-50 flex flex-col font-sans">
      {isAuthenticated ? <AppNavbar /> : <Navbar />}

      <main className="flex-1 max-w-7xl w-full mx-auto px-4 sm:px-6 lg:px-8 py-8 sm:py-12">
        {/* Page Header */}
        <div className="text-center max-w-3xl mx-auto mb-12">
          <div className="inline-flex items-center space-x-2 px-3 py-1 rounded-full bg-brand-50 border border-brand-200 text-brand-900 text-xs font-semibold mb-4">
            <Sparkles className="w-3.5 h-3.5 text-brand-700" />
            <span>Architecture & Feature Matrix</span>
          </div>
          <h1 className="text-3xl sm:text-4xl font-extrabold text-slate-900 tracking-tight">
            System Modules & Operational Capabilities
          </h1>
          <p className="mt-3 text-base sm:text-lg text-slate-600 leading-relaxed">
            Veritas integrates natural language understanding, multilingual neural translation, and temporal reasoning into a coherent evidentiary decision-support workspace.
          </p>
        </div>

        {/* SECTION 1: AVAILABLE NOW */}
        <div className="mb-14">
          <div className="flex items-center justify-between border-b border-slate-200 pb-3 mb-6">
            <div className="flex items-center space-x-3">
              <span className="w-2.5 h-2.5 rounded-full bg-emerald-500 animate-pulse"></span>
              <h2 className="text-xl font-bold text-slate-900 tracking-tight">Available Now</h2>
              <span className="px-2 py-0.5 rounded-full text-xs font-semibold bg-emerald-100 text-emerald-800">
                {availableModules.length} Operational Modules
              </span>
            </div>
            <span className="text-xs text-slate-500 font-medium hidden sm:inline">
              Production Verified & Fully Functional
            </span>
          </div>

          <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-6">
            {availableModules.map((mod) => {
              const Icon = mod.icon;
              return (
                <div
                  key={mod.id}
                  className="bg-white rounded-xl border border-slate-200/80 shadow-sm hover:shadow-md transition-all duration-200 p-5 flex flex-col justify-between group"
                >
                  <div>
                    <div className="flex items-center justify-between mb-3">
                      <div className="w-10 h-10 rounded-lg bg-brand-50 text-brand-900 flex items-center justify-center group-hover:bg-brand-900 group-hover:text-white transition-colors">
                        <Icon className="w-5 h-5" />
                      </div>
                      <span className="inline-flex items-center space-x-1 text-[11px] font-semibold text-emerald-700 bg-emerald-50 px-2 py-0.5 rounded-full border border-emerald-200/60">
                        <CheckCircle2 className="w-3 h-3 text-emerald-600" />
                        <span>Active</span>
                      </span>
                    </div>
                    <span className="text-[11px] font-semibold uppercase tracking-wider text-slate-400">
                      {mod.category}
                    </span>
                    <h3 className="text-base font-bold text-slate-900 mt-0.5 mb-2 group-hover:text-brand-900 transition-colors">
                      {mod.title}
                    </h3>
                    <p className="text-xs text-slate-600 leading-relaxed mb-4">
                      {mod.desc}
                    </p>
                  </div>

                  <Link
                    to={mod.path}
                    className="inline-flex items-center justify-between text-xs font-semibold text-brand-900 bg-slate-50 hover:bg-brand-900 hover:text-white px-3 py-2 rounded-lg border border-slate-200 group-hover:border-brand-900 transition-colors"
                  >
                    <span>{mod.actionLabel}</span>
                    <ArrowRight className="w-3.5 h-3.5 ml-1" />
                  </Link>
                </div>
              );
            })}
          </div>
        </div>

        {/* SECTION 2: COMING SOON */}
        <div>
          <div className="flex items-center justify-between border-b border-slate-200 pb-3 mb-6">
            <div className="flex items-center space-x-3">
              <span className="w-2.5 h-2.5 rounded-full bg-amber-400"></span>
              <h2 className="text-xl font-bold text-slate-900 tracking-tight">Coming Soon (Roadmap)</h2>
              <span className="px-2 py-0.5 rounded-full text-xs font-semibold bg-amber-100 text-amber-800">
                {upcomingModules.length} In Development
              </span>
            </div>
            <span className="text-xs text-slate-500 font-medium hidden sm:inline">
              Planned for Subsequent Major Releases
            </span>
          </div>

          <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-6">
            {upcomingModules.map((item) => {
              const Icon = item.icon;
              return (
                <div
                  key={item.id}
                  onClick={() => setSelectedUpcoming(item)}
                  className="bg-white/70 rounded-xl border border-dashed border-slate-300 p-5 hover:border-amber-400 hover:bg-white cursor-pointer transition-all duration-200 flex flex-col justify-between group"
                >
                  <div>
                    <div className="flex items-center justify-between mb-3">
                      <div className="w-10 h-10 rounded-lg bg-amber-50 text-amber-700 flex items-center justify-center">
                        <Icon className="w-5 h-5" />
                      </div>
                      <span className="inline-flex items-center space-x-1 text-[11px] font-semibold text-amber-700 bg-amber-50 px-2 py-0.5 rounded-full border border-amber-200">
                        <Clock className="w-3 h-3 text-amber-600" />
                        <span>Coming Soon</span>
                      </span>
                    </div>
                    <span className="text-[11px] font-semibold text-slate-400">{item.tagline}</span>
                    <h3 className="text-base font-bold text-slate-800 mt-0.5 mb-2 group-hover:text-amber-800 transition-colors">
                      {item.title}
                    </h3>
                    <p className="text-xs text-slate-500 line-clamp-3 leading-relaxed">
                      {item.description}
                    </p>
                  </div>

                  <div className="mt-4 pt-3 border-t border-slate-100 flex items-center justify-between text-xs text-amber-700 font-medium">
                    <span>View planned specifications</span>
                    <ArrowRight className="w-3.5 h-3.5 transform group-hover:translate-x-1 transition-transform" />
                  </div>
                </div>
              );
            })}
          </div>
        </div>

        {/* Upcoming Module Specification Modal */}
        {selectedUpcoming && (
          <div className="fixed inset-0 z-50 overflow-y-auto bg-slate-900/60 backdrop-blur-sm flex items-center justify-center p-4">
            <div className="bg-white rounded-2xl max-w-lg w-full p-6 shadow-2xl border border-slate-200 relative animate-in fade-in zoom-in-95 duration-150">
              <button
                onClick={() => setSelectedUpcoming(null)}
                className="absolute top-4 right-4 text-slate-400 hover:text-slate-600 p-1.5 rounded-lg hover:bg-slate-100 transition-colors"
                aria-label="Close dialog"
              >
                <X className="w-5 h-5" />
              </button>

              <div className="flex items-center space-x-3 mb-4">
                <div className="w-12 h-12 rounded-xl bg-amber-50 text-amber-700 flex items-center justify-center border border-amber-200">
                  <selectedUpcoming.icon className="w-6 h-6" />
                </div>
                <div>
                  <span className="inline-block px-2 py-0.5 rounded text-[10px] font-bold uppercase tracking-wider bg-amber-100 text-amber-800 mb-0.5">
                    Planned Feature
                  </span>
                  <h3 className="text-lg font-bold text-slate-900">{selectedUpcoming.title}</h3>
                </div>
              </div>

              <div className="p-4 rounded-xl bg-amber-50/50 border border-amber-200/80 mb-4">
                <p className="text-xs font-semibold text-amber-900 mb-1">Status: Intentionally Slated for Future Phases</p>
                <p className="text-xs text-amber-800/90 leading-relaxed">
                  {selectedUpcoming.description}
                </p>
              </div>

              <div className="space-y-2 mb-6 text-xs text-slate-600">
                <p className="flex items-center space-x-2">
                  <CheckCircle2 className="w-4 h-4 text-emerald-600 flex-shrink-0" />
                  <span>Does not impact current verbal contradiction analysis or case timelines.</span>
                </p>
                <p className="flex items-center space-x-2">
                  <CheckCircle2 className="w-4 h-4 text-emerald-600 flex-shrink-0" />
                  <span>Preserves human decision-making and strict judicial compliance standards.</span>
                </p>
              </div>

              <div className="flex justify-end">
                <button
                  onClick={() => setSelectedUpcoming(null)}
                  className="px-4 py-2 bg-slate-900 hover:bg-slate-800 text-white rounded-lg text-xs font-semibold shadow-sm transition-colors"
                >
                  Understood
                </button>
              </div>
            </div>
          </div>
        )}
      </main>
    </div>
  );
}
