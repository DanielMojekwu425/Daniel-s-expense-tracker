export function formatMoney(amount: number, currency = 'NGN'): string {
  try {
    return new Intl.NumberFormat('en-NG', {
      style: 'currency',
      currency: currency || 'NGN',
      minimumFractionDigits: 2,
      maximumFractionDigits: 2,
    }).format(amount ?? 0);
  } catch {
    return `${currency} ${(amount ?? 0).toFixed(2)}`;
  }
}

export function formatDateTime(iso: string, timeZone = 'Africa/Lagos'): string {
  try {
    return new Intl.DateTimeFormat('en-GB', {
      dateStyle: 'medium',
      timeStyle: 'short',
      timeZone,
    }).format(new Date(iso));
  } catch {
    return new Date(iso).toLocaleString();
  }
}

export function toLocalDateTimeInput(iso?: string): string {
  const date = iso ? new Date(iso) : new Date();
  const offsetMs = date.getTimezoneOffset() * 60000;
  return new Date(date.getTime() - offsetMs).toISOString().slice(0, 16);
}

export function fromLocalDateTimeInput(value: string): string {
  return new Date(value).toISOString();
}

export function formatAccountType(type: string): string {
  switch (type) {
    case 'mobile_money':
      return 'Mobile Money';
    case 'bank':
      return 'Bank';
    case 'cash':
      return 'Cash';
    case 'card':
      return 'Card';
    case 'savings':
      return 'Savings';
    default:
      return type;
  }
}
