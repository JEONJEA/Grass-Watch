"use client";

import { useEffect, useState } from 'react';
import { useParams, useRouter } from 'next/navigation';
import {
    Github,
    Code2,
    ArrowLeft,
    Loader2,
    Trophy,
    Flame,
    Activity,
    CheckCircle2,
    BarChart3,
    Star,
    Award,
    Hash,
    Zap,
    Target
} from 'lucide-react';
import Link from 'next/link';
import { motion } from 'framer-motion';
import api from '@/lib/api';
import { Skeleton } from '@/components/Skeleton';
import { toast } from 'sonner';
import GrassCalendar from '@/components/GrassCalendar';
import SolvedBadge from '@/components/SolvedBadge';

interface SolvedAcInfo {
    handle: string;
    bio: string;
    solvedCount: number;
    voteCount: number;
    tier: number;
    rating: number;
    class: number;
    streak: number;
    maxStreak: number;
    rank: number;
}

interface TargetDetail {
    id: number;
    name: string;
    githubId: string;
    solvedId: string;
    solvedAcInfo: SolvedAcInfo;
}

export default function UserDetailPage() {
    const { id } = useParams();
    const [target, setTarget] = useState<TargetDetail | null>(null);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState('');

    useEffect(() => {
        if (id) fetchDetail();
    }, [id]);

    const fetchDetail = async () => {
        try {
            setLoading(true);
            const res = await api.get(`/targets/${id}/detail`);
            console.log('User Detail Response:', res.data);
            setTarget(res.data);
            setError('');
        } catch (err: any) {
            console.error('Error fetching detail:', err);
            setError(err.response?.data?.message || 'Failed to load user details.');
            toast.error('Failed to load user details');
        } finally {
            setLoading(false);
        }
    };

    const getTierName = (tier: number) => {
        const tiers = [
            'Unrated', 'Bronze V', 'Bronze IV', 'Bronze III', 'Bronze II', 'Bronze I',
            'Silver V', 'Silver IV', 'Silver III', 'Silver II', 'Silver I',
            'Gold V', 'Gold IV', 'Gold III', 'Gold II', 'Gold I',
            'Platinum V', 'Platinum IV', 'Platinum III', 'Platinum II', 'Platinum I',
            'Diamond V', 'Diamond IV', 'Diamond III', 'Diamond II', 'Diamond I',
            'Ruby V', 'Ruby IV', 'Ruby III', 'Ruby II', 'Ruby I', 'Master'
        ];
        return tiers[tier] || 'Unknown';
    };

    if (loading) {
        return (
            <div className="space-y-12 py-8 max-w-5xl mx-auto">
                <div className="flex justify-between items-center">
                    <Skeleton className="h-4 w-32" />
                    <Skeleton className="h-8 w-24 rounded-2xl" />
                </div>
                <div className="flex flex-col lg:flex-row gap-10">
                    <div className="flex items-center space-x-8 flex-1">
                        <Skeleton className="h-24 w-24 rounded-[2rem]" />
                        <div className="space-y-4 flex-1">
                            <Skeleton className="h-12 w-1/2" />
                            <div className="flex space-x-3">
                                <Skeleton className="h-8 w-32 rounded-xl" />
                                <Skeleton className="h-8 w-32 rounded-xl" />
                            </div>
                        </div>
                    </div>
                    <Skeleton className="h-24 w-64 rounded-3xl" />
                </div>
                <Skeleton className="h-[200px] w-full rounded-3xl" />
                <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-6">
                    {[1, 2, 3, 4].map(i => <Skeleton key={i} className="h-32 w-full rounded-3xl" />)}
                </div>
            </div>
        );
    }

    if (error || !target) {
        return (
            <div className="flex flex-col items-center justify-center min-h-[60vh] text-center px-4">
                <motion.div
                    initial={{ scale: 0.9, opacity: 0 }}
                    animate={{ scale: 1, opacity: 1 }}
                    className="bg-slate-900/50 p-10 rounded-[2.5rem] border-2 border-red-500/10 backdrop-blur-xl relative overflow-hidden"
                >
                    <div className="absolute top-0 left-0 w-full h-1 bg-gradient-to-r from-transparent via-red-500/50 to-transparent"></div>
                    <Activity className="h-16 w-16 text-red-500/50 mx-auto mb-6" />
                    <h2 className="text-3xl font-black text-white mb-2 tracking-tight">Access Denied</h2>
                    <p className="text-slate-400 font-medium mb-8 max-w-sm mx-auto">{error || 'The user profile could not be reached.'}</p>
                    <Link href="/" className="btn-primary inline-flex items-center">
                        <ArrowLeft className="mr-2 h-5 w-5" />
                        Back to Dashboard
                    </Link>
                </motion.div>
            </div>
        );
    }

    return (
        <div className="max-w-6xl mx-auto space-y-12 py-8 animate-in fade-in slide-in-from-bottom-4 duration-1000">
            {/* Header Navigation */}
            <div className="flex items-center justify-between">
                <Link
                    href="/"
                    className="group flex items-center text-slate-500 hover:text-emerald-400 transition-all font-black text-[10px] tracking-[0.2em]"
                >
                    <div className="bg-slate-900 p-2 rounded-lg mr-4 group-hover:bg-emerald-500/10 transition-colors border border-white/5">
                        <ArrowLeft className="h-4 w-4 group-hover:-translate-x-1 transition-transform" />
                    </div>
                    ESC / RETURN TO FIELD
                </Link>

                <div className="flex items-center space-x-2 bg-slate-900/50 px-4 py-2 rounded-2xl border border-white/5 font-mono text-[10px] text-slate-500">
                    <span className="text-emerald-500 font-bold uppercase">Target ID:</span> #{target.id.toString().padStart(4, '0')}
                </div>
            </div>

            {/* Profile Hero Section */}
            <div className="flex flex-col lg:flex-row lg:items-end justify-between gap-10">
                <div className="flex items-center space-x-8">
                    <div className="relative group">
                        <div className="absolute -inset-1 bg-gradient-to-tr from-emerald-500 to-teal-400 rounded-[2.5rem] blur-lg opacity-40 group-hover:opacity-70 transition duration-1000"></div>
                        <div className="relative bg-slate-950 p-8 rounded-[2.5rem] border border-white/10 shadow-2xl">
                            <Github className="h-12 w-12 text-emerald-400" />
                        </div>
                    </div>
                    <div>
                        <h1 className="text-6xl md:text-7xl font-black text-white tracking-tighter mb-4 leading-none">
                            {target.name}
                        </h1>
                        <div className="flex flex-wrap gap-3">
                            <a
                                href={`https://github.com/${target.githubId}`}
                                target="_blank"
                                rel="noopener noreferrer"
                                className="flex items-center bg-slate-900 hover:bg-slate-800 border border-white/5 pl-2 pr-4 py-2 rounded-xl transition-all hover:scale-105 active:scale-95 group"
                            >
                                <span className="bg-emerald-500/20 text-emerald-400 text-[10px] font-black px-1.5 py-0.5 rounded-md mr-2.5 group-hover:bg-emerald-500/30">GH</span>
                                <span className="text-white text-sm font-bold tracking-tight">{target.githubId}</span>
                                <Activity className="h-3 w-3 ml-2 text-slate-600 group-hover:text-emerald-400 transition-colors" />
                            </a>
                            {target.solvedId && (
                                <a
                                    href={`https://solved.ac/profile/${target.solvedId}`}
                                    target="_blank"
                                    rel="noopener noreferrer"
                                    className="flex items-center bg-slate-900 hover:bg-slate-800 border border-white/5 pl-2 pr-4 py-2 rounded-xl transition-all hover:scale-105 active:scale-95 group"
                                >
                                    <span className="bg-blue-500/20 text-blue-400 text-[10px] font-black px-1.5 py-0.5 rounded-md mr-2.5 group-hover:bg-blue-500/30">SV</span>
                                    <span className="text-white text-sm font-bold tracking-tight">{target.solvedId}</span>
                                    <Activity className="h-3 w-3 ml-2 text-slate-600 group-hover:text-blue-400 transition-colors" />
                                </a>
                            )}
                        </div>
                    </div>
                </div>

                <div className="flex gap-4 self-start lg:self-end">
                    <div className="bg-slate-900/40 border border-emerald-500/20 rounded-[2rem] px-8 py-5 flex items-center space-x-6 backdrop-blur-xl shadow-neon-emerald">
                        <div className="relative">
                            <div className="absolute inset-0 bg-emerald-500/20 blur-xl animate-pulse rounded-full"></div>
                            <div className="relative bg-emerald-500/10 p-3 rounded-2xl border border-emerald-500/20">
                                <Flame className="h-8 w-8 text-emerald-400" />
                            </div>
                        </div>
                        <div>
                            <p className="text-[10px] uppercase font-black text-slate-500 tracking-[0.2em] mb-1">Active Streak</p>
                            <div className="flex items-end space-x-2">
                                <span className="text-5xl font-black text-white leading-none">
                                    {target.solvedAcInfo?.streak || 0}
                                </span>
                                <span className="text-emerald-500 text-xs font-black mb-1.5">DAYS</span>
                            </div>
                        </div>
                    </div>
                </div>
            </div>

            {/* Content Grid */}
            <div className="grid grid-cols-1 gap-12">
                {/* GitHub Calendar Section */}
                <section className="space-y-8">
                    <div className="flex items-center space-x-4">
                        <div className="h-px flex-1 bg-gradient-to-r from-transparent via-slate-800 to-transparent"></div>
                        <h2 className="text-[10px] font-black text-slate-500 uppercase tracking-[0.5em] whitespace-nowrap">Contribution History</h2>
                        <div className="h-px flex-1 bg-gradient-to-r from-transparent via-slate-800 to-transparent"></div>
                    </div>
                    <GrassCalendar username={target.githubId} />

                    <div className="grid grid-cols-2 lg:grid-cols-4 gap-6">
                        {[
                            { label: 'Global Rank', value: target.solvedAcInfo?.rank ? `#${target.solvedAcInfo.rank.toLocaleString()}` : 'N/A', icon: Trophy, color: 'text-emerald-400' },
                            { label: 'Contribution', value: target.solvedAcInfo?.voteCount?.toLocaleString() || '0', icon: Activity, color: 'text-emerald-400' },
                            { label: 'Rating', value: target.solvedAcInfo?.rating?.toLocaleString() || '0', icon: Zap, color: 'text-white' },
                            { label: 'Solved Status', value: target.solvedAcInfo?.solvedCount ? `${target.solvedAcInfo.solvedCount} Problems` : '0 Problems', icon: Target, color: 'text-emerald-400' },
                        ].map((info, i) => (
                            <motion.div
                                key={i}
                                initial={{ opacity: 0, y: 10 }}
                                animate={{ opacity: 1, y: 0 }}
                                transition={{ delay: 0.1 * i }}
                                className="bg-slate-950/40 p-6 rounded-[2rem] border border-white/5 flex flex-col justify-between h-36 group hover:border-emerald-500/20 transition-all"
                            >
                                <div className="flex justify-between items-start">
                                    <p className="text-slate-500 text-[9px] font-black uppercase tracking-widest">{info.label}</p>
                                    <div className="bg-slate-900 p-2 rounded-xl border border-white/5 group-hover:bg-slate-800">
                                        <info.icon className="h-4 w-4 text-slate-600 group-hover:text-emerald-400 transition-colors" />
                                    </div>
                                </div>
                                <p className={`text-xl font-black ${info.color} truncate`}>{info.value}</p>
                            </motion.div>
                        ))}
                    </div>
                </section>

                {/* Solved.ac Section */}
                {target.solvedId && (
                    <motion.section
                        initial={{ opacity: 0, y: 20 }}
                        animate={{ opacity: 1, y: 0 }}
                        transition={{ delay: 0.3 }}
                        className="bg-slate-900/20 rounded-[3rem] border border-white/5 overflow-hidden relative shadow-2xl"
                    >
                        <div className="absolute top-0 right-0 w-96 h-96 bg-blue-500/10 blur-[120px] -mr-48 -mt-48 pointer-events-none"></div>

                        <div className="bg-white/5 px-10 py-6 border-b border-white/5 flex items-center justify-between backdrop-blur-md">
                            <h2 className="text-xl font-black text-white flex items-center tracking-tight">
                                <Star className="mr-3 h-5 w-5 text-blue-400" />
                                SOLVED.AC METRICS
                            </h2>
                            <div className="bg-blue-500/10 px-4 py-1.5 rounded-full border border-blue-500/20">
                                <span className="text-[10px] font-black text-blue-400 uppercase tracking-widest">Platform Verified</span>
                            </div>
                        </div>

                        <div className="p-12 flex flex-col lg:flex-row items-center gap-16">
                            <SolvedBadge
                                handle={target.solvedId}
                                tierName={getTierName(target.solvedAcInfo?.tier || 0)}
                            />

                            <div className="flex-1 w-full grid grid-cols-1 sm:grid-cols-2 gap-6">
                                {[
                                    { label: 'Tier Status', value: getTierName(target.solvedAcInfo?.tier || 0), icon: Trophy, color: 'text-emerald-400', sub: 'Calculated Tier' },
                                    { label: 'Current Class', value: target.solvedAcInfo?.class ? `Class ${target.solvedAcInfo.class}` : 'N/A', icon: Award, color: 'text-blue-400', sub: 'Mastery Level' },
                                    { label: 'Global Ranking', value: target.solvedAcInfo?.rank ? `Rank #${target.solvedAcInfo.rank.toLocaleString()}` : 'N/A', icon: Hash, color: 'text-white', sub: 'World Wide' },
                                    { label: 'Personal Best', value: `${target.solvedAcInfo?.maxStreak || 0} Days`, icon: Flame, color: 'text-orange-500', sub: 'Max Streak' },
                                ].map((stat, i) => (
                                    <div key={i} className="bg-slate-950/60 p-8 rounded-[2.5rem] border border-white/5 relative overflow-hidden group hover:border-blue-500/20 transition-all">
                                        <div className="relative z-10">
                                            <div className="flex justify-between items-start mb-8">
                                                <p className="text-slate-500 text-[10px] font-black uppercase tracking-widest">{stat.label}</p>
                                                <div className="bg-slate-900 p-2.5 rounded-2xl border border-white/5 group-hover:bg-slate-800 transition-colors">
                                                    <stat.icon className="h-5 w-5 text-slate-400 group-hover:text-blue-400 transition-colors" />
                                                </div>
                                            </div>
                                            <div className="flex flex-col">
                                                <p className={`text-3xl font-black ${stat.color} mb-1 tracking-tight`}>{stat.value}</p>
                                                <span className="text-[10px] font-bold text-slate-600 uppercase tracking-widest">{stat.sub}</span>
                                            </div>
                                        </div>
                                    </div>
                                ))}
                            </div>
                        </div>
                    </motion.section>
                )}
            </div>
        </div>
    );
}
