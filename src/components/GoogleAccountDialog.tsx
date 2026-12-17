import React, { useState } from 'react';
import { UserCircle2, X } from 'lucide-react';

interface GoogleAccountDialogProps {
  initialEmail?: string;
  initialName?: string;
  onConnect: (email: string, displayName: string) => void;
  onDismiss: () => void;
}

export function GoogleAccountDialog({
  initialEmail = '',
  initialName = '',
  onConnect,
  onDismiss
}: GoogleAccountDialogProps) {
  const [email, setEmail] = useState(initialEmail);
  const [displayName, setDisplayName] = useState(initialName);
  const [error, setError] = useState<string | null>(null);

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    const trimmed = email.trim();
    if (!trimmed || !trimmed.includes('@')) {
      setError('Bitte gib eine gültige E-Mail-Adresse ein.');
      return;
    }
    onConnect(trimmed, displayName.trim());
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
          <div className="flex items-center gap-3">
            <div className="flex h-10 w-10 items-center justify-center rounded-2xl bg-[#DBEAFE] text-[#1D4ED8] dark:bg-[#1E3A8A] dark:text-[#93C5FD]">
              <UserCircle2 className="h-6 w-6" />
            </div>
            <div>
              <h2 className="font-display text-lg font-bold text-[#0F172A] dark:text-[#F1F5F9]">
                Konto einrichten
              </h2>
              <p className="text-xs text-[#475569] dark:text-[#94A3B8]">
                Lokal für Kalender &amp; Postfach in Thomas Ob.
              </p>
            </div>
          </div>
          <button
            type="button"
            onClick={onDismiss}
            aria-label="Schließen"
            className="flex h-9 w-9 items-center justify-center rounded-full text-[#475569] hover:bg-[#E8EEF8] dark:text-[#94A3B8] dark:hover:bg-[#1E293B]"
          >
            <X className="h-5 w-5" />
          </button>
        </div>

        <form onSubmit={handleSubmit} className="space-y-3.5">
          <div>
            <label className="mb-1 block text-xs font-semibold text-[#475569] dark:text-[#94A3B8]">
              Anzeigename
            </label>
            <input
              type="text"
              value={displayName}
              onChange={(e) => setDisplayName(e.target.value)}
              placeholder="z. B. Thomas Ob."
              className="w-full rounded-xl border border-[#CBD5E1] bg-[#F6F8FC] px-3.5 py-2.5 text-sm text-[#0F172A] outline-none focus:border-[#1D4ED8] dark:border-[#334155] dark:bg-[#0B1120] dark:text-[#F1F5F9]"
            />
          </div>

          <div>
            <label className="mb-1 block text-xs font-semibold text-[#475569] dark:text-[#94A3B8]">
              E-Mail-Adresse
            </label>
            <input
              type="email"
              value={email}
              onChange={(e) => {
                setEmail(e.target.value);
                setError(null);
              }}
              placeholder="name@gmail.com"
              className="w-full rounded-xl border border-[#CBD5E1] bg-[#F6F8FC] px-3.5 py-2.5 text-sm text-[#0F172A] outline-none focus:border-[#1D4ED8] dark:border-[#334155] dark:bg-[#0B1120] dark:text-[#F1F5F9]"
            />
          </div>

          {error && (
            <p className="rounded-xl bg-[#DC2626]/10 px-3 py-2 text-xs font-medium text-[#DC2626]">
              {error}
            </p>
          )}

          <div className="flex justify-end gap-2 pt-2">
            <button
              type="button"
              onClick={onDismiss}
              className="rounded-xl px-4 py-2 text-sm font-semibold text-[#475569] hover:bg-[#E8EEF8] dark:text-[#94A3B8] dark:hover:bg-[#1E293B]"
            >
              Abbrechen
            </button>
            <button
              type="submit"
              className="rounded-xl bg-[#1D4ED8] px-5 py-2 text-sm font-semibold text-white hover:bg-[#1E40AF] dark:bg-[#93C5FD] dark:text-[#0A2463]"
            >
              Verbinden
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
