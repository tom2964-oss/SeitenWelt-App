import React, { useMemo, useState } from 'react';
import { ExternalLink, Mail, Plus, Search, Trash2, X } from 'lucide-react';
import { MailMessage } from '../types/seitenwelt';
import { useSeitenWelt } from '../state/SeitenWeltContext';
import { MailComposeDialog, MailDetailDialog } from '../components/MailDialogs';

export function MailScreen() {
  const {
    isGmailConnected,
    connectGmail,
    mailMessages,
    mailSearchQuery,
    setMailSearchQuery,
    markMailRead,
    sendMailMessage,
    deleteMailMessage,
    openUrlInBrowser
  } = useSeitenWelt();

  const [selectedMail, setSelectedMail] = useState<MailMessage | null>(null);
  const [composeOpen, setComposeOpen] = useState(false);
  const [replyTo, setReplyTo] = useState<MailMessage | null>(null);

  const filteredMessages = useMemo(() => {
    const q = mailSearchQuery.trim().toLowerCase();
    if (!q) return mailMessages;
    return mailMessages.filter(
      (m) =>
        m.subject.toLowerCase().includes(q) ||
        m.senderName.toLowerCase().includes(q) ||
        m.senderEmail.toLowerCase().includes(q) ||
        m.body.toLowerCase().includes(q)
    );
  }, [mailMessages, mailSearchQuery]);

  return (
    <div className="mx-auto w-full max-w-3xl space-y-4 px-4 py-4 pb-24 sm:px-6">
      <div className="flex items-center justify-between gap-2">
        <div>
          <h1 className="font-display text-2xl font-bold text-[#0F172A] dark:text-[#F1F5F9]">
            Gmail
          </h1>
          <p className="text-xs text-[#475569] dark:text-[#94A3B8]">
            Dein Posteingang in Thomas Ob.
          </p>
        </div>

        <div className="flex items-center gap-2">
          <button
            type="button"
            onClick={() => openUrlInBrowser('https://mail.google.com', 'Gmail')}
            className="inline-flex items-center gap-1.5 rounded-xl border border-[#CBD5E1] bg-white px-3 py-2 text-xs font-semibold text-[#D93025] hover:bg-[#FFF5F5] dark:border-[#334155] dark:bg-[#11192E] dark:text-[#FCA5A5]"
          >
            <ExternalLink className="h-3.5 w-3.5" />
            Web
          </button>

          {isGmailConnected && (
            <button
              type="button"
              onClick={() => {
                setReplyTo(null);
                setComposeOpen(true);
              }}
              className="inline-flex items-center gap-1.5 rounded-xl bg-[#D93025] px-3.5 py-2 text-xs font-semibold text-white hover:bg-[#B3261E]"
            >
              <Plus className="h-4 w-4" />
              Neue E-Mail
            </button>
          )}
        </div>
      </div>

      {!isGmailConnected ? (
        <div className="flex flex-col items-center rounded-3xl border border-[#EA4335]/35 bg-[#FFF5F5] p-6 text-center dark:bg-[#2B1216]">
          <div className="mb-3 flex h-14 w-14 items-center justify-center rounded-2xl bg-[#FEE2E2] text-[#D93025] dark:bg-[#7F1D1D] dark:text-[#FCA5A5]">
            <Mail className="h-7 w-7" />
          </div>
          <h2 className="font-display text-lg font-bold text-[#0F172A] dark:text-[#F1F5F9]">
            Postfach aktivieren
          </h2>
          <p className="mt-1 max-w-sm text-xs text-[#475569] dark:text-[#94A3B8]">
            Aktiviere deinen lokalen Nachrichten-Bereich in Thomas Ob. oder öffne Gmail direkt im
            Browser.
          </p>
          <div className="mt-4 flex flex-wrap justify-center gap-2">
            <button
              type="button"
              onClick={connectGmail}
              className="rounded-xl bg-[#D93025] px-4 py-2.5 text-xs font-semibold text-white hover:bg-[#B3261E]"
            >
              Postfach starten
            </button>
            <button
              type="button"
              onClick={() => openUrlInBrowser('https://mail.google.com', 'Gmail')}
              className="rounded-xl border border-[#CBD5E1] bg-white px-4 py-2.5 text-xs font-semibold text-[#0F172A] dark:border-[#334155] dark:bg-[#11192E] dark:text-[#F1F5F9]"
            >
              Im Browser öffnen
            </button>
          </div>
        </div>
      ) : (
        <>
          <div className="relative">
            <Search className="pointer-events-none absolute top-1/2 left-3.5 h-4 w-4 -translate-y-1/2 text-[#475569]" />
            <input
              type="text"
              value={mailSearchQuery}
              onChange={(e) => setMailSearchQuery(e.target.value)}
              placeholder="E-Mails durchsuchen…"
              className="w-full rounded-2xl border border-[#CBD5E1] bg-white py-2.5 pr-10 pl-10 text-sm text-[#0F172A] outline-none focus:border-[#D93025] dark:border-[#334155] dark:bg-[#11192E] dark:text-[#F1F5F9]"
            />
            {mailSearchQuery && (
              <button
                type="button"
                onClick={() => setMailSearchQuery('')}
                aria-label="Suche zurücksetzen"
                className="absolute top-1/2 right-2.5 -translate-y-1/2 rounded-full p-1 text-[#475569]"
              >
                <X className="h-4 w-4" />
              </button>
            )}
          </div>

          {filteredMessages.length === 0 ? (
            <div className="rounded-3xl border border-dashed border-[#CBD5E1] bg-white p-6 text-center dark:border-[#334155] dark:bg-[#11192E]">
              <h3 className="font-display text-base font-bold text-[#0F172A] dark:text-[#F1F5F9]">
                {mailSearchQuery ? 'Keine Treffer' : 'Posteingang ist leer'}
              </h3>
              <p className="mt-1 text-xs text-[#475569] dark:text-[#94A3B8]">
                {mailSearchQuery
                  ? 'Für deine Suche wurden keine passenden E-Mails gefunden.'
                  : 'Keine E-Mails im Posteingang gefunden. Du kannst direkt eine neue E-Mail schreiben.'}
              </p>
            </div>
          ) : (
            <div className="space-y-2">
              {filteredMessages.map((msg) => (
                <div
                  key={msg.id}
                  onClick={() => {
                    markMailRead(msg.id, true);
                    setSelectedMail(msg);
                  }}
                  className="flex cursor-pointer items-start gap-3 rounded-2xl border border-[#E2E8F0] bg-white p-3.5 transition hover:border-[#D93025]/45 dark:border-[#1E293B] dark:bg-[#11192E]"
                >
                  <div className="mt-1.5 h-2.5 w-2.5 shrink-0 rounded-full bg-transparent">
                    {msg.isUnread && <span className="block h-2.5 w-2.5 rounded-full bg-[#D93025]" />}
                  </div>
                  <div className="min-w-0 flex-1">
                    <div className="flex items-center justify-between gap-2">
                      <p className="truncate text-sm font-bold text-[#0F172A] dark:text-[#F1F5F9]">
                        {msg.subject || '(Kein Betreff)'}
                      </p>
                      <span className="shrink-0 text-[11px] text-[#475569] dark:text-[#94A3B8]">
                        {msg.formattedDate}
                      </span>
                    </div>
                    <p className="truncate text-xs font-medium text-[#D93025] dark:text-[#FCA5A5]">
                      An: {msg.to}
                    </p>
                    <p className="mt-0.5 truncate text-xs text-[#475569] dark:text-[#94A3B8]">
                      {msg.snippet}
                    </p>
                  </div>
                  <button
                    type="button"
                    onClick={(e) => {
                      e.stopPropagation();
                      deleteMailMessage(msg.id);
                    }}
                    aria-label="Löschen"
                    className="flex h-8 w-8 shrink-0 items-center justify-center rounded-lg text-[#DC2626] hover:bg-[#DC2626]/10"
                  >
                    <Trash2 className="h-3.5 w-3.5" />
                  </button>
                </div>
              ))}
            </div>
          )}
        </>
      )}

      {selectedMail && (
        <MailDetailDialog
          message={selectedMail}
          onReply={(m) => {
            setReplyTo(m);
            setComposeOpen(true);
          }}
          onDelete={deleteMailMessage}
          onDismiss={() => setSelectedMail(null)}
        />
      )}

      {composeOpen && (
        <MailComposeDialog
          replyTo={replyTo}
          onSend={sendMailMessage}
          onDismiss={() => {
            setComposeOpen(false);
            setReplyTo(null);
          }}
        />
      )}
    </div>
  );
}
