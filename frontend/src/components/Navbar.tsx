"use client";

import Link from 'next/link';
import { useRouter } from 'next/navigation';
import { Leaf, LogOut, User } from 'lucide-react';
import { AUTH_STATE_CHANGED_EVENT, isAuthenticated, clearToken } from '@/lib/api';
import { useEffect, useState } from 'react';
import { toast } from 'sonner';

export default function Navbar() {
    const router = useRouter();
    const [isAuth, setIsAuth] = useState(false);
    const [userEmail, setUserEmail] = useState('');

    useEffect(() => {
        const syncSession = () => {
            setIsAuth(isAuthenticated());
            setUserEmail(sessionStorage.getItem('userEmail') || '');
        };

        const hydrateSession = window.setTimeout(() => {
            syncSession();
        }, 0);

        window.addEventListener(AUTH_STATE_CHANGED_EVENT, syncSession);
        window.addEventListener('storage', syncSession);

        return () => {
            window.clearTimeout(hydrateSession);
            window.removeEventListener(AUTH_STATE_CHANGED_EVENT, syncSession);
            window.removeEventListener('storage', syncSession);
        };
    }, []);

    const handleLogout = () => {
        sessionStorage.removeItem('userEmail');
        sessionStorage.removeItem('loginType');
        clearToken();
        setIsAuth(false);
        toast.success('Logged out successfully');
        router.push('/login');
    };

    return (
        <nav className="bg-white border-b border-gray-200 sticky top-0 z-50">
            <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
                <div className="flex justify-between h-16 items-center">
                    <Link href="/" className="flex items-center space-x-3 group">
                        <div className="bg-green-50 p-2 rounded-xl">
                            <Leaf className="h-6 w-6 text-green-600" />
                        </div>
                        <span className="text-xl font-extrabold tracking-tighter text-gray-900">
                            Grass<span className="text-green-600">Watch</span>
                        </span>
                    </Link>

                    <div className="flex items-center space-x-4">
                        {isAuth ? (
                            <>
                                <div className="hidden md:flex items-center space-x-2 bg-gray-50 px-3 py-1.5 rounded-lg border border-gray-200">
                                    <User className="h-4 w-4 text-gray-400" />
                                    <span className="text-xs font-semibold text-gray-500">{userEmail || 'Active'}</span>
                                </div>

                                <button
                                    onClick={handleLogout}
                                    className="flex items-center space-x-2 text-gray-400 hover:text-red-500 transition-colors text-sm font-semibold group"
                                >
                                    <div className="p-2 rounded-lg group-hover:bg-red-50 transition-colors">
                                        <LogOut className="h-4 w-4" />
                                    </div>
                                    <span className="hidden sm:inline">Logout</span>
                                </button>
                            </>
                        ) : (
                            <Link
                                href="/login"
                                className="px-5 py-2 text-white font-bold text-sm rounded-full hover:opacity-90 transition-all"
                                style={{ background: 'linear-gradient(135deg, #006a2d 0%, #059669 100%)' }}
                            >
                                Login
                            </Link>
                        )}
                    </div>
                </div>
            </div>
        </nav>
    );
}
