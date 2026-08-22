"use client";

import { Github, Code2, Trash2, ExternalLink, Pencil, Info } from 'lucide-react';
import Link from 'next/link';

interface MonitorCardProps {
    id: number;
    name: string;
    githubId?: string;
    solvedId?: string;
    planted: boolean;
    githubPlanted: boolean;
    solvedPlanted: boolean;
    githubStatus?: 'ACTIVE' | 'INACTIVE' | 'UNKNOWN';
    solvedStatus?: 'ACTIVE' | 'INACTIVE' | 'UNKNOWN';
    onDelete: (id: number) => void;
    onEdit: (target: { id: number; name: string; githubId?: string; solvedId?: string }) => void;
}

export default function MonitorCard({ id, name, githubId, solvedId, planted, githubPlanted, solvedPlanted, githubStatus, solvedStatus, onDelete, onEdit }: MonitorCardProps) {
    return (
        <div
            className={`group relative bg-white rounded-xl border transition-all duration-200 hover:shadow-lg ${
                planted ? 'border-green-300' : 'border-gray-200 hover:border-gray-300'
            }`}
        >
            <div className="p-5">
                <div className="flex justify-between items-start mb-3">
                    <Link href={`/user/${id}`} className="flex-1">
                        <div className="flex items-center space-x-2 mb-2">
                            <h3 className="text-lg font-bold text-gray-900 group-hover:text-green-700 transition-colors">{name}</h3>
                            <ExternalLink className="h-3.5 w-3.5 text-gray-300 opacity-0 group-hover:opacity-100 transition-opacity" />
                        </div>
                        <div className="flex flex-col space-y-1">
                            {githubId && (
                                <div className="flex items-center text-gray-500 text-sm">
                                    <Github className="h-3.5 w-3.5 mr-2 text-gray-400" />
                                    <span>{githubId}</span>
                                </div>
                            )}
                            {solvedId && (
                                <div className="flex items-center text-gray-500 text-sm">
                                    <Code2 className="h-3.5 w-3.5 mr-2 text-gray-400" />
                                    <span>{solvedId}</span>
                                </div>
                            )}
                        </div>
                    </Link>

                    <div className="flex items-center space-x-1">
                        <button
                            onClick={(e) => {
                                e.preventDefault();
                                onEdit({ id, name, githubId, solvedId });
                            }}
                            className="text-gray-300 hover:text-blue-500 transition-colors p-1.5 hover:bg-blue-50 rounded-lg"
                            title="수정"
                        >
                            <Pencil className="h-4 w-4" />
                        </button>
                        <button
                            onClick={(e) => {
                                e.preventDefault();
                                onDelete(id);
                            }}
                            className="text-gray-300 hover:text-red-500 transition-colors p-1.5 hover:bg-red-50 rounded-lg"
                            title="삭제"
                        >
                            <Trash2 className="h-4 w-4" />
                        </button>
                    </div>
                </div>

                <div className="mt-4 flex items-center justify-between border-t border-gray-100 pt-3">
                    <div className="flex items-center space-x-3">
                        {githubId && (
                            <div
                                className="group/github-activity relative flex items-center space-x-1.5"
                                tabIndex={0}
                                aria-label="GitHub 활동 상태"
                                aria-describedby={`github-activity-help-${id}`}
                            >
                                <div className={`h-2 w-2 rounded-full ${githubStatus === 'UNKNOWN' ? 'bg-amber-400' : githubPlanted ? 'bg-green-500 animate-pulse' : 'bg-gray-200'}`} />
                                <span className={`text-xs font-semibold ${githubStatus === 'UNKNOWN' ? 'text-amber-600' : githubPlanted ? 'text-green-600' : 'text-gray-400'}`}>
                                    {githubStatus === 'UNKNOWN' ? 'GitHub unavailable' : 'GitHub'}
                                </span>
                                <span
                                    className="inline-flex cursor-help rounded-full text-gray-400 outline-none hover:text-green-600 focus:text-green-600"
                                    aria-hidden="true"
                                >
                                    <Info className="h-3.5 w-3.5" aria-hidden="true" />
                                </span>
                                <div
                                    id={`github-activity-help-${id}`}
                                    role="tooltip"
                                    className="pointer-events-none absolute left-0 bottom-full z-20 mb-3 w-72 rounded-xl border border-green-100 bg-white p-3.5 text-left shadow-xl opacity-0 transition-opacity group-hover/github-activity:opacity-100 group-focus/github-activity:opacity-100"
                                >
                                    <p className="mb-1.5 text-xs font-bold text-gray-900">GitHub 활동 표시 기준</p>
                                    <p className="text-[11px] leading-5 text-gray-600">
                                        public 저장소의 push, 저장소·브랜치·태그 생성, PR, PR 리뷰, 이슈 활동을 표시합니다.
                                    </p>
                                    <p className="mt-2 border-t border-gray-100 pt-2 text-[11px] leading-5 text-amber-700">
                                        private 저장소의 push는 포함되지 않으며, GitHub 잔디와 결과가 다를 수 있습니다.
                                    </p>
                                </div>
                            </div>
                        )}
                        {solvedId && (
                            <div className="flex items-center space-x-1.5">
                                <div className={`h-2 w-2 rounded-full ${solvedStatus === 'UNKNOWN' ? 'bg-amber-400' : solvedPlanted ? 'bg-blue-500 animate-pulse' : 'bg-gray-200'}`} />
                                <span className={`text-xs font-semibold ${solvedStatus === 'UNKNOWN' ? 'text-amber-600' : solvedPlanted ? 'text-blue-500' : 'text-gray-400'}`}>
                                    {solvedStatus === 'UNKNOWN' ? 'BOJ unavailable' : 'BOJ'}
                                </span>
                            </div>
                        )}
                    </div>

                    <div>
                        <div className={`inline-flex items-center gap-1.5 rounded-full px-2.5 py-1 text-xs font-bold ${
                            githubStatus === 'UNKNOWN' || solvedStatus === 'UNKNOWN'
                                ? 'text-amber-600 bg-amber-50'
                                : planted
                                    ? 'text-green-700 bg-green-50'
                                    : 'text-gray-400 bg-gray-50'
                        }`}>
                            <span>
                                {githubStatus === 'UNKNOWN' || solvedStatus === 'UNKNOWN'
                                    ? 'Status partial'
                                    : planted
                                        ? 'Active Today'
                                        : 'No Activity'}
                            </span>
                        </div>
                    </div>
                </div>
            </div>
        </div>
    );
}
