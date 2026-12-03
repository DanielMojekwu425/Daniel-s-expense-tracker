import type {
  Account,
  AccountType,
  AuditLog,
  AuthResponse,
  Budget,
  Category,
  CategoryBreakdownItem,
  CategoryType,
  Granularity,
  OverviewReport,
  PeriodSummaryReport,
  RecurringRule,
  Transaction,
  TransactionPage,
  TransactionPayload,
  TransactionType,
  UserProfile,
} from '../types/api';

const TOKEN_KEY = 'ledgerflow_jwt';

function resolveApiBase(): string {
  const raw = (import.meta.env.VITE_API_BASE_URL || '').trim();
  if (!raw) return '/api';
  const withProtocol =
    raw.startsWith('http://') || raw.startsWith('https://') ? raw : `https://${raw}`;
  const trimmed = withProtocol.replace(/\/$/, '');
  return trimmed.endsWith('/api') ? trimmed : `${trimmed}/api`;
}

const API_BASE = resolveApiBase();

export function getStoredToken(): string | null {
  return localStorage.getItem(TOKEN_KEY);
}

export function setStoredToken(token: string | null): void {
  if (token) {
    localStorage.setItem(TOKEN_KEY, token);
  } else {
    localStorage.removeItem(TOKEN_KEY);
  }
}

export class ApiError extends Error {
  status: number;
  constructor(status: number, message: string) {
    super(message);
    this.status = status;
  }
}

async function request<T>(path: string, init: RequestInit = {}): Promise<T> {
  const token = getStoredToken();
  const headers = new Headers(init.headers);
  if (!headers.has('Content-Type') && init.body) {
    headers.set('Content-Type', 'application/json');
  }
  if (token) {
    headers.set('Authorization', `Bearer ${token}`);
  }

  const res = await fetch(`${API_BASE}${path}`, { ...init, headers });
  if (!res.ok) {
    let message = `Request failed (${res.status})`;
    try {
      const errBody = await res.json();
      if (errBody?.errors) {
        const firstErr = Object.values(errBody.errors)[0];
        if (typeof firstErr === 'string') message = firstErr;
      } else if (errBody?.message) {
        message = errBody.message;
      }
    } catch {
      // keep default message
    }
    throw new ApiError(res.status, message);
  }

  if (res.status === 204) {
    return undefined as T;
  }
  return res.json() as Promise<T>;
}

export interface TransactionFilters {
  type?: TransactionType | '';
  accountId?: number | '';
  categoryId?: number | '';
  from?: string;
  to?: string;
  q?: string;
  page?: number;
  size?: number;
}

function buildTxQuery(filters: TransactionFilters): string {
  const params = new URLSearchParams();
  if (filters.type) params.set('type', filters.type);
  if (filters.accountId) params.set('accountId', String(filters.accountId));
  if (filters.categoryId) params.set('categoryId', String(filters.categoryId));
  if (filters.from) params.set('from', filters.from);
  if (filters.to) params.set('to', filters.to);
  if (filters.q) params.set('q', filters.q);
  if (filters.page !== undefined) params.set('page', String(filters.page));
  if (filters.size !== undefined) params.set('size', String(filters.size));
  const qs = params.toString();
  return qs ? `?${qs}` : '';
}

