import React from 'react';
import { Shield, Lock, FileText, CheckCircle2 } from 'lucide-react';

export default function Footer() {
  return (
    <footer className="bg-slate-900 text-slate-300 pt-16 pb-12 border-t border-slate-800">
      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
        <div className="grid grid-cols-1 md:grid-cols-4 gap-10 mb-12">
          {/* Brand info */}
          <div className="md:col-span-2 space-y-4">
            <div className="flex items-center space-x-3">
              <div className="w-9 h-9 rounded-lg bg-brand-900 flex items-center justify-center text-white border border-brand-700">
                <Shield className="w-5 h-5 text-brand-300" />
              </div>
              <span className="text-xl font-bold tracking-tight text-white">Veritas</span>
            </div>
            <p className="text-sm text-slate-400 max-w-md leading-relaxed">
              AI-powered contradiction detection, semantic consistency analysis, and chronological timeline reconstruction designed for investigators, human resources teams, and disciplinary inquiry panels.
            </p>
            {/* Responsible Use Note Card */}
            <div className="bg-slate-800/80 border border-slate-700/80 rounded-lg p-4 max-w-xl">
              <div className="flex items-start space-x-3">
                <Shield className="w-5 h-5 text-brand-400 shrink-0 mt-0.5" />
                <div>
                  <h4 className="text-xs font-semibold uppercase tracking-wider text-brand-300 mb-1">
                    Responsible-Use Principle
                  </h4>
                  <p className="text-xs text-slate-300 leading-normal">
                    Veritas provides evidentiary decision support and never determines veracity or renders legal conclusions. Final evaluations and decisions remain strictly the responsibility of human investigators and review committees.
                  </p>
                </div>
              </div>
            </div>
          </div>

          {/* Platform capabilities */}
          <div>
            <h3 className="text-xs font-semibold uppercase tracking-wider text-slate-400 mb-4">Core Modules</h3>
            <ul className="space-y-2.5 text-sm">
              <li>
                <a href="#capabilities" className="text-slate-400 hover:text-white transition-colors">
                  Contradiction Detection
                </a>
              </li>
              <li>
                <a href="#capabilities" className="text-slate-400 hover:text-white transition-colors">
                  Multilingual Translation
                </a>
              </li>
              <li>
                <a href="#capabilities" className="text-slate-400 hover:text-white transition-colors">
                  Timeline Builder
                </a>
              </li>
              <li>
                <a href="#capabilities" className="text-slate-400 hover:text-white transition-colors">
                  Consistency Analysis
                </a>
              </li>
              <li>
                <a href="#capabilities" className="text-slate-400 hover:text-white transition-colors">
                  Audit Logging & Governance
                </a>
              </li>
            </ul>
          </div>

          {/* Governance & Access */}
          <div>
            <h3 className="text-xs font-semibold uppercase tracking-wider text-slate-400 mb-4">Security & Access</h3>
            <ul className="space-y-2.5 text-sm text-slate-400">
              <li className="flex items-center space-x-2">
                <Lock className="w-4 h-4 text-emerald-400 shrink-0" />
                <span>Admin-Issued Access Only</span>
              </li>
              <li className="flex items-center space-x-2">
                <CheckCircle2 className="w-4 h-4 text-emerald-400 shrink-0" />
                <span>End-to-End Audit Trail</span>
              </li>
              <li className="flex items-center space-x-2">
                <FileText className="w-4 h-4 text-emerald-400 shrink-0" />
                <span>Deterministic Evidence Review</span>
              </li>
            </ul>
          </div>
        </div>

        <div className="pt-8 border-t border-slate-800 flex flex-col sm:flex-row justify-between items-center text-xs text-slate-500 space-y-4 sm:space-y-0">
          <div>
            &copy; {new Date().getFullYear()} Veritas Case Analysis Platform. All rights reserved.
          </div>
          <div className="flex items-center space-x-6">
            <span>Decision Support Architecture</span>
            <span>&bull;</span>
            <span>Human-in-the-Loop Governance</span>
          </div>
        </div>
      </div>
    </footer>
  );
}
