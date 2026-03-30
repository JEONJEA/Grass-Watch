"use client";

import { Star } from 'lucide-react';
import { motion } from 'framer-motion';

interface SolvedBadgeProps {
    handle: string;
    tier: number;
    tierName: string;
}

export default function SolvedBadge({ handle, tier, tierName }: SolvedBadgeProps) {
    // Guard against phantom data or invalid handles
    console.log("컴포넌트에 전달된 handle:", handle);
    if (!handle || handle.trim() === '' || handle.length < 2) {
        return (
            <div className="shrink-0 h-28 w-28 flex flex-col items-center justify-center bg-slate-900/50 rounded-full border-2 border-dashed border-slate-800 text-slate-600 font-black text-[10px] tracking-widest uppercase">
                <Star className="h-6 w-6 mb-2 opacity-20" />
                Pending Auth
            </div>
        );
    }

    return (
        <div className="shrink-0 flex flex-col items-center">
            <div className="relative group">
                <div className="absolute -inset-2 bg-gradient-to-tr from-blue-600 to-teal-400 rounded-full blur-2xl opacity-20 group-hover:opacity-40 transition duration-1000"></div>

                <div className="relative bg-slate-950 p-3 rounded-2xl border border-white/10 shadow-2xl flex items-center justify-center w-16 h-16 overflow-hidden">
                    {/* 🚀 핵심: 솔브드 공식 티어 아이콘 사용 */}
                    <img
                        src={`https://static.solved.ac/tier_small/${tier}.svg`}
                        alt={tierName}
                        style={{ width: '32px', height: '32px', objectFit: 'contain' }}
                        className="drop-shadow-[0_0_10px_rgba(59,130,246,0.4)] group-hover:scale-110 transition-transform duration-500"
                    />
                </div>
            </div>
            <div className="mt-3 flex flex-col items-center">
                <div className="bg-blue-500/10 px-2.5 py-0.5 rounded-md border border-blue-500/20 mb-1.5 backdrop-blur-sm">
                    <span className="text-[9px] font-black text-blue-400 uppercase tracking-widest">{tierName}</span>
                </div>
                <p className="text-white text-sm font-black tracking-tight">{handle}</p>
            </div>
        </div>
    );
}
