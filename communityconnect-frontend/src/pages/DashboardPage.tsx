import {
  ArrowRight,
  CalendarDays,
  Clock3,
  FileClock,
  LoaderCircle,
  MapPin,
  Megaphone,
  Pencil,
  Phone,
  Plus,
  Recycle,
  Search,
  Sparkles,
  Trash2,
  X,
} from "lucide-react";
import { useCallback, useEffect, useMemo, useState } from "react";
import type { FormEvent, ReactNode } from "react";
import { api } from "../api";
import { useAuth } from "../auth";
import { SiteHeader } from "../components/SiteHeader";
import { StatusBadge } from "../components/StatusBadge";
import type {
  Announcement,
  Contact,
  EventItem,
  WasteSchedule,
} from "../types";

type Section = "announcements" | "events" | "contacts" | "waste" | "mine";
type SubmissionKind = "announcement" | "event";
type Submission = {
  kind: SubmissionKind;
  item: Announcement | EventItem;
};

const navigation: { id: Section; label: string; icon: typeof Megaphone }[] = [
  { id: "announcements", label: "Announcements", icon: Megaphone },
  { id: "events", label: "Events", icon: CalendarDays },
  { id: "contacts", label: "Community contacts", icon: Phone },
  { id: "waste", label: "Waste schedule", icon: Recycle },
  { id: "mine", label: "My submissions", icon: FileClock },
];

const toLocalInput = (value: string) => {
  const date = new Date(value);
  date.setMinutes(date.getMinutes() - date.getTimezoneOffset());
  return date.toISOString().slice(0, 16);
};

const dateLabel = (value: string, options?: Intl.DateTimeFormatOptions) =>
  new Intl.DateTimeFormat(undefined, options ?? {
    month: "short",
    day: "numeric",
    year: "numeric",
  }).format(new Date(value));

