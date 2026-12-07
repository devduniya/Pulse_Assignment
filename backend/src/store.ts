import { randomUUID } from 'node:crypto';

export const RATE_PER_MINUTE = 1;
export const MINUTE_MS = 60_000;

export type CallStatus = 'active' | 'ended';
export type EndReason = 'user_ended' | 'balance_exhausted' | 'disconnected';

export interface User {
  readonly id: string;
  readonly phone: string;
  balance: number;
  readonly createdAt: number;
}

export interface Listener {
  readonly id: string;
  readonly name: string;
}

export interface CallRecord {
  readonly id: string;
  readonly callerId: string;
  readonly listenerId: string;
  readonly startedAt: number;
  status: CallStatus;
  lastHeartbeatAt: number;
  billedMinutes: number;
  endedAt: number | null;
  endReason: EndReason | null;
}

export interface LedgerEntry {
  readonly id: number;
  readonly userId: string;
  readonly amount: number;
  readonly kind: 'topup' | 'call_minute';
  readonly callId: string | null;
  readonly minuteIndex: number | null;
  readonly at: number;
}

export interface OtpRecord {
  readonly codeHash: string;
  readonly expiresAt: number;
  attemptsLeft: number;
}

export class Store {
  readonly users = new Map<string, User>();
  readonly listeners = new Map<string, Listener>();
  readonly calls = new Map<string, CallRecord>();
  readonly otps = new Map<string, OtpRecord>();
  readonly sessions = new Map<string, string>();
  readonly ledger: LedgerEntry[] = [];
  private readonly userIdByPhone = new Map<string, string>();
  private readonly activeCallByCaller = new Map<string, string>();
  private nextLedgerId = 1;

  addListener(listener: Listener): void {
    this.listeners.set(listener.id, listener);
  }

  findOrCreateUser(phone: string, at: number): User {
    const existingId = this.userIdByPhone.get(phone);
    if (existingId !== undefined) return this.requireUser(existingId);
    const user: User = { id: randomUUID(), phone, balance: 0, createdAt: at };
    this.users.set(user.id, user);
    this.userIdByPhone.set(phone, user.id);
    return user;
  }

  requireUser(id: string): User {
    const user = this.users.get(id);

    if (!user) throw new Error(`unknown user ${id}`);
    return user;
  }

  balanceOf(userId: string): number {
    return this.requireUser(userId).balance;
  }

  credit(userId: string, amount: number, at: number): number {
    if (!Number.isInteger(amount) || amount <= 0) {
      throw new Error('credit amount must be a positive whole number');
    }
    const user = this.requireUser(userId);
    user.balance += amount;
    this.appendLedger({ userId, amount, kind: 'topup', callId: null, minuteIndex: null, at });
    return user.balance;
  }

  activeCallFor(callerId: string): CallRecord | undefined {
    const callId = this.activeCallByCaller.get(callerId);
    return callId === undefined ? undefined : this.calls.get(callId);
  }

  activeCalls(): CallRecord[] {
    return [...this.calls.values()].filter((call) => call.status === 'active');
  }

  createCall(callerId: string, listenerId: string, at: number): CallRecord {
    if (this.activeCallByCaller.has(callerId)) {
      throw new Error('caller already has an active call');
    }
    const call: CallRecord = {
      id: randomUUID(),
      callerId,
      listenerId,
      startedAt: at,
      status: 'active',
      lastHeartbeatAt: at,
      billedMinutes: 0,
      endedAt: null,
      endReason: null,
    };
    this.calls.set(call.id, call);
    this.activeCallByCaller.set(callerId, call.id);
    return call;
  }

  debitCallMinute(call: CallRecord, minuteIndex: number, at: number): void {
    if (call.status !== 'active') throw new Error('cannot bill an ended call');
    if (minuteIndex !== call.billedMinutes + 1) {
      throw new Error(`minute ${minuteIndex} is out of order for call ${call.id}`);
    }
    const user = this.requireUser(call.callerId);
    if (user.balance < RATE_PER_MINUTE) throw new Error('insufficient balance for minute');
    user.balance -= RATE_PER_MINUTE;
    call.billedMinutes = minuteIndex;
    this.appendLedger({
      userId: user.id,
      amount: -RATE_PER_MINUTE,
      kind: 'call_minute',
      callId: call.id,
      minuteIndex,
      at,
    });
  }

  endCall(call: CallRecord, endedAt: number, reason: EndReason): void {
    if (call.status !== 'active') return;
    call.status = 'ended';
    call.endedAt = endedAt;
    call.endReason = reason;
    this.activeCallByCaller.delete(call.callerId);
  }

  private appendLedger(entry: Omit<LedgerEntry, 'id'>): void {
    this.ledger.push({ id: this.nextLedgerId++, ...entry });
  }
}
