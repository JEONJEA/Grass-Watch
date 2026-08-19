"use client";

import { useState } from 'react';
import { useRouter } from 'next/navigation';
import Link from 'next/link';
import { Leaf, Mail, Lock, Loader2 } from 'lucide-react';
import api, { getApiErrorMessage, setToken } from '@/lib/api';
import { toast } from 'sonner';

export default function LoginPage() {
    const router = useRouter();
    const [email, setEmail] = useState('');
    const [password, setPassword] = useState('');
    const [loading, setLoading] = useState(false);
    const [error, setError] = useState('');

    const handleLogin = async (e: React.FormEvent) => {
        e.preventDefault();
        setLoading(true);
        setError('');

        try {
            const res = await api.post('/auth/login', { email, password });
            setToken(res.data.token);
            sessionStorage.setItem('userEmail', email);
            toast.success('Welcome back!');
            router.push('/');
        } catch (err: unknown) {
            setError(getApiErrorMessage(err, 'Login failed. Please check your credentials.'));
        } finally {
            setLoading(false);
        }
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
                        <div className="bg-red-50 border border-red-200 text-red-600 text-sm p-3 rounded-lg mb-5">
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
                                <Loader2 className="h-5 w-5 animate-spin" />
                            ) : (
                                <>Initialize Session</>
                            )}
                        </button>
                    </form>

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
