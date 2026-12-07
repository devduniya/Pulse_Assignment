import { test } from 'node:test';
import assert from 'node:assert/strict';
import { Store } from '../src/store.ts';
import { heartbeatCall, startCall } from '../src/calls.ts';
import { seed, SEED_CALLER_PHONE, SEED_LISTENER_ID } from '../src/seed.ts';

function setup(balance: number) {
  const store = new Store();
  seed(store, 0);
  const caller = store.findOrCreateUser(SEED_CALLER_PHONE, 0);
  store.credit(caller.id, balance, 0);
  return { store, callerId: caller.id };
}

test('two heartbeats in the same minute charge only once', () => {
  const { store, callerId } = setup(5);
  const { call } = startCall(store, 0, callerId, SEED_LISTENER_ID);
  assert.equal(store.balanceOf(callerId), 4, 'first minute is debited on connect');

  heartbeatCall(store, 20_000, callerId, call.id);
  heartbeatCall(store, 40_000, callerId, call.id);
  assert.equal(store.balanceOf(callerId), 4, 'heartbeats inside minute 1 add no charge');

  heartbeatCall(store, 70_000, callerId, call.id);
  heartbeatCall(store, 80_000, callerId, call.id);
  assert.equal(store.balanceOf(callerId), 3, 'minute 2 is charged once, not per heartbeat');
});

test('call auto-ends at zero balance with no extra debit', () => {
  const { store, callerId } = setup(2);
  const { call } = startCall(store, 0, callerId, SEED_LISTENER_ID);
  heartbeatCall(store, 60_000, callerId, call.id);
  assert.equal(store.balanceOf(callerId), 0);

  const ended = heartbeatCall(store, 120_000, callerId, call.id);
  assert.equal(ended.status, 'ended');
  assert.equal(ended.end_reason, 'balance_exhausted');
  assert.equal(ended.billed_minutes, 2);
  assert.equal(ended.elapsed_seconds, 120);

  heartbeatCall(store, 150_000, callerId, call.id);
  assert.equal(store.balanceOf(callerId), 0, 'no debit after the call has ended');

  const debits = store.ledger.filter((entry) => entry.kind === 'call_minute');
  assert.equal(debits.length, 2);
  assert.equal(debits.reduce((sum, entry) => sum + entry.amount, 0), -2);
});
