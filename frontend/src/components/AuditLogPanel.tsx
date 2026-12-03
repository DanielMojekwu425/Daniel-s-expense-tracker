import type { AuditLog } from '../types/api';
import { formatDateTime } from '../utils/format';

interface AuditLogPanelProps {
  logs: AuditLog[];
  timezone: string;
}

export function AuditLogPanel({ logs, timezone }: AuditLogPanelProps) {
  return (
    <div className="card">
      <div className="card-header">
        <h3 className="card-title">Audit Trail</h3>
      </div>

      {logs.length === 0 ? (
        <div className="empty-state">No activity recorded yet.</div>
      ) : (
        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Timestamp</th>
                <th>Entity</th>
                <th>Action</th>
                <th>Changes</th>
              </tr>
            </thead>
            <tbody>
              {logs.map((log) => (
                <tr key={log.id}>
                  <td style={{ whiteSpace: 'nowrap' }}>
                    {formatDateTime(log.createdAt, timezone)}
                  </td>
                  <td>
                    <span className="badge badge-neutral">
                      {log.entity} #{log.entityId}
                    </span>
                  </td>
                  <td>
                    <span
                      className={`badge ${
                        log.action === 'create'
                          ? 'badge-income'
                          : log.action === 'delete'
                          ? 'badge-expense'
                          : 'badge-transfer'
                      }`}
                    >
                      {log.action}
                    </span>
                  </td>
                  <td style={{ fontSize: 12, maxWidth: 480, wordBreak: 'break-word' }}>
                    {log.newValues
                      ? JSON.stringify(log.newValues)
                      : log.oldValues
                      ? `Deleted: ${JSON.stringify(log.oldValues)}`
                      : '—'}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
}
