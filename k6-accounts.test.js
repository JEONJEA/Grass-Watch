import test from 'node:test';
import assert from 'node:assert/strict';

import { parseAccounts, selectToken } from './k6-accounts.js';

test('parses multiple k6 accounts from JSON', () => {
    const accounts = parseAccounts(
        '[{"email":"load1@test.com","password":"pw1"},{"email":"load2@test.com","password":"pw2"}]',
        undefined,
        undefined,
    );

    assert.deepEqual(accounts, [
        { email: 'load1@test.com', password: 'pw1' },
        { email: 'load2@test.com', password: 'pw2' },
    ]);
});

test('keeps the single-account environment variables as a fallback', () => {
    const accounts = parseAccounts(undefined, 'single@test.com', 'pw');

    assert.deepEqual(accounts, [{ email: 'single@test.com', password: 'pw' }]);
});

test('assigns VUs to tokens in a stable round-robin order', () => {
    const tokens = ['token-a', 'token-b', 'token-c'];

    assert.equal(selectToken(tokens, 1), 'token-a');
    assert.equal(selectToken(tokens, 2), 'token-b');
    assert.equal(selectToken(tokens, 3), 'token-c');
    assert.equal(selectToken(tokens, 4), 'token-a');
});

test('rejects malformed or incomplete account configuration', () => {
    assert.throws(
        () => parseAccounts('{"email":"load@test.com"}', undefined, undefined),
        /K6_ACCOUNTS must be a JSON array of accounts/,
    );
});
