"use client";

import { useCallback, useEffect, useState } from "react";
import { api, type Result, type Stock } from "../lib/api";
import { formatMoney, formatShares } from "../lib/format";
import { useAuth } from "../components/AuthProvider";
import { LoginPrompt } from "../components/LoginPrompt";
import { Notice, type NoticeState } from "../components/Notice";

export default function ManageStocksPage() {
  const { username } = useAuth();
  if (username === undefined) {
    return <p className="text-sm text-neutral-500">Loading…</p>;
  }
  if (!username) {
    return <LoginPrompt action="manage stocks" />;
  }
  return <ManageStocks key={username} />;
}

function ManageStocks() {
  const [stocks, setStocks] = useState<Stock[] | null>(null);
  const [notice, setNotice] = useState<NoticeState>(null);

  const apply = useCallback((result: Result<Stock[]>) => {
    setStocks(result.success && result.data ? result.data : []);
    if (!result.success) setNotice({ kind: "error", text: result.message });
  }, []);

  useEffect(() => {
    let active = true;
    api<Stock[]>("/stocks").then((result) => {
      if (active) apply(result);
    });
    return () => {
      active = false;
    };
  }, [apply]);

  function report(next: NoticeState) {
    setNotice(next);
    if (next?.kind === "success") void api<Stock[]>("/stocks").then(apply);
  }

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-semibold tracking-tight">Manage stocks</h1>
        <p className="mt-1 text-sm text-neutral-600 dark:text-neutral-400">
          List new stocks, change prices, or remove stocks nobody holds.
        </p>
      </div>

      <Notice notice={notice} />

      <CreateStockForm onDone={report} />

      <div className="card overflow-x-auto p-0">
        {stocks === null ? (
          <p className="p-6 text-sm text-neutral-500">Loading stocks…</p>
        ) : stocks.length === 0 ? (
          <p className="p-6 text-sm text-neutral-600 dark:text-neutral-400">No stocks listed yet.</p>
        ) : (
          <table className="table">
            <thead>
              <tr>
                <th>Symbol</th>
                <th>Name</th>
                <th className="num">Price</th>
                <th className="num">Total shares</th>
                <th className="w-64">New price</th>
                <th />
              </tr>
            </thead>
            <tbody>
              {stocks.map((stock) => (
                <StockRow key={stock.id} stock={stock} onDone={report} />
              ))}
            </tbody>
          </table>
        )}
      </div>
    </div>
  );
}

function CreateStockForm({ onDone }: { onDone: (notice: NoticeState) => void }) {
  const [symbol, setSymbol] = useState("");
  const [name, setName] = useState("");
  const [price, setPrice] = useState("");
  const [totalShares, setTotalShares] = useState("");
  const [busy, setBusy] = useState(false);

  async function handleSubmit(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setBusy(true);
    const result = await api<Stock>("/stocks", {
      method: "POST",
      body: { symbol, name, price: Number(price), totalShares: Number(totalShares) },
    });
    setBusy(false);
    if (result.success && result.data) {
      setSymbol("");
      setName("");
      setPrice("");
      setTotalShares("");
      onDone({ kind: "success", text: `Listed ${result.data.symbol}.` });
    } else {
      onDone({ kind: "error", text: result.message });
    }
  }

  return (
    <form onSubmit={handleSubmit} className="card grid gap-4 sm:grid-cols-[1fr_2fr_1fr_1fr_auto] sm:items-end">
      <div>
        <label htmlFor="symbol" className="label">Symbol</label>
        <input id="symbol" required maxLength={10} placeholder="AAPL" value={symbol}
          onChange={(e) => setSymbol(e.target.value)} className="input uppercase" />
      </div>
      <div>
        <label htmlFor="name" className="label">Name</label>
        <input id="name" required placeholder="Apple Inc." value={name}
          onChange={(e) => setName(e.target.value)} className="input" />
      </div>
      <div>
        <label htmlFor="price" className="label">Price</label>
        <input id="price" type="number" required min="0.0001" step="0.0001" placeholder="189.50"
          value={price} onChange={(e) => setPrice(e.target.value)} className="input" />
      </div>
      <div>
        <label htmlFor="totalShares" className="label">Total shares</label>
        <input id="totalShares" type="number" required min={1} step={1} placeholder="1000000"
          value={totalShares} onChange={(e) => setTotalShares(e.target.value)} className="input" />
      </div>
      <button type="submit" disabled={busy} className="btn-primary h-[34px]">
        {busy ? "Adding…" : "Add stock"}
      </button>
    </form>
  );
}

function StockRow({ stock, onDone }: { stock: Stock; onDone: (notice: NoticeState) => void }) {
  const [price, setPrice] = useState("");
  const [busy, setBusy] = useState(false);

  async function updatePrice(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setBusy(true);
    const result = await api<Stock>(
      `/stocks/${encodeURIComponent(stock.symbol)}/price?price=${encodeURIComponent(price)}`,
      { method: "PUT" },
    );
    setBusy(false);
    if (result.success) {
      setPrice("");
      onDone({ kind: "success", text: `${stock.symbol} price set to ${formatMoney(Number(price))}.` });
    } else {
      onDone({ kind: "error", text: result.message });
    }
  }

  async function remove() {
    if (!window.confirm(`Delete ${stock.symbol}? This can't be undone.`)) return;
    setBusy(true);
    const result = await api<string>(`/stocks/${encodeURIComponent(stock.symbol)}`, { method: "DELETE" });
    setBusy(false);
    onDone(
      result.success
        ? { kind: "success", text: `Deleted ${stock.symbol}.` }
        : { kind: "error", text: result.message },
    );
  }

  return (
    <tr>
      <td className="font-mono font-semibold">{stock.symbol}</td>
      <td>{stock.name}</td>
      <td className="num">{formatMoney(stock.price)}</td>
      <td className="num">{formatShares(stock.totalShares)}</td>
      <td>
        <form onSubmit={updatePrice} className="flex gap-2">
          <input type="number" required min="0.0001" step="0.0001" placeholder="New price"
            aria-label={`New price for ${stock.symbol}`} value={price}
            onChange={(e) => setPrice(e.target.value)} className="input w-32" />
          <button type="submit" disabled={busy} className="btn-secondary">Save</button>
        </form>
      </td>
      <td className="text-right">
        <button onClick={remove} disabled={busy} className="btn-danger">Delete</button>
      </td>
    </tr>
  );
}
