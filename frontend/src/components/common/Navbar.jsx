import React, { useState } from 'react';
import { Link } from 'react-router-dom';
import { Shield, Menu, X, ArrowRight, Lock } from 'lucide-react';
import { useAuth } from '../../context/AuthContext';

export default function Navbar() {
  const [mobileMenuOpen, setMobileMenuOpen] = useState(false);
  const { isAuthenticated, user, logout } = useAuth();

  return (
    <header className="sticky top-0 z-50 bg-white/95 backdrop-blur border-b border-slate-200">
      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
        <div className="flex justify-between items-center h-16">
          {/* Brand Logo */}
          <Link to="/" className="flex items-center space-x-3 group">
            <div className="w-10 h-10 rounded-lg bg-brand-900 flex items-center justify-center text-white shadow-sm group-hover:bg-brand-950 transition-colors">
              <Shield className="w-5 h-5 text-brand-200" />
            </div>
            <div>
              <span className="text-xl font-bold tracking-tight text-slate-900">Veritas</span>
              <span className="hidden sm:inline-block ml-2 text-xs font-semibold uppercase tracking-wider text-slate-500 bg-slate-100 px-2 py-0.5 rounded">
                Decision Support
              </span>
            </div>
          </Link>

          {/* Desktop Nav Links */}
          <nav className="hidden md:flex items-center space-x-8">
            <a href="#capabilities" className="text-sm font-medium text-slate-600 hover:text-brand-900 transition-colors">
              Capabilities
            </a>
            <a href="#how-it-works" className="text-sm font-medium text-slate-600 hover:text-brand-900 transition-colors">
              How It Works
            </a>
            <a href="#who-its-for" className="text-sm font-medium text-slate-600 hover:text-brand-900 transition-colors">
              Who It's For
            </a>
            <a href="#security" className="text-sm font-medium text-slate-600 hover:text-brand-900 transition-colors">
              Security
            </a>
            <Link to="/modules" className="text-sm font-semibold text-brand-900 hover:text-brand-700 transition-colors">
              Modules
            </Link>
          </nav>

          {/* Desktop Auth Action */}
          <div className="hidden md:flex items-center space-x-4">
            {isAuthenticated ? (
              <div className="flex items-center space-x-3">
                <Link
                  to={user?.role === 'ROLE_ADMIN' ? '/admin' : '/investigator'}
                  className="btn-primary"
                >
                  Go to Workspace
                </Link>
                <button onClick={logout} className="btn-secondary">
                  Sign Out
                </button>
              </div>
            ) : (
              <Link
                to="/login"
                className="btn-primary space-x-2"
              >
                <Lock className="w-4 h-4 text-brand-300" />
                <span>Sign In</span>
              </Link>
            )}
          </div>

          {/* Mobile menu button */}
          <div className="flex md:hidden">
            <button
              onClick={() => setMobileMenuOpen(!mobileMenuOpen)}
              className="p-2 rounded-lg text-slate-600 hover:text-slate-900 hover:bg-slate-100"
              aria-label="Toggle navigation menu"
            >
              {mobileMenuOpen ? <X className="w-6 h-6" /> : <Menu className="w-6 h-6" />}
            </button>
          </div>
        </div>
      </div>

      {/* Mobile menu */}
      {mobileMenuOpen && (
        <div className="md:hidden border-b border-slate-200 bg-white px-4 pt-2 pb-6 space-y-3">
          <a
            href="#capabilities"
            onClick={() => setMobileMenuOpen(false)}
            className="block px-3 py-2 rounded-md text-base font-medium text-slate-700 hover:bg-slate-50"
          >
            Capabilities
          </a>
          <a
            href="#how-it-works"
            onClick={() => setMobileMenuOpen(false)}
            className="block px-3 py-2 rounded-md text-base font-medium text-slate-700 hover:bg-slate-50"
          >
            How It Works
          </a>
          <a
            href="#who-its-for"
            onClick={() => setMobileMenuOpen(false)}
            className="block px-3 py-2 rounded-md text-base font-medium text-slate-700 hover:bg-slate-50"
          >
            Who It's For
          </a>
          <a
            href="#security"
            onClick={() => setMobileMenuOpen(false)}
            className="block px-3 py-2 rounded-md text-base font-medium text-slate-700 hover:bg-slate-50"
          >
            Security
          </a>
          <Link
            to="/modules"
            onClick={() => setMobileMenuOpen(false)}
            className="block px-3 py-2 rounded-md text-base font-semibold text-brand-900 hover:bg-brand-50"
          >
            Modules Matrix
          </Link>
          <div className="pt-2">
            {isAuthenticated ? (
              <div className="space-y-2">
                <Link
                  to={user?.role === 'ROLE_ADMIN' ? '/admin' : '/investigator'}
                  onClick={() => setMobileMenuOpen(false)}
                  className="btn-primary w-full"
                >
                  Go to Workspace
                </Link>
                <button
                  onClick={() => {
                    setMobileMenuOpen(false);
                    logout();
                  }}
                  className="btn-secondary w-full"
                >
                  Sign Out
                </button>
              </div>
            ) : (
              <Link
                to="/login"
                onClick={() => setMobileMenuOpen(false)}
                className="btn-primary w-full"
              >
                Sign In
              </Link>
            )}
          </div>
        </div>
      )}
    </header>
  );
}
