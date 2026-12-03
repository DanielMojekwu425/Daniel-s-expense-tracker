import { useState } from 'react';
import { Pencil, Trash2, X } from 'lucide-react';
import { api } from '../api/client';
import type { Transaction } from '../types/api';
import { formatDateTime, formatMoney } from '../utils/format';

interface TransactionDetailModalProps {
  transaction: Transaction;
  timezone: string;
  onClose: () => void;
  onEdit: (tx: Transaction) => void;
  onDeleted: () => void;
}

export function TransactionDetailModal({
  transaction,
  timezone,
  onClose,
  onEdit,
  onDeleted,
}: TransactionDetailModalProps) {
  const [confirmDelete, setConfirmDelete] = useState(false);
  const [deleting, setDeleting] = useState(false);
  const [error, setError] = useState<string | null>(null);

  async function handleDelete() {
    setDeleting(true);
    setError(null);
    try {
      await api.deleteTransaction(transaction.id);
      onDeleted();
      onClose();
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to delete');
      setDeleting(false);
    }
  }

  const amountPrefix =
    transaction.type === 'income' ? '+' : transaction.type === 'expense' ? '-' : '';
  const amountClass =
    transaction.type === 'income'
      ? 'text-income'
      : transaction.type === 'expense'
      ? 'text-expense'
      : 'text-transfer';

  return (
    <div className="modal-backdrop" onClick={onClose}>
      <div className="modal" onClick={(e) => e.stopPropagation()}>
        <div className="modal-header">
          <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
            <span className={`badge badge-${transaction.type}`}>{transaction.type}</span>
            <h3 className="modal-title">{transaction.title}</h3>
          </div>
          <button className="btn btn-secondary btn-sm" type="button" onClick={onClose}>
            <X size={16} />
          </button>
        </div>

        {error && <div className="error-banner" style={{ marginBottom: 12 }}>{error}</div>}

        <div
          className={`summary-value mono-num ${amountClass}`}
          style={{ marginTop: 0, marginBottom: 16 }}
        >
          {amountPrefix}
          {formatMoney(transaction.amount, transaction.currency)}
        </div>

        <div style={{ display: 'grid', gridTemplateColumns: '140px 1fr', rowGap: 10, fontSize: 14 }}>
          <span className="text-muted">Date &amp; Time</span>
          <span>{formatDateTime(transaction.occurredAt, timezone)}</span>

          <span className="text-muted">
            {transaction.type === 'transfer' ? 'From Account' : 'Account'}
          </span>
          <span>{transaction.accountName ?? '—'}</span>

          {transaction.type === 'transfer' ? (
            <>
              <span className="text-muted">To Account</span>
              <span>{transaction.toAccountName ?? '—'}</span>
            </>
          ) : (
            <>
              <span className="text-muted">Category</span>
              <span>{transaction.categoryName ?? 'Uncategorized'}</span>
            </>
          )}

          <span className="text-muted">Counterparty</span>
          <span>{transaction.counterparty || '—'}</span>

          <span className="text-muted">Payment Ref</span>
          <span>{transaction.paymentRef || '—'}</span>

          <span className="text-muted">Description</span>
          <span>{transaction.description || '—'}</span>

          <span className="text-muted">Tags</span>
          <span style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
            {transaction.tags.length > 0
              ? transaction.tags.map((tag) => (
                  <span key={tag} className="badge badge-neutral">
                    #{tag}
                  </span>
                ))
              : '—'}
          </span>

          <span className="text-muted">Last Updated</span>
          <span className="text-muted" style={{ fontSize: 12 }}>
            {formatDateTime(transaction.updatedAt, timezone)}
          </span>
        </div>

        <div
          style={{
            display: 'flex',
            justifyContent: 'space-between',
            alignItems: 'center',
            marginTop: 22,
            paddingTop: 14,
            borderTop: '1px solid var(--border)',
          }}
        >
          {confirmDelete ? (
            <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
              <span style={{ fontSize: 13, color: 'var(--expense)', fontWeight: 600 }}>
                Confirm soft delete?
              </span>
              <button
                className="btn btn-danger btn-sm"
                type="button"
                disabled={deleting}
                onClick={handleDelete}
              >
                {deleting ? 'Deleting...' : 'Yes, Delete'}
              </button>
              <button
                className="btn btn-secondary btn-sm"
                type="button"
                onClick={() => setConfirmDelete(false)}
              >
                Cancel
              </button>
            </div>
          ) : (
            <button
              className="btn btn-secondary btn-sm"
              style={{ color: 'var(--expense)' }}
              type="button"
              onClick={() => setConfirmDelete(true)}
            >
              <Trash2 size={14} /> Delete
            </button>
          )}

          <button
            className="btn btn-primary btn-sm"
            type="button"
            onClick={() => onEdit(transaction)}
          >
            <Pencil size={14} /> Edit
          </button>
        </div>
      </div>
    </div>
  );
}
