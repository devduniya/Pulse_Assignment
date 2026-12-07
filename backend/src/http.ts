import type { IncomingMessage, ServerResponse } from 'node:http';
import { AppError } from './errors.ts';

export interface Ctx {
  readonly params: Record<string, string>;
  readonly body: Record<string, unknown>;
  readonly token: string | null;
}

export interface Reply {
  readonly status: number;
  readonly body: unknown;
}

export type Handler = (ctx: Ctx) => Reply;

interface Route {
  readonly method: string;
  readonly pattern: readonly string[];
  readonly handler: Handler;
}

const MAX_BODY_BYTES = 16 * 1024;

function segments(path: string): string[] {
  return path.split('/').filter((part) => part.length > 0);
}

function matchSegments(pattern: readonly string[], actual: readonly string[]): Record<string, string> | null {
  if (pattern.length !== actual.length) return null;
  const params: Record<string, string> = {};
  for (let i = 0; i < pattern.length; i++) {
    const want = pattern[i];
    const got = actual[i];
    if (want.startsWith(':')) {
      params[want.slice(1)] = got;
    } else if (want !== got) {
      return null;
    }
  }
  return params;
}

export class Router {
  private readonly routes: Route[] = [];

  on(method: string, path: string, handler: Handler): void {
    this.routes.push({ method, pattern: segments(path), handler });
  }

  resolve(method: string, pathname: string): { handler: Handler; params: Record<string, string> } {
    const actual = segments(pathname);
    let pathFound = false;
    for (const route of this.routes) {
      const params = matchSegments(route.pattern, actual);
      if (params === null) continue;
      if (route.method === method) return { handler: route.handler, params };
      pathFound = true;
    }
    if (pathFound) throw new AppError(405, 'method_not_allowed', `${method} is not allowed on this path.`);
    throw new AppError(404, 'not_found', 'No such endpoint.');
  }
}

function readBody(req: IncomingMessage): Promise<string> {
  return new Promise((resolve, reject) => {
    const chunks: Buffer[] = [];
    let size = 0;
    req.on('data', (chunk: Buffer) => {
      size += chunk.length;
      if (size > MAX_BODY_BYTES) {
        reject(new AppError(413, 'payload_too_large', 'Request body is too large.'));
        return;
      }
      chunks.push(chunk);
    });
    req.on('end', () => resolve(Buffer.concat(chunks).toString('utf8')));
    req.on('error', reject);
  });
}

function parseBody(text: string): Record<string, unknown> {
  if (text.trim() === '') return {};
  let parsed: unknown;
  try {
    parsed = JSON.parse(text);
  } catch {
    throw new AppError(400, 'invalid_json', 'Body must be valid JSON.');
  }
  if (typeof parsed !== 'object' || parsed === null || Array.isArray(parsed)) {
    throw new AppError(400, 'invalid_body', 'Body must be a JSON object.');
  }
  return parsed as Record<string, unknown>;
}

export function requireString(value: unknown, field: string): string {
  if (typeof value !== 'string' || value.length === 0) {
    throw new AppError(400, 'invalid_field', `${field} is required.`);
  }
  return value;
}

function bearerToken(header: string | undefined): string | null {
  const match = /^Bearer\s+(\S+)$/.exec(header ?? '');
  return match ? match[1] : null;
}

function send(res: ServerResponse, status: number, body: unknown): void {
  const payload = JSON.stringify(body);
  res.writeHead(status, {
    'content-type': 'application/json; charset=utf-8',
    'content-length': Buffer.byteLength(payload),
    'cache-control': 'no-store',
  });
  res.end(payload);
}

export function createHandler(router: Router, onError: (err: unknown) => void) {
  return async (req: IncomingMessage, res: ServerResponse): Promise<void> => {
    try {
      const method = req.method ?? 'GET';
      const url = new URL(req.url ?? '/', 'http://localhost');
      const { handler, params } = router.resolve(method, url.pathname);
      const body = method === 'GET' ? {} : parseBody(await readBody(req));
      const reply = handler({ params, body, token: bearerToken(req.headers.authorization) });
      send(res, reply.status, reply.body);
    } catch (err) {
      if (err instanceof AppError) {
        send(res, err.status, { error: { code: err.code, message: err.message } });
      } else {
        onError(err);
        send(res, 500, { error: { code: 'internal', message: 'Something went wrong.' } });
      }
    }
  };
}
