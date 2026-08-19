"use client";

import Link from 'next/link';
import { useEffect, useRef, useState } from 'react';
import { useRouter } from 'next/navigation';
import { Leaf, Loader2 } from 'lucide-react';
import api, { setToken } from '@/lib/api';

export default function OAuth2CallbackPage() {
    const router = useRouter();
    const started = useRef(false);
    const [error, setError] = useState('');

    useEffect(() => {
        if (started.current) return;
        started.current = true;

        const code = new URLSearchParams(window.location.search).get('code');
        if (!code) {
            setError('The social login code is missing or invalid.');
            return;
        }

        api.post('/auth/oauth2/exchange', { code }, { withCredentials: true })
            .then((response) => {
                setToken(response.data.token);
                if (response.data.email) {
                    sessionStorage.setItem('userEmail', response.data.email);
                } else {
                    sessionStorage.removeItem('userEmail');
                }
                if (response.data.loginType) {
                    sessionStorage.setItem('loginType', response.data.loginType);
                }
                router.replace('/');
            })
            .catch(() => {
                setError('Social login could not be completed. Please try again.');
            });
    }, [router]);

    return (
        <div className="flex flex-col items-center justify-center min-h-[70vh]">
            <div className="card w-full max-w-md p-8 text-center">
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
                        <Loader2 className="h-6 w-6 animate-spin text-green-700 mx-auto" />
                        <h1 className="text-xl font-extrabold text-gray-900 mt-4">Signing you in...</h1>
                        <p className="text-sm text-gray-500 mt-2">Completing your social login.</p>
                    </>
                )}
            </div>
        </div>
    );
}
