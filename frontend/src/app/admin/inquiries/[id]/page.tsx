"use client";

import Link from 'next/link';
import { useCallback, useEffect, useRef, useState } from 'react';
import { useParams, useRouter } from 'next/navigation';
import { ArrowLeft } from 'lucide-react';
import { toast } from 'sonner';
import InquiryChat from '@/components/InquiryChat';
import api, { getApiErrorMessage, isAuthenticated } from '@/lib/api';

type InquiryStatus = 'RECEIVED' | 'IN_PROGRESS' | 'ANSWERED' | 'RESOLVED';

interface Inquiry {
    id: number;
    userEmail?: string | null;
    title: string;
    content: string;
    status: InquiryStatus;
}

const statusLabels: Record<InquiryStatus, string> = {
    RECEIVED: '접수',
    IN_PROGRESS: '확인 중',
    ANSWERED: '답변 완료',
    RESOLVED: '해결',
};

export default function AdminInquiryDetailPage() {
    const params = useParams<{ id: string }>();
    const router = useRouter();
    const inquiryId = Number(params.id);
    const [inquiry, setInquiry] = useState<Inquiry | null>(null);
    const [loading, setLoading] = useState(true);
    const [savingStatus, setSavingStatus] = useState(false);
    const inquiryRequestIdRef = useRef(0);
    const inquiryControllerRef = useRef<AbortController | null>(null);

    const loadInquiry = useCallback(async (showLoading = false) => {
        const requestId = ++inquiryRequestIdRef.current;
        inquiryControllerRef.current?.abort();
        const controller = new AbortController();
        inquiryControllerRef.current = controller;
        if (showLoading) setLoading(true);

        try {
            const response = await api.get<Inquiry>(`/admin/inquiries/${inquiryId}`, { signal: controller.signal });
            if (requestId !== inquiryRequestIdRef.current || controller.signal.aborted) return;
            setInquiry(response.data);
        } catch (error: unknown) {
            if (controller.signal.aborted || requestId !== inquiryRequestIdRef.current) return;
            throw error;
        } finally {
            if (requestId === inquiryRequestIdRef.current) {
                inquiryControllerRef.current = null;
                if (showLoading) setLoading(false);
            }
        }
    }, [inquiryId]);

    const refreshInquiry = useCallback(async () => {
        try {
            await loadInquiry();
        } catch {
            // 다음 polling에서 다시 시도합니다.
        }
    }, [loadInquiry]);

    const handleStatusChange = useCallback((status: InquiryStatus) => {
        setInquiry((current) => {
            if (!current || current.status === status) return current;
            return { ...current, status };
        });
    }, []);

    useEffect(() => {
        if (!isAuthenticated()) {
            router.push('/login');
            return;
        }
        if (!Number.isInteger(inquiryId) || inquiryId <= 0) {
            router.push('/admin/inquiries');
            return;
        }

        const loadTimer = window.setTimeout(() => {
            void loadInquiry(true)
                .catch((error: unknown) => {
                    toast.error(getApiErrorMessage(error, '문의를 불러오지 못했습니다.'));
                    router.push('/admin/inquiries');
                });
        }, 0);

        return () => {
            window.clearTimeout(loadTimer);
            inquiryRequestIdRef.current += 1;
            inquiryControllerRef.current?.abort();
        };
    }, [inquiryId, loadInquiry, router]);

    const updateStatus = async (status: InquiryStatus) => {
        if (!inquiry) return;
        try {
            setSavingStatus(true);
            const response = await api.patch<Inquiry>(`/admin/inquiries/${inquiry.id}/status`, { status });
            setInquiry(response.data);
            toast.success('문의 상태가 변경되었습니다.');
        } catch (error: unknown) {
            toast.error(getApiErrorMessage(error, '문의 상태 변경에 실패했습니다.'));
        } finally {
            setSavingStatus(false);
        }
    };

    if (loading) return <div className="mx-auto max-w-4xl py-10 text-center text-sm text-gray-500">문의를 불러오는 중입니다.</div>;
    if (!inquiry) return null;

    return (
        <div className="mx-auto max-w-4xl space-y-5 py-6">
            <Link href="/admin/inquiries" className="inline-flex items-center gap-2 text-sm font-semibold text-gray-500 hover:text-blue-700">
                <ArrowLeft className="h-4 w-4" /> 문의 목록으로 돌아가기
            </Link>

            <div className="card p-5 sm:p-6">
                <div className="flex flex-col justify-between gap-4 sm:flex-row sm:items-start">
                    <div>
                        <p className="mb-2 text-xs font-semibold text-gray-500">{inquiry.userEmail || '이메일 없음'}</p>
                        <h1 className="text-2xl font-extrabold tracking-tight text-gray-900">{inquiry.title}</h1>
                    </div>
                    <select
                        value={inquiry.status}
                        disabled={savingStatus}
                        onChange={(event) => void updateStatus(event.target.value as InquiryStatus)}
                        className="rounded-lg border border-gray-200 bg-gray-50 px-3 py-2 text-xs font-bold text-gray-700 outline-none focus:border-blue-500 focus:ring-2 focus:ring-blue-100"
                        aria-label="문의 상태"
                    >
                        {(Object.keys(statusLabels) as InquiryStatus[]).map((status) => (
                            <option key={status} value={status} disabled={status === 'ANSWERED'}>
                                {status === 'ANSWERED' ? '답변 완료 (답변 작성 시 자동)' : statusLabels[status]}
                            </option>
                        ))}
                    </select>
                </div>
                <p className="mt-4 whitespace-pre-wrap border-t border-gray-100 pt-4 text-sm leading-6 text-gray-700">{inquiry.content}</p>
            </div>

            <InquiryChat
                key={inquiry.id}
                inquiryId={inquiry.id}
                viewerRole="ADMIN"
                status={inquiry.status}
                onStatusChange={handleStatusChange}
                onConversationChange={refreshInquiry}
            />
        </div>
    );
}
