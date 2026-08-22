"use client";

import { FormEvent, useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { Loader2, MessageCircle, Send } from 'lucide-react';
import { toast } from 'sonner';
import api, { getApiErrorMessage } from '@/lib/api';

type ViewerRole = 'USER' | 'ADMIN';
type MessageRole = 'USER' | 'ADMIN';
type InquiryStatus = 'RECEIVED' | 'IN_PROGRESS' | 'ANSWERED' | 'RESOLVED';
type LoadMode = 'initial' | 'poll' | 'older';

interface InquiryMessage {
    id: number;
    senderRole: MessageRole;
    content: string;
    createdAt: string;
}

interface ConversationResponse {
    status: InquiryStatus;
    messages: InquiryMessage[];
    hasOlderMessages: boolean;
}

interface InquiryChatProps {
    inquiryId: number;
    viewerRole: ViewerRole;
    status: InquiryStatus;
    onStatusChange?: (status: InquiryStatus) => void;
    onConversationChange?: () => Promise<void>;
}

const PAGE_SIZE = 50;

const formatDate = (value: string) => new Intl.DateTimeFormat('ko-KR', {
    dateStyle: 'medium',
    timeStyle: 'short',
}).format(new Date(value));

export default function InquiryChat({
    inquiryId,
    viewerRole,
    status,
    onStatusChange,
    onConversationChange,
}: InquiryChatProps) {
    const [messages, setMessages] = useState<InquiryMessage[]>([]);
    const [draft, setDraft] = useState('');
    const [loading, setLoading] = useState(true);
    const [loadingOlder, setLoadingOlder] = useState(false);
    const [sending, setSending] = useState(false);
    const [error, setError] = useState('');
    const [hasOlderMessages, setHasOlderMessages] = useState(false);
    const bottomRef = useRef<HTMLDivElement>(null);
    const newestMessageIdRef = useRef<number | null>(null);
    const oldestMessageIdRef = useRef<number | null>(null);
    const hasLoadedMessagesRef = useRef(false);
    const requestInFlightRef = useRef(false);
    const requestGenerationRef = useRef(0);
    const requestControllerRef = useRef<AbortController | null>(null);
    const shouldScrollToBottomRef = useRef(true);
    const endpoint = useMemo(() => viewerRole === 'ADMIN'
        ? `/admin/inquiries/${inquiryId}/messages`
        : `/inquiries/${inquiryId}/messages`, [inquiryId, viewerRole]);

    const loadConversation = useCallback(async (mode: LoadMode, showLoading = false) => {
        if (requestInFlightRef.current) return false;
        if (mode === 'older' && oldestMessageIdRef.current === null) return false;

        const requestGeneration = ++requestGenerationRef.current;
        requestControllerRef.current?.abort();
        const controller = new AbortController();
        requestControllerRef.current = controller;
        requestInFlightRef.current = true;
        if (showLoading) setLoading(true);
        if (mode === 'older') setLoadingOlder(true);

        try {
            const params: Record<string, number> = { limit: PAGE_SIZE };
            if (mode === 'poll' && newestMessageIdRef.current !== null) {
                params.afterId = newestMessageIdRef.current;
            }
            if (mode === 'older' && oldestMessageIdRef.current !== null) {
                params.beforeId = oldestMessageIdRef.current;
            }

            const response = await api.get<ConversationResponse>(endpoint, {
                params,
                signal: controller.signal,
            });
            if (requestGeneration !== requestGenerationRef.current || controller.signal.aborted) {
                return false;
            }
            const conversation = response.data;
            const incomingMessages = conversation.messages;

            onStatusChange?.(conversation.status);
            setError('');

            if (mode === 'initial') {
                setMessages(incomingMessages);
                oldestMessageIdRef.current = incomingMessages[0]?.id ?? null;
                newestMessageIdRef.current = incomingMessages[incomingMessages.length - 1]?.id ?? null;
                hasLoadedMessagesRef.current = true;
                setHasOlderMessages(conversation.hasOlderMessages);
                shouldScrollToBottomRef.current = true;
                return false;
            }

            if (mode === 'older') {
                setMessages((current) => {
                    const existingIds = new Set(current.map((message) => message.id));
                    const olderMessages = incomingMessages.filter((message) => !existingIds.has(message.id));
                    return [...olderMessages, ...current];
                });
                oldestMessageIdRef.current = incomingMessages[0]?.id ?? oldestMessageIdRef.current;
                setHasOlderMessages(conversation.hasOlderMessages);
                return incomingMessages.length > 0;
            }

            if (!hasLoadedMessagesRef.current) {
                setMessages(incomingMessages);
                oldestMessageIdRef.current = incomingMessages[0]?.id ?? null;
                newestMessageIdRef.current = incomingMessages[incomingMessages.length - 1]?.id ?? null;
                hasLoadedMessagesRef.current = true;
                setHasOlderMessages(conversation.hasOlderMessages);
                shouldScrollToBottomRef.current = true;
                return incomingMessages.length > 0;
            }

            if (incomingMessages.length === 0) {
                return false;
            }

            setMessages((current) => {
                const existingIds = new Set(current.map((message) => message.id));
                return [...current, ...incomingMessages.filter((message) => !existingIds.has(message.id))];
            });
            if (oldestMessageIdRef.current === null) {
                oldestMessageIdRef.current = incomingMessages[0].id;
            }
            newestMessageIdRef.current = incomingMessages[incomingMessages.length - 1].id;
            shouldScrollToBottomRef.current = true;
            return true;
        } catch (requestError: unknown) {
            if (controller.signal.aborted || requestGeneration !== requestGenerationRef.current) {
                return false;
            }
            if (showLoading) {
                setError(getApiErrorMessage(requestError, '대화 내용을 불러오지 못했습니다.'));
            }
            return false;
        } finally {
            if (requestGeneration === requestGenerationRef.current) {
                requestInFlightRef.current = false;
                requestControllerRef.current = null;
                if (showLoading) setLoading(false);
                if (mode === 'older') setLoadingOlder(false);
            }
        }
    }, [endpoint, onStatusChange]);

    useEffect(() => {
        const initialLoadTimer = window.setTimeout(() => void loadConversation('initial', true), 0);
        const refreshTimer = window.setInterval(() => {
            void loadConversation('poll');
        }, 5000);
        return () => {
            window.clearTimeout(initialLoadTimer);
            window.clearInterval(refreshTimer);
            requestGenerationRef.current += 1;
            requestInFlightRef.current = false;
            requestControllerRef.current?.abort();
            requestControllerRef.current = null;
        };
    }, [loadConversation]);

    useEffect(() => {
        if (shouldScrollToBottomRef.current) {
            bottomRef.current?.scrollIntoView({ behavior: 'smooth' });
            shouldScrollToBottomRef.current = false;
        }
    }, [messages.length]);

    const sendMessage = async (event: FormEvent<HTMLFormElement>) => {
        event.preventDefault();
        const content = draft.trim();
        if (!content || sending) return;

        try {
            setSending(true);
            await api.post(endpoint, { content });
            setDraft('');
            await loadConversation('poll');
            await onConversationChange?.();
        } catch (requestError: unknown) {
            toast.error(getApiErrorMessage(requestError, '메시지를 전송하지 못했습니다.'));
        } finally {
            setSending(false);
        }
    };

    if (loading) {
        return <div className="card flex items-center justify-center gap-2 p-10 text-sm text-gray-500"><Loader2 className="h-4 w-4 animate-spin" /> 대화 내용을 불러오는 중입니다.</div>;
    }

    if (error) {
        return <div className="card p-8 text-center text-sm text-red-600">{error}</div>;
    }

    const isResolved = status === 'RESOLVED';

    return (
        <section className="card overflow-hidden">
            <div className="flex items-center gap-3 border-b border-gray-100 px-5 py-4">
                <div className="rounded-xl bg-blue-50 p-2 text-blue-700"><MessageCircle className="h-5 w-5" /></div>
                <div>
                    <h2 className="font-bold text-gray-900">문의 대화</h2>
                    <p className="text-xs text-gray-400">새 메시지는 자동으로 확인됩니다.</p>
                </div>
            </div>

            <div className="max-h-[520px] min-h-[280px] space-y-4 overflow-y-auto bg-gray-50/70 p-5">
                {hasOlderMessages && (
                    <button
                        type="button"
                        onClick={() => void loadConversation('older')}
                        disabled={loadingOlder}
                        className="mx-auto flex items-center gap-2 rounded-full border border-gray-200 bg-white px-4 py-2 text-xs font-bold text-gray-500 hover:border-blue-200 hover:text-blue-700 disabled:cursor-wait disabled:opacity-60"
                    >
                        {loadingOlder && <Loader2 className="h-3.5 w-3.5 animate-spin" />}
                        이전 대화 불러오기
                    </button>
                )}

                {messages.length === 0 ? (
                    <p className="py-16 text-center text-sm text-gray-400">아직 대화 내용이 없습니다.</p>
                ) : messages.map((message) => {
                    const mine = message.senderRole === viewerRole;
                    return (
                        <div key={message.id} className={`flex ${mine ? 'justify-end' : 'justify-start'}`}>
                            <div className={`max-w-[85%] sm:max-w-[70%] ${mine ? 'items-end' : 'items-start'} flex flex-col gap-1`}>
                                <span className="px-1 text-[11px] font-semibold text-gray-400">
                                    {message.senderRole === 'ADMIN' ? '관리자' : '문의 작성자'} · {formatDate(message.createdAt)}
                                </span>
                                <div className={`whitespace-pre-wrap rounded-2xl px-4 py-3 text-sm leading-6 ${mine
                                    ? 'rounded-br-md bg-blue-600 text-white'
                                    : 'rounded-bl-md border border-gray-200 bg-white text-gray-700'}`}>
                                    {message.content}
                                </div>
                            </div>
                        </div>
                    );
                })}
                <div ref={bottomRef} />
            </div>

            {isResolved ? (
                <div className="border-t border-gray-100 bg-white px-5 py-4 text-center text-sm text-gray-500">
                    {viewerRole === 'ADMIN'
                        ? '해결된 문의입니다. 답변하려면 상태를 확인 중으로 변경해주세요.'
                        : '해결된 문의입니다. 추가 내용은 새 문의로 작성해주세요.'}
                </div>
            ) : (
                <form onSubmit={sendMessage} className="flex items-end gap-3 border-t border-gray-100 bg-white p-4">
                    <textarea
                        value={draft}
                        onChange={(event) => setDraft(event.target.value)}
                        maxLength={5000}
                        rows={2}
                        placeholder={viewerRole === 'ADMIN' ? '답변을 입력해주세요.' : '추가로 전달할 내용을 입력해주세요.'}
                        className="min-h-[52px] flex-1 resize-y rounded-xl border border-gray-200 bg-gray-50 px-4 py-3 text-sm leading-6 text-gray-800 outline-none focus:border-blue-500 focus:ring-2 focus:ring-blue-100"
                    />
                    <button
                        type="submit"
                        disabled={sending || !draft.trim()}
                        className="inline-flex h-11 shrink-0 items-center gap-2 rounded-full bg-blue-600 px-4 text-sm font-bold text-white transition-colors hover:bg-blue-700 disabled:cursor-not-allowed disabled:opacity-50"
                    >
                        {sending ? <Loader2 className="h-4 w-4 animate-spin" /> : <Send className="h-4 w-4" />}
                        <span className="hidden sm:inline">전송</span>
                    </button>
                </form>
            )}
        </section>
    );
}
