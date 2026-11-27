const money = new Intl.NumberFormat("en-US", {
  minimumFractionDigits: 2,
  maximumFractionDigits: 2,
});

const whole = new Intl.NumberFormat("en-US");

export function formatMoney(value: number): string {
  return money.format(value);
}

export function formatShares(value: number): string {
  return whole.format(value);
}

/** Money with an explicit sign, for profit and loss. */
export function formatSigned(value: number): string {
  const text = money.format(Math.abs(value));
  if (value > 0) return `+${text}`;
  if (value < 0) return `−${text}`;
  return text;
}