export function DashboardPage() {
  const { user } = useAuth();
  const [section, setSection] = useState<Section>("announcements");
  const [announcements, setAnnouncements] = useState<Announcement[]>([]);
  const [events, setEvents] = useState<EventItem[]>([]);
  const [contacts, setContacts] = useState<Contact[]>([]);
  const [schedules, setSchedules] = useState<WasteSchedule[]>([]);
  const [mineAnnouncements, setMineAnnouncements] = useState<Announcement[]>([]);
  const [mineEvents, setMineEvents] = useState<EventItem[]>([]);
  const [search, setSearch] = useState("");
  const [modalKind, setModalKind] = useState<SubmissionKind | null>(null);
  const [editing, setEditing] = useState<Submission | null>(null);
  const [form, setForm] = useState({
    title: "",
    description: "",
    eventLocation: "",
    startsAt: "",
    endsAt: "",
  });
  const [busy, setBusy] = useState(false);
  const [loading, setLoading] = useState(true);
  const [notice, setNotice] = useState("");
  const [error, setError] = useState("");

  const refresh = useCallback(async () => {
    setLoading(true);
    setError("");
    try {
      const [announcementList, eventList, contactList, wasteList] =
        await Promise.all([
          api.announcements.list(),
          api.events.list(),
          api.contacts.list(),
          api.schedules.list(),
        ]);
      setAnnouncements(announcementList);
      setEvents(eventList);
      setContacts(contactList);
      setSchedules(wasteList);
      if (user?.role === "RESIDENT") {
        const [ownAnnouncements, ownEvents] = await Promise.all([
          api.announcements.mine(),
          api.events.mine(),
        ]);
        setMineAnnouncements(ownAnnouncements);
        setMineEvents(ownEvents);
      }
    } finally {
      setLoading(false);
    }
  }, [user?.id, user?.role]);

  useEffect(() => {
    refresh().catch((reason: unknown) =>
      setError(reason instanceof Error ? reason.message : "Could not load community updates"),
    );
  }, [refresh]);

  useEffect(() => {
    if (!notice) return;
    const timer = window.setTimeout(() => setNotice(""), 3800);
    return () => window.clearTimeout(timer);
  }, [notice]);

  const filtered = useMemo(() => {
    const term = search.trim().toLowerCase();
    const hasTerm = (values: Array<string | null | undefined>) =>
      !term || values.some((value) => value?.toLowerCase().includes(term));
    if (section === "announcements") {
      return announcements.filter((item) =>
        hasTerm([item.title, item.description, item.authorName]),
      );
    }
    if (section === "events") {
      return events.filter((item) =>
        hasTerm([item.title, item.description, item.eventLocation]),
      );
    }
    if (section === "contacts") {
      return contacts.filter((item) =>
        hasTerm([item.title, item.description, item.contactName, item.address]),
      );
    }
    if (section === "waste") {
      return schedules.filter((item) =>
        hasTerm([item.title, item.description]),
      );
    }
    return [
      ...mineAnnouncements
        .filter((item) => hasTerm([item.title, item.description]))
        .map((item) => ({ kind: "announcement" as const, item })),
      ...mineEvents
        .filter((item) => hasTerm([item.title, item.description]))
        .map((item) => ({ kind: "event" as const, item })),
    ].sort((a, b) => Date.parse(b.item.createdAt) - Date.parse(a.item.createdAt));
  }, [announcements, contacts, events, mineAnnouncements, mineEvents, schedules, search, section]);

  function openCreate(kind: SubmissionKind) {
    setEditing(null);
    setForm({ title: "", description: "", eventLocation: "", startsAt: "", endsAt: "" });
    setModalKind(kind);
  }

  function openEdit(submission: Submission) {
    const event = submission.kind === "event" ? submission.item as EventItem : null;
    setEditing(submission);
    setForm({
      title: submission.item.title,
      description: submission.item.description,
      eventLocation: event?.eventLocation ?? "",
      startsAt: event ? toLocalInput(event.startsAt) : "",
      endsAt: event ? toLocalInput(event.endsAt) : "",
    });
    setModalKind(submission.kind);
  }

  async function submitSubmission(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!modalKind) return;
    setBusy(true);
    setError("");
    try {
      let status: Announcement["status"];
      let moderationStatus: Announcement["moderationStatus"];
      if (modalKind === "announcement") {
        const payload = { title: form.title, description: form.description };
        const result = editing
          ? await api.announcements.update(editing.item.id, payload)
          : await api.announcements.create(payload);
        status = result.status;
        moderationStatus = result.moderationStatus;
      } else {
        const payload = {
          title: form.title,
          description: form.description,
          eventLocation: form.eventLocation,
          startsAt: new Date(form.startsAt).toISOString(),
          endsAt: new Date(form.endsAt).toISOString(),
        };
        const result = editing
          ? await api.events.update(editing.item.id, payload)
          : await api.events.create(payload);
        status = result.status;
        moderationStatus = result.moderationStatus;
      }
      setModalKind(null);
      if (status === "PUBLISHED") {
        setNotice(moderationStatus === "AI_APPROVED" || moderationStatus === "PASSED"
          ? "AI moderation approved your submission. It is now live in the community feed."
          : moderationStatus === "MANUALLY_APPROVED"
            ? "An administrator approved your submission. It is now live in the community feed."
            : "Your submission is now live in the community feed.");
      } else if (moderationStatus === "FLAGGED") {
        setNotice("AI moderation flagged your submission for an administrator. It is pending review.");
      } else if (moderationStatus === "ERROR") {
        setNotice("AI moderation could not check your submission. It is pending administrator review.");
      } else {
        setNotice("Your submission is pending administrator review. Track its status in My submissions.");
      }
      await refresh();
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : "Could not save your submission");
    } finally {
      setBusy(false);
    }
  }

  async function deleteSubmission(submission: Submission) {
    if (!window.confirm(`Delete "${submission.item.title}"?`)) return;
    try {
      if (submission.kind === "announcement") {
        await api.announcements.remove(submission.item.id);
      } else {
        await api.events.remove(submission.item.id);
      }
      setNotice("Your submission has been removed.");
      await refresh();
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : "Could not delete submission");
    }
  }

  const sectionName = navigation.find((item) => item.id === section)?.label ?? "Community";
  const upcoming = events.filter((event) => Date.parse(event.startsAt) >= Date.now()).length;

  return (
    <div className="min-h-screen bg-canvas">
      <SiteHeader />
      <div className="mx-auto grid max-w-7xl gap-5 px-4 py-5 sm:px-6 lg:grid-cols-[250px_minmax(0,1fr)] lg:gap-0 lg:px-0 lg:py-0">
        <aside className="dashboard-sidebar lg:sticky lg:top-[68px] lg:h-[calc(100vh-68px)] lg:overflow-y-auto">
          <div className="mb-6 border-b border-white/10 px-2 pb-5">
            <p className="text-xs font-bold uppercase tracking-[0.16em] text-amber-400">Resident portal</p>
            <p className="mt-2 text-sm leading-5 text-slate-300">Your neighborhood, connected.</p>
          </div>
          <nav className="flex gap-2 overflow-x-auto pb-2 lg:flex-col lg:overflow-visible lg:pb-0">
            {navigation.map(({ id, label, icon: Icon }) => (
              <button
                key={id}
                onClick={() => setSection(id)}
                className={`side-link ${section === id ? "side-link-active" : ""}`}
              >
                <Icon size={17} strokeWidth={1.8} /><span>{label}</span>
                {id === "mine" && <span className="ml-auto hidden rounded-md bg-white/10 px-2 py-0.5 text-[11px] text-white lg:inline">{mineAnnouncements.length + mineEvents.length}</span>}
              </button>
            ))}
          </nav>
          <div className="mt-7 hidden rounded-xl border border-white/10 bg-white/5 p-4 text-white lg:block">
            <div className="mb-3 grid h-9 w-9 place-items-center rounded-lg bg-amber-400/15 text-amber-300"><Sparkles size={17} /></div>
            <p className="text-sm font-semibold">Have something helpful to share?</p>
            <p className="mt-1 text-xs leading-5 text-white/70">Post a neighborhood update for your neighbors.</p>
            <button onClick={() => openCreate("announcement")} className="mt-4 flex items-center gap-1 text-xs font-semibold text-white hover:text-[#d6e7ea]">
              Share an update <ArrowRight size={14} />
            </button>
          </div>
        </aside>

        <main className="min-w-0 px-0 py-0 sm:py-6 lg:px-7 lg:py-7" aria-busy={loading}>
          <section className="relative overflow-hidden rounded-xl border border-slate-200 bg-white px-6 py-6 shadow-sm sm:px-8">
            <div className="relative z-10 max-w-2xl">
              <p className="eyebrow"><span className="h-2 w-2 rounded-full bg-accent" /> YOUR COMMUNITY, AT A GLANCE</p>
              <h1 className="mt-3 text-2xl font-semibold leading-tight tracking-tight text-navy sm:text-3xl">
                Good morning, {user?.firstName}.
              </h1>
              <p className="mt-2 max-w-xl text-sm leading-6 text-slate-600">
                Stay close to what’s happening around you. The latest updates from your neighborhood are right here.
              </p>
              <button onClick={() => openCreate("announcement")} className="button-primary mt-6">
                <Plus size={17} /> Share with your neighbors
              </button>
            </div>
          </section>

          <section className="mt-5 grid gap-3 sm:grid-cols-3">
            <StatCard label="Community updates" value={announcements.length} icon={<Megaphone size={18} />} />
            <StatCard label="Upcoming events" value={upcoming} icon={<CalendarDays size={18} />} />
            <StatCard label="Helpful contacts" value={contacts.length} icon={<Phone size={18} />} />
          </section>

          <section className="mt-8">
            <div className="flex flex-col justify-between gap-4 sm:flex-row sm:items-end">
              <div>
                <p className="eyebrow">YOUR COMMUNITY BOARD</p>
                <h2 className="mt-2 text-xl font-semibold tracking-tight text-navy">{sectionName}</h2>
                <p className="mt-1 text-sm text-slate-500">
                  {section === "mine" ? "Keep track of your updates and their review status." : "Useful information, shared by your community."}
                </p>
              </div>
              <div className="flex flex-wrap items-center gap-2">
                <label className="search-control">
                  <Search size={16} />
                  <input value={search} onChange={(event) => setSearch(event.target.value)} placeholder="Search this section" aria-label="Search this section" />
                </label>
                {(section === "announcements" || section === "events") && (
                  <button onClick={() => openCreate(section === "events" ? "event" : "announcement")} className="button-primary !py-2.5">
                    <Plus size={16} /> New {section === "events" ? "event" : "update"}
                  </button>
                )}
              </div>
            </div>

            {error && <div role="alert" className="mt-5 form-error">{error}<button onClick={() => refresh().catch((reason: unknown) => setError(reason instanceof Error ? reason.message : "Could not load community updates"))} className="ml-3 font-semibold underline">Try again</button></div>}
            <div className="mt-5">
              {loading ? (
                <div className="loading-state" role="status"><LoaderCircle size={18} className="animate-spin text-primary" /> Loading community information...</div>
              ) : null}
              {!loading && !error && section === "announcements" && (
                <div className="grid gap-4 md:grid-cols-2">
                  {(filtered as Announcement[]).map((item) => <AnnouncementCard key={item.id} item={item} />)}
                  {!filtered.length && <EmptyState title="No announcements yet" text="When neighbors share an update, you’ll find it here." />}
                </div>
              )}
              {!loading && !error && section === "events" && (
                <div className="grid gap-4 md:grid-cols-2">
                  {(filtered as EventItem[]).map((item) => <EventCard key={item.id} item={item} />)}
                  {!filtered.length && <EmptyState title="No events listed" text="Keep an eye here for gatherings and local activities." />}
                </div>
              )}
              {!loading && !error && section === "contacts" && (
                <div className="grid gap-4 md:grid-cols-2">
                  {(filtered as Contact[]).map((item) => <ContactCard key={item.id} item={item} />)}
                  {!filtered.length && <EmptyState title="No contacts available" text="Community services and helpful numbers will appear here." />}
                </div>
              )}
              {!loading && !error && section === "waste" && (
                <div className="grid gap-4 md:grid-cols-2">
                  {(filtered as WasteSchedule[]).map((item) => <WasteCard key={item.id} item={item} />)}
                  {!filtered.length && <EmptyState title="No upcoming collections" text="There are no waste collection dates scheduled right now." />}
                </div>
              )}
              {!loading && !error && section === "mine" && (
                <div className="space-y-3">
                  {(filtered as Submission[]).map((submission) => (
                    <SubmissionRow
                      key={`${submission.kind}-${submission.item.id}`}
                      submission={submission}
                      onEdit={() => openEdit(submission)}
                      onDelete={() => deleteSubmission(submission)}
                    />
                  ))}
                  {!filtered.length && <EmptyState title="Your community story starts here" text="Share an announcement or event and find it here as it moves through review." />}
                </div>
              )}
            </div>
          </section>
          <footer className="mt-12 border-t border-slate-200 py-6 text-xs text-slate-400">CommunityConnect · Built for neighbors, by neighbors.</footer>
        </main>
      </div>

      {notice && <div className="toast"><Sparkles size={16} />{notice}<button onClick={() => setNotice("")} aria-label="Dismiss"><X size={15} /></button></div>}
      {modalKind && (
        <div className="modal-backdrop" onMouseDown={(event) => {
          if (event.target === event.currentTarget) setModalKind(null);
        }}>
          <section role="dialog" aria-modal="true" aria-labelledby="submission-title" className="modal-card">
            <div className="flex items-start justify-between gap-4">
              <div>
                <p className="eyebrow">{editing ? "UPDATE YOUR SUBMISSION" : "ADD TO THE COMMUNITY BOARD"}</p>
                <h2 id="submission-title" className="mt-2 text-2xl font-semibold text-slate-950">
                  {editing ? "Edit your update" : `Share a ${modalKind === "event" ? "community event" : "community update"}`}
                </h2>
              </div>
              <button className="icon-button" onClick={() => setModalKind(null)} aria-label="Close dialog"><X size={18} /></button>
            </div>
            <p className="mt-2 text-sm leading-6 text-slate-500">When AI moderation is available, safe submissions publish automatically. Flagged submissions or content that cannot be checked goes to an admin for review.</p>
            <form onSubmit={submitSubmission} className="mt-6 space-y-4">
              <label className="field-label">Title
                <input className="input-control mt-2" required maxLength={200} value={form.title} onChange={(event) => setForm({ ...form, title: event.target.value })} />
              </label>
              <label className="field-label">Description
                <textarea className="input-control mt-2 min-h-28 resize-y" required maxLength={10000} value={form.description} onChange={(event) => setForm({ ...form, description: event.target.value })} />
              </label>
              {modalKind === "event" && (
                <>
                  <label className="field-label">Location
                    <input className="input-control mt-2" required maxLength={255} value={form.eventLocation} onChange={(event) => setForm({ ...form, eventLocation: event.target.value })} placeholder="Where is it happening?" />
                  </label>
                  <div className="grid gap-4 sm:grid-cols-2">
                    <label className="field-label">Starts
                      <input className="input-control mt-2" type="datetime-local" required value={form.startsAt} onChange={(event) => setForm({ ...form, startsAt: event.target.value })} />
                    </label>
                    <label className="field-label">Ends
                      <input className="input-control mt-2" type="datetime-local" required value={form.endsAt} onChange={(event) => setForm({ ...form, endsAt: event.target.value })} />
                    </label>
                  </div>
                </>
              )}
              {error && <p role="alert" className="form-error">{error}</p>}
              <div className="flex justify-end gap-3 pt-2">
                <button type="button" className="button-quiet" onClick={() => setModalKind(null)}>Cancel</button>
                <button type="submit" className="button-primary" disabled={busy}>{busy ? "Saving..." : editing ? "Save changes" : "Submit"}<ArrowRight size={16} /></button>
              </div>
            </form>
          </section>
        </div>
      )}
    </div>
  );
}

