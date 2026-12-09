import createClient from 'openapi-fetch';
import type { paths as AuthPaths } from './schema/auth';
import type { paths as AcademicPaths } from './schema/academic';
import type { paths as LearningPaths } from './schema/learning';
import type { paths as MediaPaths } from './schema/media';
import type { paths as BillingPaths } from './schema/billing';
import type { paths as InsightPaths } from './schema/insight';
import type { paths as NotificationPaths } from './schema/notification';
import { ApiError, authFetch } from './http';

export { ApiError } from './http';
export type { components as Auth } from './schema/auth';
export type { components as Academic } from './schema/academic';
export type { components as Learning } from './schema/learning';
export type { components as Media } from './schema/media';
export type { components as Billing } from './schema/billing';
export type { components as Insight } from './schema/insight';
export type { components as Notification } from './schema/notification';

// One typed client per service, generated from the gateway's OpenAPI documents (npm run api:generate).
// Absolute base: same origin as the page (Vite proxy in development, nginx in Docker).
const options = { baseUrl: globalThis.location?.origin ?? '', fetch: authFetch };
export const api = {
  auth: createClient<AuthPaths>(options),
  academic: createClient<AcademicPaths>(options),
  learning: createClient<LearningPaths>(options),
  media: createClient<MediaPaths>(options),
  billing: createClient<BillingPaths>(options),
  insight: createClient<InsightPaths>(options),
  notification: createClient<NotificationPaths>(options),
};

interface Envelope<T> {
  data?: T;
  message?: string;
  errors?: { field?: string; message?: string }[];
}

/** Returns ApiResponse.data or throws ApiError with the server's message. */
export async function unwrap<T>(
  call: Promise<{ data?: Envelope<T>; error?: unknown; response: Response }>,
): Promise<T> {
  const { data, error, response } = await call;
  if (error !== undefined || !response.ok) {
    const body = (error ?? {}) as Envelope<unknown>;
    throw new ApiError(body.message ?? `Xatolik (${response.status})`, response.status, body.errors ?? []);
  }
  return data?.data as T;
}
