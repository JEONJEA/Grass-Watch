"use client";

import { useEffect, useState } from 'react';
import { useRouter } from 'next/navigation';
import { Plus, Loader2, LayoutGrid, Search, Filter } from 'lucide-react';
import api, { isAuthenticated } from '@/lib/api';
import MonitorCard from '@/components/MonitorCard';
import { Skeleton } from '@/components/Skeleton';
import { toast } from 'sonner';

interface Target {
    id: number;
    name: string;
    githubId: string;
    solvedId: string;
    planted: boolean;
}

export default function Dashboard() {
    const router = useRouter();
    const [targets, setTargets] = useState<Target[]>([]);
    const [loading, setLoading] = useState(true);
    const [showAddForm, setShowAddForm] = useState(false);
    const [newTarget, setNewTarget] = useState({ name: '', githubId: '', solvedId: '' });

    useEffect(() => {
        if (!isAuthenticated()) {
            router.push('/login');
            return;
        }
        fetchTargets();
    }, [router]);

    const fetchTargets = async () => {
        try {
            setLoading(true);
            const res = await api.get('/targets');
            setTargets(res.data);
        } catch (err) {
            console.error(err);
            toast.error('Failed to load targets');
        } finally {
            setLoading(false);
        }
    };

    const handleAddTarget = async (e: React.FormEvent) => {
        e.preventDefault();
        const promise = api.post('/targets', newTarget);

        toast.promise(promise, {
            loading: 'Registering target...',
            success: () => {
                setNewTarget({ name: '', githubId: '', solvedId: '' });
                setShowAddForm(false);
                fetchTargets();
                return 'Target registered successfully!';
            },
            error: (err: any) => err.response?.data?.message || 'Failed to add target'
        });
    };

    const handleDeleteTarget = async (id: number) => {
        if (!confirm('Are you sure you want to delete this target?')) return;
        try {
            await api.delete(`/targets/${id}`);
            toast.success('Target deleted');
            fetchTargets();
        } catch (err) {
            toast.error('Failed to delete target');
        }
    };

    if (loading && targets.length === 0) {
        return (
            <div className="space-y-12 py-8">
                <div className="flex justify-between items-center">
                    <div className="space-y-3">
                        <Skeleton className="h-10 w-48" />
                        <Skeleton className="h-4 w-64" />
                    </div>
                    <Skeleton className="h-12 w-40 rounded-xl" />
                </div>
                <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-8">
                    {[1, 2, 3, 4, 5, 6].map((i) => (
                        <Skeleton key={i} className="h-48 w-full rounded-3xl" />
                    ))}
                </div>
            </div>
        );
    }

    return (
        <div className="space-y-12 py-8">
            <div className="flex flex-col md:flex-row justify-between items-start md:items-center gap-6">
                <div>
                    <h1 className="text-4xl font-black text-white tracking-tight">
                        Grass <span className="text-emerald-400">Dashboard</span>
                    </h1>
                    <p className="text-slate-500 font-medium mt-2">
                        Monitoring <span className="text-slate-300 font-bold">{targets.length}</span> active developers in your network
                    </p>
                </div>

                <button
                    onClick={() => setShowAddForm(!showAddForm)}
                    className="btn-primary flex items-center space-x-2 group"
                >
                    <Plus className="h-5 w-5 group-hover:rotate-90 transition-transform duration-300" />
                    <span>Add New Target</span>
                </button>
            </div>

            {showAddForm && (
                <div className="card max-w-lg mx-auto overflow-hidden animate-in fade-in zoom-in-95 duration-500 border-2 border-emerald-500/20 bg-slate-900/80 backdrop-blur-xl">
                    <div className="bg-emerald-500/10 p-4 border-b border-emerald-500/20">
                        <h2 className="text-xl font-black text-emerald-400 flex items-center">
                            <Plus className="mr-2 h-5 w-5" />
                            Register Developer
                        </h2>
                    </div>
                    <form onSubmit={handleAddTarget} className="p-6 space-y-5">
                        <div>
                            <label className="block text-[10px] uppercase font-black text-slate-500 tracking-widest mb-1.5">Full Name</label>
                            <input
                                type="text"
                                required
                                value={newTarget.name}
                                onChange={(e) => setNewTarget({ ...newTarget, name: e.target.value })}
                                className="w-full bg-slate-950/50 border border-slate-800 rounded-xl py-3 px-4 text-white focus:ring-2 focus:ring-emerald-500/50 focus:border-emerald-500 outline-none transition-all placeholder:text-slate-700"
                                placeholder="e.g. John Doe"
                            />
                        </div>
                        <div className="grid grid-cols-2 gap-4">
                            <div>
                                <label className="block text-[10px] uppercase font-black text-slate-500 tracking-widest mb-1.5">GitHub ID</label>
                                <input
                                    type="text"
                                    value={newTarget.githubId}
                                    onChange={(e) => setNewTarget({ ...newTarget, githubId: e.target.value })}
                                    className="w-full bg-slate-950/50 border border-slate-800 rounded-xl py-3 px-4 text-white focus:ring-2 focus:ring-emerald-500/50 focus:border-emerald-500 outline-none transition-all placeholder:text-slate-700"
                                    placeholder="github_id"
                                />
                            </div>
                            <div>
                                <label className="block text-[10px] uppercase font-black text-slate-500 tracking-widest mb-1.5">Solved.ac ID</label>
                                <input
                                    type="text"
                                    value={newTarget.solvedId}
                                    onChange={(e) => setNewTarget({ ...newTarget, solvedId: e.target.value.trim() })}
                                    className="w-full bg-slate-950/50 border border-slate-800 rounded-xl py-3 px-4 text-white focus:ring-2 focus:ring-emerald-500/50 focus:border-emerald-500 outline-none transition-all placeholder:text-slate-700"
                                    placeholder="solved_id"
                                />
                            </div>
                        </div>
                        <div className="flex space-x-3 pt-4">
                            <button type="submit" className="flex-1 btn-primary">Create Monitor</button>
                            <button
                                type="button"
                                onClick={() => setShowAddForm(false)}
                                className="px-6 bg-slate-800 hover:bg-slate-700 text-slate-300 font-bold rounded-xl transition-all"
                            >
                                Cancel
                            </button>
                        </div>
                    </form>
                </div>
            )}

            {targets.length === 0 ? (
                <div className="text-center py-32 card border-dashed border-2 bg-slate-900/20 border-slate-800 rounded-3xl">
                    <p className="text-slate-500 text-lg font-medium mb-6">No monitor targets yet. Your field is empty.</p>
                    {!showAddForm && (
                        <button
                            onClick={() => setShowAddForm(true)}
                            className="text-emerald-400 font-black hover:text-emerald-300 transition-colors uppercase tracking-widest text-sm flex items-center justify-center mx-auto"
                        >
                            <Plus className="mr-2 h-4 w-4" />
                            Add your first target
                        </button>
                    )}
                </div>
            ) : (
                <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-8">
                    {targets.map((target) => (
                        <MonitorCard
                            key={target.id}
                            {...target}
                            onDelete={handleDeleteTarget}
                        />
                    ))}
                </div>
            )}
        </div>
    );
}
