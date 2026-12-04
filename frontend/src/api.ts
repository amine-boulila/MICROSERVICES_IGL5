// Client HTTP : TOUS les appels passent par l'API Gateway (point d'entrée unique).
export const API = import.meta.env.VITE_API_URL ?? "http://localhost:8080/api";

export type Department = { idDepartment: number; name: string; location?: string; phone?: string; head?: string };
export type Course = { idCourse: number; name: string; code: string; credit: number; description?: string };
export type Student = {
  idStudent: number; firstName: string; lastName: string; email: string;
  phone?: string; dateOfBirth?: string; address?: string; departmentId: number;
};
export type Status = "ACTIVE" | "COMPLETED" | "FAILED" | "DROPPED" | "WITHDRAWN";
export type EnrollmentView = {
  enrollmentId: string; studentId: number; courseId: number;
  enrollmentDate: string; grade: number | null; status: Status; lastUpdated: string;
};
export type EnrollmentDetails = {
  enrollmentId: string; enrollmentDate: string; grade: number | null; status: Status;
  student: { idStudent: number; firstName: string; lastName: string; email: string | null };
  course: { idCourse: number; name: string; code: string; credit: number };
  partial: boolean;
};
export type EventEntry = { sequenceNumber: number; type: string; timestamp: string; payload: Record<string, unknown> };

/** Erreur lisible : le backend renvoie des ProblemDetail (RFC 7807) avec un champ "detail". */
export class ApiError extends Error {
  status: number;
  constructor(status: number, message: string) {
    super(message);
    this.status = status;
  }
}

async function request<T>(path: string, init?: RequestInit): Promise<T> {
  let res: Response;
  try {
    res = await fetch(`${API}${path}`, {
      ...init,
      headers: { "Content-Type": "application/json", ...(init?.headers ?? {}) },
    });
  } catch {
    throw new ApiError(0, "La passerelle (API Gateway :8080) est injoignable.");
  }
  if (res.status === 204) return undefined as T;
  const body = await res.json().catch(() => null);
  if (!res.ok) {
    const detail = body?.detail ?? body?.error ?? res.statusText;
    throw new ApiError(res.status, `${res.status} — ${detail}`);
  }
  return body as T;
}

export const api = {
  get: <T>(path: string) => request<T>(path),
  post: <T>(path: string, data?: unknown) => request<T>(path, { method: "POST", body: data ? JSON.stringify(data) : undefined }),
  put: <T>(path: string, data?: unknown) => request<T>(path, { method: "PUT", body: data ? JSON.stringify(data) : undefined }),
  del: (path: string) => request<void>(path, { method: "DELETE" }),
};
