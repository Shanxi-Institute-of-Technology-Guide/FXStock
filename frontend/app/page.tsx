"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import { api, type Holding, type Stock } from "./lib/api";
import { formatMoney, formatShares } from "./lib/format";
import { useAuth } from "./components/AuthProvider";
import { Notice, type NoticeState } from "./components/Notice";

export default function MarketPage() {
  const { username } = useAuth();
  const [stocks, setStocks] = useState<Stock[] | null>(null);
  const [notice, setNotice] = useState<NoticeState>(null);

  // Refetch whenever the page becomes visible (effects re-run when Next.js shows it again).
  useEffect(() => {
    let active = true;
    api<Stock[]>("/stocks").then((result) => {
      if (!active) return;
      if (result.success && result.data) {
        setStocks(result.data);
      } else {
        setStocks([]);
        setNotice({ kind: "error", text: result.message });
      }
    });
    return () => {
      active = false;
    };
  }, []);

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-semibold tracking-tight">Market</h1>
        <p className="mt-1 text-sm text-neutral-600 dark:text-neutral-400">
          {username
            ? "Pick a stock and enter how many shares to buy."
            : "Log in to start buying shares."}
        </p>
      </div>

      <Notice notice={notice} />

      <div className="card overflow-x-auto p-0">
        {stocks === null ? (
          <p className="p-6 text-sm text-neutral-500">Loading stocks…</p>
        ) : stocks.length === 0 ? (
          <div className="p-6 text-sm text-neutral-600 dark:text-neutral-400">
            No stocks are listed yet.{" "}
            {username && (
              <Link href="/manage" className="font-medium text-emerald-700 underline dark:text-emerald-400">
                Add the first one
              </Link>
            )}
          </div>
        ) : (
          <table className="table">
            <thead>
              <tr>
                <th>Symbol</th>
                <th>Name</th>
                <th className="num">Price</th>
                <th className="num">Total shares</th>
                {username && <th className="w-56">Buy</th>}
              </tr>
            </thead>
            <tbody>
              {stocks.map((stock) => (
                <tr key={stock.id}>
                  <td className="font-mono font-semibold">{stock.symbol}</td>
                  <td>{stock.name}</td>
                  <td className="num">{formatMoney(stock.price)}</td>
                  <td className="num">{formatShares(stock.totalShares)}</td>
                  {username && (
                    <td>
                      <BuyForm symbol={stock.symbol} onDone={setNotice} />
                    </td>
                  )}
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </div>
    </div>
  );
}

function BuyForm({ symbol, onDone }: { symbol: string; onDone: (notice: NoticeState) => void }) {
  const [quantity, setQuantity] = useState("");
  const [busy, setBusy] = useState(false);

  async function handleSubmit(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setBusy(true);
    const result = await api<Holding>("/holdings/buy", {
      method: "POST",
      body: { symbol, quantity: Number(quantity) },
    });
    setBusy(false);
    if (result.success && result.data) {
      setQuantity("");
      onDone({
        kind: "success",
        text: `Bought ${quantity} ${symbol}. You now own ${formatShares(result.data.quantity)} shares.`,
      });
    } else {
      onDone({ kind: "error", text: result.message });
    }
  }

  return (
    <form onSubmit={handleSubmit} className="flex gap-2">
      <input
        type="number"
        min={1}
        step={1}
        required
        placeholder="Qty"
        aria-label={`Shares of ${symbol} to buy`}
        value={quantity}
        onChange={(event) => setQuantity(event.target.value)}
        className="input w-24"
      />
      <button type="submit" disabled={busy} className="btn-primary">
        {busy ? "Buying…" : "Buy"}
      </button>
    </form>
  );
}
