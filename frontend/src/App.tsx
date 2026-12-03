import { useCallback, useEffect, useState } from 'react';
import {
  Activity,
  ArrowLeftRight,
  Download,
  Landmark,
  LayoutDashboard,
  ListOrdered,
  LogOut,
  Plus,
  Repeat,
  Wallet,
} from 'lucide-react';
import { api, type TransactionFilters } from './api/client';
import { AccountModal } from './components/AccountModal';
import { AuditLogPanel } from './components/AuditLogPanel';
import { AuthScreen } from './components/AuthScreen';
import { BudgetsPanel } from './components/BudgetsPanel';
import { ChartsPanel } from './components/ChartsPanel';
import { QuickAddModal } from './components/QuickAddModal';
import { RecurringPanel } from './components/RecurringPanel';
import { SummaryCards } from './components/SummaryCards';
import { TransactionDetailModal } from './components/TransactionDetailModal';
import { useAuth } from './context/AuthContext';
import type {
  Account,
  AuditLog,
  Budget,
  Category,
  CategoryBreakdownItem,
  Granularity,
  OverviewReport,
  PeriodSummaryItem,
  RecurringRule,
  Transaction,
  TransactionPage,
  TransactionType,
} from './types/api';
import { formatAccountType, formatDateTime, formatMoney } from './utils/format';

type Tab = 'overview' | 'transactions' | 'accounts' | 'planning' | 'audit';

