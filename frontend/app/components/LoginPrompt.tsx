import Link from "next/link";

/** Shown on pages that need a session when nobody is logged in. */
export function LoginPrompt({ action }: { action: string }) {
  return (
    <div className="card text-center">
      <p className="text-neutral-600 dark:text-neutral-400">You need to be logged in to {action}.</p>
      <div className="mt-4 flex justify-center gap-3">
        <Link href="/login" className="btn-primary">
          Log in
        </Link>
        <Link href="/register" className="btn-secondary">
          Create an account
        </Link>
      </div>
    </div>
  );
}
