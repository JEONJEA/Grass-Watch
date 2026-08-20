import { describe, expect, it } from 'vitest';

import { toLocalDateKey } from './date';

describe('toLocalDateKey', () => {
  it('uses the local calendar date without UTC conversion', () => {
    expect(Intl.DateTimeFormat().resolvedOptions().timeZone).toBe('Asia/Seoul');
    const value = new Date(2026, 0, 2, 0, 30);

    expect(toLocalDateKey(value)).toBe('2026-01-02');
  });
});
