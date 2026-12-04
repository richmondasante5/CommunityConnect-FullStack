import type {
  Announcement,
  AnnouncementPayload,
  AuthResponse,
  Contact,
  ContactPayload,
  EventItem,
  EventPayload,
  RegisterPayload,
  User,
  WasteSchedule,
  WasteSchedulePayload,
} from "./types";

const TOKEN_KEY = "communityconnect.access-token";
const API_BASE = import.meta.env.VITE_API_BASE_URL ?? "";

export function getToken(): string | null {
  return localStorage.getItem(TOKEN_KEY);
}

export function saveToken(token: string): void {
  localStorage.setItem(TOKEN_KEY, token);
}

export function clearToken(): void {
  localStorage.removeItem(TOKEN_KEY);
}

async function request<T>(path: string, init: RequestInit = {}): Promise<T> {
  const headers = new Headers(init.headers);
  if (init.body && !headers.has("Content-Type")) {
    headers.set("Content-Type", "application/json");
  }
  const token = getToken();
  if (token) headers.set("Authorization", `Bearer ${token}`);

  const response = await fetch(`${API_BASE}/api${path}`, {
    ...init,
    headers,
  });
  if (!response.ok) {
    const body: unknown = await response.json().catch(() => null);
    const message =
      typeof body === "object" &&
      body !== null &&
      "message" in body &&
      typeof body.message === "string"
        ? body.message
        : `Request failed (${response.status})`;
    throw new Error(message);
  }
  if (response.status === 204) return undefined as T;
  return (await response.json()) as T;
}

const json = (method: string, body?: unknown): RequestInit => ({
  method,
  body: body === undefined ? undefined : JSON.stringify(body),
});

export const api = {
  async login(email: string, password: string): Promise<AuthResponse> {
    const result = await request<AuthResponse>("/auth/login", json("POST", { email, password }));
    saveToken(result.accessToken);
    return result;
  },
  register(payload: RegisterPayload) {
    return request<User>("/auth/register", json("POST", payload));
  },
  currentUser() {
    return request<User>("/auth/me");
  },
  logout() {
    clearToken();
  },
  announcements: {
    list: () => request<Announcement[]>("/announcements"),
    mine: () => request<Announcement[]>("/announcements/mine"),
    create: (payload: AnnouncementPayload) =>
      request<Announcement>("/announcements", json("POST", payload)),
    update: (id: number, payload: AnnouncementPayload) =>
      request<Announcement>(`/announcements/${id}`, json("PUT", payload)),
    remove: (id: number) =>
      request<void>(`/announcements/${id}`, json("DELETE")),
  },
  events: {
    list: () => request<EventItem[]>("/events"),
    mine: () => request<EventItem[]>("/events/mine"),
    create: (payload: EventPayload) =>
      request<EventItem>("/events", json("POST", payload)),
    update: (id: number, payload: EventPayload) =>
      request<EventItem>(`/events/${id}`, json("PUT", payload)),
    remove: (id: number) => request<void>(`/events/${id}`, json("DELETE")),
  },
  contacts: {
    list: () => request<Contact[]>("/contacts"),
    create: (payload: ContactPayload) =>
      request<Contact>("/contacts", json("POST", payload)),
    update: (id: number, payload: ContactPayload) =>
      request<Contact>(`/contacts/${id}`, json("PUT", payload)),
    remove: (id: number) => request<void>(`/contacts/${id}`, json("DELETE")),
  },
  schedules: {
    list: () => request<WasteSchedule[]>("/waste-schedules"),
    create: (payload: WasteSchedulePayload) =>
      request<WasteSchedule>("/waste-schedules", json("POST", payload)),
    update: (id: number, payload: WasteSchedulePayload) =>
      request<WasteSchedule>(`/waste-schedules/${id}`, json("PUT", payload)),
    remove: (id: number) => request<void>(`/waste-schedules/${id}`, json("DELETE")),
  },
  admin: {
    announcements: () => request<Announcement[]>("/admin/announcements"),
    pendingAnnouncements: () =>
      request<Announcement[]>("/admin/announcements/pending"),
    createAnnouncement: (payload: AnnouncementPayload) =>
      request<Announcement>("/admin/announcements", json("POST", payload)),
    updateAnnouncement: (id: number, payload: AnnouncementPayload) =>
      request<Announcement>(`/admin/announcements/${id}`, json("PUT", payload)),
    removeAnnouncement: (id: number) =>
      request<void>(`/admin/announcements/${id}`, json("DELETE")),
    reviewAnnouncement: (id: number, approve: boolean) =>
      request<Announcement>(
        `/admin/announcements/${id}/${approve ? "approve" : "reject"}`,
        json("POST"),
      ),
    events: () => request<EventItem[]>("/admin/events"),
    pendingEvents: () => request<EventItem[]>("/admin/events/pending"),
    createEvent: (payload: EventPayload) =>
      request<EventItem>("/admin/events", json("POST", payload)),
    updateEvent: (id: number, payload: EventPayload) =>
      request<EventItem>(`/admin/events/${id}`, json("PUT", payload)),
    removeEvent: (id: number) =>
      request<void>(`/admin/events/${id}`, json("DELETE")),
    reviewEvent: (id: number, approve: boolean) =>
      request<EventItem>(
        `/admin/events/${id}/${approve ? "approve" : "reject"}`,
        json("POST"),
      ),
  },
};