function StatCard({ label, value, icon }: { label: string; value: number; icon: ReactNode }) {
  return (
    <div className="flex items-center justify-between rounded-xl border border-slate-200 bg-white px-5 py-4">
      <div><p className="text-xs font-medium text-slate-500">{label}</p><p className="mt-1 text-2xl font-semibold tracking-tight text-slate-950">{value}</p></div>
      <span className="grid h-10 w-10 place-items-center rounded-lg bg-primary-soft text-primary">{icon}</span>
    </div>
  );
}

function AnnouncementCard({ item }: { item: Announcement }) {
  return (
    <article className="content-card">
      <div className="flex items-center justify-between gap-3">
        <span className="rounded-md bg-primary-soft px-3 py-1 text-[11px] font-semibold text-primary">NEIGHBORHOOD UPDATE</span>
        <span className="text-xs text-slate-400">{dateLabel(item.createdAt)}</span>
      </div>
      <h3 className="mt-4 text-lg font-semibold leading-snug text-slate-950">{item.title}</h3>
      <p className="mt-2 line-clamp-3 text-sm leading-6 text-slate-600">{item.description}</p>
      <div className="mt-5 border-t border-slate-100 pt-4 text-xs text-slate-400">Shared by {item.authorName}</div>
    </article>
  );
}