export const api = {
  register(payload: {
    email: string;
    password: string;
    fullName?: string;
    baseCurrency?: string;
    timezone?: string;
  }) {
    return request<AuthResponse>('/auth/register', {
      method: 'POST',
      body: JSON.stringify(payload),
    });
  },

  login(payload: { email: string; password: string }) {
    return request<AuthResponse>('/auth/login', {
      method: 'POST',
      body: JSON.stringify(payload),
    });
  },

  me() {
    return request<UserProfile>('/auth/me');
  },

  listAccounts() {
    return request<Account[]>('/accounts');
  },

  createAccount(payload: {
    name: string;
    type: AccountType;
    currency: string;
    openingBalance: number;
    active?: boolean;
  }) {
    return request<Account>('/accounts', {
      method: 'POST',
      body: JSON.stringify(payload),
    });
  },

  updateAccount(
    id: number,
    payload: {
      name: string;
      type: AccountType;
      currency: string;
      openingBalance: number;
      active: boolean;
    },
  ) {
    return request<Account>(`/accounts/${id}`, {
      method: 'PUT',
      body: JSON.stringify(payload),
    });
  },

  listCategories(type?: CategoryType) {
    const qs = type ? `?type=${type}` : '';
    return request<Category[]>(`/categories${qs}`);
  },

  createCategory(payload: { name: string; type: CategoryType; parentId?: number | null }) {
    return request<Category>('/categories', {
      method: 'POST',
      body: JSON.stringify(payload),
    });
  },

  listTransactions(filters: TransactionFilters = {}) {
    return request<TransactionPage>(`/transactions${buildTxQuery(filters)}`);
  },

  createTransaction(payload: TransactionPayload) {
    return request<Transaction>('/transactions', {
      method: 'POST',
      body: JSON.stringify(payload),
    });
  },

  updateTransaction(id: number, payload: TransactionPayload) {
    return request<Transaction>(`/transactions/${id}`, {
      method: 'PUT',
      body: JSON.stringify(payload),
    });
  },

  deleteTransaction(id: number) {
    return request<void>(`/transactions/${id}`, { method: 'DELETE' });
  },

  async downloadTransactionsCsv(filters: TransactionFilters = {}) {
    const token = getStoredToken();
    const res = await fetch(`${API_BASE}/transactions/export${buildTxQuery(filters)}`, {
      headers: token ? { Authorization: `Bearer ${token}` } : {},
    });
    if (!res.ok) throw new ApiError(res.status, 'Failed to export CSV');
    const blob = await res.blob();
    const url = URL.createObjectURL(blob);
    const link = document.createElement('a');
    link.href = url;
    link.download = `transactions-${new Date().toISOString().slice(0, 10)}.csv`;
    link.click();
    URL.revokeObjectURL(url);
  },

  overviewReport() {
    return request<OverviewReport>('/reports/overview');
  },

  periodSummary(granularity: Granularity, accountId?: number | '') {
    const params = new URLSearchParams({ granularity });
    if (accountId) params.set('accountId', String(accountId));
    return request<PeriodSummaryReport>(`/reports/periods?${params.toString()}`);
  },

  categoryBreakdown(type: CategoryType = 'expense') {
    return request<CategoryBreakdownItem[]>(`/reports/categories?type=${type}`);
  },

  listBudgets() {
    return request<Budget[]>('/budgets');
  },

  upsertBudget(payload: {
    categoryId: number;
    amount: number;
    period: 'weekly' | 'monthly' | 'yearly';
  }) {
    return request<Budget>('/budgets', {
      method: 'POST',
      body: JSON.stringify(payload),
    });
  },

  deleteBudget(id: number) {
    return request<void>(`/budgets/${id}`, { method: 'DELETE' });
  },

  listRecurringRules() {
    return request<RecurringRule[]>('/recurring-rules');
  },

  createRecurringRule(payload: {
    type: 'income' | 'expense';
    amount: number;
    accountId: number;
    categoryId?: number | null;
    title: string;
    frequency: 'daily' | 'weekly' | 'monthly' | 'yearly';
    nextRunDate: string;
    endDate?: string | null;
  }) {
    return request<RecurringRule>('/recurring-rules', {
      method: 'POST',
      body: JSON.stringify(payload),
    });
  },

  runRecurringRuleNow(id: number) {
    return request<RecurringRule>(`/recurring-rules/${id}/run`, { method: 'POST' });
  },

  deleteRecurringRule(id: number) {
    return request<void>(`/recurring-rules/${id}`, { method: 'DELETE' });
  },

  listAuditLogs(page = 0, size = 30) {
    return request<{ content: AuditLog[]; totalElements: number }>(`/audit-logs?page=${page}&size=${size}`);
  },
};
