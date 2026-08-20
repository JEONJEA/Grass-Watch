"use client";

import { useEffect, useState } from 'react';
import { useRouter } from 'next/navigation';
import Link from 'next/link';
import { Github, Leaf, Mail, Lock, Loader2 } from 'lucide-react';
import api, { getApiErrorMessage, getOAuthLoginUrl, notifyAuthStateChanged, OAuthProvider, setToken } from '@/lib/api';
import { toast } from 'sonner';

type OAuthProviderStatus = 'loading' | 'ready' | 'error';

const OAUTH_PROVIDER_TIMEOUT_MS = 8_000;

export default function LoginPage() {
    const router = useRouter();
    const [email, setEmail] = useState('');
    const [password, setPassword] = useState('');
    const [loading, setLoading] = useState(false);
    const [oauthLoading, setOauthLoading] = useState<string | null>(null);
    const [enabledOAuthProviders, setEnabledOAuthProviders] = useState<OAuthProvider[]>([]);
    const [oauthProviderStatus, setOauthProviderStatus] = useState<OAuthProviderStatus>('loading');
    const [error, setError] = useState('');

    useEffect(() => {
        const url = new URL(window.location.href);
        let oauthErrorTimer: number | undefined;
        if (url.searchParams.get('oauth2Error') === 'true') {
            oauthErrorTimer = window.setTimeout(() => {
                setError('Social login failed. Please try again.');
            }, 0);
            url.searchParams.delete('oauth2Error');
            window.history.replaceState(window.history.state, '', url);
        }

        api.get('/auth/oauth2/providers', { timeout: OAUTH_PROVIDER_TIMEOUT_MS })
            .then((res) => {
                const providers = Array.isArray(res.data.providers) ? res.data.providers : [];
                setEnabledOAuthProviders(providers);
                setOauthProviderStatus('ready');
            })
            .catch(() => setOauthProviderStatus('error'));

        return () => {
            if (oauthErrorTimer !== undefined) {
                window.clearTimeout(oauthErrorTimer);
            }
        };
    }, []);

    const handleLogin = async (e: React.FormEvent) => {
        e.preventDefault();
        setLoading(true);
        setError('');

        try {
            const res = await api.post('/auth/login', { email, password });
            setToken(res.data.token);
            sessionStorage.setItem('userEmail', res.data.email || email);
            sessionStorage.setItem('loginType', res.data.loginType || 'LOCAL');
            notifyAuthStateChanged();
            toast.success('Welcome back!');
            router.push('/');
        } catch (err: unknown) {
            setError(getApiErrorMessage(err, 'Login failed. Please check your credentials.'));
        } finally {
            setLoading(false);
        }
    };

    const handleOAuthLogin = (provider: OAuthProvider) => {
        if (oauthProviderStatus === 'loading') {
            setError('Social login settings are still loading. Please try again in a moment.');
            return;
        }
        if (oauthProviderStatus === 'error') {
            setError('The server could not verify social login settings. Please try again later.');
            return;
        }
        if (!enabledOAuthProviders.includes(provider)) {
            setError(`${provider} social login is not configured on the server.`);
            return;
        }

        setError('');
        setOauthLoading(provider);
        window.location.assign(getOAuthLoginUrl(provider));
    };

    return (
        <div className="flex flex-col items-center justify-center min-h-[70vh]">
            <div className="w-full max-w-md">
                {/* Brand */}
                <div className="flex flex-col items-center mb-8">
                    <div className="w-14 h-14 rounded-xl flex items-center justify-center mb-4 bg-green-100">
                        <Leaf className="h-7 w-7 text-green-700" />
                    </div>
                    <h1 className="text-2xl font-extrabold text-gray-900 tracking-tight">Grass Watch</h1>
                </div>

                {/* Card */}
                <div className="card p-8">
                    {/* Tab Switcher */}
                    <div className="flex p-1 bg-gray-100 rounded-lg mb-7">
                        <div className="flex-1 py-2 text-sm font-bold rounded-md bg-white text-green-700 text-center shadow-sm">
                            Sign In
                        </div>
                        <Link href="/signup" className="flex-1 py-2 text-sm font-medium rounded-md text-gray-500 hover:text-gray-700 transition-colors text-center">
                            Sign Up
                        </Link>
                    </div>

                    {error && (
                        <div role="alert" aria-live="assertive" className="bg-red-50 border border-red-200 text-red-600 text-sm p-3 rounded-lg mb-5">
                            {error}
                        </div>
                    )}

                    <form onSubmit={handleLogin} className="space-y-5">
                        <div className="space-y-1.5">
                            <label className="block text-xs font-bold uppercase tracking-wider text-gray-500 ml-1" htmlFor="login-email">
                                Email Address
                            </label>
                            <div className="relative">
                                <Mail className="absolute left-4 top-1/2 -translate-y-1/2 h-4 w-4 text-gray-400" />
                                <input
                                    id="login-email"
                                    type="email"
                                    required
                                    maxLength={254}
                                    value={email}
                                    onChange={(e) => setEmail(e.target.value)}
                                    className="w-full pl-11 pr-4 py-3 bg-gray-50 border-none rounded-xl focus:ring-2 focus:ring-green-200 text-gray-900 placeholder:text-gray-400 font-medium"
                                    placeholder="name@example.com"
                                />
                            </div>
                        </div>

                        <div className="space-y-1.5">
                            <label className="block text-xs font-bold uppercase tracking-wider text-gray-500 ml-1" htmlFor="login-password">
                                Password
                            </label>
                            <div className="relative">
                                <Lock className="absolute left-4 top-1/2 -translate-y-1/2 h-4 w-4 text-gray-400" />
                                <input
                                    id="login-password"
                                    type="password"
                                    required
                                    maxLength={128}
                                    value={password}
                                    onChange={(e) => setPassword(e.target.value)}
                                    className="w-full pl-11 pr-4 py-3 bg-gray-50 border-none rounded-xl focus:ring-2 focus:ring-green-200 text-gray-900 placeholder:text-gray-400 font-medium"
                                    placeholder="••••••••"
                                />
                            </div>
                        </div>

                        <button
                            type="submit"
                            disabled={loading}
                            className="w-full text-white py-3.5 rounded-full font-bold text-base tracking-tight hover:opacity-90 active:scale-[0.98] transition-all flex items-center justify-center gap-2 mt-2"
                            style={{ background: 'linear-gradient(135deg, #006a2d 0%, #059669 100%)' }}
                        >
                            {loading ? (
                                <Loader2 aria-hidden="true" className="h-5 w-5 animate-spin" />
                            ) : (
                                <>Initialize Session</>
                            )}
                        </button>
                    </form>

                    <div className="relative my-6">
                        <div className="absolute inset-0 flex items-center">
                            <div className="w-full border-t border-gray-200" />
                        </div>
                        <div className="relative flex justify-center text-xs">
                            <span className="bg-white px-3 text-gray-400 font-medium">OR CONTINUE WITH</span>
                        </div>
                    </div>

                    <div className="space-y-2.5">
                        <button
                            type="button"
                            disabled={oauthLoading !== null}
                            onClick={() => handleOAuthLogin('github')}
                            className="w-full py-3 rounded-full border border-gray-200 text-gray-800 font-bold text-sm hover:bg-gray-50 transition-colors flex items-center justify-center gap-2 disabled:opacity-60"
                        >
                            {oauthLoading === 'github' ? <Loader2 aria-hidden="true" className="h-4 w-4 animate-spin" /> : <Github aria-hidden="true" className="h-4 w-4" />}
                            Continue with GitHub
                        </button>
                        <button
                            type="button"
                            disabled={oauthLoading !== null}
                            onClick={() => handleOAuthLogin('google')}
                            className="w-full py-3 rounded-full border border-gray-200 text-gray-800 font-bold text-sm hover:bg-gray-50 transition-colors flex items-center justify-center gap-2 disabled:opacity-60"
                        >
                            {oauthLoading === 'google' ? <Loader2 aria-hidden="true" className="h-4 w-4 animate-spin" /> : <span aria-hidden="true" className="text-blue-600 font-extrabold">G</span>}
                            Continue with Google
                        </button>
                        <button
                            type="button"
                            disabled={oauthLoading !== null}
                            onClick={() => handleOAuthLogin('kakao')}
                            className="w-full py-3 rounded-full bg-[#FEE500] text-[#191919] font-bold text-sm hover:brightness-95 transition-all flex items-center justify-center gap-2 disabled:opacity-60"
                        >
                            {oauthLoading === 'kakao' ? <Loader2 aria-hidden="true" className="h-4 w-4 animate-spin" /> : <span aria-hidden="true" className="text-xs font-black">K</span>}
                            Continue with Kakao
                        </button>
                    </div>

                    <p className="text-center mt-6 text-sm text-gray-400 font-medium">
                        Don&apos;t have an account?{' '}
                        <Link href="/signup" className="text-green-700 hover:underline font-bold">
                            Create one
                        </Link>
                    </p>
                </div>
            </div>
        </div>
    );
}
