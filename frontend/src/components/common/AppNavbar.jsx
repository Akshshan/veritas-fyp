import React from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { Shield, LogOut, User, Building, ShieldAlert } from 'lucide-react';
import { useAuth } from '../../context/AuthContext';

export default function AppNavbar() {
  const { user, logout, isAdmin } = useAuth();
  const navigate = useNavigate();

  const handleLogout = async () => {
    await logout();
  };

  return (
    <header className="bg-white border-b border-slate-200 sticky top-0 z-40 shadow-subtle">
      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
        <div className="flex justify-between items-center h-16">
          {/* Logo & Platform Name */}
          <div className="flex items-center space-x-4">
            <Link
              to={isAdmin ? '/admin' : '/investigator'}
              className="flex items-center space-x-3 group"
            >
              <div className="w-9 h-9 rounded-lg bg-brand-900 flex items-center justify-center text-white shadow-sm group-hover:bg-brand-950 transition-colors">
                <Shield className="w-5 h-5 text-brand-200" />
              </div>
              <span className="text-xl font-bold tracking-tight text-slate-900">Veritas</span>
            </Link>
            <span className="text-slate-300">|</span>
            <span className="text-xs font-semibold uppercase tracking-wider text-slate-500 bg-slate-100 px-2 py-0.5 rounded">
              {isAdmin ? 'Administration Portal' : 'Investigator Workspace'}
            </span>
            <Link
              to="/modules"
              className="hidden lg:inline-flex items-center text-xs font-semibold text-slate-600 hover:text-brand-900 bg-slate-50 hover:bg-slate-100 border border-slate-200 px-2.5 py-1 rounded-md transition-colors"
              title="System modules overview"
            >
              Modules Matrix
            </Link>
          </div>

          {/* User Details & Sign Out Button */}
          <div className="flex items-center space-x-4 sm:space-x-6">
            <div className="hidden sm:flex items-center space-x-3 text-right">
              <div>
                <p className="text-sm font-semibold text-slate-900 leading-tight">{user?.fullName}</p>
                <div className="flex items-center space-x-2 text-xs text-slate-500">
                  <span className="flex items-center space-x-1">
                    <Building className="w-3 h-3 text-slate-400" />
                    <span>{user?.department || 'Investigation Unit'}</span>
                  </span>
                  <span>&bull;</span>
                  <span className="font-mono text-slate-400">{user?.email}</span>
                </div>
              </div>
              <div className="w-8 h-8 rounded-full bg-slate-100 border border-slate-200 flex items-center justify-center text-slate-600 font-semibold text-xs">
                {user?.fullName?.charAt(0) || 'U'}
              </div>
            </div>

            {/* Role Badge */}
            <span
              className={`hidden md:inline-flex items-center px-2.5 py-0.5 rounded-full text-xs font-medium ${
                isAdmin
                  ? 'bg-purple-100 text-purple-800 border border-purple-200'
                  : 'bg-brand-50 text-brand-900 border border-brand-200'
              }`}
            >
              {isAdmin ? 'System Admin' : 'Lead Investigator'}
            </span>

            {/* Prominent Always-Accessible Logout Button */}
            <button
              onClick={handleLogout}
              className="inline-flex items-center space-x-1.5 px-3 py-1.5 text-xs font-semibold text-red-700 bg-red-50 hover:bg-red-100 border border-red-200 rounded-lg transition-colors duration-150 focus:outline-none focus:ring-2 focus:ring-offset-1 focus:ring-red-500"
              title="End active session"
              id="logout-button"
            >
              <LogOut className="w-4 h-4 text-red-600" />
              <span>Sign Out</span>
            </button>
          </div>
        </div>
      </div>
    </header>
  );
}
