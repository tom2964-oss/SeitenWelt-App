import React, { useState } from 'react';
import { Reply, Send, Trash2, X } from 'lucide-react';
import { MailMessage } from '../types/seitenwelt';

export function MailComposeDialog({
  replyTo,
  onSend,
  onDismiss
}: {
  replyTo?: MailMessage | null;
  onSend: (data: { to: string; subject: string; body: string; threadId?: string }) => void;
  onDismiss: () => void;
}) {
  const [to, setTo] = useState(replyTo?.senderEmail ?? '');
  const [subject, setSubject] = useState(
    replyTo
      ? replyTo.subject.startsWith('Re:')
        ? replyTo.subject
        : `Re: ${replyTo.subject}`
      : ''
  );
  const [body, setBody] = useState('');
  const [error, setError] = useState<string | null>(null);

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!to.trim() || !to.includes('@')) {
      setError('Bitte gib eine gültige Empfänger-E-Mail-Adresse ein.');
      return;
    }
    if (!subject.trim() || subject.trim().length > 300) {
      setError('Bitte gib einen gültigen Betreff ein (max. 300 Zeichen).');
      return;
    }
    if (!body.trim()) {
      setError('Bitte gib einen Nachrichtentext ein.');
      return;
    }
    onSend({ to, subject, body, threadId: replyTo?.threadId });
    onDismiss();
  };

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-4 backdrop-blur-xs"
      onClick={onDismiss}
    >
      <div
        className="w-full max-w-md rounded-3xl border border-[#CBD5E1] bg-white p-5 shadow-2xl dark:border-[#334155] dark:bg-[#11192E]"
        onClick={(e) => e.stopPropagation()}
      >
        <div className="mb-4 flex items-center justify-between">
          <h2 className="font-display text-lg font-bold text-[#0F172A] dark:text-[#F1F5F9]">
            {replyTo ? 'Antworten' : 'Neue E-Mail'}
          </h2>
          <button
            type="button"
            onClick={onDismiss}
            className="flex h-8 w-8 items-center justify-center rounded-full text-[#475569]"
          >
            <X className="h-4.5 w-4.5" />
          </button>
        </div>

        <form onSubmit={handleSubmit} className="space-y-3">
          <div>
            <label className="mb-1 block text-xs font-semibold text-[#475569] dark:text-[#94A3B8]">
              An
            </label>
            <input
              type="email"
              value={to}
              onChange={(e) => {
                setTo(e.target.value);
                setError(null);
              }}
              placeholder="empfaenger@beispiel.de"
              className="w-full rounded-xl border border-[#CBD5E1] bg-[#F6F8FC] px-3.5 py-2 text-xs text-[#0F172A] dark:border-[#334155] dark:bg-[#0B1120] dark:text-[#F1F5F9]"
            />
          </div>

          <div>
            <label className="mb-1 block text-xs font-semibold text-[#475569] dark:text-[#94A3B8]">
              Betreff
            </label>
            <input
              type="text"
              value={subject}
              onChange={(e) => {
                setSubject(e.target.value);
                setError(null);
              }}
              placeholder="Betreff eingeben…"
              className="w-full rounded-xl border border-[#CBD5E1] bg-[#F6F8FC] px-3.5 py-2 text-xs text-[#0F172A] dark:border-[#334155] dark:bg-[#0B1120] dark:text-[#F1F5F9]"
            />
          </div>

          <div>
            <label className="mb-1 block text-xs font-semibold text-[#475569] dark:text-[#94A3B8]">
              Nachricht
            </label>
            <textarea
              value={body}
              onChange={(e) => {
                setBody(e.target.value);
                setError(null);
              }}
              rows={5}
              placeholder="Nachricht verfassen…"
              className="w-full resize-none rounded-xl border border-[#CBD5E1] bg-[#F6F8FC] p-3 text-xs text-[#0F172A] dark:border-[#334155] dark:bg-[#0B1120] dark:text-[#F1F5F9]"
            />
          </div>

          {error && (
            <p className="rounded-xl bg-[#DC2626]/10 px-3 py-2 text-xs text-[#DC2626]">
              {error}
            </p>
          )}

          <div className="flex justify-end gap-2 pt-2">
            <button
              type="button"
              onClick={onDismiss}
              className="rounded-xl px-4 py-2 text-xs font-semibold text-[#475569]"
            >
              Abbrechen
            </button>
            <button
              type="submit"
              className="inline-flex items-center gap-1.5 rounded-xl bg-[#D93025] px-4 py-2 text-xs font-semibold text-white hover:bg-[#B3261E]"
            >
              <Send className="h-3.5 w-3.5" />
              Senden
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}

export function MailDetailDialog({
  message,
  onReply,
  onDelete,
  onDismiss
}: {
  message: MailMessage;
  onReply: (msg: MailMessage) => void;
  onDelete: (id: string) => void;
  onDismiss: () => void;
}) {
  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-4 backdrop-blur-xs"
      onClick={onDismiss}
    >
      <div
        className="max-h-[85vh] w-full max-w-lg overflow-y-auto rounded-3xl border border-[#CBD5E1] bg-white p-5 shadow-2xl dark:border-[#334155] dark:bg-[#11192E]"
        onClick={(e) => e.stopPropagation()}
      >
        <div className="mb-3 flex items-start justify-between gap-2">
          <h2 className="font-display text-lg font-bold text-[#0F172A] dark:text-[#F1F5F9]">
            {message.subject || '(Kein Betreff)'}
          </h2>
          <button
            type="button"
            onClick={onDismiss}
            className="flex h-8 w-8 shrink-0 items-center justify-center rounded-full text-[#475569]"
          >
            <X className="h-4.5 w-4.5" />
          </button>
        </div>

        <div className="mb-3 rounded-2xl bg-[#F6F8FC] p-3 text-xs dark:bg-[#0B1120]">
          <p className="text-[#0F172A] dark:text-[#F1F5F9]">
            <strong>Von:</strong> {message.senderName} ({message.senderEmail})
          </p>
          <p className="mt-0.5 text-[#475569] dark:text-[#94A3B8]">
            <strong>An:</strong> {message.to} • {message.formattedDate}
          </p>
        </div>

        <p className="whitespace-pre-wrap text-sm leading-relaxed text-[#0F172A] dark:text-[#E2E8F0]">
          {message.body}
        </p>

        <div className="mt-5 flex justify-end gap-2">
          <button
            type="button"
            onClick={() => {
              onDelete(message.id);
              onDismiss();
            }}
            className="inline-flex items-center gap-1.5 rounded-xl px-3 py-2 text-xs font-semibold text-[#DC2626] hover:bg-[#DC2626]/10"
          >
            <Trash2 className="h-3.5 w-3.5" />
            Löschen
          </button>
          <button
            type="button"
            onClick={() => {
              onDismiss();
              onReply(message);
            }}
            className="inline-flex items-center gap-1.5 rounded-xl bg-[#D93025] px-4 py-2 text-xs font-semibold text-white hover:bg-[#B3261E]"
          >
            <Reply className="h-3.5 w-3.5" />
            Antworten
          </button>
        </div>
      </div>
    </div>
  );
}
