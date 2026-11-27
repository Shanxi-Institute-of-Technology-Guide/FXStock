"use client";

import { createContext, use, useCallback, useEffect, useState } from "react";
import type { ReactNode } from "react";
import { api } from "@/app/lib/api";

type AuthState = {
  /** undefined while checking, null when logged out, otherwise the username. */
  username: string | null | undefined;
  refresh: () => Promise<void>;
  logout: () => Promise<void>;
};

const AuthContext = createContext<AuthState | null>(null);

export function AuthProvider({ children }: { children: ReactNode }) {
  const [username, setUsername] = useState<string | null | undefined>(undefined);

  const refresh = useCallback(async () => {
    const result = await api<string>("/me");
    setUsername(result.success ? result.data : null);
  }, []);

  const logout = useCallback(async () => {
    await api<string>("/logout", { method: "POST" });
    setUsername(null);
  }, []);

  useEffect(() => {
    // Ask the backend once on load whether a session already exists.
    let active = true;
    api<string>("/me").then((result) => {
      if (active) setUsername(result.success ? result.data : null);
    });
    return () => {
      active = false;
    };
  }, []);

  return <AuthContext value={{ username, refresh, logout }}>{children}</AuthContext>;
}

export function useAuth(): AuthState {
  const auth = use(AuthContext);
  if (!auth) {
    throw new Error("useAuth must be used inside <AuthProvider>");
  }
  return auth;
}
