export type TransactionType = 'income' | 'expense' | 'transfer';
export type AccountType = 'bank' | 'cash' | 'mobile_money' | 'card' | 'savings';
export type CategoryType = 'income' | 'expense';
export type Granularity = 'day' | 'month' | 'year';

export interface UserProfile {
  id: number;
  email: string;
  fullName: string | null;
  baseCurrency: string;
  timezone: string;
  createdAt: string;
}

export interface AuthResponse {
  token: string;
  user: UserProfile;
}

export interface Account {
  id: number;
  name: string;
  type: AccountType;
  currency: string;
  openingBalance: number;
  balance: number;
  active: boolean;
  createdAt: string;
}

export interface Category {
  id: number;
  name: string;
  type: CategoryType;
  parentId: number | null;
}

export interface Transaction {
  id: number;
  type: TransactionType;
  amount: number;
  currency: string;
  accountId: number;
  accountName: string | null;
  toAccountId: number | null;
  toAccountName: string | null;
  categoryId: number | null;
  categoryName: string | null;
  title: string;
  description: string | null;
  counterparty: string | null;
  paymentRef: string | null;
  occurredAt: string;
  recurringRuleId: number | null;
  tags: string[];
  createdAt: string;
  updatedAt: string;
}

export interface TransactionPage {
  items: Transaction[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export interface TransactionPayload {
  type: TransactionType;
  amount: number;
  currency?: string;
  accountId: number;
  toAccountId?: number | null;
  categoryId?: number | null;
  title: string;
  description?: string;
  counterparty?: string;
  paymentRef?: string;
  occurredAt: string;
  tags?: string[];
}

export interface TotalsBlock {
  income: number;
  expense: number;
  net: number;
  count: number;
}

export interface OverviewReport {
  currency: string;
  totalBalance: number;
  today: TotalsBlock;
  thisMonth: TotalsBlock;
  thisYear: TotalsBlock;
  allTime: TotalsBlock;
}

export interface PeriodSummaryItem {
  period: string;
  totalIncome: number;
  totalExpense: number;
  net: number;
  transactionCount: number;
}

export interface PeriodSummaryReport {
  granularity: Granularity;
  timezone: string;
  items: PeriodSummaryItem[];
}

export interface CategoryBreakdownItem {
  categoryId: number | null;
  categoryName: string;
  type: CategoryType;
  totalAmount: number;
  transactionCount: number;
  percentage: number;
}

export interface Budget {
  id: number;
  categoryId: number;
  categoryName: string;
  limitAmount: number;
  period: 'weekly' | 'monthly' | 'yearly';
  spentAmount: number;
  remainingAmount: number;
  percentUsed: number;
  overspent: boolean;
}

export interface RecurringRule {
  id: number;
  type: 'income' | 'expense';
  amount: number;
  accountId: number;
  accountName: string | null;
  categoryId: number | null;
  categoryName: string | null;
  title: string;
  frequency: 'daily' | 'weekly' | 'monthly' | 'yearly';
  nextRunDate: string;
  endDate: string | null;
  active: boolean;
}

export interface AuditLog {
  id: number;
  entity: string;
  entityId: number;
  action: string;
  oldValues: Record<string, unknown> | null;
  newValues: Record<string, unknown> | null;
  createdAt: string;
}
