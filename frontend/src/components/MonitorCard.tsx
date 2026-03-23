"use client";

import { Github, Code2, Trash2, ExternalLink } from 'lucide-react';
import { motion } from 'framer-motion';
import Link from 'next/link';

interface MonitorCardProps {
    id: number;
    name: string;
    githubId?: string;
    solvedId?: string;
    planted: boolean;
    onDelete: (id: number) => void;
}

export default function MonitorCard({ id, name, githubId, solvedId, planted, onDelete }: MonitorCardProps) {
    return (
        <motion.div
            initial={{ opacity: 0, y: 20 }}
            animate={{ opacity: 1, y: 0 }}
            whileHover={{ y: -5 }}
            className={`group relative card overflow-hidden border-2 transition-all duration-300 ${planted ? 'border-emerald-500/50 bg-emerald-500/5 shadow-grass-glow' : 'border-slate-800 bg-slate-900/50 hover:border-slate-700'
                }`}
        >
            <div className="p-6">
                <div className="flex justify-between items-start mb-4">
                    <Link href={`/user/${githubId || id}`} className="flex-1">
                        <div className="flex items-center space-x-2 mb-1">
                            <h3 className="text-xl font-extrabold text-white group-hover:text-emerald-400 transition-colors">{name}</h3>
                            <ExternalLink className="h-4 w-4 text-slate-500 opacity-0 group-hover:opacity-100 transition-opacity" />
                        </div>
                        <div className="flex flex-col space-y-1.5">
                            {githubId && (
                                <div className="flex items-center text-slate-400 text-sm font-medium">
                                    <Github className="h-4 w-4 mr-2 text-slate-500" />
                                    <span>{githubId}</span>
                                </div>
                            )}
                            {solvedId && (
                                <div className="flex items-center text-slate-400 text-sm font-medium">
                                    <Code2 className="h-4 w-4 mr-2 text-slate-500" />
                                    <span>{solvedId}</span>
                                </div>
                            )}
                        </div>
                    </Link>

                    <button
                        onClick={(e) => {
                            e.preventDefault();
                            onDelete(id);
                        }}
                        className="text-slate-600 hover:text-red-400 transition-all p-2 hover:bg-red-400/10 rounded-lg"
                    >
                        <Trash2 className="h-5 w-5" />
                    </button>
                </div>

                <div className="mt-8 flex items-center justify-between border-t border-slate-800/50 pt-4">
                    <div className="flex items-center space-x-3">
                        <div className={`h-3 w-3 rounded-full ${planted ? 'bg-emerald-400 shadow-[0_0_10px_#10B981] animate-pulse' : 'bg-slate-700'}`} />
                        <span className={`text-sm font-bold tracking-tight ${planted ? 'text-emerald-400' : 'text-slate-500'}`}>
                            {planted ? 'PLANTED TODAY' : 'NOT PLANTED'}
                        </span>
                    </div>

                    {planted && (
                        <div className="flex items-center text-[10px] font-black uppercase tracking-widest text-emerald-500 bg-emerald-500/10 px-2.5 py-1 rounded-md border border-emerald-500/20">
                            Growing
                        </div>
                    )}
                </div>
            </div>

            {/* Decorative background glow for planted cards */}
            {planted && (
                <div className="absolute -bottom-12 -right-12 w-32 h-32 bg-emerald-500/10 rounded-full blur-3xl pointer-events-none" />
            )}
        </motion.div>
    );
}
