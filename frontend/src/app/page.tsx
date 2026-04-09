"use client";

import { useEffect, useState } from 'react';
import { useRouter } from 'next/navigation';
import { Plus, Loader2 } from 'lucide-react';
import api, { isAuthenticated } from '@/lib/api';
import MonitorCard from '@/components/MonitorCard';
import EditTargetModal from '@/components/EditTargetModal';
import { Skeleton } from '@/components/Skeleton';
import { toast } from 'sonner';

interface Target {
    id: number;
    name: string;
    githubId: string;
    solvedId: string;
    planted: boolean;
    githubPlanted: boolean;
    solvedPlanted: boolean;
}

export default function Dashboard() {
    const router = useRouter();
    const [targets, setTargets] = useState<Target[]>([]);
    const [loading, setLoading] = useState(true);
    const [showAddForm, setShowAddForm] = useState(false);
    const [newTarget, setNewTarget] = useState({ name: '', githubId: '', solvedId: '' });
    const [editTarget, setEditTarget] = useState<{ id: number; name: string; githubId?: string; solvedId?: string } | null>(null);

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

        if (!newTarget.githubId.trim() && !newTarget.solvedId.trim()) {
            toast.warning('GitHub ID 또는 Solved.ac ID 중 적어도 하나는 입력해야 합니다.');
            return;
        }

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
            <div className="space-y-8 py-6">
                <div className="flex justify-between items-center">
                    <div className="space-y-2">
                        <Skeleton className="h-8 w-48" />
                        <Skeleton className="h-4 w-64" />
                    </div>
                    <Skeleton className="h-10 w-36 rounded-full" />
                </div>
                <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-5">
                    {[1, 2, 3, 4, 5, 6].map((i) => (
                        <Skeleton key={i} className="h-40 w-full rounded-xl" />
                    ))}
                </div>
            </div>
        );
    }

    return (
        <div className="space-y-8 py-6">
            {/* Header */}
            <div className="flex flex-col md:flex-row justify-between items-start md:items-center gap-4">
                <div>
                    <h1 className="text-3xl font-extrabold text-gray-900 tracking-tight">
                        My Targets
                    </h1>
                    <p className="text-gray-500 font-medium mt-1">
                        Monitoring <span className="text-gray-700 font-bold">{targets.length}</span> active developers
                    </p>
                </div>

                <button
                    onClick={() => setShowAddForm(!showAddForm)}
                    className="btn-primary flex items-center space-x-2"
                >
                    <Plus className="h-4 w-4" />
                    <span>Connect Target</span>
                </button>
            </div>

            {/* Add Form */}
            {showAddForm && (
                <div className="card max-w-lg mx-auto overflow-hidden">
                    <div className="bg-green-50 p-4 border-b border-gray-100">
                        <h2 className="text-lg font-bold text-gray-900 flex items-center">
                            <Plus className="mr-2 h-5 w-5 text-green-700" />
                            Register Developer
                        </h2>
                    </div>
                    <form onSubmit={handleAddTarget} className="p-5 space-y-4">
                        <div>
                            <label className="block text-xs font-bold uppercase text-gray-500 tracking-wider mb-1.5">Full Name</label>
                            <input
                                type="text"
                                required
                                value={newTarget.name}
                                onChange={(e) => setNewTarget({ ...newTarget, name: e.target.value })}
                                className="w-full bg-gray-50 border border-gray-200 rounded-xl py-2.5 px-4 text-gray-900 focus:ring-2 focus:ring-green-200 focus:border-green-500 outline-none transition-all placeholder:text-gray-400"
                                placeholder="e.g. John Doe"
                            />
                        </div>
                        <p className="text-xs text-gray-400 italic">※ 최소 한 개의 ID를 입력해주세요</p>
                        <div className="grid grid-cols-2 gap-4">
                            <div>
                                <label className="block text-xs font-bold uppercase text-gray-500 tracking-wider mb-1.5">GitHub ID <span className="text-gray-400 normal-case font-medium">(선택)</span></label>
                                <input
                                    type="text"
                                    value={newTarget.githubId}
                                    onChange={(e) => setNewTarget({ ...newTarget, githubId: e.target.value })}
                                    className="w-full bg-gray-50 border border-gray-200 rounded-xl py-2.5 px-4 text-gray-900 focus:ring-2 focus:ring-green-200 focus:border-green-500 outline-none transition-all placeholder:text-gray-400"
                                    placeholder="github_id"
                                />
                            </div>
                            <div>
                                <label className="block text-xs font-bold uppercase text-gray-500 tracking-wider mb-1.5">Solved.ac ID <span className="text-gray-400 normal-case font-medium">(선택)</span></label>
                                <input
                                    type="text"
                                    value={newTarget.solvedId}
                                    onChange={(e) => setNewTarget({ ...newTarget, solvedId: e.target.value.trim() })}
                                    className="w-full bg-gray-50 border border-gray-200 rounded-xl py-2.5 px-4 text-gray-900 focus:ring-2 focus:ring-green-200 focus:border-green-500 outline-none transition-all placeholder:text-gray-400"
                                    placeholder="solved_id"
                                />
                            </div>
                        </div>
                        <div className="flex space-x-3 pt-2">
                            <button type="submit" className="flex-1 btn-primary">Create Monitor</button>
                            <button
                                type="button"
                                onClick={() => setShowAddForm(false)}
                                className="px-5 bg-gray-100 hover:bg-gray-200 text-gray-600 font-semibold rounded-full transition-colors"
                            >
                                Cancel
                            </button>
                        </div>
                    </form>
                </div>
            )}

            {/* Cards */}
            {targets.length === 0 ? (
                <div className="text-center py-24 card border-dashed border-2 border-gray-200 bg-gray-50/50 rounded-xl">
                    <p className="text-gray-400 text-lg font-medium mb-4">No monitor targets yet.</p>
                    {!showAddForm && (
                        <button
                            onClick={() => setShowAddForm(true)}
                            className="text-green-700 font-bold hover:underline text-sm flex items-center justify-center mx-auto"
                        >
                            <Plus className="mr-1 h-4 w-4" />
                            Add your first target
                        </button>
                    )}
                </div>
            ) : (
                <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-5">
                    {targets.map((target) => (
                        <MonitorCard
                            key={target.id}
                            {...target}
                            onDelete={handleDeleteTarget}
                            onEdit={(t) => setEditTarget(t)}
                        />
                    ))}
                </div>
            )}

            {/* Edit Modal */}
            {editTarget && (
                <EditTargetModal
                    isOpen={!!editTarget}
                    onClose={() => setEditTarget(null)}
                    onSuccess={fetchTargets}
                    target={editTarget}
                />
            )}
        </div>
    );
}
