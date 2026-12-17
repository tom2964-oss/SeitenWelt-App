import React, { useState } from 'react';
import { Star, X } from 'lucide-react';
import { BOOKMARK_CATEGORIES, Bookmark, BookmarkCategory } from '../types/seitenwelt';

interface BookmarkDialogProps {
  existing?: Bookmark | null;
  initialUrl?: string;
  initialTitle?: string;
  onDismiss: () => void;
  onSave: (data: {
    title: string;
    url: string;
    category: BookmarkCategory;
    note: string;
    favorite: boolean;
  }) => { ok: boolean; error?: string };
}

export function BookmarkDialog({
  existing,
  initialUrl = '',
  initialTitle = '',
  onDismiss,
  onSave
}: BookmarkDialogProps) {
  const [title, setTitle] = useState(existing?.title ?? initialTitle);
  const [url, setUrl] = useState(existing?.url ?? initialUrl);
  const [category, setCategory] = useState<BookmarkCategory>(
    (existing?.category as BookmarkCategory) || BookmarkCategory.ALLGEMEIN
  );
  const [note, setNote] = useState(existing?.note ?? '');
  const [favorite, setFavorite] = useState(existing?.favorite ?? false);
  const [error, setError] = useState<string | null>(null);

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    const res = onSave({ title, url, category, note, favorite });
    if (!res.ok) {
      setError(res.error || 'Eingabe ungültig');
      return;
    }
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
            {existing ? 'Lesezeichen bearbeiten' : 'Internetseite speichern'}
          </h2>
          <button
            type="button"
            onClick={onDismiss}
            className="flex h-9 w-9 items-center justify-center rounded-full text-[#475569] hover:bg-[#E8EEF8] dark:text-[#94A3B8] dark:hover:bg-[#1E293B]"
            aria-label="Schließen"
          >
            <X className="h-5 w-5" />
          </button>
        </div>

        <form onSubmit={handleSubmit} className="space-y-3.5">
          <div>
            <label className="mb-1 block text-xs font-semibold text-[#475569] dark:text-[#94A3B8]">
              Titel
            </label>
            <input
              type="text"
              value={title}
              onChange={(e) => {
                setTitle(e.target.value);
                setError(null);
              }}
              placeholder="z. B. Meine Webseite"
              maxLength={120}
              className="w-full rounded-xl border border-[#CBD5E1] bg-[#F6F8FC] px-3.5 py-2.5 text-sm text-[#0F172A] outline-none focus:border-[#1D4ED8] dark:border-[#334155] dark:bg-[#0B1120] dark:text-[#F1F5F9] dark:focus:border-[#93C5FD]"
            />
          </div>

          <div>
            <label className="mb-1 block text-xs font-semibold text-[#475569] dark:text-[#94A3B8]">
              Webadresse (URL)
            </label>
            <input
              type="text"
              value={url}
              onChange={(e) => {
                setUrl(e.target.value);
                setError(null);
              }}
              placeholder="z. B. https://meine-seite.de"
              maxLength={500}
              className="w-full rounded-xl border border-[#CBD5E1] bg-[#F6F8FC] px-3.5 py-2.5 text-sm text-[#0F172A] outline-none focus:border-[#1D4ED8] dark:border-[#334155] dark:bg-[#0B1120] dark:text-[#F1F5F9] dark:focus:border-[#93C5FD]"
            />
          </div>

          <div>
            <label className="mb-1.5 block text-xs font-semibold text-[#475569] dark:text-[#94A3B8]">
              Sammlung
            </label>
            <div className="flex flex-wrap gap-1.5">
              {BOOKMARK_CATEGORIES.map((cat) => {
                const selected = category === cat;
                return (
                  <button
                    key={cat}
                    type="button"
                    onClick={() => setCategory(cat)}
                    className={`rounded-lg border px-2.5 py-1.5 text-xs font-medium transition ${
                      selected
                        ? 'border-[#1D4ED8] bg-[#DBEAFE] text-[#0A2558] dark:border-[#93C5FD] dark:bg-[#1E3A8A] dark:text-[#DBEAFE]'
                        : 'border-[#E2E8F0] bg-[#F6F8FC] text-[#475569] hover:bg-[#E8EEF8] dark:border-[#1E293B] dark:bg-[#1E293B] dark:text-[#94A3B8]'
                    }`}
                  >
                    {cat}
                  </button>
                );
              })}
            </div>
          </div>

          <div>
            <label className="mb-1 block text-xs font-semibold text-[#475569] dark:text-[#94A3B8]">
              Notiz (optional)
            </label>
            <textarea
              value={note}
              onChange={(e) => setNote(e.target.value)}
              placeholder="Kurze Beschreibung oder Erinnerung…"
              rows={2}
              maxLength={300}
              className="w-full resize-none rounded-xl border border-[#CBD5E1] bg-[#F6F8FC] px-3.5 py-2 text-sm text-[#0F172A] outline-none focus:border-[#1D4ED8] dark:border-[#334155] dark:bg-[#0B1120] dark:text-[#F1F5F9] dark:focus:border-[#93C5FD]"
            />
          </div>

          <button
            type="button"
            onClick={() => setFavorite((v) => !v)}
            className="flex w-full items-center justify-between rounded-xl border border-[#E2E8F0] bg-[#F6F8FC] px-3.5 py-2.5 text-sm font-medium text-[#0F172A] dark:border-[#1E293B] dark:bg-[#1E293B] dark:text-[#F1F5F9]"
          >
            <span className="flex items-center gap-2">
              <Star
                className={`h-4 w-4 ${
                  favorite ? 'fill-[#D97706] text-[#D97706]' : 'text-[#64748B]'
                }`}
              />
              Als Favorit markieren
            </span>
            <span
              className={`inline-flex h-5 w-9 items-center rounded-full p-0.5 transition ${
                favorite ? 'bg-[#1D4ED8] dark:bg-[#93C5FD]' : 'bg-[#CBD5E1] dark:bg-[#334155]'
              }`}
            >
              <span
                className={`h-4 w-4 rounded-full bg-white transition-transform ${
                  favorite ? 'translate-x-4' : 'translate-x-0'
                }`}
              />
            </span>
          </button>

          {error && (
            <p className="rounded-lg bg-[#DC2626]/10 px-3 py-2 text-xs font-medium text-[#DC2626]">
              {error}
            </p>
          )}

          <div className="flex justify-end gap-2 pt-2">
            <button
              type="button"
              onClick={onDismiss}
              className="rounded-xl px-4 py-2.5 text-sm font-semibold text-[#475569] hover:bg-[#E8EEF8] dark:text-[#94A3B8] dark:hover:bg-[#1E293B]"
            >
              Abbrechen
            </button>
            <button
              type="submit"
              className="rounded-xl bg-[#1D4ED8] px-5 py-2.5 text-sm font-semibold text-white shadow-sm hover:bg-[#1E40AF] dark:bg-[#93C5FD] dark:text-[#0A2463]"
            >
              Speichern
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
