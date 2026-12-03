import React, { useState } from 'react';
import { Play, Trash2 } from 'lucide-react';
import { api } from '../api/client';
import type { Account, Category, RecurringRule } from '../types/api';
import { formatMoney } from '../utils/format';

interface RecurringPanelProps {
  rules: RecurringRule[];
  accounts: Account[];
  categories: Category[];
  currency: string;
  onChanged: () => void;
}

export function RecurringPanel({
  rules,
  accounts,
  categories,
  currency,
  onChanged,
}: RecurringPanelProps) {
  const [type, setType] = useState<'income' | 'expense'>('expense');
  const [title, setTitle] = useState('');
  const [amount, setAmount] = useState('');
  const [accountId, setAccountId] = useState<number>(accounts[0]?.id ?? 0);
  const [categoryId, setCategoryId] = useState<string>('');
  const [frequency, setFrequency] = useState<'daily' | 'weekly' | 'monthly' | 'yearly'>('monthly');
  const [nextRunDate, setNextRunDate] = useState(new Date().toISOString().slice(0, 10));
  const [error, setError] = useState<string | null>(null);

  const filteredCategories = categories.filter((c) => c.type === type);

  async function handleCreate(e: React.FormEvent) {
    e.preventDefault();
    setError(null);
    try {
      await api.createRecurringRule({
        type,
        amount: Number(amount),
        accountId: accountId || accounts[0]?.id,
        categoryId: categoryId ? Number(categoryId) : null,
        title: title.trim(),
        frequency,
        nextRunDate,
      });
      setTitle('');
      setAmount('');
      onChanged();
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to create recurring rule');
    }
  }

  async function handleRunNow(id: number) {
    await api.runRecurringRuleNow(id);
    onChanged();
  }

  async function handleDelete(id: number) {
    await api.deleteRecurringRule(id);
    onChanged();
  }

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 16 }}>
      <div className="card">
        <div className="card-header">
          <h3 className="card-title">New Recurring Rule (Salary, Rent, Subscriptions)</h3>
        </div>
        <form onSubmit={handleCreate} className="form-grid">
          {error && <div className="error-banner form-field full">{error}</div>}
          <div className="form-field">
            <label className="form-label">Type</label>
            <select
              className="select"
              value={type}
              onChange={(e) => {
                setType(e.target.value as 'income' | 'expense');
                setCategoryId('');
              }}
            >
              <option value="expense">Expense</option>
              <option value="income">Income</option>
            </select>
          </div>
          <div className="form-field">
            <label className="form-label">Title</label>
            <input
              className="input"
              required
              placeholder="e.g. Monthly Rent, Salary, Netflix"
              value={title}
              onChange={(e) => setTitle(e.target.value)}
            />
          </div>
          <div className="form-field">
            <label className="form-label">Amount</label>
            <input
              className="input mono-num"
              type="number"
              min="0.01"
              step="0.01"
              required
              value={amount}
              onChange={(e) => setAmount(e.target.value)}
            />
          </div>
          <div className="form-field">
            <label className="form-label">Account</label>
            <select
              className="select"
              value={accountId || accounts[0]?.id || ''}
              onChange={(e) => setAccountId(Number(e.target.value))}
            >
              {accounts.map((a) => (
                <option key={a.id} value={a.id}>
                  {a.name}
                </option>
              ))}
            </select>
          </div>
          <div className="form-field">
            <label className="form-label">Category</label>
            <select
              className="select"
              value={categoryId}
              onChange={(e) => setCategoryId(e.target.value)}
            >
              <option value="">Uncategorized</option>
              {filteredCategories.map((c) => (
                <option key={c.id} value={c.id}>
                  {c.name}
                </option>
              ))}
            </select>
          </div>
          <div className="form-field">
            <label className="form-label">Frequency &amp; Next Run</label>
            <div style={{ display: 'flex', gap: 8 }}>
              <select
                className="select"
                value={frequency}
                onChange={(e) =>
                  setFrequency(e.target.value as 'daily' | 'weekly' | 'monthly' | 'yearly')
                }
              >
                <option value="daily">Daily</option>
                <option value="weekly">Weekly</option>
                <option value="monthly">Monthly</option>
                <option value="yearly">Yearly</option>
              </select>
              <input
                className="input"
                type="date"
                required
                value={nextRunDate}
                onChange={(e) => setNextRunDate(e.target.value)}
              />
            </div>
          </div>
          <div className="form-field full" style={{ alignItems: 'flex-end' }}>
            <button className="btn btn-primary" type="submit">
              Create Recurring Rule
            </button>
          </div>
        </form>
      </div>

      <div className="card">
        <div className="card-header">
          <h3 className="card-title">Scheduled Rules</h3>
        </div>
        {rules.length === 0 ? (
          <div className="empty-state">No recurring rules yet.</div>
        ) : (
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Title</th>
                  <th>Type</th>
                  <th>Account</th>
                  <th>Category</th>
                  <th>Frequency</th>
                  <th>Next Run</th>
                  <th style={{ textAlign: 'right' }}>Amount</th>
                  <th>Actions</th>
                </tr>
              </thead>
              <tbody>
                {rules.map((r) => (
                  <tr key={r.id}>
                    <td style={{ fontWeight: 600 }}>{r.title}</td>
                    <td>
                      <span className={`badge badge-${r.type}`}>{r.type}</span>
                    </td>
                    <td>{r.accountName ?? '—'}</td>
                    <td>{r.categoryName ?? 'Uncategorized'}</td>
                    <td style={{ textTransform: 'capitalize' }}>{r.frequency}</td>
                    <td>{r.nextRunDate}</td>
                    <td className="mono-num" style={{ textAlign: 'right', fontWeight: 600 }}>
                      {formatMoney(r.amount, currency)}
                    </td>
                    <td>
                      <div style={{ display: 'flex', gap: 6 }}>
                        <button
                          className="btn btn-secondary btn-sm"
                          type="button"
                          title="Run now"
                          onClick={() => handleRunNow(r.id)}
                        >
                          <Play size={13} /> Run
                        </button>
                        <button
                          className="btn btn-secondary btn-sm"
                          type="button"
                          onClick={() => handleDelete(r.id)}
                        >
                          <Trash2 size={13} />
                        </button>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </div>
  );
}
