"use client";

import Link from "next/link";
import { useRouter } from "next/navigation";
import { useState } from "react";
import { api } from "../lib/api";
import { useAuth } from "../components/AuthProvider";
import { Notice, type NoticeState } from "../components/Notice";

export default function LoginPage() {
  const { refresh } = useAuth();
  const router = useRouter();
  const [username, setUsername] = useState("");
  const [password, setPassword] = useState("");
  const [notice, setNotice] = useState<NoticeState>(null);
  const [busy, setBusy] = useState(false);

  async function handleSubmit(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setBusy(true);
    const result = await api<string>("/login", { method: "POST", body: { username, password } });
    setBusy(false);
    setPassword("");
    if (result.success) {
      setNotice(null);
      await refresh();
      router.push("/portfolio");
    } else {
      setNotice({ kind: "error", text: result.message });
    }
  }

  return (
    <div className="mx-auto max-w-sm space-y-6">
      <h1 className="text-2xl font-semibold tracking-tight">Log in</h1>
      <form onSubmit={handleSubmit} className="card space-y-4">
        <Notice notice={notice} />
        <div>
          <label htmlFor="username" className="label">Username</label>
          <input id="username" required autoComplete="username" value={username}
            onChange={(e) => setUsername(e.target.value)} className="input" />
        </div>
        <div>
          <label htmlFor="password" className="label">Password</label>
          <input id="password" type="password" required autoComplete="current-password" value={password}
            onChange={(e) => setPassword(e.target.value)} className="input" />
        </div>
        <button type="submit" disabled={busy} className="btn-primary w-full">
          {busy ? "Logging in…" : "Log in"}
        </button>
      </form>
      <p className="text-center text-sm text-neutral-600 dark:text-neutral-400">
        No account yet?{" "}
        <Link href="/register" className="font-medium text-emerald-700 underline dark:text-emerald-400">
          Register
        </Link>
      </p>
    </div>
  );
}
