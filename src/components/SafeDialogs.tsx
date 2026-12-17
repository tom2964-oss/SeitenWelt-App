import React, { useState } from 'react';
import { Delete, ExternalLink, KeyRound, Lock, Shield, ShieldCheck, X } from 'lucide-react';
import { saveSafePin, verifySafePin } from '../utils/safePin';

export type SafePinModalMode = 'SETUP' | 'UNLOCK' | 'CHANGE';

interface SafePinDialogProps {
  mode: SafePinModalMode;
  onSuccess: () => void;
  onDismiss: () => void;
}

export function SafePinDialog({ mode, onSuccess, onDismiss }: SafePinDialogProps) {
  const [step, setStep] = useState<'ENTER' | 'CONFIRM'>('ENTER');
  const [pinInput, setPinInput] = useState('');
  const [firstPin, setFirstPin] = useState('');
  const [error, setError] = useState<string | null>(null);

  const isConfirmFlow = mode === 'SETUP' || mode === 'CHANGE';

  const title =
    mode === 'UNLOCK'
      ? 'Safe entsperren'
      : mode === 'SETUP'
        ? step === 'ENTER'
          ? 'Safe-PIN festlegen'
          : 'PIN bestätigen'
        : step === 'ENTER'
          ? 'Neuen PIN festlegen'
          : 'Neuen PIN bestätigen';

  const subtitle =
    mode === 'UNLOCK'
      ? 'Gib deinen 4-stelligen PIN-Code ein.'
      : step === 'CONFIRM'
        ? 'Gib deinen 4-stelligen PIN-Code zur Bestätigung erneut ein.'
        : mode === 'SETUP'
          ? 'Lege einen 4-stelligen PIN-Code für deinen Safe fest.'
          : 'Gib einen neuen 4-stelligen PIN-Code ein.';

  const handleDigit = async (digit: string) => {
    if (pinInput.length >= 4) return;
    const next = pinInput + digit;
    setError(null);
    setPinInput(next);

    if (next.length === 4) {
      if (mode === 'UNLOCK') {
        const ok = await verifySafePin(next);
        if (ok) {
          onSuccess();
        } else {
          setError('Falscher PIN-Code. Bitte erneut versuchen.');
          setPinInput('');
        }
      } else if (isConfirmFlow) {
        if (step === 'ENTER') {
          setFirstPin(next);
          setPinInput('');
          setStep('CONFIRM');
        } else if (next === firstPin) {
          await saveSafePin(next);
          onSuccess();
        } else {
          setError('PIN-Codes stimmen nicht überein. Bitte erneut eingeben.');
          setFirstPin('');
          setPinInput('');
          setStep('ENTER');
        }
      }
    }
  };

  const digits = ['1', '2', '3', '4', '5', '6', '7', '8', '9'];

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center bg-black/55 p-4 backdrop-blur-xs"
      onClick={onDismiss}
    >
      <div
        className="w-full max-w-sm rounded-3xl border border-[#CBD5E1] bg-white p-6 shadow-2xl dark:border-[#334155] dark:bg-[#11192E]"
        onClick={(e) => e.stopPropagation()}
      >
        <div className="mb-3 flex items-center justify-between">
          <div className="flex h-11 w-11 items-center justify-center rounded-2xl bg-[#FEF3C7] text-[#B45309] dark:bg-[#5C3409] dark:text-[#FBBF24]">
            <Lock className="h-5 w-5" />
          </div>
          <button
            type="button"
            onClick={onDismiss}
            className="flex h-9 w-9 items-center justify-center rounded-full text-[#475569] hover:bg-[#E8EEF8] dark:text-[#94A3B8] dark:hover:bg-[#1E293B]"
            aria-label="Abbrechen"
          >
            <X className="h-5 w-5" />
          </button>
        </div>

        <h2 className="font-display text-lg font-bold text-[#0F172A] dark:text-[#F1F5F9]">
          {title}
        </h2>
        <p className="mt-1 text-xs text-[#475569] dark:text-[#94A3B8]">{subtitle}</p>

        {/* 4 PIN dots */}
        <div className="my-5 flex justify-center gap-4">
          {[0, 1, 2, 3].map((idx) => {
            const filled = idx < pinInput.length;
            return (
              <div
                key={idx}
                className={`h-4 w-4 rounded-full border-2 transition-all ${
                  filled
                    ? 'scale-110 border-[#B45309] bg-[#B45309] dark:border-[#FBBF24] dark:bg-[#FBBF24]'
                    : 'border-[#CBD5E1] bg-transparent dark:border-[#334155]'
                }`}
              />
            );
          })}
        </div>

        {error && (
          <p className="mb-4 rounded-xl bg-[#DC2626]/10 px-3 py-2 text-center text-xs font-medium text-[#DC2626]">
            {error}
          </p>
        )}

        {/* Keypad */}
        <div className="grid grid-cols-3 gap-2.5">
          {digits.map((d) => (
            <button
              key={d}
              type="button"
              onClick={() => void handleDigit(d)}
              className="font-mono-num flex h-13 items-center justify-center rounded-2xl border border-[#E2E8F0] bg-[#F6F8FC] text-lg font-bold text-[#0F172A] transition active:scale-95 hover:bg-[#E8EEF8] dark:border-[#1E293B] dark:bg-[#1E293B] dark:text-[#F1F5F9] dark:hover:bg-[#334155]"
            >
              {d}
            </button>
          ))}
          <button
            type="button"
            onClick={() => {
              setPinInput('');
              setError(null);
            }}
            className="flex h-13 items-center justify-center rounded-2xl border border-[#E2E8F0] bg-[#F6F8FC] text-sm font-bold text-[#475569] hover:bg-[#E8EEF8] dark:border-[#1E293B] dark:bg-[#1E293B] dark:text-[#94A3B8]"
            aria-label="Eingabe löschen"
          >
            C
          </button>
          <button
            type="button"
            onClick={() => void handleDigit('0')}
            className="font-mono-num flex h-13 items-center justify-center rounded-2xl border border-[#E2E8F0] bg-[#F6F8FC] text-lg font-bold text-[#0F172A] transition active:scale-95 hover:bg-[#E8EEF8] dark:border-[#1E293B] dark:bg-[#1E293B] dark:text-[#F1F5F9] dark:hover:bg-[#334155]"
          >
            0
          </button>
          <button
            type="button"
            onClick={() => setPinInput((p) => p.slice(0, -1))}
            className="flex h-13 items-center justify-center rounded-2xl border border-[#E2E8F0] bg-[#F6F8FC] text-[#475569] hover:bg-[#E8EEF8] dark:border-[#1E293B] dark:bg-[#1E293B] dark:text-[#94A3B8]"
            aria-label="Letzte Ziffer löschen"
          >
            <Delete className="h-5 w-5" />
          </button>
        </div>
      </div>
    </div>
  );
}

