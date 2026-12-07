import { createHash, randomBytes, randomInt, timingSafeEqual } from 'node:crypto';
import type { Store, User } from './store.ts';
import { AppError } from './errors.ts';

export const OTP_TTL_MS = 5 * 60_000;
export const OTP_MAX_ATTEMPTS = 5;

const E164 = /^\+[1-9]\d{7,14}$/;
const SIX_DIGITS = /^\d{6}$/;

export interface OtpOptions {
  readonly exposeDevCode: boolean;
  readonly log: (line: string) => void;
}

export interface PublicUser {
  id: string;
  phone: string;
  balance: number;
}

function hashCode(code: string): string {
  return createHash('sha256').update(code).digest('hex');
}

function sameHash(a: string, b: string): boolean {
  return timingSafeEqual(Buffer.from(a, 'hex'), Buffer.from(b, 'hex'));
}

function parsePhone(raw: unknown): string {
  if (typeof raw !== 'string' || !E164.test(raw)) {
    throw new AppError(400, 'invalid_phone', 'Phone must be in E.164 format, e.g. +910000000001.');
  }
  return raw;
}

function publicUser(user: User): PublicUser {
  return { id: user.id, phone: user.phone, balance: user.balance };
}

export function requestOtp(
  store: Store,
  at: number,
  rawPhone: unknown,
  opts: OtpOptions,
): { expires_in_seconds: number; dev_code?: string } {
  const phone = parsePhone(rawPhone);
  const existing = store.otps.get(phone);
  if (existing && at < existing.expiresAt && existing.attemptsLeft <= 0) {
    throw new AppError(429, 'too_many_attempts', 'Too many wrong codes. Wait for the current code to expire.');
  }

  const code = randomInt(0, 1_000_000).toString().padStart(6, '0');
  store.otps.set(phone, {
    codeHash: hashCode(code),
    expiresAt: at + OTP_TTL_MS,
    attemptsLeft: OTP_MAX_ATTEMPTS,
  });

  if (opts.exposeDevCode) {
    opts.log(`[mock-sms] OTP for ${phone} is ${code} (valid 5 min)`);
    return { expires_in_seconds: OTP_TTL_MS / 1000, dev_code: code };
  }
  return { expires_in_seconds: OTP_TTL_MS / 1000 };
}

export function verifyOtp(
  store: Store,
  at: number,
  rawPhone: unknown,
  rawCode: unknown,
): { token: string; user: PublicUser } {
  const phone = parsePhone(rawPhone);
  if (typeof rawCode !== 'string' || !SIX_DIGITS.test(rawCode)) {
    throw new AppError(400, 'invalid_code_format', 'The code is 6 digits.');
  }

  const record = store.otps.get(phone);
  if (!record) throw new AppError(400, 'otp_not_requested', 'Request a code first.');
  if (at >= record.expiresAt) {
    store.otps.delete(phone);
    throw new AppError(401, 'otp_expired', 'That code has expired. Request a new one.');
  }
  if (record.attemptsLeft <= 0) {
    throw new AppError(429, 'too_many_attempts', 'Too many wrong codes. Request a new one.');
  }
  if (!sameHash(hashCode(rawCode), record.codeHash)) {
    record.attemptsLeft -= 1;
    throw new AppError(401, 'invalid_code', 'Wrong code.');
  }

  store.otps.delete(phone);
  const user = store.findOrCreateUser(phone, at);
  const token = randomBytes(32).toString('base64url');
  store.sessions.set(token, user.id);
  return { token, user: publicUser(user) };
}

export function userIdFromToken(store: Store, token: string | null): string {
  const userId = token === null ? undefined : store.sessions.get(token);
  if (userId === undefined) throw new AppError(401, 'unauthorized', 'Log in first.');
  return userId;
}
