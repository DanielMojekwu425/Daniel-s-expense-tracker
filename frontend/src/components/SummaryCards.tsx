import type { OverviewReport } from '../types/api';
import { formatMoney } from '../utils/format';

interface SummaryCardsProps {
  overview: OverviewReport | null;
}

export function SummaryCards({ overview }: SummaryCardsProps) {
  if (!overview) return null;
  const { currency } = overview;

  const cards = [
    {
      label: 'Total Net Worth',
      primary: formatMoney(overview.totalBalance, currency),
      primaryClass: '',
      sub: (
        <>
          <span className="text-income">+{formatMoney(overview.allTime.income, currency)} in</span>
          <span className="text-expense">-{formatMoney(overview.allTime.expense, currency)} out</span>
        </>
      ),
    },
    {
      label: 'Today',
      primary: formatMoney(overview.today.net, currency),
      primaryClass: overview.today.net >= 0 ? 'text-income' : 'text-expense',
      sub: (
        <>
          <span className="text-income">In: {formatMoney(overview.today.income, currency)}</span>
          <span className="text-expense">Out: {formatMoney(overview.today.expense, currency)}</span>
        </>
      ),
    },
    {
      label: 'This Month',
      primary: formatMoney(overview.thisMonth.net, currency),
      primaryClass: overview.thisMonth.net >= 0 ? 'text-income' : 'text-expense',
      sub: (
        <>
          <span className="text-income">In: {formatMoney(overview.thisMonth.income, currency)}</span>
          <span className="text-expense">Out: {formatMoney(overview.thisMonth.expense, currency)}</span>
        </>
      ),
    },
    {
      label: 'This Year',
      primary: formatMoney(overview.thisYear.net, currency),
      primaryClass: overview.thisYear.net >= 0 ? 'text-income' : 'text-expense',
      sub: (
        <>
          <span className="text-income">In: {formatMoney(overview.thisYear.income, currency)}</span>
          <span className="text-expense">Out: {formatMoney(overview.thisYear.expense, currency)}</span>
        </>
      ),
    },
  ];

  return (
    <div className="grid-4">
      {cards.map((c) => (
        <div className="card" key={c.label}>
          <div className="summary-label">{c.label}</div>
          <div className={`summary-value mono-num ${c.primaryClass}`}>{c.primary}</div>
          <div className="summary-meta mono-num">{c.sub}</div>
        </div>
      ))}
    </div>
  );
}
