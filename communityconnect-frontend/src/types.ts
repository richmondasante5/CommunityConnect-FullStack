export type UserRole = "ADMIN" | "RESIDENT";

export interface User {
  id: number;
  firstName: string;
  lastName: string;
  email: string;
  phoneNumber: string | null;
  role: UserRole;
  createdAt: string;
}

export interface AuthResponse {
  accessToken: string;
  tokenType: string;
  user: User;
}

export type PublicationStatus = "PENDING_REVIEW" | "PUBLISHED" | "REJECTED";
export type ModerationStatus =
  | "NOT_CHECKED"
  | "AI_APPROVED"
  | "MANUALLY_APPROVED"
  | "PASSED"
  | "FLAGGED"
  | "ERROR";

export interface Announcement {
  id: number;
  title: string;
  description: string;
  status: PublicationStatus;
  moderationStatus: ModerationStatus;
  authorId: number;
  authorName: string;
  createdAt: string;
  updatedAt: string;
}

export interface EventItem extends Announcement {
  eventLocation: string;
  startsAt: string;
  endsAt: string;
}

export interface Contact {
  id: number;
  title: string;
  description: string;
  contactName: string;
  phoneNumber: string | null;
  email: string | null;
  address: string | null;
  createdAt: string;
}

export interface WasteSchedule {
  id: number;
  title: string;
  description: string;
  collectionDate: string;
  createdAt: string;
}

export interface RegisterPayload {
  firstName: string;
  lastName: string;
  email: string;
  phoneNumber?: string;
  password: string;
}

export interface AnnouncementPayload {
  title: string;
  description: string;
}

export interface EventPayload extends AnnouncementPayload {
  eventLocation: string;
  startsAt: string;
  endsAt: string;
}

export interface ContactPayload {
  title: string;
  description: string;
  contactName: string;
  phoneNumber?: string;
  email?: string;
  address?: string;
}

export interface WasteSchedulePayload extends AnnouncementPayload {
  collectionDate: string;
}
