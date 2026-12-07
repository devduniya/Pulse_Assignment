import type { Clock } from './clock.ts';
import type { Store } from './store.ts';
import { createHandler, Router, requireString, type Ctx } from './http.ts';
import { requestOtp, userIdFromToken, verifyOtp } from './auth.ts';
import { getWallet, topUp } from './wallet.ts';
import { endCall, getCall, heartbeatCall, startCall } from './calls.ts';

export interface AppOptions {
  readonly store: Store;
  readonly clock: Clock;
  readonly exposeDevCode: boolean;
  readonly log: (line: string) => void;
  readonly onError?: (err: unknown) => void;
}

export function createApp(opts: AppOptions) {
  const { store, clock } = opts;
  const router = new Router();
  const otp = { exposeDevCode: opts.exposeDevCode, log: opts.log };
  const callerOf = (ctx: Ctx): string => userIdFromToken(store, ctx.token);

  router.on('GET', '/health', () => ({ status: 200, body: { ok: true } }));

  router.on('POST', '/auth/otp/request', ({ body }) => ({
    status: 200,
    body: requestOtp(store, clock.now(), body.phone, otp),
  }));
  router.on('POST', '/auth/otp/verify', ({ body }) => ({
    status: 200,
    body: verifyOtp(store, clock.now(), body.phone, body.code),
  }));

  router.on('GET', '/wallet', (ctx) => ({
    status: 200,
    body: getWallet(store, clock.now(), callerOf(ctx)),
  }));
  router.on('POST', '/wallet/topups', (ctx) => ({
    status: 200,
    body: topUp(store, clock.now(), callerOf(ctx), ctx.body.amount),
  }));

  router.on('GET', '/listeners', (ctx) => {
    callerOf(ctx);
    return { status: 200, body: { listeners: [...store.listeners.values()] } };
  });

  router.on('POST', '/calls', (ctx) => {
    const callerId = callerOf(ctx);
    const listenerId = requireString(ctx.body.listener_id, 'listener_id');
    const { call, created } = startCall(store, clock.now(), callerId, listenerId);
    return { status: created ? 201 : 200, body: call };
  });
  router.on('GET', '/calls/:id', (ctx) => ({
    status: 200,
    body: getCall(store, clock.now(), callerOf(ctx), ctx.params.id),
  }));
  router.on('POST', '/calls/:id/heartbeat', (ctx) => ({
    status: 200,
    body: heartbeatCall(store, clock.now(), callerOf(ctx), ctx.params.id),
  }));
  router.on('POST', '/calls/:id/end', (ctx) => ({
    status: 200,
    body: endCall(store, clock.now(), callerOf(ctx), ctx.params.id),
  }));

  return createHandler(router, opts.onError ?? ((err) => console.error(err)));
}
