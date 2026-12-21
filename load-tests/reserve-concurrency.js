import http from 'k6/http';
import { check, fail } from 'k6';
import { Counter } from 'k6/metrics';

const BASE_URL = __ENV.BASE_URL || 'http://localhost:8080';
const TICKETS = Number(__ENV.TICKETS || 100);
const USERS = Number(__ENV.USERS || 500);
const REGISTER_BATCH = 25;
const JSON_HEADERS = { 'Content-Type': 'application/json' };

const reserved = new Counter('reservations_created');
const rejected = new Counter('reservations_rejected');
const serverErrors = new Counter('server_errors');

http.setResponseCallback(http.expectedStatuses(200, 201, 409));

export const options = {
  setupTimeout: '300s',
  scenarios: {
    race: {
      executor: 'per-vu-iterations',
      vus: USERS,
      iterations: 1,
      maxDuration: '60s',
    },
  },
  thresholds: {
    reservations_created: [`count==${TICKETS}`],
    reservations_rejected: [`count==${USERS - TICKETS}`],
    server_errors: ['count==0'],
    http_req_failed: ['rate==0'],
    checks: ['rate==1'],
  },
  summaryTrendStats: ['avg', 'min', 'med', 'p(90)', 'p(95)', 'p(99)', 'max'],
};

function post(path, body, token) {
  const headers = token ? { ...JSON_HEADERS, Authorization: `Bearer ${token}` } : JSON_HEADERS;
  return http.post(`${BASE_URL}${path}`, JSON.stringify(body), { headers });
}

function register(name, email, role) {
  const res = post('/api/auth/register', { name, email, password: 'load-test-pass', role });
  if (res.status !== 201) fail(`register ${email} failed: ${res.status} ${res.body}`);
  return res.json('token');
}

export function setup() {
  const runId = Date.now();

  const organizerToken = register('Load Organizer', `load-org-${runId}@example.test`, 'ORGANIZER');
  const created = post('/api/events', {
    title: `Load test ${runId}`,
    description: 'Concurrency load test',
    category: 'OTHER',
    location: 'Test City',
    startsAt: new Date(Date.now() + 7 * 24 * 3600 * 1000).toISOString(),
    priceCents: 1000,
    capacity: TICKETS,
  }, organizerToken);
  if (created.status !== 201) fail(`create event failed: ${created.status} ${created.body}`);
  const eventId = created.json('id');
  const published = post(`/api/events/${eventId}/publish`, {}, organizerToken);
  if (published.status !== 200) fail(`publish failed: ${published.status} ${published.body}`);

  const tokens = [];
  for (let start = 0; start < USERS; start += REGISTER_BATCH) {
    const requests = [];
    for (let i = start; i < Math.min(start + REGISTER_BATCH, USERS); i++) {
      requests.push(['POST', `${BASE_URL}/api/auth/register`, JSON.stringify({
        name: `Load Attendee ${i}`,
        email: `load-${runId}-${i}@example.test`,
        password: 'load-test-pass',
        role: 'ATTENDEE',
      }), { headers: JSON_HEADERS }]);
    }
    for (const res of http.batch(requests)) {
      if (res.status !== 201) fail(`register attendee failed: ${res.status} ${res.body}`);
      tokens.push(res.json('token'));
    }
  }
  return { runId, eventId, tokens };
}

export default function (data) {
  const res = http.post(
    `${BASE_URL}/api/events/${data.eventId}/reservations`,
    JSON.stringify({ quantity: 1 }),
    {
      headers: {
        ...JSON_HEADERS,
        Authorization: `Bearer ${data.tokens[__VU - 1]}`,
        'Idempotency-Key': `load-${data.runId}-${__VU}`,
      },
    },
  );
  if (res.status === 201) reserved.add(1);
  else if (res.status === 409) rejected.add(1);
  if (res.status >= 500) serverErrors.add(1);
  check(res, { 'status is 201 or 409': (r) => r.status === 201 || r.status === 409 });
}

export function teardown(data) {
  const res = http.get(`${BASE_URL}/api/events/${data.eventId}`);
  check(res, {
    'event loads': (r) => r.status === 200,
    'no tickets left': (r) => r.json('availableTickets') === 0,
  });
}
