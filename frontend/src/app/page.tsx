"use client";

import { useCallback, useEffect, useState, useMemo } from 'react';
import { useRouter } from 'next/navigation';
import { Plus, FolderOpen, Hash } from 'lucide-react';
import { motion, AnimatePresence } from 'framer-motion';
import api, { getApiErrorMessage, isAuthenticated } from '@/lib/api';
import MonitorCard from '@/components/MonitorCard';
import EditTargetModal from '@/components/EditTargetModal';
import GroupManageModal from '@/components/GroupManageModal';
import { Skeleton } from '@/components/Skeleton';
import { toast } from 'sonner';

interface Group {
    id: number;
    name: string;
    targetCount: number;
}

interface Target {
    id: number;
    name: string;
    githubId: string;
    solvedId: string;
    planted: boolean;
    githubPlanted: boolean;
    solvedPlanted: boolean;
    githubStatus: 'ACTIVE' | 'INACTIVE' | 'UNKNOWN';
    solvedStatus: 'ACTIVE' | 'INACTIVE' | 'UNKNOWN';
    groupId: number | null;
    groupName: string | null;
}

// 탭 필터 타입: 'all' | 'ungrouped' | 그룹 ID
type TabFilter = 'all' | 'ungrouped' | number;

export default function Dashboard() {
    const router = useRouter();
    const [targets, setTargets] = useState<Target[]>([]);
    const [groups, setGroups] = useState<Group[]>([]);
    const [loading, setLoading] = useState(true);
    const [showAddForm, setShowAddForm] = useState(false);
    const [newTarget, setNewTarget] = useState({ name: '', githubId: '', solvedId: '', groupId: '' as string });
    const [editTarget, setEditTarget] = useState<{ id: number; name: string; githubId?: string; solvedId?: string; groupId?: number } | null>(null);
    const [showGroupModal, setShowGroupModal] = useState(false);
    const [activeTab, setActiveTab] = useState<TabFilter>('all');

    const fetchTargets = useCallback(async () => {
        try {
            setLoading(true);
            const res = await api.get('/targets');
            setTargets(res.data);
        } catch (err: unknown) {
            toast.error(getApiErrorMessage(err, 'Failed to load targets'));
        } finally {
            setLoading(false);
        }
    }, []);

    const fetchGroups = useCallback(async () => {
        try {
            const res = await api.get('/groups');
            setGroups(res.data);
        } catch (err: unknown) {
            toast.error(getApiErrorMessage(err, 'Failed to load groups'));
        }
    }, []);

    useEffect(() => {
        if (!isAuthenticated()) {
            router.push('/login');
            return;
        }
        const loadTimer = window.setTimeout(() => {
            void fetchTargets();
            void fetchGroups();
        }, 0);
        return () => window.clearTimeout(loadTimer);
    }, [fetchGroups, fetchTargets, router]);

    // 탭에 따라 필터링된 타겟 목록
    const filteredTargets = useMemo(() => {
        if (activeTab === 'all') return targets;
        if (activeTab === 'ungrouped') return targets.filter(t => !t.groupId);
        return targets.filter(t => t.groupId === activeTab);
    }, [targets, activeTab]);

    const handleAddTarget = async (e: React.FormEvent) => {
        e.preventDefault();

        if (!newTarget.githubId.trim() && !newTarget.solvedId.trim()) {
            toast.warning('GitHub ID 또는 Solved.ac ID 중 적어도 하나는 입력해야 합니다.');
            return;
        }

        const payload = {
            ...newTarget,
            groupId: newTarget.groupId ? Number(newTarget.groupId) : null,
        };

        const promise = api.post('/targets', payload);

        toast.promise(promise, {
            loading: 'Registering target...',
            success: () => {
                setNewTarget({ name: '', githubId: '', solvedId: '', groupId: '' });
                setShowAddForm(false);
                fetchTargets();
                fetchGroups();
                return 'Target registered successfully!';
            },
            error: (err: unknown) => getApiErrorMessage(err, 'Failed to add target')
        });
    };

    const handleDeleteTarget = async (id: number) => {
        if (!confirm('Are you sure you want to delete this target?')) return;
        try {
            await api.delete(`/targets/${id}`);
            toast.success('Target deleted');
            fetchTargets();
            fetchGroups();
        } catch (err: unknown) {
            toast.error(getApiErrorMessage(err, 'Failed to delete target'));
        }
    };

    const handleGroupsChanged = () => {
        fetchGroups();
        fetchTargets();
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

                <div className="flex items-center space-x-2">
                    <button
                        onClick={() => setShowGroupModal(true)}
                        className="flex items-center space-x-1.5 px-4 py-2.5 bg-indigo-50 hover:bg-indigo-100 text-indigo-700 font-semibold rounded-full transition-colors text-sm"
                    >
                        <FolderOpen className="h-4 w-4" />
                        <span>그룹 관리</span>
                    </button>
                    <button
                        onClick={() => setShowAddForm(!showAddForm)}
                        className="btn-primary flex items-center space-x-2"
                    >
                        <Plus className="h-4 w-4" />
                        <span>Connect Target</span>
                    </button>
                </div>
            </div>

            {/* Group Tabs */}
            {groups.length > 0 && (
                <div className="flex items-center space-x-2 overflow-x-auto pb-1 scrollbar-thin">
                    <button
                        onClick={() => setActiveTab('all')}
                        className={`flex-shrink-0 px-4 py-2 rounded-full text-sm font-semibold transition-all ${
                            activeTab === 'all'
                                ? 'bg-gray-900 text-white shadow-sm'
                                : 'bg-gray-100 text-gray-600 hover:bg-gray-200'
                        }`}
                    >
                        전체 <span className="ml-1 text-xs opacity-70">{targets.length}</span>
                    </button>
                    <button
                        onClick={() => setActiveTab('ungrouped')}
                        className={`flex-shrink-0 px-4 py-2 rounded-full text-sm font-semibold transition-all ${
                            activeTab === 'ungrouped'
                                ? 'bg-gray-900 text-white shadow-sm'
                                : 'bg-gray-100 text-gray-600 hover:bg-gray-200'
                        }`}
                    >
                        <span className="flex items-center space-x-1">
                            <Hash className="h-3 w-3" />
                            <span>미분류</span>
                            <span className="text-xs opacity-70">{targets.filter(t => !t.groupId).length}</span>
                        </span>
                    </button>
                    {groups.map((group) => {
                        const count = targets.filter(t => t.groupId === group.id).length;
                        return (
                            <button
                                key={group.id}
                                onClick={() => setActiveTab(group.id)}
                                className={`flex-shrink-0 px-4 py-2 rounded-full text-sm font-semibold transition-all ${
                                    activeTab === group.id
                                        ? 'bg-indigo-600 text-white shadow-sm'
                                        : 'bg-indigo-50 text-indigo-700 hover:bg-indigo-100'
                                }`}
                            >
                                {group.name} <span className="ml-1 text-xs opacity-70">{count}</span>
                            </button>
                        );
                    })}
                </div>
            )}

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
                                maxLength={100}
                                value={newTarget.name}
                                onChange={(e) => setNewTarget({ ...newTarget, name: e.target.value })}
                                className="w-full bg-gray-50 border border-gray-200 rounded-xl py-2.5 px-4 text-gray-900 focus:ring-2 focus:ring-green-200 focus:border-green-500 outline-none transition-all placeholder:text-gray-400"
                                placeholder="e.g. John Doe"
                            />
                        </div>

                        {/* 그룹 선택 */}
                        {groups.length > 0 && (
                            <div>
                                <label className="block text-xs font-bold uppercase text-gray-500 tracking-wider mb-1.5">
                                    소속 그룹 <span className="text-gray-400 normal-case font-medium">(선택)</span>
                                </label>
                                <select
                                    value={newTarget.groupId}
                                    onChange={(e) => setNewTarget({ ...newTarget, groupId: e.target.value })}
                                    className="w-full bg-gray-50 border border-gray-200 rounded-xl py-2.5 px-4 text-gray-900 focus:ring-2 focus:ring-green-200 focus:border-green-500 outline-none transition-all text-sm"
                                >
                                    <option value="">그룹 없음</option>
                                    {groups.map((g) => (
                                        <option key={g.id} value={String(g.id)}>{g.name}</option>
                                    ))}
                                </select>
                            </div>
                        )}

                        <p className="text-xs text-gray-400 italic">※ 최소 한 개의 ID를 입력해주세요</p>
                        <div className="grid grid-cols-2 gap-4">
                            <div>
                                <label className="block text-xs font-bold uppercase text-gray-500 tracking-wider mb-1.5">GitHub ID <span className="text-gray-400 normal-case font-medium">(선택)</span></label>
                                <input
                                    type="text"
                                    maxLength={39}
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
                                    maxLength={50}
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

            {/* Cards with AnimatePresence */}
            {filteredTargets.length === 0 ? (
                <div className="text-center py-24 card border-dashed border-2 border-gray-200 bg-gray-50/50 rounded-xl">
                    <p className="text-gray-400 text-lg font-medium mb-4">
                        {activeTab === 'all' ? 'No monitor targets yet.' : '이 그룹에 속한 타겟이 없습니다.'}
                    </p>
                    {activeTab === 'all' && !showAddForm && (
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
                <motion.div
                    className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-5"
                    layout
                >
                    <AnimatePresence mode="popLayout">
                        {filteredTargets.map((target) => (
                            <motion.div
                                key={target.id}
                                layout
                                initial={{ opacity: 0, scale: 0.9 }}
                                animate={{ opacity: 1, scale: 1 }}
                                exit={{ opacity: 0, scale: 0.9 }}
                                transition={{ duration: 0.2 }}
                            >
                                <MonitorCard
                                    {...target}
                                    onDelete={handleDeleteTarget}
                                    onEdit={(t) => setEditTarget({
                                        ...t,
                                        groupId: target.groupId ?? undefined,
                                    })}
                                />
                            </motion.div>
                        ))}
                    </AnimatePresence>
                </motion.div>
            )}

            {/* Edit Modal */}
            {editTarget && (
                <EditTargetModal
                    isOpen={!!editTarget}
                    onClose={() => setEditTarget(null)}
                    onSuccess={() => {
                        fetchTargets();
                        fetchGroups();
                    }}
                    target={editTarget}
                    groups={groups}
                />
            )}

            {/* Group Manage Modal */}
            <GroupManageModal
                isOpen={showGroupModal}
                onClose={() => setShowGroupModal(false)}
                onGroupsChanged={handleGroupsChanged}
            />
        </div>
    );
}
