import React, { useState } from 'react';
import { Plus, Share2, Trash2 } from 'lucide-react';
import { NoteItem } from '../types/seitenwelt';
import { useSeitenWelt } from '../state/SeitenWeltContext';
import { makeId } from '../utils/url';

async function shareNotebookItem(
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

export function NotebookScreen() {
  const { notebookNotes: notes, setNotebookNotes: setNotes, showToast } = useSeitenWelt();
  const [titleInput, setTitleInput] = useState('');
  const [contentInput, setContentInput] = useState('');

  const handleSave = (e: React.FormEvent) => {
    e.preventDefault();
    if (!titleInput.trim() && !contentInput.trim()) return;
    const dateStr = new Date().toLocaleDateString('de-DE', {
      day: '2-digit',
      month: '2-digit',
      year: 'numeric',
      hour: '2-digit',
      minute: '2-digit'
    });
    const newNote: NoteItem = {
      id: makeId(),
      title: titleInput.trim() || 'Notiz',
      content: contentInput.trim(),
      date: dateStr
    };
    setNotes((prev) => [newNote, ...prev]);
    setTitleInput('');
    setContentInput('');
  };

  return (
    <div className="mx-auto w-full max-w-3xl space-y-4 px-4 py-4 pb-24 sm:px-6">
      <h1 className="font-display text-2xl font-bold text-[#0F172A] dark:text-[#F1F5F9]">
        Mein Notizbuch
      </h1>

      <form
        onSubmit={handleSave}
        className="space-y-3 rounded-3xl border border-[#E2E8F0] bg-white p-4 shadow-xs dark:border-[#1E293B] dark:bg-[#11192E]"
      >
        <input
          type="text"
          value={titleInput}
          onChange={(e) => setTitleInput(e.target.value)}
          placeholder="Titel der Notiz"
          className="w-full rounded-xl border border-[#CBD5E1] bg-[#F6F8FC] px-3.5 py-2.5 text-sm text-[#0F172A] outline-none focus:border-[#1D4ED8] dark:border-[#334155] dark:bg-[#0B1120] dark:text-[#F1F5F9]"
        />
        <textarea
          value={contentInput}
          onChange={(e) => setContentInput(e.target.value)}
          placeholder="Hier Notiz schreiben..."
          rows={3}
          className="w-full resize-none rounded-xl border border-[#CBD5E1] bg-[#F6F8FC] p-3 text-sm text-[#0F172A] outline-none focus:border-[#1D4ED8] dark:border-[#334155] dark:bg-[#0B1120] dark:text-[#F1F5F9]"
        />
        <div className="flex justify-end">
          <button
            type="submit"
            className="inline-flex items-center gap-1.5 rounded-xl bg-[#1D4ED8] px-4 py-2 text-xs font-semibold text-white hover:bg-[#1E40AF] dark:bg-[#93C5FD] dark:text-[#0A2463]"
          >
            <Plus className="h-4 w-4" />
            Speichern
          </button>
        </div>
      </form>

      <div className="h-px bg-[#E2E8F0] dark:bg-[#1E293B]" />

      <div className="space-y-2.5">
        {notes.map((note) => (
          <div
            key={note.id}
            className="rounded-2xl border border-[#E2E8F0] bg-[#E8EEF8]/70 p-3.5 dark:border-[#1E293B] dark:bg-[#1E293B]/70"
          >
            <div className="flex items-start justify-between gap-2">
              <div>
                <h3 className="text-sm font-bold text-[#0F172A] dark:text-[#F1F5F9]">
                  {note.title}
                </h3>
                <p className="text-[11px] text-[#475569] dark:text-[#94A3B8]">{note.date}</p>
              </div>
              <div className="flex items-center gap-1">
                <button
                  type="button"
                  onClick={() => void shareNotebookItem(note.title, note.content, showToast)}
                  aria-label="Teilen"
                  className="flex h-8 w-8 items-center justify-center rounded-lg text-[#1D4ED8] hover:bg-[#1D4ED8]/10 dark:text-[#93C5FD]"
                >
                  <Share2 className="h-4 w-4" />
                </button>
                <button
                  type="button"
                  onClick={() => setNotes((prev) => prev.filter((n) => n.id !== note.id))}
                  aria-label="Löschen"
                  className="flex h-8 w-8 items-center justify-center rounded-lg text-[#DC2626] hover:bg-[#DC2626]/10"
                >
                  <Trash2 className="h-4 w-4" />
                </button>
              </div>
            </div>
            {note.content && (
              <p className="mt-2 whitespace-pre-wrap text-sm text-[#0F172A] dark:text-[#E2E8F0]">
                {note.content}
              </p>
            )}
          </div>
        ))}
      </div>
    </div>
  );
}
