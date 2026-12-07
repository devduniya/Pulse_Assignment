import { createServer } from 'node:http';
import { systemClock } from './clock.ts';
import { createApp } from './app.ts';
import { sweepActiveCalls } from './billing.ts';
import { seed } from './seed.ts';
import { Store } from './store.ts';

const port = Number(process.env.PORT ?? 3000);

const host = process.env.HOST ?? '127.0.0.1';

const exposeDevCode = (process.env.EXPOSE_DEV_OTP ?? (process.env.NODE_ENV === 'production' ? '0' : '1')) === '1';

const store = new Store();
seed(store, systemClock.now());

const handler = createApp({
  store,
  clock: systemClock,
  exposeDevCode,
  log: (line) => console.log(line),
});

const server = createServer((req, res) => {
  void handler(req, res);
});

const sweeper = setInterval(() => sweepActiveCalls(store, systemClock.now()), 5_000);
sweeper.unref();

server.listen(port, host, () => {
  console.log(`Pulse backend listening on http://${host}:${port} (dev OTP ${exposeDevCode ? 'on' : 'off'})`);
});
