import React, { useMemo, useState } from 'react';
import { X } from 'lucide-react';
import { api } from '../api/client';
import type { Account, Category, Transaction, TransactionType } from '../types/api';
import { fromLocalDateTimeInput, toLocalDateTimeInput } from '../utils/format';

interface QuickAddModalProps {
  accounts: Account[];
  categories: Category[];
  existing?: Transaction | null;
  onClose: () => void;
  onSaved: () => void;
  onCategoryCreated: (category: Category) => void;
}

export function QuickAddModal({
  accounts,
  categories,
  existing,
  onClose,
  onSaved,
  onCategoryCreated,
}: QuickAddModalProps) {
  const activeAccounts = accounts.filter((a) => a.active || a.id === existing?.accountId);
  const defaultAccountId = existing?.accountId ?? activeAccounts[0]?.id ?? 0;

  const [type, setType] = useState<TransactionType>(existing?.type ?? 'expense');
  const [amount, setAmount] = useState(existing ? String(existing.amount) : '');
  const [title, setTitle] = useState(existing?.title ?? '');
  const [accountId, setAccountId] = useState<number>(defaultAccountId);
  const [toAccountId, setToAccountId] = useState<number>(
    existing?.toAccountId ??
      activeAccounts.find((a) => a.id !== defaultAccountId)?.id ??
      0,
  );
  const [categoryId, setCategoryId] = useState<string>(
    existing?.categoryId ? String(existing.categoryId) : '',
  );
  const [occurredAt, setOccurredAt] = useState(
    toLocalDateTimeInput(existing?.occurredAt),
  );
  const [counterparty, setCounterparty] = useState(existing?.counterparty ?? '');
  const [paymentRef, setPaymentRef] = useState(existing?.paymentRef ?? '');
  const [description, setDescription] = useState(existing?.description ?? '');
  const [tagsInput, setTagsInput] = useState(existing?.tags.join(', ') ?? '');
  const [newCategoryName, setNewCategoryName] = useState('');
  const [addingCat, setAddingCat] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [saving, setSaving] = useState(false);

  const filteredCategories = useMemo(
    () => categories.filter((c) => c.type === type),
    [categories, type],
  );

  function handleTypeChange(nextType: TransactionType) {
    setType(nextType);
    setCategoryId('');
    if (nextType === 'transfer' && (!toAccountId || toAccountId === accountId)) {
      const other = activeAccounts.find((a) => a.id !== accountId);
      setToAccountId(other?.id ?? 0);
    }
  }

  async function handleCreateCategory() {
    if (!newCategoryName.trim() || type === 'transfer') return;
    try {
      const created = await api.createCategory({
        name: newCategoryName.trim(),
        type,
      });
      onCategoryCreated(created);
      setCategoryId(String(created.id));
      setNewCategoryName('');
      setAddingCat(false);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Could not create category');
    }
  }

  async function handleSubmit(e: React.FormEvent) {
    e.preventDefault();
    setError(null);

    const parsedAmount = Number(amount);
    if (!parsedAmount || parsedAmount <= 0) {
      setError('Amount must be greater than 0');
      return;
    }
    if (!accountId) {
      setError('Please select an account');
      return;
    }
    if (type === 'transfer' && (!toAccountId || toAccountId === accountId)) {
      setError('Please select a different destination account');
      return;
    }

    const tags = tagsInput
      .split(',')
      .map((s) => s.trim())
      .filter(Boolean);

    setSaving(true);
    try {
      const payload = {
        type,
        amount: parsedAmount,
        accountId,
        toAccountId: type === 'transfer' ? toAccountId : null,
        categoryId: type !== 'transfer' && categoryId ? Number(categoryId) : null,
        title: title.trim(),
        description: description.trim() || undefined,
        counterparty: counterparty.trim() || undefined,
        paymentRef: paymentRef.trim() || undefined,
        occurredAt: fromLocalDateTimeInput(occurredAt),
        tags,
      };
      if (existing) {
        await api.updateTransaction(existing.id, payload);
      } else {
        await api.createTransaction(payload);
      }
      onSaved();
      onClose();
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to save transaction');
    } finally {
      setSaving(false);
    }
  }

  return (
    <div className="modal-backdrop" onClick={onClose}>
      <div className="modal" onClick={(e) => e.stopPropagation()}>
        <div className="modal-header">
          <h3 className="modal-title">
            {existing ? 'Edit Transaction' : 'Quick Add Transaction'}
          </h3>
          <button className="btn btn-secondary btn-sm" type="button" onClick={onClose}>
            <X size={16} />
          </button>
        </div>

        <form onSubmit={handleSubmit} className="form-grid">
          {error && <div className="error-banner form-field full">{error}</div>}

          <div className="form-field full">
            <div className="segmented" style={{ width: '100%' }}>
              {(['expense', 'income', 'transfer'] as TransactionType[]).map((t) => (
                <button
                  key={t}
                  type="button"
                  style={{ flex: 1, textTransform: 'capitalize' }}
                  className={type === t ? 'active' : ''}
                  onClick={() => handleTypeChange(t)}
                >
                  {t}
                </button>
              ))}
            </div>
          </div>

          <div className="form-field">
            <label className="form-label">Amount</label>
            <input
              className="input mono-num"
              type="number"
              step="0.01"
              min="0.01"
              required
              autoFocus
              placeholder="0.00"
              value={amount}
              onChange={(e) => setAmount(e.target.value)}
            />
          </div>

          <div className="form-field">
            <label className="form-label">Date &amp; Time</label>
            <input
              className="input"
              type="datetime-local"
              required
              value={occurredAt}
              onChange={(e) => setOccurredAt(e.target.value)}
            />
          </div>

          <div className="form-field full">
            <label className="form-label">Title</label>
            <input
              className="input"
              required
              placeholder={
                type === 'transfer'
                  ? 'e.g. ATM Withdrawal or Bank to OPay'
                  : type === 'income'
                  ? 'e.g. Monthly Salary, Client Invoice'
                  : 'e.g. Lunch, Bolt Ride, MTN Data'
              }
              value={title}
              onChange={(e) => setTitle(e.target.value)}
            />
          </div>

          <div className="form-field">
            <label className="form-label">
              {type === 'transfer'
                ? 'From Account'
                : type === 'income'
                ? 'To Account'
                : 'From Account'}
            </label>
            <select
              className="select"
              value={accountId}
              onChange={(e) => setAccountId(Number(e.target.value))}
            >
              {activeAccounts.map((a) => (
                <option key={a.id} value={a.id}>
                  {a.name} ({a.currency})
                </option>
              ))}
            </select>
          </div>

          {type === 'transfer' ? (
            <div className="form-field">
              <label className="form-label">Destination Account</label>
              <select
                className="select"
                value={toAccountId}
                onChange={(e) => setToAccountId(Number(e.target.value))}
              >
                <option value={0}>Select destination...</option>
                {activeAccounts
                  .filter((a) => a.id !== accountId)
                  .map((a) => (
                    <option key={a.id} value={a.id}>
                      {a.name} ({a.currency})
                    </option>
                  ))}
              </select>
            </div>
          ) : (
            <div className="form-field">
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                <label className="form-label">Category</label>
                <button
                  type="button"
                  style={{
                    background: 'none',
                    border: 'none',
                    color: 'var(--primary)',
                    fontSize: 12,
                    fontWeight: 600,
                    cursor: 'pointer',
                  }}
                  onClick={() => setAddingCat((v) => !v)}
                >
                  {addingCat ? 'Cancel' : '+ New'}
                </button>
              </div>
              {addingCat ? (
                <div style={{ display: 'flex', gap: 6 }}>
                  <input
                    className="input"
                    placeholder="Category name"
                    value={newCategoryName}
                    onChange={(e) => setNewCategoryName(e.target.value)}
                  />
                  <button
                    className="btn btn-secondary btn-sm"
                    type="button"
                    onClick={handleCreateCategory}
                  >
                    Add
                  </button>
                </div>
              ) : (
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
              )}
            </div>
          )}

          <div className="form-field">
            <label className="form-label">
              {type === 'income' ? 'Payer / Source' : 'Merchant / Counterparty'}
            </label>
            <input
              className="input"
              placeholder="Optional"
              value={counterparty}
              onChange={(e) => setCounterparty(e.target.value)}
            />
          </div>

          <div className="form-field">
            <label className="form-label">Payment Ref / Receipt #</label>
            <input
              className="input"
              placeholder="Optional"
              value={paymentRef}
              onChange={(e) => setPaymentRef(e.target.value)}
            />
          </div>

          <div className="form-field full">
            <label className="form-label">Tags (comma-separated)</label>
            <input
              className="input"
              placeholder="e.g. business, transport, client"
              value={tagsInput}
              onChange={(e) => setTagsInput(e.target.value)}
            />
          </div>

          <div className="form-field full">
            <label className="form-label">Description / Notes</label>
            <textarea
              className="textarea"
              rows={2}
              placeholder="Optional details..."
              value={description}
              onChange={(e) => setDescription(e.target.value)}
            />
          </div>

          <div className="form-field full" style={{ flexDirection: 'row', justifyContent: 'flex-end', gap: 8, marginTop: 6 }}>
            <button className="btn btn-secondary" type="button" onClick={onClose}>
              Cancel
            </button>
            <button className="btn btn-primary" type="submit" disabled={saving}>
              {saving ? 'Saving...' : existing ? 'Update Transaction' : 'Save Transaction'}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
