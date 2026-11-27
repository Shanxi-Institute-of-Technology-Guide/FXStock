export type NoticeState = { kind: "success" | "error"; text: string } | null;

/** A one-line success or error banner. */
export function Notice({ notice }: { notice: NoticeState }) {
  if (!notice) return null;
  const styles =
    notice.kind === "success"
      ? "border-emerald-200 bg-emerald-50 text-emerald-800 dark:border-emerald-900 dark:bg-emerald-950 dark:text-emerald-200"
      : "border-red-200 bg-red-50 text-red-800 dark:border-red-900 dark:bg-red-950 dark:text-red-200";
  return (
    <p role={notice.kind === "error" ? "alert" : "status"} className={`rounded-md border px-3 py-2 text-sm ${styles}`}>
      {notice.text}
    </p>
  );
}