interface SafeFolderDialogProps {
  onOpenUrl: (url: string, titleHint: string) => void;
  onChangePin: () => void;
  onDismiss: () => void;
}

export function SafeFolderDialog({
  onOpenUrl,
  onChangePin,
  onDismiss
}: SafeFolderDialogProps) {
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
            <div className="flex h-11 w-11 items-center justify-center rounded-2xl bg-[#FEF3C7] text-[#B45309] dark:bg-[#5C3409] dark:text-[#FBBF24]">
              <ShieldCheck className="h-6 w-6" />
            </div>
            <div>
              <h2 className="font-display text-lg font-bold text-[#0F172A] dark:text-[#F1F5F9]">
                Safe
              </h2>
              <p className="text-xs text-[#475569] dark:text-[#94A3B8]">
                Geschützte Sicherheits-Apps
              </p>
            </div>
          </div>
          <div className="flex items-center gap-1">
            <button
              type="button"
              onClick={onChangePin}
              title="PIN ändern"
              aria-label="PIN ändern"
              className="flex h-9 w-9 items-center justify-center rounded-full text-[#B45309] hover:bg-[#FEF3C7] dark:text-[#FBBF24] dark:hover:bg-[#5C3409]"
            >
              <KeyRound className="h-4.5 w-4.5" />
            </button>
            <button
              type="button"
              onClick={onDismiss}
              aria-label="Safe schließen"
              className="flex h-9 w-9 items-center justify-center rounded-full text-[#475569] hover:bg-[#E8EEF8] dark:text-[#94A3B8] dark:hover:bg-[#1E293B]"
            >
              <X className="h-5 w-5" />
            </button>
          </div>
        </div>

        <div className="space-y-3">
          <button
            type="button"
            onClick={() => {
              onOpenUrl('https://www.wireguard.com', 'WireGuard');
              onDismiss();
            }}
            className="flex w-full items-center gap-3.5 rounded-2xl border border-[#E2E8F0] bg-[#F6F8FC] p-3.5 text-left transition hover:border-[#B45309]/50 hover:bg-[#FEF3C7]/40 dark:border-[#1E293B] dark:bg-[#1E293B]/60 dark:hover:bg-[#5C3409]/40"
          >
            <div className="flex h-11 w-11 shrink-0 items-center justify-center rounded-xl bg-[#FEF3C7] text-[#B45309] dark:bg-[#5C3409] dark:text-[#FBBF24]">
              <Shield className="h-5 w-5" />
            </div>
            <div className="min-w-0 flex-1">
              <p className="text-sm font-semibold text-[#0F172A] dark:text-[#F1F5F9]">
                WireGuard
              </p>
              <p className="text-xs text-[#475569] dark:text-[#94A3B8]">
                VPN-Verbindungen &amp; WireGuard-Website öffnen
              </p>
            </div>
            <ExternalLink className="h-4 w-4 shrink-0 text-[#475569] dark:text-[#94A3B8]" />
          </button>

          <button
            type="button"
            onClick={() => {
              onOpenUrl('https://2fas.com', '2FAS Auth');
              onDismiss();
            }}
            className="flex w-full items-center gap-3.5 rounded-2xl border border-[#E2E8F0] bg-[#F6F8FC] p-3.5 text-left transition hover:border-[#B45309]/50 hover:bg-[#FEF3C7]/40 dark:border-[#1E293B] dark:bg-[#1E293B]/60 dark:hover:bg-[#5C3409]/40"
          >
            <div className="flex h-11 w-11 shrink-0 items-center justify-center rounded-xl bg-[#FEF3C7] text-[#B45309] dark:bg-[#5C3409] dark:text-[#FBBF24]">
              <Lock className="h-5 w-5" />
            </div>
            <div className="min-w-0 flex-1">
              <p className="text-sm font-semibold text-[#0F172A] dark:text-[#F1F5F9]">
                2FAS Auth
              </p>
              <p className="text-xs text-[#475569] dark:text-[#94A3B8]">
                Zwei-Faktor-Authentifizierung &amp; 2fas.com öffnen
              </p>
            </div>
            <ExternalLink className="h-4 w-4 shrink-0 text-[#475569] dark:text-[#94A3B8]" />
          </button>
        </div>

        <div className="mt-4 flex justify-end">
          <button
            type="button"
            onClick={onDismiss}
            className="rounded-xl px-4 py-2 text-sm font-semibold text-[#475569] hover:bg-[#E8EEF8] dark:text-[#94A3B8] dark:hover:bg-[#1E293B]"
          >
            Schließen
          </button>
        </div>
      </div>
    </div>
  );
}
