import React, { useState } from 'react';
import { X } from 'lucide-react';
import { api } from '../api/client';
import type { Account, AccountType } from '../types/api';

interface AccountModalProps {
  account?: Account | null;
  defaultCurrency: string;
  onClose: () => void;
  onSaved: () => void;
}

export function AccountModal({ account, defaultCurrency, onClose, onSaved }: AccountModalProps) {
  const [name, setName] = useState(account?.name ?? '');
  const [type, setType] = useState<AccountType>(account?.type ?? 'bank');
  const [currency, setCurrency] = useState(account?.currency ?? defaultCurrency);
  const [openingBalance, setOpeningBalance] = useState(
    account ? String(account.openingBalance) : '0',
  );
  const [active, setActive] = useState(account?.active ?? true);
  const [error, setError] = useState<string | null>(null);
  const [saving, setSaving] = useState(false);

  async function handleSubmit(e: React.FormEvent) {
    e.preventDefault();
    setError(null);
    setSaving(true);
    try {
      const payload = {
        name,
        type,
        currency,
        openingBalance: Number(openingBalance) || 0,
        active,
      };
      if (account) {
        await api.updateAccount(account.id, payload);
      } else {
        await api.createAccount(payload);
      }
      onSaved();
      onClose();
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to save account');
    } finally {
      setSaving(false);
    }
  }

  return (
    <div className="modal-backdrop" onClick={onClose}>
      <div className="modal" onClick={(e) => e.stopPropagation()}>
        <div className="modal-header">
          <h3 className="modal-title">{account ? 'Edit Account' : 'New Account'}</h3>
          <button className="btn btn-secondary btn-sm" onClick={onClose} type="button">
            <X size={16} />
          </button>
        </div>

        <form onSubmit={handleSubmit} className="form-grid">
          {error && (
            <div className="error-banner form-field full">{error}</div>
          )}

          <div className="form-field full">
            <label className="form-label">Account Name</label>
            <input
              className="input"
              required
              placeholder="e.g. GTBank, OPay, Cash Wallet"
              value={name}
              onChange={(e) => setName(e.target.value)}
            />
          </div>

          <div className="form-field">
            <label className="form-label">Type</label>
            <select
              className="select"
              value={type}
              onChange={(e) => setType(e.target.value as AccountType)}
            >
              <option value="bank">Bank</option>
              <option value="cash">Cash</option>
              <option value="mobile_money">Mobile Money</option>
              <option value="card">Card</option>
              <option value="savings">Savings</option>
            </select>
          </div>

          <div className="form-field">
            <label className="form-label">Currency</label>
            <select
              className="select"
              value={currency}
              onChange={(e) => setCurrency(e.target.value)}
            >
              <option value="NGN">NGN</option>
              <option value="USD">USD</option>
              <option value="GBP">GBP</option>
              <option value="EUR">EUR</option>
            </select>
          </div>

          <div className="form-field full">
            <label className="form-label">Opening Balance</label>
            <input
              className="input"
              type="number"
              step="0.01"
              required
              value={openingBalance}
              onChange={(e) => setOpeningBalance(e.target.value)}
            />
          </div>

          {account && (
            <div className="form-field full" style={{ flexDirection: 'row', alignItems: 'center', gap: 8 }}>
              <input
                id="acc-active"
                type="checkbox"
                checked={active}
                onChange={(e) => setActive(e.target.checked)}
              />
              <label htmlFor="acc-active" className="form-label">Account is active</label>
            </div>
          )}

          <div className="form-field full" style={{ flexDirection: 'row', justifyContent: 'flex-end', gap: 8, marginTop: 8 }}>
            <button className="btn btn-secondary" type="button" onClick={onClose}>
              Cancel
            </button>
            <button className="btn btn-primary" type="submit" disabled={saving}>
              {saving ? 'Saving...' : account ? 'Save Changes' : 'Create Account'}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
