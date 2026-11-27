"use client";

import Link from "next/link";
import { useCallback, useEffect, useState } from "react";
import { api, type Holding, type Result } from "../lib/api";
import { formatMoney, formatShares, formatSigned } from "../lib/format";
import { useAuth } from "../components/AuthProvider";
import { LoginPrompt } from "../components/LoginPrompt";
import { Notice, type NoticeState } from "../components/Notice";

export default function PortfolioPage() {
  const { username } = useAuth();
  if (username === undefined) {
    return <p className="text-sm text-neutral-500">Loading…</p>;
  }
  if (!username) {
    return <LoginPrompt action="see your portfolio" />;
  }
  // Keyed by user so a different login starts with fresh state.
  return <Portfolio key={username} />;
}

function Portfolio() {
  const [holdings, setHoldings] = useState<Holding[] | null>(null);
  const [notice, setNotice] = useState<NoticeState>(null);

  const apply = useCallback((result: Result<Holding[]>) => {
    if (result.success && result.data) {
      setHoldings(result.data);
    } else {
      setHoldings([]);
      setNotice({ kind: "error", text: result.message });
    }
  }, []);

  const reload = useCallback(() => api<Holding[]>("/holdings").then(apply), [apply]);

  useEffect(() => {
    let active = true;
    api<Holding[]>("/holdings").then((result) => {
      if (active) apply(result);
    });
    return () => {
      active = false;
    };
  }, [apply]);

  const totalValue = holdings?.reduce((sum, h) => sum + h.marketValue, 0) ?? 0;
  const totalProfit = holdings?.reduce((sum, h) => sum + h.unrealizedProfit, 0) ?? 0;

  return (
    <div className="space-y-6">
      <h1 className="text-2xl font-semibold tracking-tight">Portfolio</h1>

      <div className="grid gap-4 sm:grid-cols-3">
        <Stat label="Market value" value={formatMoney(totalValue)} />
        <Stat label="Unrealized profit / loss" value={formatSigned(totalProfit)} tone={totalProfit} />
        <Stat label="Positions" value={String(holdings?.length ?? 0)} />
      </div>

      <Notice notice={notice} />

      <div className="card overflow-x-auto p-0">
        {holdings === null ? (
          <p className="p-6 text-sm text-neutral-500">Loading holdings…</p>
        ) : holdings.length === 0 ? (
          <p className="p-6 text-sm text-neutral-600 dark:text-neutral-400">
            You don&apos;t own any shares yet.{" "}
            <Link href="/" className="font-medium text-emerald-700 underline dark:text-emerald-400">
              Browse the market
            </Link>
          </p>
        ) : (
          <table className="table">
            <thead>
              <tr>
                <th>Symbol</th>
                <th className="num">Shares</th>
                <th className="num">Avg. cost</th>
                <th className="num">Price</th>
                <th className="num">Value</th>
                <th className="num">P / L</th>
                <th className="w-52">Sell</th>
              </tr>
            </thead>
            <tbody>
              {holdings.map((holding) => (
                <tr key={holding.symbol}>
                  <td>
                    <div className="font-mono font-semibold">{holding.symbol}</div>
                    <div className="text-xs text-neutral-500">{holding.name}</div>
                  </td>
                  <td className="num">{formatShares(holding.quantity)}</td>
                  <td className="num">{formatMoney(holding.averageCost)}</td>
                  <td className="num">{formatMoney(holding.currentPrice)}</td>
                  <td className="num">{formatMoney(holding.marketValue)}</td>
                  <td className={`num ${toneClass(holding.unrealizedProfit)}`}>
                    {formatSigned(holding.unrealizedProfit)}
                  </td>
                  <td>
                    <SellForm
                      holding={holding}
                      onDone={(next) => {
                        setNotice(next);
                        void reload();
                      }}
                    />
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </div>
    </div>
  );
}

function toneClass(value: number): string {
  if (value > 0) return "text-emerald-700 dark:text-emerald-400";
  if (value < 0) return "text-red-700 dark:text-red-400";
  return "";
}

function Stat({ label, value, tone }: { label: string; value: string; tone?: number }) {
  return (
    <div className="card p-4">
      <div className="text-xs font-medium uppercase tracking-wide text-neutral-500">{label}</div>
      <div className={`mt-1 font-mono text-xl tabular-nums ${tone === undefined ? "" : toneClass(tone)}`}>
        {value}
      </div>
    </div>
  );
}

function SellForm({ holding, onDone }: { holding: Holding; onDone: (notice: NoticeState) => void }) {
  const [quantity, setQuantity] = useState("");
  const [busy, setBusy] = useState(false);

  async function handleSubmit(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setBusy(true);
    const result = await api<Holding>("/holdings/sell", {
      method: "POST",
      body: { symbol: holding.symbol, quantity: Number(quantity) },
    });
    setBusy(false);
    if (result.success) {
      setQuantity("");
      onDone({ kind: "success", text: `Sold ${quantity} ${holding.symbol}.` });
    } else {
      onDone({ kind: "error", text: result.message });
    }
  }

  return (
    <form onSubmit={handleSubmit} className="flex gap-2">
      <input
        type="number"
        min={1}
        max={holding.quantity}
        step={1}
        required
        placeholder="Qty"
        aria-label={`Shares of ${holding.symbol} to sell`}
        value={quantity}
        onChange={(event) => setQuantity(event.target.value)}
        className="input w-24"
      />
      <button type="submit" disabled={busy} className="btn-secondary">
        {busy ? "Selling…" : "Sell"}
      </button>
    </form>
  );
}
