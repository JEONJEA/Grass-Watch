"use client";

import Link from 'next/link';
import { useRouter } from 'next/navigation';
import { Leaf, LogOut, User } from 'lucide-react';
import { isAuthenticated, clearToken } from '@/lib/api';
import { useEffect, useState } from 'react';
import { toast } from 'sonner';

export default function Navbar() {
    const router = useRouter();
    const [isAuth, setIsAuth] = useState(false);
    const [userEmail, setUserEmail] = useState('');

    useEffect(() => {
        setIsAuth(isAuthenticated());
        if (typeof window !== 'undefined') {
            const email = sessionStorage.getItem('userEmail');
            if (email) setUserEmail(email);
        }
    }, []);

    const handleLogout = () => {
        clearToken();
        sessionStorage.removeItem('userEmail');
        setIsAuth(false);
        toast.success('Logged out successfully');
        router.push('/login');
    };

    return (
        <nav className="bg-slate-950/80 backdrop-blur-2xl border-b border-white/5 sticky top-0 z-50">
            <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
                <div className="flex justify-between h-20 items-center">
                    <Link href="/" className="flex items-center space-x-3 group relative">
                        <div className="absolute -inset-2 bg-emerald-500/20 rounded-xl blur-lg opacity-0 group-hover:opacity-100 transition-opacity"></div>
                        <div className="relative bg-emerald-500/10 p-2.5 rounded-xl group-hover:bg-emerald-500/20 transition-all border border-emerald-500/10 group-hover:border-emerald-500/30">
                            <Leaf className="h-6 w-6 text-emerald-400 group-hover:rotate-12 transition-transform" />
                        </div>
                        <span className="relative text-2xl font-black tracking-tighter text-white">
                            GRASS<span className="text-emerald-500">WATCH</span>
                        </span>
                    </Link>

                    <div className="flex items-center space-x-4 md:space-x-8">
                        {isAuth ? (
                            <>
                                <div className="hidden md:flex items-center space-x-3 bg-white/5 px-4 py-2 rounded-2xl border border-white/5 group hover:border-white/10 transition-colors">
                                    <div className="bg-slate-800 p-1.5 rounded-lg group-hover:bg-slate-700 transition-colors">
                                        <User className="h-3.5 w-3.5 text-slate-400" />
                                    </div>
                                    <span className="text-xs font-bold text-slate-400 group-hover:text-slate-200 transition-colors">{userEmail || 'Active'}</span>
                                </div>

                                <button
                                    onClick={handleLogout}
                                    className="flex items-center space-x-2 text-slate-500 hover:text-red-400 transition-all font-black text-[10px] tracking-widest uppercase group"
                                >
                                    <div className="bg-white/5 p-2 rounded-xl group-hover:bg-red-400/10 transition-colors">
                                        <LogOut className="h-4 w-4" />
                                    </div>
                                    <span className="hidden sm:inline">Logout</span>
                                </button>
                            </>
                        ) : (
                            <Link href="/login" className="px-6 py-2.5 bg-emerald-500 text-slate-950 font-black text-xs tracking-widest uppercase rounded-xl hover:bg-emerald-400 hover:scale-105 active:scale-95 transition-all shadow-lg shadow-emerald-500/20">
                                Get Started
                            </Link>
                        )}
                    </div>
                </div>
            </div>
        </nav>
    );
}
