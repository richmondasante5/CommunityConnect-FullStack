import {
  ArrowRight,
  CalendarDays,
  Check,
  ClipboardList,
  FileClock,
  LoaderCircle,
  Megaphone,
  Pencil,
  Phone,
  Plus,
  Recycle,
  Search,
  Sparkles,
  Trash2,
  X,
  XCircle,
} from "lucide-react";
import { useCallback, useEffect, useMemo, useState } from "react";
import type { FormEvent, ReactNode } from "react";
import { api } from "../api";
import { SiteHeader } from "../components/SiteHeader";
import { StatusBadge } from "../components/StatusBadge";
import type {
  Announcement,
  Contact,
  EventItem,
  WasteSchedule,
} from "../types";

type AdminSection =
  | "pending-announcements"
  | "pending-events"
  | "announcements"
  | "events"
  | "contacts"
  | "waste";
type FormKind = "announcement" | "event" | "contact" | "waste";
type Editable = Announcement | EventItem | Contact | WasteSchedule;

const items: { id: AdminSection; label: string; icon: typeof Megaphone }[] = [
  { id: "pending-announcements", label: "Announcement review", icon: FileClock },
  { id: "pending-events", label: "Event review", icon: CalendarDays },
  { id: "announcements", label: "All announcements", icon: Megaphone },
  { id: "events", label: "All events", icon: CalendarDays },
  { id: "contacts", label: "Community contacts", icon: Phone },
  { id: "waste", label: "Waste schedule", icon: Recycle },
];

const blankForm = () => ({
  title: "",
  description: "",
  eventLocation: "",
  startsAt: "",
  endsAt: "",
  contactName: "",
  phoneNumber: "",
  email: "",
  address: "",
  collectionDate: "",
});

const dateLabel = (date: string) =>
  new Intl.DateTimeFormat(undefined, { month: "short", day: "numeric", year: "numeric" }).format(new Date(date));

function toLocalInput(value: string) {
  const date = new Date(value);
  date.setMinutes(date.getMinutes() - date.getTimezoneOffset());
  return date.toISOString().slice(0, 16);
}

