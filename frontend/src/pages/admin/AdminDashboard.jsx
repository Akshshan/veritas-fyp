import React, { useState, useEffect } from 'react';
import AppNavbar from '../../components/common/AppNavbar';
import { useAuth } from '../../context/AuthContext';
import api from '../../services/api';
import {
  Users,
  Shield,
  Briefcase,
  History,
  Plus,
  Copy,
  Check,
  Search,
  Lock,
  UserCheck,
  UserX,
  AlertCircle,
  Clock,
  Layers,
  FileText,
  AlertTriangle
} from 'lucide-react';

export default function AdminDashboard() {
  const { user } = useAuth();
  const [activeTab, setActiveTab] = useState('users');

  // Stats state
  const [stats, setStats] = useState(null);
  const [statsLoading, setStatsLoading] = useState(true);

  // Users state
  const [users, setUsers] = useState([]);
  const [usersLoading, setUsersLoading] = useState(true);
  const [searchQuery, setSearchQuery] = useState('');

  // Create Investigator Modal
  const [showAddModal, setShowAddModal] = useState(false);
  const [fullName, setFullName] = useState('');
  const [email, setEmail] = useState('');
  const [department, setDepartment] = useState('Criminal Investigation');
  const [createLoading, setCreateLoading] = useState(false);
  const [createError, setCreateError] = useState('');

  // Temporary Password Display Modal
  const [tempPasswordData, setTempPasswordData] = useState(null);
  const [copied, setCopied] = useState(false);

  // Audit Logs state
  const [auditLogs, setAuditLogs] = useState([]);
  const [logsLoading, setLogsLoading] = useState(false);

  // All Cases state
  const [allCases, setAllCases] = useState([]);
  const [casesLoading, setCasesLoading] = useState(false);

  useEffect(() => {
    loadStats();
    loadUsers();
  }, []);

  useEffect(() => {
    if (activeTab === 'audit') {
      loadAuditLogs();
    } else if (activeTab === 'cases') {
      loadAllCases();
    }
  }, [activeTab]);

  const loadStats = async () => {
    try {
      setStatsLoading(true);
      const res = await api.get('/admin/stats');
      if (res?.data) {
        setStats(res.data);
      }
    } catch (e) {
      console.error('Failed to load administrative stats:', e);
    } finally {
      setStatsLoading(false);
    }
  };

  const loadUsers = async () => {
    try {
      setUsersLoading(true);
      const res = await api.get('/admin/users');
      if (res?.data) {
        setUsers(res.data);
      }
    } catch (e) {
      console.error('Failed to load users:', e);
    } finally {
      setUsersLoading(false);
    }
  };

  const loadAuditLogs = async () => {
    try {
      setLogsLoading(true);
      const res = await api.get('/admin/audit-logs');
      if (res?.data) {
        setAuditLogs(res.data);
      }
    } catch (e) {
      console.error('Failed to load audit logs:', e);
    } finally {
      setLogsLoading(false);
    }
  };

  const loadAllCases = async () => {
    try {
      setCasesLoading(true);
      const res = await api.get('/cases');
      if (res?.data) {
        setAllCases(res.data);
      }
    } catch (e) {
      console.error('Failed to load cases:', e);
    } finally {
      setCasesLoading(false);
    }
  };

  const handleCreateInvestigator = async (e) => {
    e.preventDefault();
    setCreateError('');

    const cleanEmail = email.trim().toLowerCase();
    if (!cleanEmail.endsWith('@gmail.com')) {
      setCreateError('Investigator account email must end in @gmail.com');
      return;
    }

    try {
      setCreateLoading(true);
      const res = await api.post('/admin/users', {
        fullName: fullName.trim(),
        email: cleanEmail,
        department: department.trim(),
      });

      if (res?.data) {
        setShowAddModal(false);
        setTempPasswordData(res.data);
        setFullName('');
        setEmail('');
        setDepartment('Criminal Investigation');
        loadUsers();
        loadStats();
      }
    } catch (err) {
      setCreateError(err.message || 'Failed to create investigator');
    } finally {
      setCreateLoading(false);
    }
  };

  // User toggle confirmation modal
  const [userToToggle, setUserToToggle] = useState(null);
  const [togglingStatus, setTogglingStatus] = useState(false);

  const handleConfirmToggleStatus = async () => {
    if (!userToToggle) return;
    try {
      setTogglingStatus(true);
      const res = await api.patch(`/admin/users/${userToToggle.id}/status`, {});
      const updatedUser = res?.data || res;
      const newActive = updatedUser?.active !== undefined ? updatedUser.active : !userToToggle.active;
      setUsers((prev) =>
        prev.map((u) => (u.id === userToToggle.id ? { ...u, active: newActive } : u))
      );
      setUserToToggle(null);
      await loadStats();
      if (activeTab === 'audit') {
        loadAuditLogs();
      }
    } catch (err) {
      alert(err.message || 'Failed to update user status');
    } finally {
      setTogglingStatus(false);
    }
  };

  const copyToClipboard = (text) => {
    navigator.clipboard.writeText(text);
    setCopied(true);
    setTimeout(() => setCopied(false), 2500);
  };

  const filteredUsers = users.filter((u) => {
    const query = searchQuery.toLowerCase();
    return (
      u.fullName?.toLowerCase().includes(query) ||
      u.email?.toLowerCase().includes(query) ||
      u.department?.toLowerCase().includes(query)
    );
  });

  return (
    <div className="min-h-screen bg-slate-50 flex flex-col text-slate-800">
      <AppNavbar />

      <main className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-8 w-full flex-1">
        {/* Header with Title & Action */}
        <div className="flex flex-col sm:flex-row justify-between items-start sm:items-center gap-4 mb-6">
          <div>
            <h1 className="text-2xl sm:text-3xl font-extrabold text-slate-900 tracking-tight">
              Administrative Governance
            </h1>
            <p className="text-xs sm:text-sm text-slate-500 mt-1">
              Account provisioning, departmental role access, and audit ledger tracking.
            </p>
          </div>
          {activeTab === 'users' && (
            <button
              onClick={() => {
                setCreateError('');
                setShowAddModal(true);
              }}
              className="btn-primary space-x-2"
              id="add-investigator-btn"
            >
              <Plus className="w-4 h-4" />
              <span>Add Investigator</span>
            </button>
          )}
        </div>

        {/* Quick Metrics Bar with Skeletons */}
        <div className="grid grid-cols-2 lg:grid-cols-4 gap-4 mb-8">
          <div className="card p-4 bg-white">
            <span className="text-[11px] font-semibold uppercase tracking-wider text-slate-500">
              Total Accounts
            </span>
            {statsLoading ? (
              <div className="h-7 w-12 skeleton mt-2"></div>
            ) : (
              <div className="text-2xl font-extrabold text-slate-900 mt-1">{stats?.totalUsers ?? users.length}</div>
            )}
          </div>

          <div className="card p-4 bg-white">
            <span className="text-[11px] font-semibold uppercase tracking-wider text-slate-500">
              Active Investigators
            </span>
            {statsLoading ? (
              <div className="h-7 w-12 skeleton mt-2"></div>
            ) : (
              <div className="text-2xl font-extrabold text-brand-900 mt-1">{stats?.activeInvestigators ?? 0}</div>
            )}
          </div>

          <div className="card p-4 bg-white">
            <span className="text-[11px] font-semibold uppercase tracking-wider text-slate-500">
              Total Cases
            </span>
            {statsLoading ? (
              <div className="h-7 w-12 skeleton mt-2"></div>
            ) : (
              <div className="text-2xl font-extrabold text-slate-900 mt-1">{stats?.totalCases ?? 0}</div>
            )}
          </div>

          <div className="card p-4 bg-white">
            <span className="text-[11px] font-semibold uppercase tracking-wider text-slate-500">
              Recorded Audit Events
            </span>
            {statsLoading ? (
              <div className="h-7 w-12 skeleton mt-2"></div>
            ) : (
              <div className="text-2xl font-extrabold text-slate-900 mt-1">{stats?.totalAuditLogs ?? 0}</div>
            )}
          </div>
        </div>

        {/* Navigation Tabs */}
        <div className="border-b border-slate-200 mb-6">
          <nav className="flex space-x-8 -mb-px">
            <button
              onClick={() => setActiveTab('users')}
              className={`pb-3.5 px-1 text-sm font-semibold border-b-2 transition-colors flex items-center space-x-2 ${
                activeTab === 'users'
                  ? 'border-brand-900 text-brand-900'
                  : 'border-transparent text-slate-500 hover:text-slate-700 hover:border-slate-300'
              }`}
            >
              <Users className="w-4 h-4" />
              <span>Manage Users</span>
            </button>

            <button
              onClick={() => setActiveTab('cases')}
              className={`pb-3.5 px-1 text-sm font-semibold border-b-2 transition-colors flex items-center space-x-2 ${
                activeTab === 'cases'
                  ? 'border-brand-900 text-brand-900'
                  : 'border-transparent text-slate-500 hover:text-slate-700 hover:border-slate-300'
              }`}
            >
              <Briefcase className="w-4 h-4" />
              <span>All Cases</span>
            </button>

            <button
              onClick={() => setActiveTab('audit')}
              className={`pb-3.5 px-1 text-sm font-semibold border-b-2 transition-colors flex items-center space-x-2 ${
                activeTab === 'audit'
                  ? 'border-brand-900 text-brand-900'
                  : 'border-transparent text-slate-500 hover:text-slate-700 hover:border-slate-300'
              }`}
            >
              <History className="w-4 h-4" />
              <span>Audit Log</span>
            </button>
          </nav>
        </div>

        {/* TAB 1: MANAGE USERS */}
        {activeTab === 'users' && (
          <div className="space-y-4 animate-fade-in">
            {/* Search Filter */}
            <div className="flex justify-between items-center">
              <div className="relative max-w-sm w-full">
                <Search className="w-4 h-4 absolute left-3 top-1/2 -translate-y-1/2 text-slate-400" />
                <input
                  type="text"
                  placeholder="Filter by name, email, department..."
                  value={searchQuery}
                  onChange={(e) => setSearchQuery(e.target.value)}
                  className="input-field pl-9 py-1.5 text-xs"
                />
              </div>
              <span className="text-xs text-slate-500">
                Showing {filteredUsers.length} user{filteredUsers.length === 1 ? '' : 's'}
              </span>
            </div>

            {/* Users Table */}
            <div className="card overflow-hidden bg-white border border-slate-200">
              <div className="overflow-x-auto">
                <table className="min-w-full divide-y divide-slate-200 text-left text-xs">
                  <thead className="bg-slate-50 font-semibold text-slate-600">
                    <tr>
                      <th className="py-3 px-4">User</th>
                      <th className="py-3 px-4">Role</th>
                      <th className="py-3 px-4">Department</th>
                      <th className="py-3 px-4">Credential Status</th>
                      <th className="py-3 px-4 text-right">Actions</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-slate-100 font-normal text-slate-700">
                    {usersLoading ? (
                      <tr>
                        <td colSpan="5" className="p-6">
                          <div className="space-y-3">
                            <div className="h-4 skeleton w-3/4"></div>
                            <div className="h-4 skeleton w-1/2"></div>
                            <div className="h-4 skeleton w-2/3"></div>
                          </div>
                        </td>
                      </tr>
                    ) : filteredUsers.length === 0 ? (
                      <tr>
                        <td colSpan="5" className="py-8 text-center text-slate-400">
                          No users found matching your search.
                        </td>
                      </tr>
                    ) : (
                      filteredUsers.map((u) => (
                        <tr key={u.id} className="hover:bg-slate-50/70 transition-colors">
                          <td className="py-3 px-4">
                            <div className="font-semibold text-slate-900">{u.fullName}</div>
                            <div className="font-mono text-[11px] text-slate-500">{u.email}</div>
                          </td>
                          <td className="py-3 px-4">
                            <span
                              className={`px-2 py-0.5 rounded text-[11px] font-medium ${
                                u.role === 'ROLE_ADMIN'
                                  ? 'bg-purple-100 text-purple-800'
                                  : 'bg-brand-50 text-brand-900'
                              }`}
                            >
                              {u.role === 'ROLE_ADMIN' ? 'Administrator' : 'Investigator'}
                            </span>
                          </td>
                          <td className="py-3 px-4 text-slate-600">{u.department || 'General'}</td>
                          <td className="py-3 px-4">
                            {!u.active ? (
                              <span className="badge bg-red-100 text-red-800 border border-red-200">
                                Deactivated
                              </span>
                            ) : u.requiresPasswordChange ? (
                              <span className="badge bg-amber-100 text-amber-800 border border-amber-200">
                                Password Reset Required
                              </span>
                            ) : (
                              <span className="badge bg-emerald-100 text-emerald-800 border border-emerald-200">
                                Active
                              </span>
                            )}
                          </td>
                          <td className="py-3 px-4 text-right">
                            {u.role !== 'ROLE_ADMIN' && (
                              <button
                                onClick={() => setUserToToggle(u)}
                                className={`text-xs font-semibold px-2.5 py-1 rounded transition-colors ${
                                  u.active
                                    ? 'text-red-700 bg-red-50 hover:bg-red-100 border border-red-200'
                                    : 'text-emerald-700 bg-emerald-50 hover:bg-emerald-100 border border-emerald-200'
                                }`}
                                id={`toggle-user-${u.id}-btn`}
                              >
                                {u.active ? 'Deactivate' : 'Reactivate'}
                              </button>
                            )}
                          </td>
                        </tr>
                      ))
                    )}
                  </tbody>
                </table>
              </div>
            </div>
          </div>
        )}

        {/* TAB 2: ALL CASES */}
        {activeTab === 'cases' && (
          <div className="space-y-4 animate-fade-in">
            <div className="card overflow-hidden bg-white border border-slate-200">
              <div className="overflow-x-auto">
                <table className="min-w-full divide-y divide-slate-200 text-left text-xs">
                  <thead className="bg-slate-50 font-semibold text-slate-600">
                    <tr>
                      <th className="py-3 px-4">Case #</th>
                      <th className="py-3 px-4">Title</th>
                      <th className="py-3 px-4">Lead Investigator</th>
                      <th className="py-3 px-4">Status</th>
                      <th className="py-3 px-4">Evidence Records</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-slate-100 text-slate-700">
                    {casesLoading ? (
                      <tr>
                        <td colSpan="5" className="p-6">
                          <div className="space-y-3">
                            <div className="h-4 skeleton w-3/4"></div>
                            <div className="h-4 skeleton w-1/2"></div>
                          </div>
                        </td>
                      </tr>
                    ) : allCases.length === 0 ? (
                      <tr>
                        <td colSpan="5" className="py-8 text-center text-slate-400">
                          No cases created in the system yet.
                        </td>
                      </tr>
                    ) : (
                      allCases.map((c) => (
                        <tr key={c.id} className="hover:bg-slate-50/70 transition-colors">
                          <td className="py-3 px-4 font-mono font-bold text-slate-900">{c.caseNumber}</td>
                          <td className="py-3 px-4 font-medium text-slate-900">{c.title}</td>
                          <td className="py-3 px-4 text-slate-600">{c.leadInvestigatorName}</td>
                          <td className="py-3 px-4">
                            <span className="badge bg-slate-100 text-slate-800 border border-slate-200">
                              {c.status}
                            </span>
                          </td>
                          <td className="py-3 px-4 text-slate-600">
                            {c.statementCount} statement{c.statementCount === 1 ? '' : 's'} &bull;{' '}
                            {c.contradictionCount} contradiction{c.contradictionCount === 1 ? '' : 's'}
                          </td>
                        </tr>
                      ))
                    )}
                  </tbody>
                </table>
              </div>
            </div>
          </div>
        )}

        {/* TAB 3: AUDIT LOG */}
        {activeTab === 'audit' && (
          <div className="space-y-4 animate-fade-in">
            <div className="card overflow-hidden bg-white border border-slate-200">
              <div className="overflow-x-auto">
                <table className="min-w-full divide-y divide-slate-200 text-left text-xs">
                  <thead className="bg-slate-50 font-semibold text-slate-600">
                    <tr>
                      <th className="py-3 px-4">Timestamp</th>
                      <th className="py-3 px-4">User</th>
                      <th className="py-3 px-4">Action</th>
                      <th className="py-3 px-4">Details</th>
                      <th className="py-3 px-4">IP Address</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-slate-100 text-slate-700">
                    {logsLoading ? (
                      <tr>
                        <td colSpan="5" className="p-6">
                          <div className="space-y-3">
                            <div className="h-4 skeleton w-3/4"></div>
                            <div className="h-4 skeleton w-1/2"></div>
                          </div>
                        </td>
                      </tr>
                    ) : auditLogs.length === 0 ? (
                      <tr>
                        <td colSpan="5" className="py-8 text-center text-slate-400">
                          No audit entries recorded yet.
                        </td>
                      </tr>
                    ) : (
                      auditLogs.map((log) => (
                        <tr key={log.id} className="hover:bg-slate-50/70 transition-colors">
                          <td className="py-3 px-4 text-slate-500 whitespace-nowrap font-mono text-[11px]">
                            {new Date(log.timestamp).toLocaleString()}
                          </td>
                          <td className="py-3 px-4 font-medium text-slate-900">{log.userEmail || 'System'}</td>
                          <td className="py-3 px-4">
                            <span className="font-mono text-[11px] font-semibold bg-slate-100 text-slate-800 px-2 py-0.5 rounded">
                              {log.action}
                            </span>
                          </td>
                          <td className="py-3 px-4 text-slate-600 max-w-md truncate">{log.details}</td>
                          <td className="py-3 px-4 font-mono text-[11px] text-slate-400">{log.ipAddress}</td>
                        </tr>
                      ))
                    )}
                  </tbody>
                </table>
              </div>
            </div>
          </div>
        )}
      </main>

      {/* CREATE INVESTIGATOR MODAL */}
      {showAddModal && (
        <div className="fixed inset-0 z-50 bg-slate-900/60 backdrop-blur-sm flex items-center justify-center p-4 animate-fade-in">
          <div className="card bg-white max-w-md w-full p-6 space-y-5 shadow-elevated border border-slate-200">
            <div className="flex items-center justify-between border-b border-slate-100 pb-3">
              <div className="flex items-center space-x-2 text-brand-900 font-bold text-base">
                <Users className="w-5 h-5" />
                <span>Create Investigator Account</span>
              </div>
              <button
                onClick={() => setShowAddModal(false)}
                className="text-slate-400 hover:text-slate-600 text-sm font-semibold"
              >
                Cancel
              </button>
            </div>

            {createError && (
              <div className="p-3 bg-red-50 border border-red-200 rounded-lg text-xs text-red-800 flex items-start space-x-2">
                <AlertCircle className="w-4 h-4 text-red-600 shrink-0 mt-0.5" />
                <span>{createError}</span>
              </div>
            )}

            <form onSubmit={handleCreateInvestigator} className="space-y-4">
              <div>
                <label className="block text-xs font-semibold uppercase tracking-wider text-slate-700 mb-1">
                  Full Name
                </label>
                <input
                  type="text"
                  required
                  placeholder="e.g. Ramesh Kumar"
                  value={fullName}
                  onChange={(e) => setFullName(e.target.value)}
                  className="input-field"
                  id="inv-name-input"
                />
              </div>

              <div>
                <label className="block text-xs font-semibold uppercase tracking-wider text-slate-700 mb-1">
                  Authorized Gmail Address
                </label>
                <input
                  type="email"
                  required
                  placeholder="ramesh@gmail.com"
                  value={email}
                  onChange={(e) => setEmail(e.target.value)}
                  className="input-field"
                  id="inv-email-input"
                />
                <p className="mt-1 text-[11px] text-slate-500">Must end in @gmail.com</p>
              </div>

              <div>
                <label className="block text-xs font-semibold uppercase tracking-wider text-slate-700 mb-1">
                  Department / Unit
                </label>
                <input
                  type="text"
                  required
                  placeholder="e.g. Internal Affairs / HR Compliance"
                  value={department}
                  onChange={(e) => setDepartment(e.target.value)}
                  className="input-field"
                  id="inv-dept-input"
                />
              </div>

              <div className="pt-2">
                <button
                  type="submit"
                  disabled={createLoading}
                  className="btn-primary w-full py-2.5 text-sm"
                  id="inv-submit-btn"
                >
                  {createLoading ? 'Provisioning Account...' : 'Generate Investigator Account'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* TEMPORARY PASSWORD DISPLAY MODAL (SHOWN ONCE) */}
      {tempPasswordData && (
        <div className="fixed inset-0 z-50 bg-slate-900/60 backdrop-blur-sm flex items-center justify-center p-4 animate-fade-in">
          <div className="card bg-white max-w-md w-full p-6 space-y-5 shadow-elevated border border-brand-200">
            <div className="flex items-center space-x-2 text-emerald-700">
              <UserCheck className="w-6 h-6" />
              <h3 className="text-lg font-bold text-slate-900">Investigator Provisioned</h3>
            </div>

            <div className="text-xs text-slate-600 space-y-1">
              <p>
                <strong>Investigator:</strong> {tempPasswordData.fullName}
              </p>
              <p>
                <strong>Email:</strong> {tempPasswordData.email}
              </p>
              <p>
                <strong>Department:</strong> {tempPasswordData.department}
              </p>
            </div>

            {/* Warning Message per prompt requirement */}
            <div className="p-3 bg-amber-50 border border-amber-200 rounded-lg text-xs text-amber-900">
              <strong>Important:</strong> Share this password with the investigator. It will not be shown again.
            </div>

            {/* Copyable Box */}
            <div className="p-3.5 bg-slate-900 rounded-lg flex items-center justify-between">
              <span className="font-mono text-sm font-bold text-emerald-400 select-all tracking-wider" id="temp-password-text">
                {tempPasswordData.temporaryPassword}
              </span>
              <button
                onClick={() => copyToClipboard(tempPasswordData.temporaryPassword)}
                className="inline-flex items-center space-x-1 text-xs text-slate-200 hover:text-white bg-slate-800 px-2.5 py-1.5 rounded transition-colors"
                id="copy-temp-password-btn"
              >
                {copied ? (
                  <>
                    <Check className="w-3.5 h-3.5 text-emerald-400" />
                    <span>Copied!</span>
                  </>
                ) : (
                  <>
                    <Copy className="w-3.5 h-3.5" />
                    <span>Copy</span>
                  </>
                )}
              </button>
            </div>

            <p className="text-[11px] text-slate-500">
              The investigator will be required to set their own permanent password on their first login.
            </p>

            <button
              onClick={() => setTempPasswordData(null)}
              className="btn-primary w-full py-2 text-xs"
              id="close-temp-password-modal"
            >
              Done & Close
            </button>
          </div>
        </div>
      )}

      {/* CONFIRM TOGGLE USER STATUS MODAL */}
      {userToToggle && (
        <div className="fixed inset-0 z-50 bg-slate-900/60 backdrop-blur-sm flex items-center justify-center p-4 animate-fade-in">
          <div className="card bg-white max-w-md w-full p-6 space-y-4 shadow-elevated border border-slate-200">
            <div className="flex items-center space-x-3">
              <div
                className={`w-10 h-10 rounded-full flex items-center justify-center shrink-0 ${
                  userToToggle.active ? 'bg-red-100 text-red-600' : 'bg-emerald-100 text-emerald-600'
                }`}
              >
                <AlertTriangle className="w-5 h-5" />
              </div>
              <div>
                <h3 className="text-base font-bold text-slate-900">
                  {userToToggle.active ? 'Confirm Deactivation' : 'Confirm Reactivation'}
                </h3>
                <p className="text-xs text-slate-500 font-mono">{userToToggle.email}</p>
              </div>
            </div>

            <p className="text-xs text-slate-600 leading-relaxed">
              {userToToggle.active
                ? `Are you sure you want to deactivate ${userToToggle.fullName}? They will no longer be able to log in.`
                : `Are you sure you want to reactivate ${userToToggle.fullName}? They will be permitted to log in.`}
            </p>

            <div className="flex justify-end space-x-3 pt-3 border-t border-slate-100">
              <button
                type="button"
                onClick={() => setUserToToggle(null)}
                disabled={togglingStatus}
                className="btn-secondary text-xs"
                id="cancel-toggle-user-btn"
              >
                Cancel
              </button>
              <button
                type="button"
                onClick={handleConfirmToggleStatus}
                disabled={togglingStatus}
                className={`text-xs font-semibold px-4 py-2 rounded-lg text-white transition-colors ${
                  userToToggle.active
                    ? 'bg-red-600 hover:bg-red-700'
                    : 'bg-emerald-600 hover:bg-emerald-700'
                }`}
                id="confirm-toggle-user-btn"
              >
                {togglingStatus
                  ? userToToggle.active
                    ? 'Deactivating...'
                    : 'Reactivating...'
                  : userToToggle.active
                  ? 'Deactivate'
                  : 'Reactivate'}
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
