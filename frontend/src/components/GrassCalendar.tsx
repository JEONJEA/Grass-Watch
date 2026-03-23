"use client";

import { GitHubCalendar } from 'react-github-calendar';
import { Calendar } from 'lucide-react';
import { motion } from 'framer-motion';

interface GrassCalendarProps {
    username: string;
}

export default function GrassCalendar({ username }: GrassCalendarProps) {
    return (
        <motion.div
            initial={{ opacity: 0, scale: 0.98 }}
            animate={{ opacity: 1, scale: 1 }}
            className="card border-2 border-slate-800/50 bg-slate-900/30 overflow-hidden"
        >
            <div className="bg-slate-800/20 px-8 py-5 border-b border-slate-800/50 flex items-center justify-between">
                <h2 className="text-xl font-black text-white flex items-center tracking-tight">
                    <Calendar className="mr-3 h-5 w-5 text-emerald-400" />
                    GITHUB CONTRIBUTIONS
                </h2>
                <div className="flex items-center space-x-2 bg-emerald-500/10 px-3 py-1 rounded-lg border border-emerald-500/20">
                    <div className="h-1.5 w-1.5 bg-emerald-400 rounded-full animate-pulse"></div>
                    <span className="text-[10px] font-black text-emerald-400">LIVE SYNC</span>
                </div>
            </div>

            <div className="p-8 flex justify-center bg-slate-950/40">
                <div className="w-full max-w-4xl overflow-hidden flex justify-center py-6 bg-slate-950/70 rounded-3xl border border-white/5 shadow-inner px-4">
                    <GitHubCalendar
                        username={username}
                        colorScheme="dark"
                        theme={{
                            dark: ['#0f172a', '#064e3b', '#065f46', '#059669', '#34d399'],
                        }}
                    />
                </div>
            </div>
        </motion.div>
    );
}