export function AdminPage() {
  const [section, setSection] = useState<AdminSection>("pending-announcements");
  const [announcements, setAnnouncements] = useState<Announcement[]>([]);
  const [pendingAnnouncements, setPendingAnnouncements] = useState<Announcement[]>([]);
  const [events, setEvents] = useState<EventItem[]>([]);
  const [pendingEvents, setPendingEvents] = useState<EventItem[]>([]);
  const [reviewQueueLoaded, setReviewQueueLoaded] = useState(false);
  const [contacts, setContacts] = useState<Contact[]>([]);
  const [schedules, setSchedules] = useState<WasteSchedule[]>([]);
  const [search, setSearch] = useState("");
  const [formKind, setFormKind] = useState<FormKind | null>(null);
  const [editing, setEditing] = useState<Editable | null>(null);
  const [form, setForm] = useState(blankForm());
  const [busy, setBusy] = useState(false);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [notice, setNotice] = useState("");

  const refresh = useCallback(async () => {
    setLoading(true);
    setError("");
    try {
      const [
        queueAnnouncements,
        queueEvents,
      ] = await Promise.all([
        api.admin.pendingAnnouncements(),
        api.admin.pendingEvents(),
      ]);
      setPendingAnnouncements(queueAnnouncements);
      setPendingEvents(queueEvents);
      setReviewQueueLoaded(true);

      const [
        allAnnouncements,
        allEvents,
        allContacts,
        allSchedules,
      ] = await Promise.all([
        api.admin.announcements(),
        api.admin.events(),
        api.contacts.list(),
        api.schedules.list(),
      ]);
      setAnnouncements(allAnnouncements);
      setEvents(allEvents);
      setContacts(allContacts);
      setSchedules(allSchedules);
    } finally {
      setLoading(false);
    }
  }, []);

  const refreshReviewQueue = useCallback(async () => {
    const [queueAnnouncements, queueEvents] = await Promise.all([
      api.admin.pendingAnnouncements(),
      api.admin.pendingEvents(),
    ]);
    setPendingAnnouncements(queueAnnouncements);
    setPendingEvents(queueEvents);
    setReviewQueueLoaded(true);
  }, []);

  useEffect(() => {
    refresh().catch((reason: unknown) =>
      setError(reason instanceof Error ? reason.message : "Could not load admin data"),
    );
  }, [refresh]);

  useEffect(() => {
    const updateQueue = () => {
      if (document.visibilityState === "visible") {
        refreshReviewQueue().catch((reason: unknown) =>
          setError(reason instanceof Error ? reason.message : "Could not refresh the review queue"),
        );
      }
    };
    const interval = window.setInterval(updateQueue, 30000);
    document.addEventListener("visibilitychange", updateQueue);
    return () => {
      window.clearInterval(interval);
      document.removeEventListener("visibilitychange", updateQueue);
    };
  }, [refreshReviewQueue]);

  useEffect(() => {
    if (!notice) return;
    const timer = window.setTimeout(() => setNotice(""), 3800);
    return () => window.clearTimeout(timer);
  }, [notice]);

  const currentItems = useMemo((): Editable[] => {
    const term = search.trim().toLowerCase();
    const filter = <T extends { title: string; description: string }>(list: T[]) =>
      list.filter((item) =>
        !term || item.title.toLowerCase().includes(term) || item.description.toLowerCase().includes(term),
      );
    if (section === "pending-announcements") return filter(pendingAnnouncements);
    if (section === "pending-events") return filter(pendingEvents);
    if (section === "announcements") return filter(announcements);
    if (section === "events") return filter(events);
    if (section === "contacts") return filter(contacts);
    return filter(schedules);
  }, [announcements, contacts, events, pendingAnnouncements, pendingEvents, schedules, search, section]);

  function startCreate(kind: FormKind) {
    setEditing(null);
    setForm(blankForm());
    setFormKind(kind);
    setError("");
  }

  function startEdit(value: Editable, kind: FormKind) {
    setEditing(value);
    setForm({
      ...blankForm(),
      title: value.title,
      description: value.description,
      ...(kind === "event" ? {
        eventLocation: (value as EventItem).eventLocation,
        startsAt: toLocalInput((value as EventItem).startsAt),
        endsAt: toLocalInput((value as EventItem).endsAt),
      } : {}),
      ...(kind === "contact" ? {
        contactName: (value as Contact).contactName,
        phoneNumber: (value as Contact).phoneNumber ?? "",
        email: (value as Contact).email ?? "",
        address: (value as Contact).address ?? "",
      } : {}),
      ...(kind === "waste" ? {
        collectionDate: (value as WasteSchedule).collectionDate,
      } : {}),
    });
    setFormKind(kind);
    setError("");
  }

  async function saveContent(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!formKind) return;
    setBusy(true);
    setError("");
    try {
      const id = editing?.id;
      if (formKind === "announcement") {
        const payload = { title: form.title, description: form.description };
        if (id) await api.admin.updateAnnouncement(id, payload);
        else await api.admin.createAnnouncement(payload);
      } else if (formKind === "event") {
        const payload = {
          title: form.title,
          description: form.description,
          eventLocation: form.eventLocation,
          startsAt: new Date(form.startsAt).toISOString(),
          endsAt: new Date(form.endsAt).toISOString(),
        };
        if (id) await api.admin.updateEvent(id, payload);
        else await api.admin.createEvent(payload);
      } else if (formKind === "contact") {
        const payload = {
          title: form.title,
          description: form.description,
          contactName: form.contactName,
          phoneNumber: form.phoneNumber || undefined,
          email: form.email || undefined,
          address: form.address || undefined,
        };
        if (id) await api.contacts.update(id, payload);
        else await api.contacts.create(payload);
      } else {
        const payload = {
          title: form.title,
          description: form.description,
          collectionDate: form.collectionDate,
        };
        if (id) await api.schedules.update(id, payload);
        else await api.schedules.create(payload);
      }
      setFormKind(null);
      setNotice(editing ? "Community information updated." : "Added to the community board.");
      await refresh();
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : "Could not save this item");
    } finally {
      setBusy(false);
    }
  }

  async function review(kind: "announcement" | "event", id: number, approve: boolean) {
    try {
      if (kind === "announcement") await api.admin.reviewAnnouncement(id, approve);
      else await api.admin.reviewEvent(id, approve);
      setNotice(approve ? "Submission approved and published." : "Submission rejected.");
      await refresh();
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : "Could not review submission");
    }
  }

  async function remove(value: Editable, kind: FormKind) {
    if (!window.confirm(`Permanently remove "${value.title}"?`)) return;
    try {
      if (kind === "announcement") await api.admin.removeAnnouncement(value.id);
      else if (kind === "event") await api.admin.removeEvent(value.id);
      else if (kind === "contact") await api.contacts.remove(value.id);
      else await api.schedules.remove(value.id);
      setNotice("Item removed.");
      await refresh();
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : "Could not remove item");
    }
  }

  const currentTitle = items.find((item) => item.id === section)?.label ?? "Admin";
  const isPending = section === "pending-announcements" || section === "pending-events";
  const showCurrentItems = isPending ? reviewQueueLoaded : !error;
  const activeKind: FormKind =
    section.includes("announcement") ? "announcement"
      : section.includes("event") ? "event"
        : section === "contacts" ? "contact" : "waste";

  return (
    <div className="min-h-screen bg-canvas">
      <SiteHeader />
      <div className="mx-auto grid max-w-7xl gap-5 px-4 py-5 sm:px-6 lg:grid-cols-[250px_minmax(0,1fr)] lg:gap-0 lg:px-0 lg:py-0">
        <aside className="dashboard-sidebar lg:sticky lg:top-[68px] lg:h-[calc(100vh-68px)] lg:overflow-y-auto">
          <div className="mb-6 border-b border-white/10 px-2 pb-5">
            <p className="text-xs font-bold uppercase tracking-[0.16em] text-amber-400">Administration</p>
            <p className="mt-2 text-sm leading-5 text-slate-300">Community operations workspace</p>
          </div>
          <nav className="flex gap-2 overflow-x-auto pb-2 lg:flex-col lg:overflow-visible lg:pb-0">
            {items.map(({ id, label, icon: Icon }) => {
              const count = id === "pending-announcements" ? pendingAnnouncements.length : id === "pending-events" ? pendingEvents.length : 0;
              return (
                <button key={id} onClick={() => { setSection(id); setSearch(""); }} className={`side-link ${section === id ? "side-link-active" : ""}`}>
                  <Icon size={17} strokeWidth={1.8} /><span>{label}</span>
                  {count > 0 && <span className="ml-auto rounded-md bg-amber-400 px-2 py-0.5 text-[11px] font-bold text-navy">{count}</span>}
                </button>
              );
            })}
          </nav>
          <div className="mt-7 hidden rounded-xl border border-white/10 bg-white/5 p-4 lg:block">
            <div className="flex items-center gap-2 text-sm font-semibold text-white"><Sparkles size={16} className="text-amber-400" /> Moderation</div>
            <p className="mt-2 text-xs leading-5 text-slate-300">Flagged submissions and moderation errors remain in the review queue.</p>
          </div>
        </aside>

        <main className="min-w-0 px-0 py-0 sm:py-6 lg:px-7 lg:py-7" aria-busy={loading}>
          <section className="flex flex-col justify-between gap-5 rounded-xl border border-slate-200 bg-white px-6 py-6 shadow-sm sm:flex-row sm:items-center sm:px-8">
            <div>
              <p className="eyebrow"><span className="h-2 w-2 rounded-full bg-accent" /> ADMIN WORKSPACE</p>
              <h1 className="mt-3 text-2xl font-semibold tracking-tight text-navy">{currentTitle}</h1>
              <p className="mt-2 max-w-xl text-sm leading-6 text-slate-500">
                {isPending ? "Review resident-submitted content before it appears publicly." : "Keep community information accurate, welcoming and up to date."}
              </p>
            </div>
            {!isPending && (
              <button onClick={() => startCreate(activeKind)} className="button-primary shrink-0">
                <Plus size={17} /> Add {activeKind === "waste" ? "schedule" : activeKind}
              </button>
            )}
          </section>

          <section className="mt-6 grid gap-3 sm:grid-cols-3">
            <AdminStat label="Awaiting review" value={pendingAnnouncements.length + pendingEvents.length} icon={<ClipboardList size={18} />} />
            <AdminStat label="Published updates" value={announcements.filter((item) => item.status === "PUBLISHED").length} icon={<Megaphone size={18} />} />
            <AdminStat label="Community resources" value={contacts.length + schedules.length} icon={<Recycle size={18} />} />
          </section>

          <div className="mt-8 flex flex-col justify-between gap-4 sm:flex-row sm:items-end">
            <div>
              <p className="eyebrow">{isPending ? "NEIGHBOR SUBMISSIONS" : "CONTENT MANAGEMENT"}</p>
              <h2 className="mt-2 text-xl font-semibold text-navy">{currentItems.length} {currentItems.length === 1 ? "item" : "items"}</h2>
            </div>
            <label className="search-control">
              <Search size={16} />
              <input value={search} onChange={(event) => setSearch(event.target.value)} placeholder="Search items" aria-label="Search admin items" />
            </label>
          </div>
          {error && <div role="alert" className="mt-5 form-error">{error}<button onClick={() => refresh().catch((reason: unknown) => setError(reason instanceof Error ? reason.message : "Could not load admin data"))} className="ml-3 font-semibold underline">Try again</button></div>}

          <div className="mt-5 space-y-3">
            {loading && <div className="loading-state" role="status"><LoaderCircle size={18} className="animate-spin text-primary" /> Loading community records...</div>}
            {!loading && showCurrentItems && currentItems.map((item) => {
              if (section === "pending-announcements" || section === "announcements") {
                const announcement = item as Announcement;
                return (
                  <ReviewCard key={`announcement-${item.id}`} title={item.title} description={item.description} date={item.createdAt} status={announcement.status} moderation={announcement.moderationStatus}
                    review={isPending ? (approve) => review("announcement", item.id, approve) : undefined}
                    edit={() => startEdit(item, "announcement")} remove={() => remove(item, "announcement")} />
                );
              }
              if (section === "pending-events" || section === "events") {
                const event = item as EventItem;
                return (
                  <ReviewCard key={`event-${item.id}`} title={item.title} description={`${event.description} · ${event.eventLocation}`} date={event.startsAt} status={event.status} moderation={event.moderationStatus}
                    review={isPending ? (approve) => review("event", item.id, approve) : undefined}
                    edit={() => startEdit(item, "event")} remove={() => remove(item, "event")} />
                );
              }
              if (section === "contacts") {
                const contact = item as Contact;
                return <SimpleManagementCard key={`contact-${item.id}`} item={contact} detail={`${contact.contactName}${contact.phoneNumber ? ` · ${contact.phoneNumber}` : ""}`} onEdit={() => startEdit(contact, "contact")} onDelete={() => remove(contact, "contact")} />;
              }
              const schedule = item as WasteSchedule;
              return <SimpleManagementCard key={`schedule-${item.id}`} item={schedule} detail={`Collection · ${dateLabel(schedule.collectionDate)}`} onEdit={() => startEdit(schedule, "waste")} onDelete={() => remove(schedule, "waste")} />;
            })}
            {!loading && showCurrentItems && !currentItems.length && <div className="rounded-xl border border-dashed border-slate-300 bg-white px-6 py-12 text-center">
              <div className="mx-auto grid h-12 w-12 place-items-center rounded-lg bg-primary-soft text-primary">{isPending ? <Check size={21} /> : <Sparkles size={21} />}</div>
              <h3 className="mt-4 font-semibold text-slate-900">{isPending ? "You’re all caught up" : "Nothing here yet"}</h3>
              <p className="mt-1 text-sm text-slate-500">{isPending ? "New submissions will appear here for review." : "Add a new item to keep your community informed."}</p>
            </div>}
          </div>
          <footer className="mt-12 border-t border-slate-200 py-6 text-xs text-slate-400">CommunityConnect · Admin workspace</footer>
        </main>
      </div>

      {notice && <div className="toast"><Sparkles size={16} />{notice}<button onClick={() => setNotice("")} aria-label="Dismiss"><X size={15} /></button></div>}
      {formKind && <div className="modal-backdrop" onMouseDown={(event) => {
        if (event.target === event.currentTarget) setFormKind(null);
      }}>
        <section role="dialog" aria-modal="true" aria-labelledby="admin-form-title" className="modal-card">
          <div className="flex items-start justify-between gap-4">
            <div><p className="eyebrow">COMMUNITY CONTENT</p><h2 id="admin-form-title" className="mt-2 text-2xl font-semibold text-slate-950">{editing ? "Edit" : "Add"} {formKind === "waste" ? "waste schedule" : formKind}</h2></div>
            <button className="icon-button" onClick={() => setFormKind(null)} aria-label="Close dialog"><X size={18} /></button>
          </div>
          <form onSubmit={saveContent} className="mt-6 space-y-4">
            <label className="field-label">Title
              <input className="input-control mt-2" required maxLength={200} value={form.title} onChange={(event) => setForm({ ...form, title: event.target.value })} />
            </label>
            <label className="field-label">Description
              <textarea className="input-control mt-2 min-h-24 resize-y" required maxLength={10000} value={form.description} onChange={(event) => setForm({ ...form, description: event.target.value })} />
            </label>
            {formKind === "event" && <>
              <label className="field-label">Location<input className="input-control mt-2" required maxLength={255} value={form.eventLocation} onChange={(event) => setForm({ ...form, eventLocation: event.target.value })} /></label>
              <div className="grid gap-4 sm:grid-cols-2">
                <label className="field-label">Starts<input className="input-control mt-2" type="datetime-local" required value={form.startsAt} onChange={(event) => setForm({ ...form, startsAt: event.target.value })} /></label>
                <label className="field-label">Ends<input className="input-control mt-2" type="datetime-local" required value={form.endsAt} onChange={(event) => setForm({ ...form, endsAt: event.target.value })} /></label>
              </div>
            </>}
            {formKind === "contact" && <>
              <label className="field-label">Contact person<input className="input-control mt-2" required maxLength={150} value={form.contactName} onChange={(event) => setForm({ ...form, contactName: event.target.value })} /></label>
              <div className="grid gap-4 sm:grid-cols-2">
                <label className="field-label">Phone<input className="input-control mt-2" maxLength={20} value={form.phoneNumber} onChange={(event) => setForm({ ...form, phoneNumber: event.target.value })} /></label>
                <label className="field-label">Email<input className="input-control mt-2" type="email" maxLength={255} value={form.email} onChange={(event) => setForm({ ...form, email: event.target.value })} /></label>
              </div>
              <label className="field-label">Address<input className="input-control mt-2" maxLength={255} value={form.address} onChange={(event) => setForm({ ...form, address: event.target.value })} /></label>
            </>}
            {formKind === "waste" && <label className="field-label">Collection date<input className="input-control mt-2" type="date" required value={form.collectionDate} onChange={(event) => setForm({ ...form, collectionDate: event.target.value })} /></label>}
            {error && <p role="alert" className="form-error">{error}</p>}
            <div className="flex justify-end gap-3 pt-2">
              <button type="button" className="button-quiet" onClick={() => setFormKind(null)}>Cancel</button>
              <button type="submit" className="button-primary" disabled={busy}>{busy ? "Saving..." : editing ? "Save changes" : "Publish"}<ArrowRight size={16} /></button>
            </div>
          </form>
        </section>
      </div>}
    </div>
  );
}

