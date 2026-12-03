import {
  Bar,
  BarChart,
  CartesianGrid,
  Cell,
  Legend,
  Pie,
  PieChart,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts';
import type {
  Account,
  CategoryBreakdownItem,
  Granularity,
  PeriodSummaryItem,
} from '../types/api';
import { formatMoney } from '../utils/format';

interface ChartsPanelProps {
  granularity: Granularity;
  onGranularityChange: (g: Granularity) => void;
  accountFilter: number | '';
  onAccountFilterChange: (id: number | '') => void;
  accounts: Account[];
  periods: PeriodSummaryItem[];
  categoryBreakdown: CategoryBreakdownItem[];
  currency: string;
}

const PIE_COLORS = [
  '#2563eb',
  '#e11d48',
  '#059669',
  '#d97706',
  '#7c3aed',
  '#0891b2',
  '#db2777',
  '#4f46e5',
];

export function ChartsPanel({
  granularity,
  onGranularityChange,
  accountFilter,
  onAccountFilterChange,
  accounts,
  periods,
  categoryBreakdown,
  currency,
}: ChartsPanelProps) {
  const chartData = [...periods].reverse();

  return (
    <div className="grid-2">
      <div className="card">
        <div className="card-header">
          <h3 className="card-title">Income vs Expense Trend</h3>
          <div style={{ display: 'flex', gap: 8, alignItems: 'center', flexWrap: 'wrap' }}>
            <select
              className="select"
              style={{ width: 'auto', padding: '5px 10px', fontSize: 13 }}
              value={accountFilter}
              onChange={(e) =>
                onAccountFilterChange(e.target.value ? Number(e.target.value) : '')
              }
            >
              <option value="">All Accounts</option>
              {accounts.map((a) => (
                <option key={a.id} value={a.id}>
                  {a.name}
                </option>
              ))}
            </select>

            <div className="segmented">
              {(['day', 'month', 'year'] as Granularity[]).map((g) => (
                <button
                  key={g}
                  type="button"
                  className={granularity === g ? 'active' : ''}
                  onClick={() => onGranularityChange(g)}
                >
                  {g === 'day' ? 'Daily' : g === 'month' ? 'Monthly' : 'Yearly'}
                </button>
              ))}
            </div>
          </div>
        </div>

        {chartData.length === 0 ? (
          <div className="empty-state">
            No income or expense entries recorded for this timeframe yet.
          </div>
        ) : (
          <div style={{ width: '100%', height: 280 }}>
            <ResponsiveContainer>
              <BarChart data={chartData}>
                <CartesianGrid strokeDasharray="3 3" stroke="#e2e8f0" />
                <XAxis dataKey="period" tick={{ fontSize: 12 }} />
                <YAxis tick={{ fontSize: 12 }} />
                <Tooltip
                  formatter={(value: number) => formatMoney(Number(value), currency)}
                />
                <Legend />
                <Bar dataKey="totalIncome" name="Income" fill="#059669" radius={[4, 4, 0, 0]} />
                <Bar dataKey="totalExpense" name="Expense" fill="#e11d48" radius={[4, 4, 0, 0]} />
              </BarChart>
            </ResponsiveContainer>
          </div>
        )}
      </div>

      <div className="card">
        <div className="card-header">
          <h3 className="card-title">This Month Spending by Category</h3>
        </div>

        {categoryBreakdown.length === 0 ? (
          <div className="empty-state">No expenses recorded this month yet.</div>
        ) : (
          <div style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
            <div style={{ width: '100%', height: 210 }}>
              <ResponsiveContainer>
                <PieChart>
                  <Pie
                    data={categoryBreakdown}
                    dataKey="totalAmount"
                    nameKey="categoryName"
                    cx="50%"
                    cy="50%"
                    innerRadius={52}
                    outerRadius={84}
                    paddingAngle={2}
                  >
                    {categoryBreakdown.map((item, idx) => (
                      <Cell
                        key={item.categoryName}
                        fill={PIE_COLORS[idx % PIE_COLORS.length]}
                      />
                    ))}
                  </Pie>
                  <Tooltip
                    formatter={(value: number) => formatMoney(Number(value), currency)}
                  />
                </PieChart>
              </ResponsiveContainer>
            </div>
            <div style={{ display: 'flex', flexDirection: 'column', gap: 6 }}>
              {categoryBreakdown.slice(0, 5).map((item, idx) => (
                <div
                  key={item.categoryName}
                  style={{
                    display: 'flex',
                    justifyContent: 'space-between',
                    fontSize: 13,
                    alignItems: 'center',
                  }}
                >
                  <span style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
                    <span
                      style={{
                        width: 10,
                        height: 10,
                        borderRadius: 3,
                        background: PIE_COLORS[idx % PIE_COLORS.length],
                        display: 'inline-block',
                      }}
                    />
                    {item.categoryName}
                  </span>
                  <span className="mono-num">
                    {formatMoney(item.totalAmount, currency)} ({item.percentage}%)
                  </span>
                </div>
              ))}
            </div>
          </div>
        )}
      </div>
    </div>
  );
}
