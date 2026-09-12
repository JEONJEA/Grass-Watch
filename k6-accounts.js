export function parseAccounts(rawAccounts, fallbackEmail, fallbackPassword) {
    if (typeof rawAccounts === 'string' && rawAccounts.trim() !== '') {
        let parsed;
        try {
            parsed = JSON.parse(rawAccounts);
        } catch {
            throw new Error('K6_ACCOUNTS must be a JSON array of accounts');
        }

        if (!Array.isArray(parsed) || parsed.length === 0) {
            throw new Error('K6_ACCOUNTS must be a JSON array of accounts');
        }

        return parsed.map((account, index) => {
            if (!account || typeof account.email !== 'string' || account.email.trim() === ''
                    || typeof account.password !== 'string' || account.password === '') {
                throw new Error(`K6_ACCOUNTS account ${index + 1} must include email and password`);
            }
            return {
                email: account.email.trim(),
                password: account.password,
            };
        });
    }

    if (typeof fallbackEmail !== 'string' || fallbackEmail.trim() === ''
            || typeof fallbackPassword !== 'string' || fallbackPassword === '') {
        throw new Error('K6_EMAIL and K6_PASSWORD must be provided');
    }

    return [{ email: fallbackEmail.trim(), password: fallbackPassword }];
}

export function selectToken(tokens, virtualUserNumber) {
    if (!Array.isArray(tokens) || tokens.length === 0) {
        throw new Error('At least one k6 account token is required');
    }
    if (!Number.isInteger(virtualUserNumber) || virtualUserNumber < 1) {
        throw new Error('The k6 virtual user number must be a positive integer');
    }

    return tokens[(virtualUserNumber - 1) % tokens.length];
}
