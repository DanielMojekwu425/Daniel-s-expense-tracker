import React, { useState } from 'react';
import { AlertTriangle, Trash2 } from 'lucide-react';
import { api } from '../api/client';
import type { Budget, Category } from '../types/api';
import { formatMoney } from '../utils/format';

interface BudgetsPanelProps {
  budgets: Budget[];
  categories: Category[];
  currency: string;
  onChanged: () => void;
}

export function BudgetsPanel({ budgets, categories, currency, onChanged }: BudgetsPanelProps) {
  const expenseCategories = categories.filter((c) => c.type === 'expense');
  const [categoryId, setCategoryId] = useState<number>(expenseCategories[0]?.id ?? 0);
  const [amount, setAmount] = useState('');
  const [period, setPeriod] = useState<'weekly' | 'monthly' | 'yearly'>('monthly');
  const [error, setError] = useState<string | null>(null);

  async function handleSave(e: React.FormEvent) {
    e.preventDefault();
    setError(null);
    try {
      await api.upsertBudget({
        categoryId: categoryId || expenseCategories[0]?.id,
        amount: Number(amount),
        period,
      });
      setAmount('');
      onChanged();
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to save budget');
    }
  }

  async function handleDelete(id: number) {
    await api.deleteBudget(id);
    onChanged();
  }

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 16 }}>
      <div className="card">
        <div className="card-header">
          <h3 className="card-title">Set Category Budget</h3>
        </div>
        <form onSubmit={handleSave} className="form-grid" style={{ alignItems: 'end' }}>
          {error && <div className="error-banner form-field full">{error}</div>}
          <div className="form-field">
            <label className="form-label">Expense Category</label>
            <select
              className="select"
              value={categoryId || expenseCategories[0]?.id || ''}
              onChange={(e) => setCategoryId(Number(e.target.value))}
            >
              {expenseCategories.map((c) => (
                <option key={c.id} value={c.id}>
                  {c.name}
                </option>
              ))}
            </select>
          </div>
          <div className="form-field">
            <label className="form-label">Limit Amount</label>
            <input
              className="input mono-num"
              type="number"
              min="1"
              step="0.01"
              required
              placeholder="50000"
              value={amount}
              onChange={(e) => setAmount(e.target.value)}
            />
          </div>
          <div className="form-field">
            <label className="form-label">Period</label>
            <select
              className="select"
              value={period}
              onChange={(e) => setPeriod(e.target.value as 'weekly' | 'monthly' | 'yearly')}
            >
              <option value="weekly">Weekly</option>
              <option value="monthly">Monthly</option>
              <option value="yearly">Yearly</option>
            </select>
          </div>
          <div className="form-field">
            <button className="btn btn-primary" type="submit">
              Save Budget
            </button>
          </div>
        </form>
      </div>

      <div className="grid-3">
        {budgets.length === 0 ? (
          <div className="card empty-state" style={{ gridColumn: '1 / -1' }}>
            No budgets configured yet. Add a category limit above to get overspend alerts.
          </div>
        ) : (
          budgets.map((b) => {
            const pct = Math.min(b.percentUsed, 100);
            const barColor = b.overspent
              ? 'var(--expense)'
              : b.percentUsed >= 80
              ? 'var(--warning)'
              : 'var(--income)';
            return (
              <div className="card" key={b.id}>
                <div className="card-header" style={{ marginBottom: 8 }}>
                  <div>
                    <div style={{ fontWeight: 700 }}>{b.categoryName}</div>
                    <span className="badge badge-neutral" style={{ marginTop: 4 }}>
                      {b.period}
                    </span>
                  </div>
                  <button
                    className="btn btn-secondary btn-sm"
                    type="button"
                    onClick={() => handleDelete(b.id)}
                  >
                    <Trash2 size={14} />
                  </button>
                </div>

                <div className="mono-num" style={{ fontSize: 13, marginBottom: 8 }}>
                  <strong>{formatMoney(b.spentAmount, currency)}</strong> of{' '}
                  {formatMoney(b.limitAmount, currency)} ({b.percentUsed}%)
                </div>

                <div className="progress-track">
                  <div
                    className="progress-fill"
                    style={{ width: `${pct}%`, background: barColor }}
                  />
                </div>

                <div style={{ marginTop: 10, fontSize: 13 }}>
                  {b.overspent ? (
                    <span className="text-expense" style={{ display: 'inline-flex', alignItems: 'center', gap: 4, fontWeight: 600 }}>
                      <AlertTriangle size={14} /> Overspent by{' '}
                      {formatMoney(Math.abs(b.remainingAmount), currency)}
                    </span>
                  ) : (
                    <span className="text-muted">
                      Remaining: {formatMoney(b.remainingAmount, currency)}
                    </span>
                  )}
                </div>
              </div>
            );
          })
        )}
      </div>
    </div>
  );
}
