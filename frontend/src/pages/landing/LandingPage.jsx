import React from 'react';
import { Link } from 'react-router-dom';
import Navbar from '../../components/common/Navbar';
import Footer from '../../components/common/Footer';
import {
  Shield,
  FileSearch,
  Languages,
  Clock,
  GitCompare,
  Mic,
  FileCheck2,
  Lock,
  History,
  UserCheck,
  ArrowRight,
  CheckCircle,
  Sparkles,
  Users,
  Briefcase,
  Scale
} from 'lucide-react';

export default function LandingPage() {
  return (
    <div className="min-h-screen bg-slate-50 flex flex-col text-slate-800">
      <Navbar />

      <main className="flex-1">
        {/* HERO SECTION */}
        <section className="relative overflow-hidden bg-gradient-to-b from-white via-slate-50 to-slate-100/60 pt-16 pb-20 border-b border-slate-200">
          <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
            <div className="grid grid-cols-1 lg:grid-cols-12 gap-12 items-center">
              {/* Left Column: Headline and Call-to-actions */}
              <div className="lg:col-span-7 space-y-5 text-left animate-fade-in-up">
                <div className="inline-flex items-center space-x-2 bg-brand-50 border border-brand-200/80 px-3 py-1 rounded-full text-xs font-semibold text-brand-900 shadow-sm">
                  <Shield className="w-3.5 h-3.5 text-brand-700" />
                  <span>AI-Powered Evidentiary Decision Support</span>
                </div>

                <h1 className="text-4xl sm:text-5xl lg:text-6xl font-extrabold tracking-tight text-slate-900 leading-[1.12]">
                  Uncover Hidden <span className="text-brand-900">Contradictions</span> Across Complex Case Testimonies
                </h1>

                {/* Hero subtext: one line, under 15 words */}
                <p className="text-lg text-slate-600 font-normal leading-relaxed max-w-xl">
                  Decision support detecting contradictions and reconstructing chronological timelines across testimonies.
                </p>

                <div className="pt-2 flex flex-col sm:flex-row items-stretch sm:items-center space-y-3 sm:space-y-0 sm:space-x-4">
                  <Link
                    to="/login"
                    className="btn-primary px-6 py-2.5 text-sm shadow-subtle"
                  >
                    <span>Sign In to Veritas</span>
                    <ArrowRight className="w-4 h-4 ml-2" />
                  </Link>
                  <a
                    href="#how-it-works"
                    className="btn-secondary px-6 py-2.5 text-sm"
                  >
                    See How It Works
                  </a>
                </div>

                <div className="pt-3 flex items-center space-x-5 text-xs text-slate-500">
                  <div className="flex items-center space-x-1.5">
                    <CheckCircle className="w-4 h-4 text-emerald-600" />
                    <span>Admin-Issued Access</span>
                  </div>
                  <div className="flex items-center space-x-1.5">
                    <CheckCircle className="w-4 h-4 text-emerald-600" />
                    <span>Human Decision Control</span>
                  </div>
                  <div className="flex items-center space-x-1.5">
                    <CheckCircle className="w-4 h-4 text-emerald-600" />
                    <span>Immutable Audit Log</span>
                  </div>
                </div>
              </div>

              {/* Right Column: Illustrative Analysis Result Card */}
              <div className="lg:col-span-5 animate-fade-in-up" style={{ animationDelay: '100ms' }}>
                <div className="card bg-white rounded-2xl border border-slate-200/90 shadow-elevated p-5 space-y-4">
                  {/* Header */}
                  <div className="flex items-center justify-between border-b border-slate-100 pb-2.5">
                    <div className="flex items-center space-x-2">
                      <span className="w-2 h-2 rounded-full bg-contradiction animate-pulse"></span>
                      <span className="text-xs font-bold uppercase tracking-wider text-contradiction">
                        Contradiction Detected
                      </span>
                    </div>
                    <span className="text-[11px] font-semibold px-2 py-0.5 rounded-full bg-slate-100 text-slate-600 border border-slate-200">
                      Illustrative example
                    </span>
                  </div>

                  {/* Comparison Statements */}
                  <div className="space-y-2.5 text-xs">
                    <div className="p-3 bg-slate-50 border border-slate-200/80 rounded-lg space-y-1">
                      <div className="flex justify-between items-center text-slate-500 text-[11px]">
                        <span className="font-semibold text-slate-900">Security Officer Henderson</span>
                        <span>17:15</span>
                      </div>
                      <p className="text-slate-700 leading-snug font-medium">
                        "I locked the <span className="bg-red-100 text-red-800 px-1 py-0.5 rounded font-semibold">conference room at 5:00 PM</span>."
                      </p>
                    </div>

                    <div className="p-3 bg-slate-50 border border-slate-200/80 rounded-lg space-y-1">
                      <div className="flex justify-between items-center text-slate-500 text-[11px]">
                        <span className="font-semibold text-slate-900">Accountant Miller</span>
                        <span>18:00</span>
                      </div>
                      <p className="text-slate-700 leading-snug font-medium">
                        "He was <span className="bg-red-100 text-red-800 px-1 py-0.5 rounded font-semibold">outside the server room at 5:00 PM</span>."
                      </p>
                    </div>
                  </div>

                  {/* Engine & Confidence */}
                  <div className="pt-1.5 border-t border-slate-100 flex items-center justify-between text-xs">
                    <div className="flex items-center space-x-1.5 text-slate-600 text-[11px]">
                      <Sparkles className="w-3.5 h-3.5 text-brand-900" />
                      <span>mDeBERTa-v3 NLI + Spatial Rules</span>
                    </div>
                    <span className="font-bold text-[11px] px-2 py-0.5 rounded bg-contradiction-light text-contradiction-dark border border-contradiction-border">
                      96% Confidence
                    </span>
                  </div>
                </div>
              </div>
            </div>
          </div>
        </section>

        {/* PROBLEM STATEMENT SECTION (Brief, Scannable) */}
        <section className="py-16 bg-white border-b border-slate-200">
          <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
            <div className="text-center max-w-2xl mx-auto space-y-2 mb-12">
              <h2 className="text-xs font-bold uppercase tracking-wider text-brand-900">
                The Evidentiary Challenge
              </h2>
              <p className="text-2xl sm:text-3xl font-extrabold text-slate-900 tracking-tight">
                Manual Testimony Comparison Is Slow And Error-Prone
              </p>
              <p className="text-sm text-slate-600">
                Investigating multiple witness statements obscures subtle discrepancies and timeline drifts.
              </p>
            </div>

            <div className="grid grid-cols-1 md:grid-cols-3 gap-6">
              <div className="card p-5 bg-slate-50 space-y-2 card-hover">
                <div className="w-8 h-8 rounded-lg bg-red-100 text-red-700 flex items-center justify-center font-bold text-xs">
                  01
                </div>
                <h3 className="text-base font-bold text-slate-900">Cognitive Fatigue</h3>
                <p className="text-xs text-slate-600 leading-relaxed">
                  Subtle discrepancies across lengthy depositions are easily missed.
                </p>
              </div>

              <div className="card p-5 bg-slate-50 space-y-2 card-hover">
                <div className="w-8 h-8 rounded-lg bg-amber-100 text-amber-700 flex items-center justify-center font-bold text-xs">
                  02
                </div>
                <h3 className="text-base font-bold text-slate-900">Fragmented Timelines</h3>
                <p className="text-xs text-slate-600 leading-relaxed">
                  Reconciling competing event claims manually causes delays.
                </p>
              </div>

              <div className="card p-5 bg-slate-50 space-y-2 card-hover">
                <div className="w-8 h-8 rounded-lg bg-brand-100 text-brand-900 flex items-center justify-center font-bold text-xs">
                  03
                </div>
                <h3 className="text-base font-bold text-slate-900">Testimony Drift</h3>
                <p className="text-xs text-slate-600 leading-relaxed">
                  Witness accounts frequently shift between interview rounds.
                </p>
              </div>
            </div>
          </div>
        </section>

        {/* SIX CAPABILITY CARDS (2-4 word title, one icon, short phrase under 10 words) */}
        <section id="capabilities" className="py-20 bg-slate-50 border-b border-slate-200">
          <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
            <div className="text-center max-w-2xl mx-auto space-y-2 mb-12">
              <h2 className="text-xs font-bold uppercase tracking-wider text-brand-900">
                Core Capabilities
              </h2>
              <p className="text-2xl sm:text-3xl font-extrabold text-slate-900 tracking-tight">
                Rigorous Evidentiary Analysis Tools
              </p>
              <p className="text-sm text-slate-600">
                Engineered for investigative transparency and decision integrity.
              </p>
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-6">
              {/* Card 1 */}
              <div className="card-hover p-6 bg-white space-y-3">
                <div className="w-10 h-10 rounded-lg bg-red-50 text-contradiction border border-red-200 flex items-center justify-center">
                  <FileSearch className="w-5 h-5" />
                </div>
                <h3 className="text-base font-bold text-slate-900">Contradiction Detection</h3>
                <p className="text-xs text-slate-600 leading-normal">
                  Cross-statement conflict detection with NLI semantic models.
                </p>
              </div>

              {/* Card 2 */}
              <div className="card-hover p-6 bg-white space-y-3">
                <div className="w-10 h-10 rounded-lg bg-blue-50 text-brand-900 border border-blue-200 flex items-center justify-center">
                  <Languages className="w-5 h-5" />
                </div>
                <h3 className="text-base font-bold text-slate-900">Multilingual Translation</h3>
                <p className="text-xs text-slate-600 leading-normal">
                  Tamil-to-English translation preserving native vernacular testimony.
                </p>
              </div>

              {/* Card 3 */}
              <div className="card-hover p-6 bg-white space-y-3">
                <div className="w-10 h-10 rounded-lg bg-amber-50 text-amber-700 border border-amber-200 flex items-center justify-center">
                  <Clock className="w-5 h-5" />
                </div>
                <h3 className="text-base font-bold text-slate-900">Timeline Builder</h3>
                <p className="text-xs text-slate-600 leading-normal">
                  Chronological event sequencing with visual conflict alerts.
                </p>
              </div>

              {/* Card 4 */}
              <div className="card-hover p-6 bg-white space-y-3">
                <div className="w-10 h-10 rounded-lg bg-purple-50 text-purple-700 border border-purple-200 flex items-center justify-center">
                  <GitCompare className="w-5 h-5" />
                </div>
                <h3 className="text-base font-bold text-slate-900">Consistency Analysis</h3>
                <p className="text-xs text-slate-600 leading-normal">
                  Longitudinal testimony tracking across repeated witness statements.
                </p>
              </div>

              {/* Card 5 */}
              <div className="card-hover p-6 bg-white space-y-3">
                <div className="w-10 h-10 rounded-lg bg-emerald-50 text-emerald-700 border border-emerald-200 flex items-center justify-center">
                  <Mic className="w-5 h-5" />
                </div>
                <h3 className="text-base font-bold text-slate-900">Voice & File Input</h3>
                <p className="text-xs text-slate-600 leading-normal">
                  Direct typing, documents, speech dictation, and audio.
                </p>
              </div>

              {/* Card 6 */}
              <div className="card-hover p-6 bg-white space-y-3">
                <div className="w-10 h-10 rounded-lg bg-slate-100 text-slate-800 border border-slate-200 flex items-center justify-center">
                  <FileCheck2 className="w-5 h-5" />
                </div>
                <h3 className="text-base font-bold text-slate-900">Structured Reports</h3>
                <p className="text-xs text-slate-600 leading-normal">
                  Audit-ready case dossiers with formal sign-off pages.
                </p>
              </div>
            </div>
          </div>
        </section>

        {/* HOW IT WORKS IN 5 STEPS (Short 3-5 word labels) */}
        <section id="how-it-works" className="py-20 bg-white border-b border-slate-200">
          <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
            <div className="text-center max-w-2xl mx-auto space-y-2 mb-12">
              <h2 className="text-xs font-bold uppercase tracking-wider text-brand-900">
                Workflow Overview
              </h2>
              <p className="text-2xl sm:text-3xl font-extrabold text-slate-900 tracking-tight">
                How Veritas Works in Five Steps
              </p>
              <p className="text-sm text-slate-600">
                A structured methodology from initial intake to evidentiary export.
              </p>
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-5 gap-5">
              <div className="card p-5 bg-white space-y-2 border border-slate-200/90 card-hover">
                <div className="w-8 h-8 rounded-full bg-brand-900 text-white flex items-center justify-center font-bold text-xs">
                  1
                </div>
                <h4 className="text-sm font-bold text-slate-900">Case Intake & Setup</h4>
                <p className="text-xs text-slate-500">Record case profile and investigators.</p>
              </div>

              <div className="card p-5 bg-white space-y-2 border border-slate-200/90 card-hover">
                <div className="w-8 h-8 rounded-full bg-brand-900 text-white flex items-center justify-center font-bold text-xs">
                  2
                </div>
                <h4 className="text-sm font-bold text-slate-900">Multi-Modal Ingestion</h4>
                <p className="text-xs text-slate-500">Type, upload, speak, or record.</p>
              </div>

              <div className="card p-5 bg-white space-y-2 border border-slate-200/90 card-hover">
                <div className="w-8 h-8 rounded-full bg-brand-900 text-white flex items-center justify-center font-bold text-xs">
                  3
                </div>
                <h4 className="text-sm font-bold text-slate-900">Hybrid NLI Analysis</h4>
                <p className="text-xs text-slate-500">Detect semantic and spatial conflicts.</p>
              </div>

              <div className="card p-5 bg-white space-y-2 border border-slate-200/90 card-hover">
                <div className="w-8 h-8 rounded-full bg-brand-900 text-white flex items-center justify-center font-bold text-xs">
                  4
                </div>
                <h4 className="text-sm font-bold text-slate-900">Timeline & Drift</h4>
                <p className="text-xs text-slate-500">Align events and track consistency.</p>
              </div>

              <div className="card p-5 bg-white space-y-2 border border-slate-200/90 card-hover">
                <div className="w-8 h-8 rounded-full bg-brand-900 text-white flex items-center justify-center font-bold text-xs">
                  5
                </div>
                <h4 className="text-sm font-bold text-slate-900">Dossier Export</h4>
                <p className="text-xs text-slate-500">Generate signed case dossiers.</p>
              </div>
            </div>
          </div>
        </section>

        {/* WHO IT'S FOR */}
        <section id="who-its-for" className="py-20 bg-slate-50 border-b border-slate-200">
          <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
            <div className="text-center max-w-2xl mx-auto space-y-2 mb-12">
              <h2 className="text-xs font-bold uppercase tracking-wider text-brand-900">
                Target Stakeholders
              </h2>
              <p className="text-2xl sm:text-3xl font-extrabold text-slate-900 tracking-tight">
                Built for High-Stakes Inquiries
              </p>
              <p className="text-sm text-slate-600">
                Tailored for organizations requiring transparent, defendable reasoning.
              </p>
            </div>

            <div className="grid grid-cols-1 md:grid-cols-3 gap-6">
              <div className="card-hover p-6 bg-white space-y-2.5">
                <div className="w-10 h-10 rounded-lg bg-brand-50 text-brand-900 border border-brand-200 flex items-center justify-center">
                  <Shield className="w-5 h-5" />
                </div>
                <h3 className="text-lg font-bold text-slate-900">Investigators</h3>
                <p className="text-xs text-slate-600 leading-relaxed">
                  Criminal and regulatory investigators analyzing conflicting witness depositions.
                </p>
              </div>

              <div className="card-hover p-6 bg-white space-y-2.5">
                <div className="w-10 h-10 rounded-lg bg-brand-50 text-brand-900 border border-brand-200 flex items-center justify-center">
                  <Briefcase className="w-5 h-5" />
                </div>
                <h3 className="text-lg font-bold text-slate-900">HR & Ethics Teams</h3>
                <p className="text-xs text-slate-600 leading-relaxed">
                  Corporate compliance officers evaluating internal workplace grievances.
                </p>
              </div>

              <div className="card-hover p-6 bg-white space-y-2.5">
                <div className="w-10 h-10 rounded-lg bg-brand-50 text-brand-900 border border-brand-200 flex items-center justify-center">
                  <Scale className="w-5 h-5" />
                </div>
                <h3 className="text-lg font-bold text-slate-900">Disciplinary Panels</h3>
                <p className="text-xs text-slate-600 leading-relaxed">
                  Inquiry committees needing defensible, standardized evidentiary dossiers.
                </p>
              </div>
            </div>
          </div>
        </section>

        {/* SECURITY & GOVERNANCE */}
        <section id="security" className="py-20 bg-white border-b border-slate-200">
          <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
            <div className="text-center max-w-2xl mx-auto space-y-2 mb-12">
              <h2 className="text-xs font-bold uppercase tracking-wider text-brand-900">
                Security & Governance
              </h2>
              <p className="text-2xl sm:text-3xl font-extrabold text-slate-900 tracking-tight">
                Strict Access Controls & Ethical Safeguards
              </p>
              <p className="text-sm text-slate-600">
                Maintaining complete evidentiary chain of custody and administrative authority.
              </p>
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-5">
              <div className="card p-5 bg-slate-50 space-y-2">
                <Lock className="w-6 h-6 text-brand-900" />
                <h4 className="text-sm font-bold text-slate-900">Admin-Issued Access</h4>
                <p className="text-xs text-slate-600 leading-normal">
                  Zero public signups; centralized access provisioning.
                </p>
              </div>

              <div className="card p-5 bg-slate-50 space-y-2">
                <History className="w-6 h-6 text-brand-900" />
                <h4 className="text-sm font-bold text-slate-900">Immutable Audit Log</h4>
                <p className="text-xs text-slate-600 leading-normal">
                  Comprehensive logging of all evidence interactions.
                </p>
              </div>

              <div className="card p-5 bg-slate-50 space-y-2">
                <UserCheck className="w-6 h-6 text-brand-900" />
                <h4 className="text-sm font-bold text-slate-900">Role Isolation</h4>
                <p className="text-xs text-slate-600 leading-normal">
                  Strict boundary between administration and analysis.
                </p>
              </div>

              <div className="card p-5 bg-slate-50 space-y-2">
                <Shield className="w-6 h-6 text-brand-900" />
                <h4 className="text-sm font-bold text-slate-900">Decision Support</h4>
                <p className="text-xs text-slate-600 leading-normal">
                  Human discretion strictly preserved at all times.
                </p>
              </div>
            </div>
          </div>
        </section>

        {/* BOTTOM CTA */}
        <section className="py-16 bg-slate-900 text-white">
          <div className="max-w-4xl mx-auto px-4 sm:px-6 lg:px-8 text-center space-y-4">
            <h2 className="text-2xl sm:text-3xl font-extrabold tracking-tight">
              Ready to Accelerate Case Statement Cross-Analysis?
            </h2>
            <p className="text-xs sm:text-sm text-slate-400 max-w-xl mx-auto leading-relaxed">
              Log in with your administrator-issued credentials to access your workspace.
            </p>
            <div className="pt-2">
              <Link
                to="/login"
                className="btn-primary bg-white text-brand-900 hover:bg-slate-100 hover:text-brand-950 px-7 py-2.5 text-sm font-semibold shadow-elevated"
              >
                Sign In to Veritas
              </Link>
            </div>
          </div>
        </section>
      </main>

      <Footer />
    </div>
  );
}