function AdminStat({ label, value, icon }: { label: string; value: number; icon: ReactNode }) {
  return <div className="flex items-center justify-between rounded-xl border border-slate-200 bg-white px-5 py-4"><div><p className="text-xs font-medium text-slate-500">{label}</p><p className="mt-1 text-2xl font-semibold text-navy">{value}</p></div><span className="grid h-10 w-10 place-items-center rounded-lg bg-primary-soft text-primary">{icon}</span></div>;
}

function ReviewCard({ title, description, date, status, moderation, review, edit, remove }: {
  title: string;
  description: string;
  date: string;
  status: Announcement["status"];
  moderation: Announcement["moderationStatus"];
  review?: (approve: boolean) => void;
  edit: () => void;
  remove: () => void;
}) {
  return (
    <article className="rounded-xl border border-slate-200 bg-white p-5 sm:p-6">
      <div className="flex flex-col justify-between gap-4 sm:flex-row">
        <div className="min-w-0 flex-1">
          <div className="flex flex-wrap items-center gap-2">
            <h3 className="mr-1 font-semibold text-slate-950">{title}</h3>
            <StatusBadge value={status} /><StatusBadge value={moderation} />
          </div>
          <p className="mt-2 text-sm leading-6 text-slate-600">{description}</p>
          <p className="mt-3 text-xs text-slate-400">Submitted {dateLabel(date)}</p>
        </div>
        <div className="flex shrink-0 flex-wrap items-start gap-2">
          {review ? <>
            <button onClick={() => review(true)} className="button-primary !gap-1.5 !px-3 !py-2"><Check size={15} />Approve</button>
            <button onClick={() => review(false)} className="button-quiet !gap-1.5 !px-3 !py-2 !text-rose-700 hover:!bg-rose-50"><XCircle size={15} />Reject</button>
          </> : <>
            <button onClick={edit} className="icon-button" aria-label="Edit"><Pencil size={15} /></button>
            <button onClick={remove} className="icon-button !text-rose-700 hover:!bg-rose-50" aria-label="Delete"><Trash2 size={15} /></button>
          </>}
        </div>
      </div>
    </article>
  );
}

function SimpleManagementCard({ item, detail, onEdit, onDelete }: {
  item: Contact | WasteSchedule;
  detail: string;
  onEdit: () => void;
  onDelete: () => void;
}) {
  return <article className="flex items-center justify-between gap-4 rounded-xl border border-slate-200 bg-white p-5">
    <div className="min-w-0"><h3 className="font-semibold text-slate-950">{item.title}</h3><p className="mt-1 truncate text-sm text-slate-500">{detail} · {item.description}</p></div>
    <div className="flex shrink-0 gap-2"><button onClick={onEdit} className="icon-button" aria-label="Edit"><Pencil size={15} /></button><button onClick={onDelete} className="icon-button !text-rose-700 hover:!bg-rose-50" aria-label="Delete"><Trash2 size={15} /></button></div>
  </article>;
}
