"use client";

import Link from 'next/link';
import { useEffect, useState } from 'react';
import { useRouter } from 'next/navigation';
import { MessageCircle, Plus, ChevronRight } from 'lucide-react';
import { toast } from 'sonner';
import api, { getApiErrorMessage, isAuthenticated } from '@/lib/api';

type InquiryStatus = 'RECEIVED' | 'IN_PROGRESS' | 'ANSWERED' | 'RESOLVED';

interface Inquiry {
    id: number;
    title: string;
    content: string;
    status: InquiryStatus;
    adminAnswer?: string | null;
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

export default function InquiriesPage() {
    const router = useRouter();
    const [inquiries, setInquiries] = useState<Inquiry[]>([]);
    const [loading, setLoading] = useState(true);

    useEffect(() => {
        if (!isAuthenticated()) {
            router.push('/login');
            return;
        }

        const load = async () => {
            try {
                const response = await api.get<Inquiry[]>('/inquiries');
                setInquiries(response.data);
            } catch (error: unknown) {
                toast.error(getApiErrorMessage(error, '문의 목록을 불러오지 못했습니다.'));
            } finally {
                setLoading(false);
            }
        };

        void load();
    }, [router]);

    return (
        <div className="mx-auto max-w-4xl space-y-6 py-6">
            <div className="flex flex-col justify-between gap-4 sm:flex-row sm:items-end">
                <div>
                    <p className="mb-2 text-xs font-bold uppercase tracking-wider text-green-700">Support</p>
                    <h1 className="text-3xl font-extrabold tracking-tight text-gray-900">문의 내역</h1>
                    <p className="mt-2 text-sm text-gray-500">서비스 이용 중 궁금한 점이나 문제가 있으면 문의해주세요.</p>
                </div>
                <Link href="/inquiries/new" className="btn-primary inline-flex items-center justify-center gap-2">
                    <Plus className="h-4 w-4" /> 문의 작성
                </Link>
            </div>

            {loading ? (
                <div className="card p-8 text-center text-sm text-gray-500">문의 내역을 불러오는 중입니다.</div>
            ) : inquiries.length === 0 ? (
                <div className="card border-dashed p-12 text-center">
                    <MessageCircle className="mx-auto mb-4 h-10 w-10 text-gray-300" />
                    <p className="font-semibold text-gray-700">아직 문의 내역이 없습니다.</p>
                    <p className="mt-2 text-sm text-gray-400">문제가 있다면 문의를 남겨주세요.</p>
                </div>
            ) : (
                <div className="space-y-4">
                    {inquiries.map((inquiry) => (
                        <article key={inquiry.id} className="card p-5 sm:p-6">
                            <div className="flex flex-col justify-between gap-3 sm:flex-row sm:items-start">
                                <div>
                                    <div className="mb-2 flex flex-wrap items-center gap-2">
                                        <span className="rounded-full bg-gray-100 px-2.5 py-1 text-xs font-bold text-gray-600">
                                            {statusLabels[inquiry.status]}
                                        </span>
                                        <span className="text-xs text-gray-400">{formatDate(inquiry.createdAt)}</span>
                                    </div>
                                    <Link href={`/inquiries/${inquiry.id}`} className="text-lg font-bold text-gray-900 hover:text-green-700 hover:underline">
                                        {inquiry.title}
                                    </Link>
                                </div>
                                <Link href={`/inquiries/${inquiry.id}`} aria-label={`${inquiry.title} 대화 보기`} className="hidden items-center gap-1 text-xs font-bold text-green-700 hover:underline sm:flex">
                                    대화 보기 <ChevronRight className="h-4 w-4" aria-hidden="true" />
                                </Link>
                            </div>
                            <p className="mt-4 whitespace-pre-wrap text-sm leading-6 text-gray-600">{inquiry.content}</p>
                            {inquiry.adminAnswer && (
                                <div className="mt-5 rounded-xl border border-blue-100 bg-blue-50/60 p-4">
                                    <p className="mb-2 text-xs font-bold text-blue-700">최근 관리자 답변</p>
                                    <p className="whitespace-pre-wrap text-sm leading-6 text-gray-700">{inquiry.adminAnswer}</p>
                                </div>
                            )}
                        </article>
                    ))}
                </div>
            )}
        </div>
    );
}
