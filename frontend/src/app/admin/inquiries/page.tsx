"use client";

import { useCallback, useEffect, useState } from 'react';
import Link from 'next/link';
import { useRouter } from 'next/navigation';
import { MessageSquareText, ShieldAlert } from 'lucide-react';
import { toast } from 'sonner';
import api, { getApiErrorMessage, isAuthenticated } from '@/lib/api';

type InquiryStatus = 'RECEIVED' | 'IN_PROGRESS' | 'ANSWERED' | 'RESOLVED';

interface Inquiry {
    id: number;
    userEmail?: string | null;
    title: string;
    content: string;
    status: InquiryStatus;
    createdAt: string;
}

const statusLabels: Record<InquiryStatus, string> = {
    RECEIVED: '접수',
    IN_PROGRESS: '확인 중',
    ANSWERED: '답변 완료',
    RESOLVED: '해결',
};

const formatDate = (value: string) => new Intl.DateTimeFormat('ko-KR', {
    dateStyle: 'medium',
    timeStyle: 'short',
}).format(new Date(value));

export default function AdminInquiriesPage() {
    const router = useRouter();
    const [inquiries, setInquiries] = useState<Inquiry[]>([]);
    const [loading, setLoading] = useState(true);
    const [savingId, setSavingId] = useState<number | null>(null);

    const loadInquiries = useCallback(async () => {
        try {
            const response = await api.get<Inquiry[]>('/admin/inquiries');
            setInquiries(response.data);
        } catch (error: unknown) {
            if (error && typeof error === 'object' && 'response' in error
                && (error as { response?: { status?: number } }).response?.status === 403) {
                toast.error('관리자만 접근할 수 있습니다.');
                router.push('/');
                return;
            }
            toast.error(getApiErrorMessage(error, '문의 목록을 불러오지 못했습니다.'));
        } finally {
            setLoading(false);
        }
    }, [router]);

    useEffect(() => {
        if (!isAuthenticated()) {
            router.push('/login');
            return;
        }

        const loadTimer = window.setTimeout(() => void loadInquiries(), 0);
        return () => window.clearTimeout(loadTimer);
    }, [loadInquiries, router]);

    const updateStatus = async (inquiry: Inquiry, status: InquiryStatus) => {
        try {
            setSavingId(inquiry.id);
            await api.patch(`/admin/inquiries/${inquiry.id}/status`, { status });
            setInquiries((current) => current.map((item) => item.id === inquiry.id ? { ...item, status } : item));
            toast.success('문의 상태가 변경되었습니다.');
        } catch (error: unknown) {
            toast.error(getApiErrorMessage(error, '문의 상태 변경에 실패했습니다.'));
        } finally {
            setSavingId(null);
        }
    };

    return (
        <div className="mx-auto max-w-5xl space-y-6 py-6">
            <div>
                <p className="mb-2 text-xs font-bold uppercase tracking-wider text-blue-700">Admin Console</p>
                <h1 className="text-3xl font-extrabold tracking-tight text-gray-900">문의 관리</h1>
                <p className="mt-2 text-sm text-gray-500">접수된 문의를 확인하고 답변을 작성할 수 있습니다.</p>
            </div>

            {loading ? (
                <div className="card p-8 text-center text-sm text-gray-500">문의 목록을 불러오는 중입니다.</div>
            ) : inquiries.length === 0 ? (
                <div className="card p-12 text-center">
                    <MessageSquareText className="mx-auto mb-4 h-10 w-10 text-gray-300" />
                    <p className="font-semibold text-gray-700">접수된 문의가 없습니다.</p>
                </div>
            ) : (
                <div className="space-y-5">
                    {inquiries.map((inquiry) => (
                        <article key={inquiry.id} className="card p-5 sm:p-6">
                            <div className="flex flex-col justify-between gap-4 border-b border-gray-100 pb-4 sm:flex-row sm:items-start">
                                <div>
                                    <div className="mb-2 flex flex-wrap items-center gap-2 text-xs text-gray-400">
                                        <span className="font-semibold text-gray-600">{inquiry.userEmail || '이메일 없음'}</span>
                                        <span>·</span>
                                        <span>{formatDate(inquiry.createdAt)}</span>
                                    </div>
                                    <Link href={`/admin/inquiries/${inquiry.id}`} className="text-lg font-bold text-gray-900 hover:text-blue-700 hover:underline">
                                        {inquiry.title}
                                    </Link>
                                </div>
                                <div className="flex items-center gap-3">
                                <Link href={`/admin/inquiries/${inquiry.id}`} className="text-xs font-bold text-blue-700 hover:underline">
                                    대화 열기
                                </Link>
                                <select
                                    value={inquiry.status}
                                    disabled={savingId === inquiry.id}
                                    onChange={(event) => void updateStatus(inquiry, event.target.value as InquiryStatus)}
                                    className="rounded-lg border border-gray-200 bg-gray-50 px-3 py-2 text-xs font-bold text-gray-700 outline-none focus:border-blue-500 focus:ring-2 focus:ring-blue-100"
                                    aria-label={`${inquiry.title} 상태`}
                                >
                                    {(Object.keys(statusLabels) as InquiryStatus[]).map((status) => (
                                        <option key={status} value={status} disabled={status === 'ANSWERED'}>
                                            {status === 'ANSWERED' ? '답변 완료 (답변 작성 시 자동)' : statusLabels[status]}
                                        </option>
                                    ))}
                                </select>
                                </div>
                            </div>

                            <p className="mt-4 whitespace-pre-wrap text-sm leading-6 text-gray-700">{inquiry.content}</p>

                            <div className="mt-5 flex justify-end">
                                <Link
                                    href={`/admin/inquiries/${inquiry.id}`}
                                    className="rounded-full bg-blue-600 px-4 py-2 text-xs font-bold text-white transition-colors hover:bg-blue-700"
                                >
                                    대화에서 답변하기
                                </Link>
                            </div>
                        </article>
                    ))}
                </div>
            )}

            <div className="flex items-start gap-2 rounded-xl border border-amber-100 bg-amber-50 p-4 text-xs leading-5 text-amber-800">
                <ShieldAlert className="mt-0.5 h-4 w-4 shrink-0" aria-hidden="true" />
                <p>이 화면은 관리자 권한이 있는 계정만 사용할 수 있습니다.</p>
            </div>
        </div>
    );
}
