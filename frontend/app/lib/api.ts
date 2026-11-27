/** Shape of every response from the Spring backend (see api/Result.java). */
export type Result<T> = {
  success: boolean;
  message: string;
  data: T | null;
};

export type Stock = {
  id: number;
  symbol: string;
  name: string;
  price: number;
  totalShares: number;
  updatedAt: string | null;
};

export type Holding = {
  symbol: string;
  name: string;
  quantity: number;
  averageCost: number;
  currentPrice: number;
  marketValue: number;
  unrealizedProfit: number;
};

export type Gender = "MALE" | "FEMALE" | "OTHER";

/**
 * Calls the backend through the /api proxy and always resolves to a Result,
 * so callers only need to check `success`.
 */
export async function api<T>(
  path: string,
  options: { method?: string; body?: unknown } = {},
): Promise<Result<T>> {
  let response: Response;
  try {
    response = await fetch(`/api${path}`, {
      method: options.method ?? "GET",
      headers: options.body === undefined ? undefined : { "Content-Type": "application/json" },
      body: options.body === undefined ? undefined : JSON.stringify(options.body),
      cache: "no-store",
    });
  } catch {
    return { success: false, message: "Cannot reach the server. Is the backend running?", data: null };
  }

  try {
    return (await response.json()) as Result<T>;
  } catch {
    // The backend always answers in JSON, so anything else came from the proxy
    // failing to reach it.
    return {
      success: false,
      message: `The server isn't responding (HTTP ${response.status}). Is the backend running?`,
      data: null,
    };
  }
}
