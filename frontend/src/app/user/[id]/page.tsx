"use client";

import { useCallback, useEffect, useState } from 'react';
import { useParams } from 'next/navigation';
import {
    Github,
    ArrowLeft,
    Trophy,
    Flame,
    Activity,
    Star,
    Award,
    Zap,
    CheckCircle2,
    TrendingUp
} from 'lucide-react';
import Image from 'next/image';
import Link from 'next/link';
import api, { getApiErrorMessage } from '@/lib/api';
import { Skeleton } from '@/components/Skeleton';
import { toast } from 'sonner';
import GrassCalendar from '@/components/GrassCalendar';
import SolvedGrassCalendar from '@/components/SolvedGrassCalendar';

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

interface SolvedGrassData {
    date: string;
    count: number;
}

interface TargetDetail {
    id: number;
    name: string;
    githubId: string;
    solvedId: string;
    solvedAcInfo: SolvedAcInfo;
    solvedGrass: SolvedGrassData[];
}

export default function UserDetailPage() {
    const { id } = useParams();
    const [target, setTarget] = useState<TargetDetail | null>(null);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState('');

    const fetchDetail = useCallback(async () => {
        try {
            setLoading(true);
            const res = await api.get(`/targets/${id}/detail`);
            setTarget(res.data);
            setError('');
        } catch (err: unknown) {
            setError(getApiErrorMessage(err, 'Failed to load user details.'));
            toast.error('Failed to load user details');
        } finally {
            setLoading(false);
        }
    }, [id]);

    useEffect(() => {
        if (!id) return;
        const loadTimer = window.setTimeout(() => void fetchDetail(), 0);
        return () => window.clearTimeout(loadTimer);
    }, [fetchDetail, id]);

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
            <div className="max-w-5xl mx-auto space-y-6 py-6">
                <Skeleton className="h-4 w-32" />
                <Skeleton className="h-36 w-full rounded-xl" />
                <div className="grid grid-cols-2 md:grid-cols-4 gap-4">
                    {[1, 2, 3, 4].map(i => <Skeleton key={i} className="h-20 rounded-xl" />)}
                </div>
                <Skeleton className="h-56 w-full rounded-xl" />
            </div>
        );
    }

    if (error || !target) {
        return (
            <div className="flex flex-col items-center justify-center min-h-[60vh] text-center px-4">
                <div className="card p-8 max-w-md w-full">
                    <Activity className="h-12 w-12 text-red-500 mx-auto mb-4" />
                    <h2 className="text-xl font-bold text-gray-900 mb-2">접근 불가</h2>
                    <p className="text-gray-500 mb-6">{error || '프로필을 불러올 수 없습니다.'}</p>
                    <Link href="/" className="btn-primary inline-flex items-center text-sm w-full justify-center">
                        <ArrowLeft className="mr-2 h-4 w-4" />
                        대시보드로 돌아가기
                    </Link>
                </div>
            </div>
        );
    }

    const tier = target.solvedAcInfo?.tier || 0;
    const tierName = getTierName(tier);

    return (
        <div className="max-w-5xl mx-auto py-6 space-y-6">
            {/* Back Navigation */}
            <Link
                href="/"
                className="inline-flex items-center text-gray-400 hover:text-green-700 transition-colors text-sm font-medium"
            >
                <ArrowLeft className="h-4 w-4 mr-1.5" />
                대시보드 목록으로
            </Link>

            {/* ── PROFILE HEADER CARD ── */}
            <div className="card p-6 sm:p-8">
                <div className="flex flex-col sm:flex-row items-center sm:items-start gap-6">
                    {/* Tier Badge */}
                    {target.solvedId && (
                        <div className="bg-gray-50 p-3 rounded-2xl border border-gray-200 flex items-center justify-center shrink-0 w-20 h-20">
                            <Image
                                src={`https://static.solved.ac/tier_small/${tier}.svg`}
                                alt={tierName}
                                width={48}
                                height={48}
                            />
                        </div>
                    )}

                    {/* Name + Links */}
                    <div className="flex-1 text-center sm:text-left">
                        <h1 className="text-2xl font-extrabold text-gray-900 tracking-tight mb-3">
                            {target.name}
                        </h1>
                        <div className="flex flex-wrap items-center justify-center sm:justify-start gap-2">
                            {target.githubId && (
                                <a
                                    href={`https://github.com/${target.githubId}`}
                                    target="_blank"
                                    rel="noopener noreferrer"
                                    className="inline-flex items-center bg-gray-50 hover:bg-gray-100 text-gray-700 px-3 py-1.5 rounded-lg text-sm transition-colors border border-gray-200"
                                >
                                    <Github className="h-4 w-4 mr-2 text-gray-400" />
                                    {target.githubId}
                                </a>
                            )}
                            {target.solvedId && (
                                <a
                                    href={`https://solved.ac/profile/${target.solvedId}`}
                                    target="_blank"
                                    rel="noopener noreferrer"
                                    className="inline-flex items-center bg-gray-50 hover:bg-gray-100 text-gray-700 px-3 py-1.5 rounded-lg text-sm transition-colors border border-gray-200"
                                >
                                    <Star className="h-4 w-4 mr-2 text-blue-500" />
                                    {target.solvedId}
                                </a>
                            )}
                        </div>
                    </div>

                    {/* Quick Stats */}
                    {target.solvedId && (
                        <div className="flex items-center gap-3 shrink-0">
                            <div className="bg-green-50 border border-green-200 rounded-xl p-4 text-center min-w-[100px]">
                                <div className="flex items-center justify-center gap-1 mb-1">
                                    <Flame className="h-3.5 w-3.5 text-orange-500" />
                                    <span className="text-[10px] font-bold text-gray-400 uppercase tracking-wider">Streak</span>
                                </div>
                                <span className="text-2xl font-extrabold text-gray-900">{target.solvedAcInfo?.streak || 0}</span>
                                <span className="text-xs text-gray-400 ml-0.5">d</span>
                            </div>
                            <div className="bg-blue-50 border border-blue-200 rounded-xl p-4 text-center min-w-[100px]">
                                <div className="flex items-center justify-center gap-1 mb-1">
                                    <CheckCircle2 className="h-3.5 w-3.5 text-blue-500" />
                                    <span className="text-[10px] font-bold text-gray-400 uppercase tracking-wider">Solved</span>
                                </div>
                                <span className="text-2xl font-extrabold text-gray-900">{target.solvedAcInfo?.solvedCount?.toLocaleString() || 0}</span>
                            </div>
                        </div>
                    )}
                </div>
            </div>

            {/* ── STATS GRID ── */}
            {target.solvedId && (
                <div className="grid grid-cols-3 md:grid-cols-6 gap-3">
                    {[
                        { label: 'Tier', value: tierName, icon: Trophy, color: 'text-green-600' },
                        { label: 'Class', value: target.solvedAcInfo?.class ? `C${target.solvedAcInfo.class}` : '-', icon: Award, color: 'text-indigo-500' },
                        { label: 'Rating', value: target.solvedAcInfo?.rating?.toLocaleString() || '0', icon: Zap, color: 'text-amber-500' },
                        { label: 'Rank', value: target.solvedAcInfo?.rank ? `#${target.solvedAcInfo.rank.toLocaleString()}` : '-', icon: TrendingUp, color: 'text-sky-500' },
                        { label: 'Max Streak', value: `${target.solvedAcInfo?.maxStreak || 0}d`, icon: Flame, color: 'text-orange-500' },
                        { label: 'Contrib.', value: target.solvedAcInfo?.voteCount?.toLocaleString() || '0', icon: Activity, color: 'text-purple-500' },
                    ].map((stat, i) => (
                        <div key={i} className="card p-4 text-center">
                            <div className="flex items-center justify-center mb-2">
                                <stat.icon className={`h-4 w-4 ${stat.color}`} />
                            </div>
                            <p className="text-lg font-bold text-gray-900 truncate">{stat.value}</p>
                            <p className="text-[10px] font-semibold text-gray-400 uppercase tracking-wider mt-0.5">{stat.label}</p>
                        </div>
                    ))}
                </div>
            )}

            {/* ── HEATMAPS ── */}
            <div className="space-y-6">
                {target.githubId && (
                    <GrassCalendar username={target.githubId} />
                )}

                {target.solvedId && target.solvedGrass && target.solvedGrass.length > 0 && (
                    <SolvedGrassCalendar
                        grassData={target.solvedGrass}
                    />
                )}
            </div>
        </div>
    );
}
