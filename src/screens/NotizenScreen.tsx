import React, { useState } from 'react';
import { ArrowLeft, FileEdit, Plus, Share2, Trash2 } from 'lucide-react';
import { NotizEintrag } from '../types/seitenwelt';
import { useSeitenWelt } from '../state/SeitenWeltContext';

async function shareNotiz(
  title: string,
  content: string,
  onFeedback: (msg: string) => void
): Promise<void> {
  const cleanTitle = title.trim();
  const cleanContent = content.trim();
  const shareText =
    cleanTitle && cleanContent ? `${cleanTitle}\n\n${cleanContent}` : cleanTitle || cleanContent;
  if (!shareText) return;

  if (typeof navigator !== 'undefined' && typeof navigator.share === 'function') {
    try {
      await navigator.share({ title: cleanTitle || 'Notiz', text: shareText });
      return;
    } catch (err) {
      if (err instanceof DOMException && err.name === 'AbortError') return;
    }
  }

  try {
    if (navigator.clipboard && typeof navigator.clipboard.writeText === 'function') {
      await navigator.clipboard.writeText(shareText);
      onFeedback('Notiz in Zwischenablage kopiert');
      return;
    }
  } catch {
    // Fallback below
  }

  const textarea = document.createElement('textarea');
  textarea.value = shareText;
  textarea.className = 'fixed -left-[9999px] opacity-0';
  document.body.appendChild(textarea);
  textarea.focus();
  textarea.select();
  try {
    document.execCommand('copy');
    onFeedback('Notiz in Zwischenablage kopiert');
  } finally {
    document.body.removeChild(textarea);
  }
}

export function NotizenScreen({ onBack }: { onBack: () => void }) {
  const { notizen, setNotizen, showToast } = useSeitenWelt();
  const [aktiveId, setAktiveId] = useState<number | null>(() => notizen[0]?.id ?? null);

  const aktiveNotiz = notizen.find((n) => n.id === aktiveId) ?? notizen[0] ?? null;

  const neueNotizAnlegen = () => {
    const heute = new Date().toLocaleDateString('de-DE');
    const neu: NotizEintrag = {
      id: Date.now(),
      titel: 'Neuer Eintrag',
      inhalt: '',
      datum: heute
    };
    setNotizen((prev) => [neu, ...prev]);
    setAktiveId(neu.id);
  };

  return (
    <div className="flex min-h-screen flex-col gap-3.5 bg-[#121316] p-4 text-white">
      {/* Header */}
      <div className="mx-auto flex w-full max-w-3xl items-center justify-between gap-2">
        <div className="flex items-center gap-3">
          <button
            type="button"
            onClick={onBack}
            aria-label="Zurück"
            className="flex h-10 w-10 items-center justify-center rounded-xl bg-[#1E2025] text-white hover:bg-[#2A2D36]"
          >
            <ArrowLeft className="h-5 w-5" />
          </button>
          <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-[#FBBF24] text-black">
            <FileEdit className="h-5 w-5" />
          </div>
          <div>
            <h1 className="font-display text-lg font-bold text-white">Notizen &amp; Blog</h1>
            <p className="text-xs text-[#9CA3AF]">{notizen.length} gespeicherte Texte</p>
          </div>
        </div>

        <button
          type="button"
          onClick={neueNotizAnlegen}
          className="inline-flex items-center gap-1 rounded-full bg-[#FBBF24] px-3.5 py-2 text-xs font-bold text-black hover:bg-[#F59E0B]"
        >
          <Plus className="h-4 w-4" />
          Neu
        </button>
      </div>

      {/* Horizontal Note Pills */}
      <div className="mx-auto flex w-full max-w-3xl gap-2 overflow-x-auto pb-1">
        {notizen.map((eintrag) => {
          const selected = eintrag.id === aktiveNotiz?.id;
          return (
            <button
              key={eintrag.id}
              type="button"
              onClick={() => setAktiveId(eintrag.id)}
              className={`shrink-0 rounded-full border px-3.5 py-1.5 text-xs font-medium transition ${
                selected
                  ? 'border-[#FBBF24] bg-[#FBBF24]/20 text-[#FBBF24]'
                  : 'border-[#2D3039] bg-[#1C1E24] text-[#D1D5DB]'
              }`}
            >
              {eintrag.titel.trim() || 'Ohne Titel'}
            </button>
          );
        })}
      </div>

      {/* Editor Surface */}
      <div className="mx-auto flex w-full max-w-3xl flex-1 flex-col">
        {aktiveNotiz ? (
          <div className="flex flex-1 flex-col rounded-2xl border border-[#FBBF24]/40 bg-[#1A1C22] p-4">
            <div className="flex items-center justify-between gap-2">
              <input
                type="text"
                value={aktiveNotiz.titel}
                onChange={(e) => {
                  const val = e.target.value;
                  setNotizen((prev) =>
                    prev.map((n) => (n.id === aktiveNotiz.id ? { ...n, titel: val } : n))
                  );
                }}
                placeholder="Überschrift..."
                className="flex-1 bg-transparent font-display text-lg font-bold text-white outline-none placeholder:text-[#6B7280]"
              />
              <div className="flex items-center gap-1">
                <button
                  type="button"
                  onClick={() => void shareNotiz(aktiveNotiz.titel, aktiveNotiz.inhalt, showToast)}
                  aria-label="Teilen"
                  className="flex h-9 w-9 items-center justify-center rounded-xl text-[#FBBF24] hover:bg-[#FBBF24]/15"
                >
                  <Share2 className="h-4.5 w-4.5" />
                </button>
                <button
                  type="button"
                  onClick={() => {
                    const gefiltert = notizen.filter((n) => n.id !== aktiveNotiz.id);
                    setNotizen(gefiltert);
                    setAktiveId(gefiltert[0]?.id ?? null);
                  }}
                  aria-label="Löschen"
                  className="flex h-9 w-9 items-center justify-center rounded-xl text-[#EF4444] hover:bg-[#EF4444]/15"
                >
                  <Trash2 className="h-4.5 w-4.5" />
                </button>
              </div>
            </div>

            <div className="my-3 h-px bg-[#2A2D36]" />

            <textarea
              value={aktiveNotiz.inhalt}
              onChange={(e) => {
                const val = e.target.value;
                setNotizen((prev) =>
                  prev.map((n) => (n.id === aktiveNotiz.id ? { ...n, inhalt: val } : n))
                );
              }}
              placeholder="Schreibe hier deinen Text..."
              className="min-h-[320px] flex-1 resize-none bg-transparent text-sm leading-relaxed text-[#E5E7EB] outline-none placeholder:text-[#6B7280]"
            />

            <p className="mt-2 text-right text-[11px] text-[#9CA3AF]">
              Automatisch gespeichert • {aktiveNotiz.datum}
            </p>
          </div>
        ) : (
          <div className="flex flex-1 items-center justify-center">
            <button
              type="button"
              onClick={neueNotizAnlegen}
              className="text-sm font-semibold text-[#FBBF24] hover:underline"
            >
              + Ersten Text anlegen
            </button>
          </div>
        )}
      </div>
    </div>
  );
}
