"use client";

import { useCallback, useState, useEffect, useRef } from 'react';
import { X, Plus, Pencil, Trash2, Loader2, FolderOpen, Check } from 'lucide-react';
import api, { getApiErrorMessage } from '@/lib/api';
import { toast } from 'sonner';

interface Group {
    id: number;
    name: string;
    targetCount: number;
}

interface GroupManageModalProps {
    isOpen: boolean;
    onClose: () => void;
    onGroupsChanged: () => void;
}

export default function GroupManageModal({ isOpen, onClose, onGroupsChanged }: GroupManageModalProps) {
    const [groups, setGroups] = useState<Group[]>([]);
    const [loading, setLoading] = useState(false);
    const [newGroupName, setNewGroupName] = useState('');
    const [creating, setCreating] = useState(false);
    const [editingId, setEditingId] = useState<number | null>(null);
    const [editingName, setEditingName] = useState('');
    const backdropRef = useRef<HTMLDivElement>(null);
    const newGroupInputRef = useRef<HTMLInputElement>(null);

    const fetchGroups = useCallback(async () => {
        setLoading(true);
        try {
            const res = await api.get('/groups');
            setGroups(res.data);
        } catch {
            toast.error('그룹 목록 조회에 실패했습니다.');
        } finally {
            setLoading(false);
        }
    }, []);

    useEffect(() => {
        if (!isOpen) return;

        const loadTimer = window.setTimeout(() => void fetchGroups(), 0);
        const focusTimer = window.setTimeout(() => newGroupInputRef.current?.focus(), 100);
        return () => {
            window.clearTimeout(loadTimer);
            window.clearTimeout(focusTimer);
        };
    }, [fetchGroups, isOpen]);

    // ESC 키로 닫기
    useEffect(() => {
        const handleEsc = (e: KeyboardEvent) => {
            if (e.key === 'Escape' && isOpen) onClose();
        };
        window.addEventListener('keydown', handleEsc);
        return () => window.removeEventListener('keydown', handleEsc);
    }, [isOpen, onClose]);

    const handleCreate = async (e: React.FormEvent) => {
        e.preventDefault();
        if (!newGroupName.trim()) return;

        setCreating(true);
        try {
            await api.post('/groups', { name: newGroupName.trim() });
            toast.success('그룹이 생성되었습니다.');
            setNewGroupName('');
            fetchGroups();
            onGroupsChanged();
        } catch (err: unknown) {
            toast.error(getApiErrorMessage(err, '그룹 생성에 실패했습니다.'));
        } finally {
            setCreating(false);
        }
    };

    const handleUpdate = async (id: number) => {
        if (!editingName.trim()) return;
        try {
            await api.put(`/groups/${id}`, { name: editingName.trim() });
            toast.success('그룹 이름이 수정되었습니다.');
            setEditingId(null);
            fetchGroups();
            onGroupsChanged();
        } catch (err: unknown) {
            toast.error(getApiErrorMessage(err, '그룹 수정에 실패했습니다.'));
        }
    };

    const handleDelete = async (id: number, name: string) => {
        if (!confirm(`"${name}" 그룹을 삭제하시겠습니까?\n(소속된 타겟은 삭제되지 않고 '그룹 없음' 상태가 됩니다.)`)) return;
        try {
            await api.delete(`/groups/${id}`);
            toast.success('그룹이 삭제되었습니다.');
            fetchGroups();
            onGroupsChanged();
        } catch (err: unknown) {
            toast.error(getApiErrorMessage(err, '그룹 삭제에 실패했습니다.'));
        }
    };

    const handleBackdropClick = (e: React.MouseEvent) => {
        if (e.target === backdropRef.current) onClose();
    };

    if (!isOpen) return null;

    return (
        <div
            ref={backdropRef}
            onClick={handleBackdropClick}
            className="fixed inset-0 z-50 flex items-center justify-center bg-black/40 backdrop-blur-sm animate-fadeIn"
        >
            <div className="bg-white rounded-2xl shadow-2xl w-full max-w-md mx-4 overflow-hidden animate-slideUp">
                {/* Header */}
                <div className="flex items-center justify-between bg-indigo-50 px-6 py-4 border-b border-indigo-100">
                    <div className="flex items-center space-x-2">
                        <FolderOpen className="h-5 w-5 text-indigo-600" />
                        <h2 className="text-lg font-bold text-gray-900">그룹 관리</h2>
                    </div>
                    <button
                        onClick={onClose}
                        className="p-1.5 rounded-lg text-gray-400 hover:text-gray-600 hover:bg-gray-100 transition-colors"
                    >
                        <X className="h-5 w-5" />
                    </button>
                </div>

                <div className="p-6 space-y-5">
                    {/* Create Form */}
                    <form onSubmit={handleCreate} className="flex space-x-2">
                        <input
                            ref={newGroupInputRef}
                            type="text"
                            value={newGroupName}
                            onChange={(e) => setNewGroupName(e.target.value)}
                            className="flex-1 bg-gray-50 border border-gray-200 rounded-xl py-2.5 px-4 text-gray-900 focus:ring-2 focus:ring-indigo-200 focus:border-indigo-500 outline-none transition-all placeholder:text-gray-400 text-sm"
                            placeholder="새 그룹 이름 (예: 알고리즘 스터디)"
                            maxLength={50}
                        />
                        <button
                            type="submit"
                            disabled={creating || !newGroupName.trim()}
                            className="px-4 py-2.5 bg-indigo-600 hover:bg-indigo-700 text-white font-semibold rounded-xl transition-colors disabled:opacity-50 flex items-center space-x-1 text-sm"
                        >
                            {creating ? (
                                <Loader2 className="h-4 w-4 animate-spin" />
                            ) : (
                                <>
                                    <Plus className="h-4 w-4" />
                                    <span>추가</span>
                                </>
                            )}
                        </button>
                    </form>

                    {/* Group List */}
                    <div className="space-y-2 max-h-60 overflow-y-auto">
                        {loading ? (
                            <div className="text-center py-8 text-gray-400 text-sm">로딩 중...</div>
                        ) : groups.length === 0 ? (
                            <div className="text-center py-8 text-gray-400 text-sm">
                                아직 생성된 그룹이 없습니다.
                            </div>
                        ) : (
                            groups.map((group) => (
                                <div
                                    key={group.id}
                                    className="flex items-center justify-between bg-gray-50 rounded-xl px-4 py-3 group/item hover:bg-gray-100 transition-colors"
                                >
                                    {editingId === group.id ? (
                                        <div className="flex items-center space-x-2 flex-1 mr-2">
                                            <input
                                                type="text"
                                                value={editingName}
                                                onChange={(e) => setEditingName(e.target.value)}
                                                onKeyDown={(e) => {
                                                    if (e.key === 'Enter') handleUpdate(group.id);
                                                    if (e.key === 'Escape') setEditingId(null);
                                                }}
                                                className="flex-1 bg-white border border-indigo-300 rounded-lg py-1.5 px-3 text-gray-900 focus:ring-2 focus:ring-indigo-200 outline-none text-sm"
                                                autoFocus
                                                maxLength={50}
                                            />
                                            <button
                                                onClick={() => handleUpdate(group.id)}
                                                className="p-1.5 text-indigo-600 hover:bg-indigo-100 rounded-lg transition-colors"
                                            >
                                                <Check className="h-4 w-4" />
                                            </button>
                                            <button
                                                onClick={() => setEditingId(null)}
                                                className="p-1.5 text-gray-400 hover:bg-gray-200 rounded-lg transition-colors"
                                            >
                                                <X className="h-4 w-4" />
                                            </button>
                                        </div>
                                    ) : (
                                        <>
                                            <div className="flex items-center space-x-2 flex-1">
                                                <span className="text-sm font-semibold text-gray-800">{group.name}</span>
                                                <span className="text-xs text-gray-400 bg-gray-200 px-2 py-0.5 rounded-full">
                                                    {group.targetCount}명
                                                </span>
                                            </div>
                                            <div className="flex items-center space-x-1 opacity-0 group-hover/item:opacity-100 transition-opacity">
                                                <button
                                                    onClick={() => {
                                                        setEditingId(group.id);
                                                        setEditingName(group.name);
                                                    }}
                                                    className="p-1.5 text-gray-400 hover:text-blue-500 hover:bg-blue-50 rounded-lg transition-colors"
                                                    title="이름 수정"
                                                >
                                                    <Pencil className="h-3.5 w-3.5" />
                                                </button>
                                                <button
                                                    onClick={() => handleDelete(group.id, group.name)}
                                                    className="p-1.5 text-gray-400 hover:text-red-500 hover:bg-red-50 rounded-lg transition-colors"
                                                    title="삭제"
                                                >
                                                    <Trash2 className="h-3.5 w-3.5" />
                                                </button>
                                            </div>
                                        </>
                                    )}
                                </div>
                            ))
                        )}
                    </div>
                </div>
            </div>
        </div>
    );
}
