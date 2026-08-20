"use client";

import Link from 'next/link';
import { useEffect, useRef, useState } from 'react';
import { useRouter } from 'next/navigation';
import { Leaf, Loader2 } from 'lucide-react';
import api, { notifyAuthStateChanged, setToken } from '@/lib/api';

const OAUTH_EXCHANGE_TIMEOUT_MS = 10_000;

export default function OAuth2CallbackPage() {
    const router = useRouter();
    const started = useRef(false);
    const [error, setError] = useState('');

    useEffect(() => {
        const code = new URLSearchParams(window.location.search).get('code');
        if (!code) {
            const errorTimer = window.setTimeout(() => {
                setError('The social login code is missing or invalid.');
            }, 0);
            return () => window.clearTimeout(errorTimer);
        }

        if (started.current) return;
        started.current = true;

        api.post('/auth/oauth2/exchange', { code }, {
            withCredentials: true,
            timeout: OAUTH_EXCHANGE_TIMEOUT_MS,
        })
            .then((response) => {
                const token = response.data?.token;
                if (typeof token !== 'string' || token.trim() === '') {
                    throw new Error('The authentication response did not include a valid token.');
                }
                setToken(token);
                if (response.data.email) {
                    sessionStorage.setItem('userEmail', response.data.email);
                } else {
                    sessionStorage.removeItem('userEmail');
                }
                if (response.data.loginType) {
                    sessionStorage.setItem('loginType', response.data.loginType);
                } else {
                    sessionStorage.removeItem('loginType');
                }
                notifyAuthStateChanged();
                router.replace('/');
            })
            .catch(() => {
                setError('Social login could not be completed. Please try again.');
            });
    }, [router]);

    return (
        <div className="flex flex-col items-center justify-center min-h-[70vh]">
            <div role="status" aria-live="polite" className="card w-full max-w-md p-8 text-center">
                <div className="w-14 h-14 rounded-xl flex items-center justify-center mx-auto mb-4 bg-green-100">
                    <Leaf className="h-7 w-7 text-green-700" />
                </div>
                {error ? (
                    <>
                        <h1 className="text-xl font-extrabold text-gray-900">Login failed</h1>
                        <p className="text-sm text-red-600 mt-3">{error}</p>
                        <Link href="/login" className="inline-block mt-6 text-green-700 font-bold hover:underline">
                            Return to login
                        </Link>
                    </>
                ) : (
                    <>
                        <Loader2 aria-hidden="true" className="h-6 w-6 animate-spin text-green-700 mx-auto" />
                        <h1 className="text-xl font-extrabold text-gray-900 mt-4">Signing you in...</h1>
                        <p className="text-sm text-gray-500 mt-2">Completing your social login.</p>
                    </>
                )}
            </div>
        </div>
    );
}
