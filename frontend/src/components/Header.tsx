"use client";

import Link from 'next/link';
import { useRouter } from 'next/navigation';
import { LogOut, Leaf, User } from 'lucide-react';
import { clearToken, isAuthenticated } from '@/lib/api';
import { toast } from 'sonner';
import { useEffect, useState } from 'react';

export default function Header() {
    const router = useRouter();
    const [isAuth, setIsAuth] = useState(false);
    const [userEmail, setUserEmail] = useState('');

    useEffect(() => {
        setIsAuth(isAuthenticated());
        // Simple way to get user email from session/token if stored, 
        // or we could fetch from /api/auth/me but for now just check auth
        if (typeof window !== 'undefined') {
            const email = sessionStorage.getItem('userEmail');
            if (email) setUserEmail(email);
        }
    }, []);

    const handleLogout = () => {
        clearToken();
        sessionStorage.removeItem('userEmail');
        sessionStorage.removeItem('loginType');
        setIsAuth(false);
        toast.success('Logged out successfully');
        router.push('/login');
    };

    if (!isAuth) return null;

    return (
        <header className="fixed top-0 left-0 right-0 z-50 bg-slate-950/80 backdrop-blur-xl border-b border-white/5">
            <div className="max-w-7xl mx-auto px-6 h-20 flex items-center justify-between">
                <Link href="/" className="flex items-center space-x-3 group">
                    <div className="bg-emerald-500/10 p-2 rounded-xl group-hover:bg-emerald-500/20 transition-all">
                        <Leaf className="h-6 w-6 text-emerald-400" />
                    </div>
                    <span className="text-xl font-black text-white tracking-tighter">
                        GRASS <span className="text-emerald-400">WATCH</span>
                    </span>
                </Link>

                <div className="flex items-center space-x-6">
                    <div className="hidden md:flex items-center space-x-3 bg-slate-900/50 px-4 py-2 rounded-2xl border border-white/5">
                        <User className="h-4 w-4 text-slate-500" />
                        <span className="text-xs font-bold text-slate-300">{userEmail || 'Active User'}</span>
                    </div>

                    <button
                        onClick={handleLogout}
                        className="flex items-center space-x-2 text-slate-500 hover:text-red-400 transition-colors font-black text-xs tracking-widest uppercase"
                    >
                        <LogOut className="h-4 w-4" />
                        <span className="hidden sm:inline">Logout</span>
                    </button>
                </div>
            </div>
        </header>
    );
}
