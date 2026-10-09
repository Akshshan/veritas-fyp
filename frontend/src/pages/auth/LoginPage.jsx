import React, { useState } from 'react';
import { Link, useNavigate, useLocation } from 'react-router-dom';
import { Shield, Lock, Mail, Eye, EyeOff, AlertCircle, ArrowLeft, CheckCircle2 } from 'lucide-react';
import { useAuth } from '../../context/AuthContext';

export default function LoginPage() {
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);

  // New password modal state for users requiring password change
  const [mustChangePassword, setMustChangePassword] = useState(false);
  const [newPassword, setNewPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [changeError, setChangeError] = useState('');
  const [changeLoading, setChangeLoading] = useState(false);

  const { login, changePassword } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();

  const validateGmail = (inputEmail) => {
    return /^[A-Za-z0-9._%+-]+@gmail\.com$/.test(inputEmail.trim());
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');

    const cleanEmail = email.trim();
    if (!cleanEmail) {
      setError('Please enter your email address');
      return;
    }

    if (!validateGmail(cleanEmail)) {
      setError('Email address must be a valid Gmail address (ending in @gmail.com)');
      return;
    }

    if (!password) {
      setError('Please enter your password');
      return;
    }

    try {
      setLoading(true);
      const userData = await login(cleanEmail, password);

      if (userData?.requiresPasswordChange) {
        setMustChangePassword(true);
        setLoading(false);
        return;
      }

      // Route based on role
      if (userData?.role === 'ROLE_ADMIN') {
        navigate('/admin', { replace: true });
      } else {
        navigate('/investigator', { replace: true });
      }
    } catch (err) {
      setError(err.message || 'Authentication failed. Please verify your credentials.');
    } finally {
      setLoading(false);
    }
  };

  const handlePasswordChangeSubmit = async (e) => {
    e.preventDefault();
    setChangeError('');

    if (newPassword.length < 6) {
      setChangeError('New password must be at least 6 characters long');
      return;
    }

    if (newPassword !== confirmPassword) {
      setChangeError('Passwords do not match');
      return;
    }

    try {
      setChangeLoading(true);
      await changePassword(password, newPassword);
      setMustChangePassword(false);
      navigate('/investigator', { replace: true });
    } catch (err) {
      setChangeError(err.message || 'Failed to update password');
    } finally {
      setChangeLoading(false);
    }
  };

  return (
    <div className="min-h-screen bg-slate-50 flex flex-col justify-center py-12 sm:px-6 lg:px-8">
      {/* Return to Landing Link */}
      <div className="sm:mx-auto sm:w-full sm:max-w-md px-4 mb-4">
        <Link
          to="/"
          className="inline-flex items-center text-xs font-semibold text-slate-500 hover:text-brand-900 transition-colors"
        >
          <ArrowLeft className="w-4 h-4 mr-1.5" />
          <span>Return to Homepage</span>
        </Link>
      </div>

      <div className="sm:mx-auto sm:w-full sm:max-w-md">
        {/* Veritas Shield Header */}
        <div className="flex justify-center">
          <div className="w-14 h-14 rounded-2xl bg-brand-900 flex items-center justify-center text-white shadow-elevated">
            <Shield className="w-8 h-8 text-brand-200" />
          </div>
        </div>
        <h2 className="mt-4 text-center text-2xl font-extrabold text-slate-900 tracking-tight">
          Sign In to Veritas
        </h2>
        <p className="mt-1 text-center text-xs text-slate-500">
          Decision Support System for Evidentiary Contradiction Analysis
        </p>
      </div>

      <div className="mt-8 sm:mx-auto sm:w-full sm:max-w-md px-4 sm:px-0">
        <div className="card bg-white py-8 px-6 sm:px-10 shadow-elevated border border-slate-200">
          {/* Admin-issued notice badge */}
          <div className="mb-6 p-3 bg-slate-50 border border-slate-200/80 rounded-lg flex items-start space-x-2.5">
            <Lock className="w-4 h-4 text-brand-900 shrink-0 mt-0.5" />
            <p className="text-xs text-slate-600 leading-relaxed">
              <strong>Admin-Issued Credentials Only:</strong> Accounts are provisioned exclusively by system administrators.
            </p>
          </div>

          {error && (
            <div className="mb-6 p-3.5 bg-red-50 border border-red-200 rounded-lg flex items-start space-x-2.5 text-xs text-red-800">
              <AlertCircle className="w-4 h-4 text-red-600 shrink-0 mt-0.5" />
              <span>{error}</span>
            </div>
          )}

          <form className="space-y-5" onSubmit={handleSubmit}>
            {/* Email Field with Gmail validation hint */}
            <div>
              <label htmlFor="email" className="block text-xs font-semibold uppercase tracking-wider text-slate-700 mb-1.5">
                Authorized Gmail Address
              </label>
              <div className="relative rounded-md shadow-sm">
                <div className="absolute inset-y-0 left-0 pl-3.5 flex items-center pointer-events-none">
                  <Mail className="w-4 h-4 text-slate-400" />
                </div>
                <input
                  id="email"
                  name="email"
                  type="email"
                  autoComplete="email"
                  required
                  placeholder="name@gmail.com"
                  value={email}
                  onChange={(e) => {
                    setEmail(e.target.value);
                    if (error) setError('');
                  }}
                  className="input-field pl-10"
                />
              </div>
              <p className="mt-1 text-[11px] text-slate-500">
                Must be an active account ending with <span className="font-semibold text-slate-700">@gmail.com</span>
              </p>
            </div>

            {/* Password Field */}
            <div>
              <div className="flex items-center justify-between mb-1.5">
                <label htmlFor="password" className="block text-xs font-semibold uppercase tracking-wider text-slate-700">
                  Password
                </label>
                <Link
                  to="/forgot-password"
                  className="text-xs font-medium text-brand-900 hover:text-brand-950 transition-colors"
                >
                  Forgot Password?
                </Link>
              </div>
              <div className="relative rounded-md shadow-sm">
                <div className="absolute inset-y-0 left-0 pl-3.5 flex items-center pointer-events-none">
                  <Lock className="w-4 h-4 text-slate-400" />
                </div>
                <input
                  id="password"
                  name="password"
                  type={showPassword ? 'text' : 'password'}
                  autoComplete="current-password"
                  required
                  placeholder="••••••••••••"
                  value={password}
                  onChange={(e) => {
                    setPassword(e.target.value);
                    if (error) setError('');
                  }}
                  className="input-field pl-10 pr-10"
                />
                <button
                  type="button"
                  onClick={() => setShowPassword(!showPassword)}
                  className="absolute inset-y-0 right-0 pr-3.5 flex items-center text-slate-400 hover:text-slate-600 focus:outline-none"
                  aria-label={showPassword ? 'Hide password' : 'Show password'}
                >
                  {showPassword ? <EyeOff className="w-4 h-4" /> : <Eye className="w-4 h-4" />}
                </button>
              </div>
            </div>

            {/* Sign In Submit Button */}
            <div className="pt-2">
              <button
                type="submit"
                disabled={loading}
                className="btn-primary w-full py-2.5 text-sm shadow-subtle"
                id="login-submit-button"
              >
                {loading ? (
                  <div className="flex items-center space-x-2">
                    <div className="w-4 h-4 border-2 border-white border-t-transparent rounded-full animate-spin"></div>
                    <span>Authenticating...</span>
                  </div>
                ) : (
                  <span>Sign In</span>
                )}
              </button>
            </div>
          </form>
        </div>
      </div>

      {/* Mandatory First-Login Password Change Modal */}
      {mustChangePassword && (
        <div className="fixed inset-0 z-50 bg-slate-900/60 backdrop-blur-sm flex items-center justify-center p-4">
          <div className="card bg-white max-w-md w-full p-6 space-y-5 shadow-elevated border border-slate-200">
            <div className="flex items-center space-x-3 text-brand-900">
              <div className="w-10 h-10 rounded-lg bg-brand-50 flex items-center justify-center">
                <Shield className="w-5 h-5 text-brand-900" />
              </div>
              <div>
                <h3 className="text-lg font-bold text-slate-900">Password Update Required</h3>
                <p className="text-xs text-slate-500">First-time login credential modification</p>
              </div>
            </div>

            <p className="text-xs text-slate-600 leading-relaxed">
              Your investigator account was provisioned with temporary administrator credentials. For security compliance, please set your personal password before continuing.
            </p>

            {changeError && (
              <div className="p-3 bg-red-50 border border-red-200 rounded-lg text-xs text-red-800">
                {changeError}
              </div>
            )}

            <form onSubmit={handlePasswordChangeSubmit} className="space-y-4">
              <div>
                <label className="block text-xs font-semibold uppercase tracking-wider text-slate-700 mb-1">
                  New Password
                </label>
                <input
                  type="password"
                  required
                  placeholder="At least 6 characters"
                  value={newPassword}
                  onChange={(e) => setNewPassword(e.target.value)}
                  className="input-field"
                />
              </div>

              <div>
                <label className="block text-xs font-semibold uppercase tracking-wider text-slate-700 mb-1">
                  Confirm New Password
                </label>
                <input
                  type="password"
                  required
                  placeholder="Re-enter new password"
                  value={confirmPassword}
                  onChange={(e) => setConfirmPassword(e.target.value)}
                  className="input-field"
                />
              </div>

              <button
                type="submit"
                disabled={changeLoading}
                className="btn-primary w-full py-2.5 text-sm"
              >
                {changeLoading ? 'Updating Password...' : 'Save Password & Enter Workspace'}
              </button>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
