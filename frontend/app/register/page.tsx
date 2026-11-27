"use client";

import Link from "next/link";
import { useRouter } from "next/navigation";
import { useState } from "react";
import { api, type Gender } from "../lib/api";
import { useAuth } from "../components/AuthProvider";
import { Notice, type NoticeState } from "../components/Notice";

const emptyForm = {
  username: "",
  password: "",
  email: "",
  gender: "" as Gender | "",
  phoneNumber: "",
  address: "",
};

export default function RegisterPage() {
  const { refresh } = useAuth();
  const router = useRouter();
  const [form, setForm] = useState(emptyForm);
  const [notice, setNotice] = useState<NoticeState>(null);
  const [busy, setBusy] = useState(false);

  function update(field: keyof typeof emptyForm, value: string) {
    setForm((current) => ({ ...current, [field]: value }));
  }

  async function handleSubmit(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setBusy(true);
    // Send empty optional fields as null rather than "".
    const body = {
      username: form.username,
      password: form.password,
      email: form.email || null,
      gender: form.gender || null,
      phoneNumber: form.phoneNumber || null,
      address: form.address || null,
    };
    const registered = await api<string>("/register", { method: "POST", body });
    if (!registered.success) {
      setBusy(false);
      setNotice({ kind: "error", text: registered.message });
      return;
    }

    // Log straight in so the new user lands in their portfolio.
    const loggedIn = await api<string>("/login", {
      method: "POST",
      body: { username: form.username, password: form.password },
    });
    setBusy(false);
    setForm(emptyForm);
    if (loggedIn.success) {
      await refresh();
      router.push("/portfolio");
    } else {
      router.push("/login");
    }
  }

  return (
    <div className="mx-auto max-w-md space-y-6">
      <h1 className="text-2xl font-semibold tracking-tight">Create an account</h1>
      <form onSubmit={handleSubmit} className="card space-y-4">
        <Notice notice={notice} />
        <div className="grid gap-4 sm:grid-cols-2">
          <div>
            <label htmlFor="username" className="label">Username</label>
            <input id="username" required autoComplete="username" value={form.username}
              pattern="[A-Za-z0-9_.\-]{3,50}" title="3-50 letters, digits, '.', '_' or '-'"
              onChange={(e) => update("username", e.target.value)} className="input" />
            <p className="mt-1 text-xs text-neutral-500">3-50 letters, digits, . _ -</p>
          </div>
          <div>
            <label htmlFor="password" className="label">Password</label>
            <input id="password" type="password" required autoComplete="new-password" value={form.password}
              minLength={8} maxLength={72}
              onChange={(e) => update("password", e.target.value)} className="input" />
            <p className="mt-1 text-xs text-neutral-500">At least 8 characters</p>
          </div>
        </div>
        <div>
          <label htmlFor="email" className="label">Email <Optional /></label>
          <input id="email" type="email" autoComplete="email" value={form.email}
            onChange={(e) => update("email", e.target.value)} className="input" />
        </div>
        <div className="grid gap-4 sm:grid-cols-2">
          <div>
            <label htmlFor="gender" className="label">Gender <Optional /></label>
            <select id="gender" value={form.gender} onChange={(e) => update("gender", e.target.value)}
              className="input">
              <option value="">Prefer not to say</option>
              <option value="MALE">Male</option>
              <option value="FEMALE">Female</option>
              <option value="OTHER">Other</option>
            </select>
          </div>
          <div>
            <label htmlFor="phoneNumber" className="label">Phone <Optional /></label>
            <input id="phoneNumber" type="tel" autoComplete="tel" value={form.phoneNumber}
              onChange={(e) => update("phoneNumber", e.target.value)} className="input" />
          </div>
        </div>
        <div>
          <label htmlFor="address" className="label">Address <Optional /></label>
          <input id="address" autoComplete="street-address" value={form.address}
            onChange={(e) => update("address", e.target.value)} className="input" />
        </div>
        <button type="submit" disabled={busy} className="btn-primary w-full">
          {busy ? "Creating account…" : "Create account"}
        </button>
      </form>
      <p className="text-center text-sm text-neutral-600 dark:text-neutral-400">
        Already have an account?{" "}
        <Link href="/login" className="font-medium text-emerald-700 underline dark:text-emerald-400">
          Log in
        </Link>
      </p>
    </div>
  );
}

function Optional() {
  return <span className="font-normal text-neutral-500">(optional)</span>;
}
