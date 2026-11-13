import { create } from 'zustand';
import { ChatMessage, Citation } from '../types';
import { apiUrl } from '../lib/api';

interface ChatState {
  messages: ChatMessage[];
  isStreaming: boolean;
  sessionId: string | null;
  activeCitations: Citation[];
  sendMessage: (token: string, tenantId: string, query: string) => Promise<void>;
  clearChat: () => void;
}

export const useChatStore = create<ChatState>((set, get) => ({
  messages: [],
  isStreaming: false,
  sessionId: null,
  activeCitations: [],

  clearChat: () => set({ messages: [], activeCitations: [] }),

  sendMessage: async (token: string, tenantId: string, query: string) => {
    if (!query.trim() || get().isStreaming) return;

    const userMsgId = crypto.randomUUID();
    const assistantMsgId = crypto.randomUUID();

    const userMessage: ChatMessage = {
      id: userMsgId,
      sender: 'USER',
      content: query,
      timestamp: new Date().toISOString(),
    };

    const initialAssistantMessage: ChatMessage = {
      id: assistantMsgId,
      sender: 'ASSISTANT',
      content: '',
      timestamp: new Date().toISOString(),
    };

    set((state) => ({
      messages: [...state.messages, userMessage, initialAssistantMessage],
      isStreaming: true,
      activeCitations: [],
    }));

    try {
      const response = await fetch(apiUrl('/api/v1/chat/stream'), {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          Authorization: `Bearer ${token}`,
          'X-Tenant-ID': tenantId,
        },
        body: JSON.stringify({
          sessionId: get().sessionId,
          query,
        }),
      });

      if (!response.ok) {
        throw new Error('Streaming connection failed');
      }

      const reader = response.body?.getReader();
      if (!reader) throw new Error('No readable stream available');

      const decoder = new TextDecoder();
      let streamedText = '';

      while (true) {
        const { done, value } = await reader.read();
        if (done) break;

        const chunk = decoder.decode(value, { stream: true });
        const lines = chunk.split('\n');

        for (const line of lines) {
          if (line.startsWith('data:')) {
            const data = line.replace('data:', '').trim();
            if (data) {
              streamedText += data;
              set((state) => ({
                messages: state.messages.map((m) =>
                  m.id === assistantMsgId ? { ...m, content: streamedText } : m
                ),
              }));
            }
          }
        }
      }
    } catch (err: unknown) {
      const errMsg = err instanceof Error ? err.message : 'Error streaming response';
      set((state) => ({
        messages: state.messages.map((m) =>
          m.id === assistantMsgId ? { ...m, content: `⚠️ ${errMsg}` } : m
        ),
      }));
    } finally {
      set({ isStreaming: false });
    }
  },
}));

