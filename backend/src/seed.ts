import type { Store } from './store.ts';

export const SEED_CALLER_PHONE = '+910000000001';
export const SEED_LISTENER_ID = 'asha';
export const SEED_LISTENER_NAME = 'Asha';

export function seed(store: Store, at: number): void {
  store.addListener({ id: SEED_LISTENER_ID, name: SEED_LISTENER_NAME });
  store.findOrCreateUser(SEED_CALLER_PHONE, at);
}
