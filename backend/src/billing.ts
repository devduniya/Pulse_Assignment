import type { CallRecord, Store } from './store.ts';
import { MINUTE_MS, RATE_PER_MINUTE } from './store.ts';

export const SILENT_AFTER_MS = 45_000;

export function startedMinutes(call: CallRecord, at: number): number {
  return Math.floor(Math.max(0, at - call.startedAt) / MINUTE_MS) + 1;
}

export function settleTo(store: Store, call: CallRecord, at: number): void {
  if (call.status !== 'active') return;
  const due = startedMinutes(call, at);
  while (call.billedMinutes < due && store.balanceOf(call.callerId) >= RATE_PER_MINUTE) {
    store.debitCallMinute(call, call.billedMinutes + 1, at);
  }
  if (call.billedMinutes < due) {
    store.endCall(call, call.startedAt + call.billedMinutes * MINUTE_MS, 'balance_exhausted');
  }
}

export function cutIfSilent(store: Store, call: CallRecord, at: number): void {
  if (call.status !== 'active') return;
  if (at - call.lastHeartbeatAt <= SILENT_AFTER_MS) return;
  settleTo(store, call, call.lastHeartbeatAt);
  store.endCall(call, call.lastHeartbeatAt, 'disconnected');
}

export function observe(store: Store, call: CallRecord, at: number): void {
  if (call.status !== 'active') return;
  if (store.balanceOf(call.callerId) < RATE_PER_MINUTE) settleTo(store, call, at);
}

export function heartbeat(store: Store, call: CallRecord, at: number): void {
  settleTo(store, call, at);
  if (call.status === 'active') {
    call.lastHeartbeatAt = Math.max(call.lastHeartbeatAt, at);
  }
}

export function endByUser(store: Store, call: CallRecord, at: number): void {
  settleTo(store, call, at);
  store.endCall(call, at, 'user_ended');
}

export function sweepActiveCalls(store: Store, at: number): void {
  for (const call of store.activeCalls()) {
    cutIfSilent(store, call, at);
    observe(store, call, at);
  }
}
