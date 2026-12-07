import type { Store } from './store.ts';
import { AppError } from './errors.ts';
import { observe } from './billing.ts';

export const TOPUP_MIN = 1;
export const TOPUP_MAX = 10_000;

export function getWallet(store: Store, at: number, userId: string): { balance: number; currency: string } {
  const active = store.activeCallFor(userId);
  if (active) observe(store, active, at);
  return { balance: store.balanceOf(userId), currency: 'INR' };
}

export function topUp(
  store: Store,
  at: number,
  userId: string,
  amount: unknown,
): { balance: number; credited: number; currency: string } {
  if (typeof amount !== 'number' || !Number.isInteger(amount) || amount < TOPUP_MIN || amount > TOPUP_MAX) {
    throw new AppError(
      400,
      'invalid_amount',
      `Top-up must be a whole number of rupees from ${TOPUP_MIN} to ${TOPUP_MAX}.`,
    );
  }

  const active = store.activeCallFor(userId);
  if (active) observe(store, active, at);

  const balance = store.credit(userId, amount, at);
  return { balance, credited: amount, currency: 'INR' };
}
