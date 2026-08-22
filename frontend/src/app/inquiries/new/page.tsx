"use client";

import { FormEvent, useEffect, useState } from 'react';
import { useRouter } from 'next/navigation';
import { ArrowLeft, Send } from 'lucide-react';
import { toast } from 'sonner';
import api, { getApiErrorMessage, isAuthenticated } from '@/lib/api';

export default function NewInquiryPage() {
    const router = useRouter();
    const [title, setTitle] = useState('');
    const [content, setContent] = useState('');
    const [submitting, setSubmitting] = useState(false);

    useEffect(() => {
        if (!isAuthenticated()) router.push('/login');
    }, [router]);

    const handleSubmit = async (event: FormEvent<HTMLFormElement>) => {
        event.preventDefault();
        const trimmedTitle = title.trim();
        const trimmedContent = content.trim();

        if (!trimmedTitle || !trimmedContent) {
            toast.warning('문의 제목과 내용을 모두 입력해주세요.');
            return;
        }

        try {
            setSubmitting(true);
            await api.post('/inquiries', { title: trimmedTitle, content: trimmedContent });
            toast.success('문의가 접수되었습니다.');
            router.push('/inquiries');
        } catch (error: unknown) {
            toast.error(getApiErrorMessage(error, '문의 접수에 실패했습니다.'));
        } finally {
            setSubmitting(false);
        }
    };

    return (
        <div className="mx-auto max-w-3xl py-6">
            <button
                type="button"
                onClick={() => router.push('/inquiries')}
                className="mb-5 inline-flex items-center gap-2 text-sm font-semibold text-gray-500 transition-colors hover:text-green-700"
            >
                <ArrowLeft className="h-4 w-4" /> 문의 내역으로 돌아가기
            </button>

            <div className="card p-6 sm:p-8">
                <div className="mb-7">
                    <p className="mb-2 text-xs font-bold uppercase tracking-wider text-green-700">Support</p>
                    <h1 className="text-2xl font-extrabold text-gray-900">문의하기</h1>
                    <p className="mt-2 text-sm text-gray-500">문제 상황을 자세히 적어주시면 확인 후 답변드리겠습니다.</p>
                </div>

                <form onSubmit={handleSubmit} className="space-y-5">
                    <div>
                        <label htmlFor="inquiry-title" className="mb-2 block text-sm font-bold text-gray-700">문의 제목</label>
                        <input
                            id="inquiry-title"
                            required
                            maxLength={100}
                            value={title}
                            onChange={(event) => setTitle(event.target.value)}
                            placeholder="문의 제목을 입력해주세요."
                            className="w-full rounded-xl border border-gray-200 bg-gray-50 px-4 py-3 text-sm text-gray-900 outline-none transition-all placeholder:text-gray-400 focus:border-green-500 focus:ring-2 focus:ring-green-100"
                        />
                    </div>
                    <div>
                        <label htmlFor="inquiry-content" className="mb-2 block text-sm font-bold text-gray-700">문의 내용</label>
                        <textarea
                            id="inquiry-content"
                            required
                            maxLength={5000}
                            rows={10}
                            value={content}
                            onChange={(event) => setContent(event.target.value)}
                            placeholder="어떤 문제가 있었는지 자세히 적어주세요."
                            className="w-full resize-y rounded-xl border border-gray-200 bg-gray-50 px-4 py-3 text-sm leading-6 text-gray-900 outline-none transition-all placeholder:text-gray-400 focus:border-green-500 focus:ring-2 focus:ring-green-100"
                        />
                        <p className="mt-2 text-right text-xs text-gray-400">{content.length}/5000</p>
                    </div>
                    <div className="flex flex-col-reverse gap-3 pt-2 sm:flex-row sm:justify-end">
                        <button
                            type="button"
                            onClick={() => router.push('/inquiries')}
                            className="rounded-full bg-gray-100 px-6 py-3 text-sm font-bold text-gray-600 transition-colors hover:bg-gray-200"
                        >
                            취소
                        </button>
                        <button type="submit" disabled={submitting} className="btn-primary inline-flex items-center justify-center gap-2 disabled:cursor-not-allowed disabled:opacity-60">
                            <Send className="h-4 w-4" /> {submitting ? '접수 중...' : '문의 접수'}
                        </button>
                    </div>
                </form>
            </div>
        </div>
    );
}
