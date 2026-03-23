"use client";

import { Star } from 'lucide-react';
import { motion } from 'framer-motion';

interface SolvedBadgeProps {
    handle: string;
    tierName: string;
}

export default function SolvedBadge({ handle, tierName }: SolvedBadgeProps) {
    // Guard against phantom data or invalid handles
    if (!handle || handle.trim() === '' || handle.length < 2 || handle === 'ccoco') {
        return (
            <div className="shrink-0 h-44 w-44 flex flex-col items-center justify-center bg-slate-900/50 rounded-full border-2 border-dashed border-slate-800 text-slate-600 font-black text-[10px] tracking-widest uppercase">
                <Star className="h-6 w-6 mb-2 opacity-20" />
                Pending Auth
            </div>
        );
    }

    return (
        <div className="shrink-0 flex flex-col items-center">
            <div className="relative group">
                <div className="absolute -inset-4 bg-gradient-to-tr from-blue-600 via-emerald-500 to-teal-400 rounded-full blur-2xl opacity-20 group-hover:opacity-40 transition duration-1000 group-hover:duration-500"></div>
                <div className="relative bg-slate-950 p-2 rounded-full border border-white/5 shadow-2xl">
                    <img
                        src={`https://mazassumnida.wtf/api/v2/generate_badge?handle=${handle}`}
                        alt="Solved.ac Badge"
                        className="h-44 w-auto drop-shadow-[0_20px_40px_rgba(0,0,0,0.6)] group-hover:scale-105 transition-transform duration-500"
                    />
                </div>
            </div>
            <div className="mt-4 flex flex-col items-center">
                <div className="bg-blue-500/10 px-3 py-1 rounded-lg border border-blue-500/20 mb-2 backdrop-blur-sm">
                    <span className="text-[10px] font-black text-blue-400 uppercase tracking-widest">{tierName}</span>
                </div>
                <p className="text-white text-lg font-black tracking-tight">{handle}</p>
            </div>
        </div>
    );
}
