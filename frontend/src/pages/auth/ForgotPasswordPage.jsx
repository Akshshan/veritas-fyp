import React, { useState } from 'react';
import { Link } from 'react-router-dom';
import { Shield, Mail, ArrowLeft, CheckCircle2, AlertCircle, AlertTriangle, KeyRound, ArrowRight } from 'lucide-react';
import api from '../../services/api';

export default function ForgotPasswordPage() {
  const [email, setEmail] = useState('');
  const [responseState, setResponseState] = useState(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const [copiedLink, setCopiedLink] = useState(false);

  const validateGmail = (inputEmail) => {
    return /^[A-Za-z0-9._%+-]+@gmail\.com$/.test(inputEmail.trim());
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');

    const cleanEmail = email.trim();
    if (!validateGmail(cleanEmail)) {
      setError('Please provide a valid Gmail address (ending in @gmail.com)');
      return;
    }

    try {
      setLoading(true);
      const res = await api.post('/auth/forgot-password', { email: cleanEmail });
      const payload = res?.data || res;
      setResponseState(payload);
    } catch (err) {
      setError(err?.response?.data?.message || err.message || 'Unable to process reset request');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="min-h-screen bg-slate-50 flex flex-col justify-center py-12 sm:px-6 lg:px-8">
      <div className="sm:mx-auto sm:w-full sm:max-w-md px-4 mb-4">
        <Link
          to="/login"
          className="inline-flex items-center text-xs font-semibold text-slate-500 hover:text-brand-900 transition-colors"
        >
          <ArrowLeft className="w-4 h-4 mr-1.5" />
          <span>Back to Sign In</span>
        </Link>
      </div>

      <div className="sm:mx-auto sm:w-full sm:max-w-md">
        <div className="flex justify-center">
          <div className="w-14 h-14 rounded-2xl bg-brand-900 flex items-center justify-center text-white shadow-elevated">
            <Shield className="w-8 h-8 text-brand-200" />
          </div>
        </div>
        <h2 className="mt-4 text-center text-2xl font-extrabold text-slate-900 tracking-tight">
          Reset Password
        </h2>
        <p className="mt-1 text-center text-xs text-slate-500">
          Request an expiring security reset link for your authorized Gmail account
        </p>
      </div>

      <div className="mt-8 sm:mx-auto sm:w-full sm:max-w-md px-4 sm:px-0">
        <div className="card bg-white py-8 px-6 sm:px-10 shadow-elevated border border-slate-200 space-y-6">
          {responseState ? (
            <div className="space-y-4">
              {responseState.smtpConfigured ? (
                <div className="text-center space-y-3">
                  <div className="w-12 h-12 bg-emerald-100 text-emerald-600 rounded-full flex items-center justify-center mx-auto">
                    <CheckCircle2 className="w-6 h-6" />
                  </div>
                  <h3 className="text-base font-bold text-slate-900">Check Your Gmail Inbox</h3>
                  <p className="text-xs text-slate-600 leading-relaxed">
                    A secure password reset link valid for <strong>15 minutes</strong> was dispatched via Gmail SMTP to <span className="font-semibold text-slate-900">{email}</span>.
                  </p>
                  <div className="pt-2">
                    <Link to="/login" className="btn-secondary w-full py-2.5 text-xs text-center block">
                      Return to Sign In
                    </Link>
                  </div>
                </div>
              ) : (
                <div className="space-y-4">
                  <div className="p-3.5 bg-amber-50 border border-amber-200 rounded-xl flex items-start space-x-3 text-xs text-amber-900">
                    <AlertTriangle className="w-5 h-5 text-amber-600 shrink-0 mt-0.5" />
                    <div className="space-y-1">
                      <strong className="font-bold block text-amber-950">Notice: Email Delivery Not Configured</strong>
                      <p className="leading-relaxed text-[11px] text-amber-800">
                        {responseState.message || 'Email delivery is not configured in this environment. Use this link to reset your password:'}
                      </p>
                    </div>
                  </div>

                  {responseState.resetLink && (
                    <div className="p-4 bg-slate-50 border border-slate-200 rounded-xl space-y-3">
                      <div className="flex items-center space-x-2 text-xs font-bold text-slate-700">
                        <KeyRound className="w-4 h-4 text-brand-900" />
                        <span>Use this link to reset your password:</span>
                      </div>

                      <div className="flex items-center space-x-2">
                        <input
                          type="text"
                          readOnly
                          value={responseState.resetLink}
                          className="input-field py-1.5 px-2.5 text-[11px] font-mono bg-white select-all text-slate-700 flex-1 border border-slate-200"
                          id="reset-link-input"
                        />
                        <button
                          type="button"
                          onClick={() => {
                            navigator.clipboard.writeText(responseState.resetLink);
                            setCopiedLink(true);
                            setTimeout(() => setCopiedLink(false), 2500);
                          }}
                          className="btn-secondary py-1.5 px-3 text-xs shrink-0"
                          id="copy-reset-link-btn"
                        >
                          {copiedLink ? 'Copied!' : 'Copy Link'}
                        </button>
                      </div>

                      <a
                        href={responseState.resetLink}
                        className="btn-primary w-full py-2.5 text-xs flex items-center justify-center space-x-1.5 shadow-subtle"
                        id="proceed-reset-btn"
                      >
                        <span>Open Password Reset Screen</span>
                        <ArrowRight className="w-3.5 h-3.5" />
                      </a>
                    </div>
                  )}

                  <div className="pt-2">
                    <Link to="/login" className="btn-secondary w-full py-2.5 text-xs text-center block">
                      Return to Sign In
                    </Link>
                  </div>
                </div>
              )}
            </div>
          ) : (
            <form onSubmit={handleSubmit} className="space-y-5">
              {error && (
                <div className="p-3 bg-red-50 border border-red-200 rounded-lg text-xs text-red-800 flex items-start space-x-2">
                  <AlertCircle className="w-4 h-4 text-red-600 shrink-0 mt-0.5" />
                  <span>{error}</span>
                </div>
              )}

              <div>
                <label className="block text-xs font-semibold uppercase tracking-wider text-slate-700 mb-1.5">
                  Authorized Gmail Address
                </label>
                <div className="relative rounded-md shadow-sm">
                  <div className="absolute inset-y-0 left-0 pl-3.5 flex items-center pointer-events-none">
                    <Mail className="w-4 h-4 text-slate-400" />
                  </div>
                  <input
                    type="email"
                    required
                    placeholder="investigator@gmail.com"
                    value={email}
                    onChange={(e) => setEmail(e.target.value)}
                    className="input-field pl-10"
                    id="forgot-password-email-input"
                  />
                </div>
                <p className="mt-1 text-[11px] text-slate-500">
                  Must end in <span className="font-semibold text-slate-700">@gmail.com</span>
                </p>
              </div>

              <button
                type="submit"
                disabled={loading}
                className="btn-primary w-full py-2.5 text-sm"
                id="send-reset-link-button"
              >
                {loading ? 'Processing Request...' : 'Send Password Reset Link'}
              </button>
            </form>
          )}
        </div>
      </div>
    </div>
  );
}
