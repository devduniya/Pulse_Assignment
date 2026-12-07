import type { CallRecord, CallStatus, EndReason, Store } from './store.ts';
import { RATE_PER_MINUTE } from './store.ts';
import { AppError } from './errors.ts';
import { endByUser, heartbeat, observe } from './billing.ts';

export interface CallView {
  id: string;
  status: CallStatus;
  listener: { id: string; name: string };
  started_at: string;
  ended_at: string | null;
  end_reason: EndReason | null;
  elapsed_seconds: number;
  billed_minutes: number;
  charged_total: number;
  balance: number;
  rate_per_minute: number;
}

export function viewOf(store: Store, call: CallRecord, at: number): CallView {
  const listener = store.listeners.get(call.listenerId);
  const endMs = call.endedAt ?? at;
  return {
    id: call.id,
    status: call.status,
    listener: { id: call.listenerId, name: listener?.name ?? 'Unknown' },
    started_at: new Date(call.startedAt).toISOString(),
    ended_at: call.endedAt === null ? null : new Date(call.endedAt).toISOString(),
    end_reason: call.endReason,
    elapsed_seconds: Math.floor(Math.max(0, endMs - call.startedAt) / 1000),
    billed_minutes: call.billedMinutes,
    charged_total: call.billedMinutes * RATE_PER_MINUTE,
    balance: store.balanceOf(call.callerId),
    rate_per_minute: RATE_PER_MINUTE,
  };
}

function loadOwnedCall(store: Store, callerId: string, callId: string): CallRecord {
  const call = store.calls.get(callId);

  if (!call || call.callerId !== callerId) {
    throw new AppError(404, 'call_not_found', 'No such call.');
  }
  return call;
}

export function startCall(
  store: Store,
  at: number,
  callerId: string,
  listenerId: string,
): { call: CallView; created: boolean } {
  if (!store.listeners.has(listenerId)) {
    throw new AppError(404, 'listener_not_found', 'No listener with that id.');
  }

  const existing = store.activeCallFor(callerId);
  if (existing) {
    observe(store, existing, at);
    if (existing.status === 'active') {
      return { call: viewOf(store, existing, at), created: false };
    }
  }

  if (store.balanceOf(callerId) < RATE_PER_MINUTE) {
    throw new AppError(402, 'insufficient_balance', 'Your wallet needs at least ₹1 to start a call.');
  }

  const call = store.createCall(callerId, listenerId, at);
  store.debitCallMinute(call, 1, at);
  return { call: viewOf(store, call, at), created: true };
}

export function getCall(store: Store, at: number, callerId: string, callId: string): CallView {
  const call = loadOwnedCall(store, callerId, callId);
  observe(store, call, at);
  return viewOf(store, call, at);
}

export function heartbeatCall(store: Store, at: number, callerId: string, callId: string): CallView {
  const call = loadOwnedCall(store, callerId, callId);
  heartbeat(store, call, at);
  return viewOf(store, call, at);
}

export function endCall(store: Store, at: number, callerId: string, callId: string): CallView {
  const call = loadOwnedCall(store, callerId, callId);
  endByUser(store, call, at);
  return viewOf(store, call, at);
}
