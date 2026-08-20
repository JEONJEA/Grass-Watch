"use client";

import { useState, useEffect, useRef } from 'react';
import { X, Pencil, Loader2 } from 'lucide-react';
import api, { getApiErrorMessage } from '@/lib/api';
import { toast } from 'sonner';

interface Group {
    id: number;
    name: string;
}

interface EditTargetModalProps {
    isOpen: boolean;
    onClose: () => void;
    onSuccess: () => void;
    target: {
        id: number;
        name: string;
        githubId?: string;
        solvedId?: string;
        groupId?: number;
    };
    groups: Group[];
}

export default function EditTargetModal({ isOpen, onClose, onSuccess, target, groups }: EditTargetModalProps) {
    const [form, setForm] = useState({
        name: target.name || '',
        githubId: target.githubId || '',
        solvedId: target.solvedId || '',
        groupId: target.groupId ? String(target.groupId) : '',
    });
    const [saving, setSaving] = useState(false);
    const backdropRef = useRef<HTMLDivElement>(null);
    const nameInputRef = useRef<HTMLInputElement>(null);

    useEffect(() => {
        if (isOpen) {
            const focusTimer = window.setTimeout(() => nameInputRef.current?.focus(), 100);
            return () => window.clearTimeout(focusTimer);
        }
    }, [isOpen]);

    // ESC 키로 닫기
    useEffect(() => {
        const handleEsc = (e: KeyboardEvent) => {
            if (e.key === 'Escape' && isOpen) onClose();
        };
        window.addEventListener('keydown', handleEsc);
        return () => window.removeEventListener('keydown', handleEsc);
    }, [isOpen, onClose]);

    const handleSubmit = async (e: React.FormEvent) => {
        e.preventDefault();

        if (!form.githubId.trim() && !form.solvedId.trim()) {
            toast.warning('GitHub ID 또는 Solved.ac ID 중 적어도 하나는 입력해야 합니다.');
            return;
        }

        setSaving(true);

        try {
            const payload = {
                ...form,
                groupId: form.groupId ? Number(form.groupId) : null,
            };
            await api.put(`/targets/${target.id}`, payload);
            toast.success('대상 정보가 수정되었습니다.');
            onSuccess();
            onClose();
        } catch (err: unknown) {
            toast.error(getApiErrorMessage(err, '수정에 실패했습니다.'));
        } finally {
            setSaving(false);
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
                <div className="flex items-center justify-between bg-green-50 px-6 py-4 border-b border-green-100">
                    <div className="flex items-center space-x-2">
                        <Pencil className="h-5 w-5 text-green-700" />
                        <h2 className="text-lg font-bold text-gray-900">타겟 정보 수정</h2>
                    </div>
                    <button
                        onClick={onClose}
                        className="p-1.5 rounded-lg text-gray-400 hover:text-gray-600 hover:bg-gray-100 transition-colors"
                    >
                        <X className="h-5 w-5" />
                    </button>
                </div>

                {/* Form */}
                <form onSubmit={handleSubmit} className="p-6 space-y-5">
                    <div>
                        <label className="block text-xs font-bold uppercase text-gray-500 tracking-wider mb-1.5">
                            이름
                        </label>
                        <input
                            ref={nameInputRef}
                            type="text"
                            required
                            maxLength={100}
                            value={form.name}
                            onChange={(e) => setForm({ ...form, name: e.target.value })}
                            className="w-full bg-gray-50 border border-gray-200 rounded-xl py-2.5 px-4 text-gray-900 focus:ring-2 focus:ring-green-200 focus:border-green-500 outline-none transition-all placeholder:text-gray-400"
                            placeholder="e.g. John Doe"
                        />
                    </div>

                    <p className="text-xs text-gray-400 italic">※ 최소 한 개의 ID를 입력해주세요</p>

                    {/* 그룹 선택 */}
                    <div>
                        <label className="block text-xs font-bold uppercase text-gray-500 tracking-wider mb-1.5">
                            소속 그룹 <span className="text-gray-400 normal-case font-medium">(선택)</span>
                        </label>
                        <select
                            value={form.groupId}
                            onChange={(e) => setForm({ ...form, groupId: e.target.value })}
                            className="w-full bg-gray-50 border border-gray-200 rounded-xl py-2.5 px-4 text-gray-900 focus:ring-2 focus:ring-green-200 focus:border-green-500 outline-none transition-all text-sm"
                        >
                            <option value="">그룹 없음</option>
                            {groups.map((g) => (
                                <option key={g.id} value={String(g.id)}>{g.name}</option>
                            ))}
                        </select>
                    </div>

                    <div className="grid grid-cols-2 gap-4">
                        <div>
                            <label className="block text-xs font-bold uppercase text-gray-500 tracking-wider mb-1.5">
                                GitHub ID <span className="text-gray-400 normal-case font-medium">(선택)</span>
                            </label>
                            <input
                                type="text"
                                maxLength={39}
                                value={form.githubId}
                                onChange={(e) => setForm({ ...form, githubId: e.target.value })}
                                className="w-full bg-gray-50 border border-gray-200 rounded-xl py-2.5 px-4 text-gray-900 focus:ring-2 focus:ring-green-200 focus:border-green-500 outline-none transition-all placeholder:text-gray-400"
                                placeholder="github_id"
                            />
                        </div>
                        <div>
                            <label className="block text-xs font-bold uppercase text-gray-500 tracking-wider mb-1.5">
                                Solved.ac ID <span className="text-gray-400 normal-case font-medium">(선택)</span>
                            </label>
                            <input
                                type="text"
                                maxLength={50}
                                value={form.solvedId}
                                onChange={(e) => setForm({ ...form, solvedId: e.target.value.trim() })}
                                className="w-full bg-gray-50 border border-gray-200 rounded-xl py-2.5 px-4 text-gray-900 focus:ring-2 focus:ring-green-200 focus:border-green-500 outline-none transition-all placeholder:text-gray-400"
                                placeholder="solved_id"
                            />
                        </div>
                    </div>

                    <div className="flex space-x-3 pt-2">
                        <button
                            type="submit"
                            disabled={saving}
                            className="flex-1 btn-primary flex items-center justify-center space-x-2 disabled:opacity-60"
                        >
                            {saving ? (
                                <>
                                    <Loader2 className="h-4 w-4 animate-spin" />
                                    <span>저장 중...</span>
                                </>
                            ) : (
                                <span>저장하기</span>
                            )}
                        </button>
                        <button
                            type="button"
                            onClick={onClose}
                            disabled={saving}
                            className="px-5 bg-gray-100 hover:bg-gray-200 text-gray-600 font-semibold rounded-full transition-colors disabled:opacity-60"
                        >
                            취소
                        </button>
                    </div>
                </form>
            </div>
        </div>
    );
}