function EventCard({ item }: { item: EventItem }) {
  return (
    <article className="content-card">
      <div className="flex items-start justify-between gap-3">
        <span className="grid h-11 w-11 shrink-0 place-items-center rounded-lg bg-amber-50 text-amber-700"><CalendarDays size={20} /></span>
        <span className="rounded-full bg-slate-100 px-3 py-1 text-[11px] font-semibold uppercase tracking-wide text-slate-600">Community event</span>
      </div>
      <h3 className="mt-4 text-lg font-semibold leading-snug text-slate-950">{item.title}</h3>
      <p className="mt-2 line-clamp-2 text-sm leading-6 text-slate-600">{item.description}</p>
      <div className="mt-4 space-y-2 border-t border-slate-100 pt-4 text-sm text-slate-600">
        <p className="flex items-center gap-2"><Clock3 size={15} className="text-primary" />{dateLabel(item.startsAt, { month: "short", day: "numeric", hour: "numeric", minute: "2-digit" })}</p>
        <p className="flex items-center gap-2"><MapPin size={15} className="text-primary" />{item.eventLocation}</p>
      </div>
    </article>
  );
}

function ContactCard({ item }: { item: Contact }) {
  return (
    <article className="content-card">
      <div className="flex items-center gap-3">
        <span className="grid h-11 w-11 place-items-center rounded-lg bg-primary-soft text-primary"><Phone size={18} /></span>
        <div><h3 className="font-semibold text-slate-950">{item.title}</h3><p className="text-xs text-slate-500">{item.contactName}</p></div>
      </div>
      <p className="mt-4 text-sm leading-6 text-slate-600">{item.description}</p>
      <div className="mt-4 space-y-2 border-t border-slate-100 pt-4 text-sm">
        {item.phoneNumber && <a className="block font-medium text-primary hover:underline" href={`tel:${item.phoneNumber}`}>{item.phoneNumber}</a>}
        {item.email && <a className="block break-all font-medium text-primary hover:underline" href={`mailto:${item.email}`}>{item.email}</a>}
        {item.address && <p className="flex items-center gap-2 text-slate-500"><MapPin size={14} />{item.address}</p>}
      </div>
    </article>
  );
}

