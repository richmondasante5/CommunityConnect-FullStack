import type { ModerationStatus, PublicationStatus } from "../types";

const labels: Record<PublicationStatus | ModerationStatus, string> = {
  PENDING_REVIEW: "Pending review",
  PUBLISHED: "Published",
  REJECTED: "Rejected",
  NOT_CHECKED: "Not checked",
  AI_APPROVED: "AI-approved",
  MANUALLY_APPROVED: "Manually approved",
  PASSED: "AI-approved",
  FLAGGED: "Flagged for review",
  ERROR: "Manual review needed",
};

const tones: Record<PublicationStatus | ModerationStatus, string> = {
  PENDING_REVIEW: "bg-amber-50 text-amber-800 ring-amber-200",
  PUBLISHED: "bg-emerald-50 text-emerald-800 ring-emerald-200",
  REJECTED: "bg-rose-50 text-rose-800 ring-rose-200",
  NOT_CHECKED: "bg-slate-100 text-slate-600 ring-slate-200",
  AI_APPROVED: "bg-blue-50 text-blue-700 ring-blue-200",
  MANUALLY_APPROVED: "bg-violet-50 text-violet-700 ring-violet-200",
  PASSED: "bg-blue-50 text-blue-700 ring-blue-200",
  FLAGGED: "bg-orange-50 text-orange-800 ring-orange-200",
  ERROR: "bg-rose-50 text-rose-800 ring-rose-200",
};

export function StatusBadge({ value }: {
  value: PublicationStatus | ModerationStatus;
}) {
  return <span className={`status-badge ring-1 ring-inset ${tones[value]}`}>{labels[value]}</span>;
}
