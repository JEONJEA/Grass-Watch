import http from 'k6/http';
import { check, fail, sleep } from 'k6';
import { parseAccounts, selectToken } from './k6-accounts.js';

const baseUrl = __ENV.K6_BASE_URL || 'http://localhost:8081';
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
    spike200: {
        stages: [
            { duration: '15s', target: 20 },
            { duration: '15s', target: 200 },
            { duration: '60s', target: 200 },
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
    const accounts = parseAccounts(__ENV.K6_ACCOUNTS, __ENV.K6_EMAIL, __ENV.K6_PASSWORD);
    const tokens = accounts.map((account, index) => {
        const response = http.post(
            `${baseUrl}/api/auth/login`,
            JSON.stringify({ email: account.email, password: account.password }),
            { headers: { 'Content-Type': 'application/json' } },
        );

        const loginOk = check(response, {
            [`login ${index + 1} status is 200`]: (r) => r.status === 200,
            [`login ${index + 1} token exists`]: (r) => Boolean(r.json('token')),
        });

        if (!loginOk) {
            fail(`Login failed for account ${index + 1} with status ${response.status}`);
        }

        return response.json('token');
    });

    return { tokens };
}

export default function (data) {
    const response = http.get(`${baseUrl}/api/targets`, {
        headers: {
            'Content-Type': 'application/json',
            Authorization: `Bearer ${selectToken(data.tokens, __VU)}`,
        },
        tags: { endpoint: 'targets' },
    });

    check(response, {
        'targets status is 200': (r) => r.status === 200,
        'targets response is an array': (r) => Array.isArray(r.json()),
    });

    sleep(0.1);
}