function WasteCard({ item }: { item: WasteSchedule }) {
  const date = new Date(`${item.collectionDate}T12:00:00`);
  return (
    <article className="content-card flex gap-4">
      <div className="flex w-[68px] shrink-0 flex-col items-center justify-center rounded-lg bg-primary-soft py-3 text-primary">
        <span className="text-[10px] font-bold uppercase tracking-wider">{date.toLocaleDateString(undefined, { month: "short" })}</span>
        <span className="text-2xl font-semibold leading-none">{date.getDate()}</span>
      </div>
      <div className="min-w-0">
        <p className="text-[11px] font-semibold uppercase tracking-wide text-primary">Collection day</p>
        <h3 className="mt-1 font-semibold text-slate-950">{item.title}</h3>
        <p className="mt-1 text-sm leading-6 text-slate-600">{item.description}</p>
      </div>
    </article>
  );
}

function SubmissionRow({ submission, onEdit, onDelete }: {
  submission: Submission;
  onEdit: () => void;
  onDelete: () => void;
}) {
  return (
    <article className="flex flex-col gap-4 rounded-xl border border-slate-200 bg-white p-5 sm:flex-row sm:items-center">
      <div className="min-w-0 flex-1">
        <div className="flex flex-wrap items-center gap-2">
          <h3 className="font-semibold text-slate-950">{submission.item.title}</h3>
          <StatusBadge value={submission.item.status} />
          <StatusBadge value={submission.item.moderationStatus} />
        </div>
        <p className="mt-1 line-clamp-2 text-sm leading-6 text-slate-500">{submission.item.description}</p>
        <p className="mt-2 text-xs text-slate-400">Submitted {dateLabel(submission.item.createdAt)} · {submission.kind}</p>
      </div>
      <div className="flex shrink-0 gap-2">
        <button onClick={onEdit} className="button-quiet !px-3 !py-2" aria-label="Edit submission"><Pencil size={15} /><span className="sm:hidden">Edit</span></button>
        <button onClick={onDelete} className="button-quiet !px-3 !py-2 !text-rose-700 hover:!bg-rose-50" aria-label="Delete submission"><Trash2 size={15} /><span className="sm:hidden">Delete</span></button>
      </div>
    </article>
  );
}

function EmptyState({ title, text }: { title: string; text: string }) {
  return (
    <div className="col-span-full rounded-xl border border-dashed border-slate-300 bg-white px-6 py-12 text-center">
      <div className="mx-auto grid h-12 w-12 place-items-center rounded-lg bg-primary-soft text-primary"><Sparkles size={21} /></div>
      <h3 className="mt-4 font-semibold text-slate-900">{title}</h3>
      <p className="mx-auto mt-1 max-w-md text-sm leading-6 text-slate-500">{text}</p>
    </div>
  );
}
