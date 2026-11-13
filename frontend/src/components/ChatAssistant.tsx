import React, { useState, useRef, useEffect } from 'react';
import { useAuthStore } from '../store/useAuthStore';
import { useChatStore } from '../store/useChatStore';
import { Bot, Send, User, Sparkles, RefreshCw } from 'lucide-react';

export const ChatAssistant: React.FC = () => {
  const { user, token, tenant } = useAuthStore();
  const { messages, isStreaming, sendMessage, clearChat } = useChatStore();
  const [input, setInput] = useState('');
  const messagesEndRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    messagesEndRef.current?.scrollIntoView({ behavior: 'smooth' });
  }, [messages]);

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!input.trim() || !token || !tenant || isStreaming) return;
    sendMessage(token, tenant.id, input.trim());
    setInput('');
  };

  return (
    <div className="flex flex-col h-[600px] bg-white rounded-xl border border-slate-200 shadow-sm overflow-hidden">
      {/* Header */}
      <div className="px-6 py-3.5 border-b border-slate-200 bg-slate-50 flex items-center justify-between">
        <div className="flex items-center gap-2">
          <Sparkles className="h-4 w-4 text-indigo-600" />
          <h2 className="text-sm font-semibold text-slate-800">Tenant RAG Knowledge Assistant</h2>
          <span className="text-[10px] px-2 py-0.5 rounded-full bg-indigo-100 text-indigo-700 font-medium">
            SSE Stream & pgvector
          </span>
        </div>
        <button
          onClick={clearChat}
          className="text-xs text-slate-400 hover:text-slate-600 flex items-center gap-1 transition"
        >
          <RefreshCw className="h-3 w-3" /> Clear
        </button>
      </div>

      {/* Messages */}
      <div className="flex-1 overflow-y-auto p-6 space-y-4">
        {messages.length === 0 ? (
          <div className="h-full flex flex-col items-center justify-center text-center text-slate-400">
            <Bot className="h-10 w-10 text-slate-300 mb-2" />
            <p className="text-sm font-medium text-slate-600">Enterprise AI Assistant is ready</p>
            <p className="text-xs text-slate-400 max-w-sm mt-1">
              Ask any question regarding your tenant's uploaded corporate policies, documentation, or specifications.
            </p>
          </div>
        ) : (
          messages.map((msg) => (
            <div
              key={msg.id}
              className={`flex gap-3 ${msg.sender === 'USER' ? 'justify-end' : 'justify-start'}`}
            >
              {msg.sender === 'ASSISTANT' && (
                <div className="h-8 w-8 rounded-full bg-indigo-100 flex items-center justify-center text-indigo-600 flex-shrink-0">
                  <Bot className="h-4 w-4" />
                </div>
              )}
              <div
                className={`max-w-[80%] rounded-xl px-4 py-3 text-sm leading-relaxed ${
                  msg.sender === 'USER'
                    ? 'bg-indigo-600 text-white rounded-tr-none'
                    : 'bg-slate-100 text-slate-900 rounded-tl-none border border-slate-200'
                }`}
              >
                <div className="whitespace-pre-wrap">{msg.content || (isStreaming && 'Thinking...')}</div>
              </div>
              {msg.sender === 'USER' && (
                <div className="h-8 w-8 rounded-full bg-slate-200 flex items-center justify-center text-slate-600 flex-shrink-0 text-xs font-semibold">
                  {user?.email.substring(0, 2).toUpperCase() || <User className="h-4 w-4" />}
                </div>
              )}
            </div>
          ))
        )}
        <div ref={messagesEndRef} />
      </div>

      {/* Input */}
      <form onSubmit={handleSubmit} className="p-4 border-t border-slate-200 bg-white flex gap-2">
        <input
          type="text"
          value={input}
          onChange={(e) => setInput(e.target.value)}
          placeholder="Ask a question about your enterprise documents..."
          disabled={isStreaming}
          className="flex-1 px-4 py-2.5 text-sm border border-slate-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-indigo-500 disabled:bg-slate-50"
        />
        <button
          type="submit"
          disabled={!input.trim() || isStreaming}
          className="px-4 py-2.5 bg-indigo-600 text-white rounded-lg hover:bg-indigo-700 disabled:opacity-50 transition flex items-center gap-1.5"
        >
          <Send className="h-4 w-4" />
          <span className="hidden sm:inline text-xs font-medium">Send</span>
        </button>
      </form>
    </div>
  );
};

