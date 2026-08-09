import http from 'k6/http';
import { check, fail, sleep } from 'k6';

const baseUrl = __ENV.K6_BASE_URL || 'http://localhost:8081';
const email = __ENV.K6_EMAIL;
const password = __ENV.K6_PASSWORD;
const profileName = __ENV.K6_PROFILE || 'load';

const profiles = {
    single: { vus: 1, iterations: 1 },
    smoke: { vus: 1, duration: '10s' },
    load: {
        stages: [
            { duration: '30s', target: 10 },
            { duration: '60s', target: 50 },
            { duration: '30s', target: 0 },
        ],
    },
    spike: {
        stages: [
            { duration: '15s', target: 10 },
            { duration: '15s', target: 100 },
            { duration: '30s', target: 100 },
            { duration: '15s', target: 0 },
        ],
    },
};

export const options = {
    ...(profiles[profileName] || profiles.load),
    thresholds: {
        http_req_failed: ['rate<0.01'],
        checks: ['rate>0.99'],
        'http_req_duration{endpoint:targets}': ['p(95)<500', 'p(99)<1000'],
    },
};

export function setup() {
    if (!email || !password) {
        fail('K6_EMAIL and K6_PASSWORD must be provided');
    }

    const response = http.post(
        `${baseUrl}/api/auth/login`,
        JSON.stringify({ email, password }),
        { headers: { 'Content-Type': 'application/json' } },
    );

    const loginOk = check(response, {
        'login status is 200': (r) => r.status === 200,
        'login token exists': (r) => Boolean(r.json('token')),
    });

    if (!loginOk) {
        fail(`Login failed with status ${response.status}`);
    }

    return { token: response.json('token') };
}

export default function (data) {
    const response = http.get(`${baseUrl}/api/targets`, {
        headers: {
            'Content-Type': 'application/json',
            Authorization: `Bearer ${data.token}`,
        },
        tags: { endpoint: 'targets' },
    });

    check(response, {
        'targets status is 200': (r) => r.status === 200,
        'targets response is an array': (r) => Array.isArray(r.json()),
    });

    sleep(0.1);
}