export default function App() {
  const { user, loading: authLoading, logout } = useAuth();
  const [tab, setTab] = useState<Tab>('overview');

  const [accounts, setAccounts] = useState<Account[]>([]);
  const [categories, setCategories] = useState<Category[]>([]);
  const [overview, setOverview] = useState<OverviewReport | null>(null);
  const [granularity, setGranularity] = useState<Granularity>('day');
  const [chartAccountId, setChartAccountId] = useState<number | ''>('');
  const [periods, setPeriods] = useState<PeriodSummaryItem[]>([]);
  const [categoryBreakdown, setCategoryBreakdown] = useState<CategoryBreakdownItem[]>([]);

  const [txPage, setTxPage] = useState<TransactionPage | null>(null);
  const [filters, setFilters] = useState<TransactionFilters>({ page: 0, size: 25 });
  const [fromDate, setFromDate] = useState('');
  const [toDate, setToDate] = useState('');

  const [budgets, setBudgets] = useState<Budget[]>([]);
  const [recurringRules, setRecurringRules] = useState<RecurringRule[]>([]);
  const [auditLogs, setAuditLogs] = useState<AuditLog[]>([]);

  const [showQuickAdd, setShowQuickAdd] = useState(false);
  const [editingTx, setEditingTx] = useState<Transaction | null>(null);
  const [selectedTx, setSelectedTx] = useState<Transaction | null>(null);
  const [showAccountModal, setShowAccountModal] = useState(false);
  const [editingAccount, setEditingAccount] = useState<Account | null>(null);
  const [error, setError] = useState<string | null>(null);

  const loadCoreData = useCallback(async () => {
    if (!user) return;
    try {
      setError(null);
      const [accList, catList, ov, periodRes, catBreakdown] = await Promise.all([
        api.listAccounts(),
        api.listCategories(),
        api.overviewReport(),
        api.periodSummary(granularity, chartAccountId),
        api.categoryBreakdown('expense'),
      ]);
      setAccounts(accList);
      setCategories(catList);
      setOverview(ov);
      setPeriods(periodRes.items);
      setCategoryBreakdown(catBreakdown);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to load dashboard data');
    }
  }, [user, granularity, chartAccountId]);

  const loadTransactions = useCallback(async () => {
    if (!user) return;
    try {
      const effectiveFilters: TransactionFilters = {
        ...filters,
        from: fromDate ? new Date(`${fromDate}T00:00:00`).toISOString() : undefined,
        to: toDate ? new Date(`${toDate}T23:59:59`).toISOString() : undefined,
      };
      const res = await api.listTransactions(effectiveFilters);
      setTxPage(res);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to load transactions');
    }
  }, [user, filters, fromDate, toDate]);

  const loadPlanningAndAudit = useCallback(async () => {
    if (!user) return;
    try {
      const [b, r, a] = await Promise.all([
        api.listBudgets(),
        api.listRecurringRules(),
        api.listAuditLogs(),
      ]);
      setBudgets(b);
      setRecurringRules(r);
      setAuditLogs(a.content);
    } catch {
      // ignore secondary tab errors
    }
  }, [user]);

  const refreshAll = useCallback(() => {
    loadCoreData();
    loadTransactions();
    loadPlanningAndAudit();
  }, [loadCoreData, loadTransactions, loadPlanningAndAudit]);

  useEffect(() => {
    loadCoreData();
  }, [loadCoreData]);

  useEffect(() => {
    loadTransactions();
  }, [loadTransactions]);

  useEffect(() => {
    loadPlanningAndAudit();
  }, [loadPlanningAndAudit]);

  if (authLoading) {
    return <div className="auth-page">Loading workspace...</div>;
  }

  if (!user) {
    return <AuthScreen />;
  }

  const currency = user.baseCurrency;

  function clearFilters() {
    setFilters({ page: 0, size: 25 });
    setFromDate('');
    setToDate('');
  }

  function renderTxAmount(tx: Transaction) {
    const prefix = tx.type === 'income' ? '+' : tx.type === 'expense' ? '-' : '';
    const cls =
      tx.type === 'income'
        ? 'text-income'
        : tx.type === 'expense'
        ? 'text-expense'
        : 'text-transfer';
    return (
      <span className={`mono-num ${cls}`} style={{ fontWeight: 700 }}>
        {prefix}
        {formatMoney(tx.amount, tx.currency)}
      </span>
    );
  }

  return (
    <div className="app-shell">
      <header className="topbar">
        <div className="topbar-inner">
          <div className="brand">
            <div className="brand-badge">
              <Wallet size={18} />
            </div>
            <span>LedgerFlow</span>
          </div>

          <nav className="nav-tabs">
            <button
              className={`nav-tab ${tab === 'overview' ? 'active' : ''}`}
              onClick={() => setTab('overview')}
              type="button"
            >
              <LayoutDashboard size={15} /> Overview
            </button>
            <button
              className={`nav-tab ${tab === 'transactions' ? 'active' : ''}`}
              onClick={() => setTab('transactions')}
              type="button"
            >
              <ListOrdered size={15} /> Transactions
            </button>
            <button
              className={`nav-tab ${tab === 'accounts' ? 'active' : ''}`}
              onClick={() => setTab('accounts')}
              type="button"
            >
              <Landmark size={15} /> Accounts
            </button>
            <button
              className={`nav-tab ${tab === 'planning' ? 'active' : ''}`}
              onClick={() => setTab('planning')}
              type="button"
            >
              <Repeat size={15} /> Budgets &amp; Recurring
            </button>
            <button
              className={`nav-tab ${tab === 'audit' ? 'active' : ''}`}
              onClick={() => setTab('audit')}
              type="button"
            >
              <Activity size={15} /> Audit Trail
            </button>
          </nav>

          <div className="topbar-actions">
            <button
              className="btn btn-primary"
              type="button"
              onClick={() => {
                setEditingTx(null);
                setShowQuickAdd(true);
              }}
            >
              <Plus size={16} /> Quick Add
            </button>
            <button
              className="btn btn-secondary btn-sm"
              type="button"
              title={`Signed in as ${user.email}`}
              onClick={logout}
            >
              <LogOut size={15} /> Sign Out
            </button>
          </div>
        </div>
      </header>

      <main className="main-container">
        {error && <div className="error-banner">{error}</div>}

        {tab === 'overview' && (
          <>
            <SummaryCards overview={overview} />

            <div className="card">
              <div className="card-header">
                <h3 className="card-title">Account Balances</h3>
                <button
                  className="btn btn-secondary btn-sm"
                  type="button"
                  onClick={() => setTab('accounts')}
                >
                  Manage Accounts
                </button>
              </div>
              <div className="grid-3">
                {accounts
                  .filter((a) => a.active)
                  .map((a) => (
                    <div
                      key={a.id}
                      style={{
                        border: '1px solid var(--border)',
                        borderRadius: 10,
                        padding: 14,
                        background: 'var(--surface-muted)',
                        cursor: 'pointer',
                      }}
                      onClick={() => {
                        setFilters((f) => ({ ...f, accountId: a.id, page: 0 }));
                        setTab('transactions');
                      }}
                    >
                      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                        <span style={{ fontWeight: 700 }}>{a.name}</span>
                        <span className="badge badge-neutral">{formatAccountType(a.type)}</span>
                      </div>
                      <div className="summary-value mono-num" style={{ fontSize: 20, marginTop: 8 }}>
                        {formatMoney(a.balance, a.currency)}
                      </div>
                    </div>
                  ))}
              </div>
            </div>

            <ChartsPanel
              granularity={granularity}
              onGranularityChange={setGranularity}
              accountFilter={chartAccountId}
              onAccountFilterChange={setChartAccountId}
              accounts={accounts}
              periods={periods}
              categoryBreakdown={categoryBreakdown}
              currency={currency}
            />

            <div className="card">
              <div className="card-header">
                <h3 className="card-title">
                  {granularity === 'day'
                    ? 'Daily'
                    : granularity === 'month'
                    ? 'Monthly'
                    : 'Yearly'}{' '}
                  Collection Summary
                </h3>
              </div>
              {periods.length === 0 ? (
                <div className="empty-state">No period totals yet.</div>
              ) : (
                <div className="table-wrap">
                  <table>
                    <thead>
                      <tr>
                        <th>Period</th>
                        <th style={{ textAlign: 'right' }}>Income</th>
                        <th style={{ textAlign: 'right' }}>Expense</th>
                        <th style={{ textAlign: 'right' }}>Net Spend</th>
                        <th style={{ textAlign: 'right' }}>Entries</th>
                      </tr>
                    </thead>
                    <tbody>
                      {periods.slice(0, 15).map((p) => (
                        <tr key={p.period}>
                          <td style={{ fontWeight: 600 }}>{p.period}</td>
                          <td className="mono-num text-income" style={{ textAlign: 'right' }}>
                            {formatMoney(p.totalIncome, currency)}
                          </td>
                          <td className="mono-num text-expense" style={{ textAlign: 'right' }}>
                            {formatMoney(p.totalExpense, currency)}
                          </td>
                          <td
                            className={`mono-num ${p.net >= 0 ? 'text-income' : 'text-expense'}`}
                            style={{ textAlign: 'right', fontWeight: 700 }}
                          >
                            {formatMoney(p.net, currency)}
                          </td>
                          <td className="mono-num" style={{ textAlign: 'right' }}>
                            {p.transactionCount}
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              )}
            </div>

            <div className="card">
              <div className="card-header">
                <h3 className="card-title">Recent Chronological Activity</h3>
                <button
                  className="btn btn-secondary btn-sm"
                  type="button"
                  onClick={() => setTab('transactions')}
                >
                  View All
                </button>
              </div>
              {!txPage || txPage.items.length === 0 ? (
                <div className="empty-state">
                  No transactions yet. Click <strong>Quick Add</strong> to record your first income or expense.
                </div>
              ) : (
                <div className="table-wrap">
                  <table>
                    <thead>
                      <tr>
                        <th>Date &amp; Time</th>
                        <th>Title</th>
                        <th>Type</th>
                        <th>Account</th>
                        <th>Category</th>
                        <th style={{ textAlign: 'right' }}>Amount</th>
                      </tr>
                    </thead>
                    <tbody>
                      {txPage.items.slice(0, 8).map((tx) => (
                        <tr
                          key={tx.id}
                          className="clickable-row"
                          onClick={() => setSelectedTx(tx)}
                        >
                          <td style={{ whiteSpace: 'nowrap' }}>
                            {formatDateTime(tx.occurredAt, user.timezone)}
                          </td>
                          <td style={{ fontWeight: 600 }}>{tx.title}</td>
                          <td>
                            <span className={`badge badge-${tx.type}`}>{tx.type}</span>
                          </td>
                          <td>
                            {tx.type === 'transfer' ? (
                              <span style={{ display: 'inline-flex', alignItems: 'center', gap: 4 }}>
                                {tx.accountName} <ArrowLeftRight size={13} /> {tx.toAccountName}
                              </span>
                            ) : (
                              tx.accountName
                            )}
                          </td>
                          <td>{tx.categoryName ?? (tx.type === 'transfer' ? 'Transfer' : 'Uncategorized')}</td>
                          <td style={{ textAlign: 'right' }}>{renderTxAmount(tx)}</td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              )}
            </div>
          </>
        )}

        {tab === 'transactions' && (
          <div className="card">
            <div className="card-header">
              <h3 className="card-title">All Transactions (Chronological)</h3>
              <div style={{ display: 'flex', gap: 8 }}>
                <button
                  className="btn btn-secondary btn-sm"
                  type="button"
                  onClick={clearFilters}
                >
                  Reset Filters
                </button>
                <button
                  className="btn btn-secondary btn-sm"
                  type="button"
                  onClick={() =>
                    api.downloadTransactionsCsv({
                      ...filters,
                      from: fromDate ? new Date(`${fromDate}T00:00:00`).toISOString() : undefined,
                      to: toDate ? new Date(`${toDate}T23:59:59`).toISOString() : undefined,
                    })
                  }
                >
                  <Download size={14} /> Export CSV
                </button>
              </div>
            </div>

            <div className="filters-bar">
              <input
                className="input"
                placeholder="Search title, notes, counterparty, amount..."
                value={filters.q ?? ''}
                onChange={(e) =>
                  setFilters((f) => ({ ...f, q: e.target.value, page: 0 }))
                }
              />

              <select
                className="select"
                value={filters.type ?? ''}
                onChange={(e) =>
                  setFilters((f) => ({
                    ...f,
                    type: e.target.value as TransactionType | '',
                    page: 0,
                  }))
                }
              >
                <option value="">All Types</option>
                <option value="income">Income</option>
                <option value="expense">Expense</option>
                <option value="transfer">Transfer</option>
              </select>

              <select
                className="select"
                value={filters.accountId ?? ''}
                onChange={(e) =>
                  setFilters((f) => ({
                    ...f,
                    accountId: e.target.value ? Number(e.target.value) : '',
                    page: 0,
                  }))
                }
              >
                <option value="">All Accounts</option>
                {accounts.map((a) => (
                  <option key={a.id} value={a.id}>
                    {a.name}
                  </option>
                ))}
              </select>

              <select
                className="select"
                value={filters.categoryId ?? ''}
                onChange={(e) =>
                  setFilters((f) => ({
                    ...f,
                    categoryId: e.target.value ? Number(e.target.value) : '',
                    page: 0,
                  }))
                }
              >
                <option value="">All Categories</option>
                {categories.map((c) => (
                  <option key={c.id} value={c.id}>
                    {c.name} ({c.type})
                  </option>
                ))}
              </select>

              <input
                className="input"
                type="date"
                title="From date"
                value={fromDate}
                onChange={(e) => {
                  setFromDate(e.target.value);
                  setFilters((f) => ({ ...f, page: 0 }));
                }}
              />

              <input
                className="input"
                type="date"
                title="To date"
                value={toDate}
                onChange={(e) => {
                  setToDate(e.target.value);
                  setFilters((f) => ({ ...f, page: 0 }));
                }}
              />
            </div>

            {!txPage || txPage.items.length === 0 ? (
              <div className="empty-state">No transactions match the current filters.</div>
            ) : (
              <>
                <div className="table-wrap">
                  <table>
                    <thead>
                      <tr>
                        <th>Date &amp; Time</th>
                        <th>Title &amp; Details</th>
                        <th>Type</th>
                        <th>Account</th>
                        <th>Category</th>
                        <th style={{ textAlign: 'right' }}>Amount</th>
                      </tr>
                    </thead>
                    <tbody>
                      {txPage.items.map((tx) => (
                        <tr
                          key={tx.id}
                          className="clickable-row"
                          onClick={() => setSelectedTx(tx)}
                        >
                          <td style={{ whiteSpace: 'nowrap' }}>
                            {formatDateTime(tx.occurredAt, user.timezone)}
                          </td>
                          <td>
                            <div style={{ fontWeight: 600 }}>{tx.title}</div>
                            {(tx.counterparty || tx.description) && (
                              <div className="text-muted" style={{ fontSize: 12 }}>
                                {[tx.counterparty, tx.description].filter(Boolean).join(' · ')}
                              </div>
                            )}
                          </td>
                          <td>
                            <span className={`badge badge-${tx.type}`}>{tx.type}</span>
                          </td>
                          <td>
                            {tx.type === 'transfer' ? (
                              <span style={{ display: 'inline-flex', alignItems: 'center', gap: 4 }}>
                                {tx.accountName} <ArrowLeftRight size={13} /> {tx.toAccountName}
                              </span>
                            ) : (
                              tx.accountName
                            )}
                          </td>
                          <td>
                            {tx.categoryName ?? (tx.type === 'transfer' ? 'Transfer' : 'Uncategorized')}
                          </td>
                          <td style={{ textAlign: 'right' }}>{renderTxAmount(tx)}</td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>

                <div className="pagination">
                  <span>
                    Showing {txPage.items.length} of {txPage.totalElements} transactions
                  </span>
                  <div style={{ display: 'flex', gap: 8 }}>
                    <button
                      className="btn btn-secondary btn-sm"
                      type="button"
                      disabled={txPage.page <= 0}
                      onClick={() => setFilters((f) => ({ ...f, page: (f.page ?? 0) - 1 }))}
                    >
                      Previous
                    </button>
                    <span style={{ alignSelf: 'center' }}>
                      Page {txPage.page + 1} of {Math.max(txPage.totalPages, 1)}
                    </span>
                    <button
                      className="btn btn-secondary btn-sm"
                      type="button"
                      disabled={txPage.page + 1 >= txPage.totalPages}
                      onClick={() => setFilters((f) => ({ ...f, page: (f.page ?? 0) + 1 }))}
                    >
                      Next
                    </button>
                  </div>
                </div>
              </>
            )}
          </div>
        )}

        {tab === 'accounts' && (
          <div className="card">
            <div className="card-header">
              <h3 className="card-title">Accounts &amp; Running Balances</h3>
              <button
                className="btn btn-primary btn-sm"
                type="button"
                onClick={() => {
                  setEditingAccount(null);
                  setShowAccountModal(true);
                }}
              >
                <Plus size={14} /> Add Account
              </button>
            </div>
            <div className="grid-3">
              {accounts.map((a) => (
                <div
                  key={a.id}
                  className="card"
                  style={{
                    background: a.active ? 'var(--surface)' : 'var(--surface-muted)',
                    opacity: a.active ? 1 : 0.7,
                  }}
                >
                  <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                    <span style={{ fontWeight: 700, fontSize: 16 }}>{a.name}</span>
                    <span className="badge badge-neutral">{formatAccountType(a.type)}</span>
                  </div>
                  <div className="summary-value mono-num" style={{ marginTop: 10 }}>
                    {formatMoney(a.balance, a.currency)}
                  </div>
                  <div className="text-muted mono-num" style={{ fontSize: 12, marginTop: 6 }}>
                    Opening Balance: {formatMoney(a.openingBalance, a.currency)}
                  </div>
                  <div style={{ display: 'flex', gap: 8, marginTop: 14 }}>
                    <button
                      className="btn btn-secondary btn-sm"
                      type="button"
                      onClick={() => {
                        setFilters((f) => ({ ...f, accountId: a.id, page: 0 }));
                        setTab('transactions');
                      }}
                    >
                      View Ledger
                    </button>
                    <button
                      className="btn btn-secondary btn-sm"
                      type="button"
                      onClick={() => {
                        setEditingAccount(a);
                        setShowAccountModal(true);
                      }}
                    >
                      Edit
                    </button>
                  </div>
                </div>
              ))}
            </div>
          </div>
        )}

        {tab === 'planning' && (
          <div style={{ display: 'flex', flexDirection: 'column', gap: 24 }}>
            <BudgetsPanel
              budgets={budgets}
              categories={categories}
              currency={currency}
              onChanged={refreshAll}
            />
            <RecurringPanel
              rules={recurringRules}
              accounts={accounts}
              categories={categories}
              currency={currency}
              onChanged={refreshAll}
            />
          </div>
        )}

        {tab === 'audit' && <AuditLogPanel logs={auditLogs} timezone={user.timezone} />}
      </main>

      {showQuickAdd && (
        <QuickAddModal
          accounts={accounts}
          categories={categories}
          existing={editingTx}
          onClose={() => {
            setShowQuickAdd(false);
            setEditingTx(null);
          }}
          onSaved={refreshAll}
          onCategoryCreated={(cat) => setCategories((prev) => [...prev, cat])}
        />
      )}

      {selectedTx && (
        <TransactionDetailModal
          transaction={selectedTx}
          timezone={user.timezone}
          onClose={() => setSelectedTx(null)}
          onEdit={(tx) => {
            setSelectedTx(null);
            setEditingTx(tx);
            setShowQuickAdd(true);
          }}
          onDeleted={refreshAll}
        />
      )}

      {showAccountModal && (
        <AccountModal
          account={editingAccount}
          defaultCurrency={currency}
          onClose={() => {
            setShowAccountModal(false);
            setEditingAccount(null);
          }}
          onSaved={refreshAll}
        />
      )}
    </div>
  );
}
