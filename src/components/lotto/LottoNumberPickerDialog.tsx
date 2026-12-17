import React, { useState } from 'react';
import { X } from 'lucide-react';
import { LottoGameType } from '../../types/seitenwelt';
import { getGameConfig } from '../../utils/lottoEvaluator';

interface LottoNumberPickerDialogProps {
  gameType: LottoGameType;
  isDrawMode: boolean;
  initialNumbers: number[];
  initialEurozahlen: number[];
  onSave: (numbers: number[], eurozahlen: number[]) => void;
  onDismiss: () => void;
}

export function LottoNumberPickerDialog({
  gameType,
  isDrawMode,
  initialNumbers,
  initialEurozahlen,
  onSave,
  onDismiss
}: LottoNumberPickerDialogProps) {
  const cfg = getGameConfig(gameType);
  const [selected, setSelected] = useState<number[]>(() => [...initialNumbers].sort((a, b) => a - b));
  const [selectedEuro, setSelectedEuro] = useState<number[]>(() =>
    [...initialEurozahlen].sort((a, b) => a - b)
  );
  const [quickInput, setQuickInput] = useState('');
  const [error, setError] = useState<string | null>(null);

  const title =
    gameType === LottoGameType.LOTTO_6AUS49
      ? isDrawMode
        ? 'Gewinnzahlen wählen (6 aus 49)'
        : 'Tipp-Reihe wählen (6 aus 49)'
      : isDrawMode
        ? 'Gewinnzahlen wählen (5 aus 50 + 2 aus 12)'
        : 'Tipp-Reihe wählen (5 aus 50 + 2 aus 12)';

  const toggleMain = (n: number) => {
    setError(null);
    setSelected((prev) => {
      if (prev.includes(n)) return prev.filter((x) => x !== n);
      if (prev.length >= cfg.mainCount) return prev;
      return [...prev, n].sort((a, b) => a - b);
    });
  };

  const toggleEuro = (n: number) => {
    setError(null);
    setSelectedEuro((prev) => {
      if (prev.includes(n)) return prev.filter((x) => x !== n);
      if (prev.length >= cfg.euroCount) return prev;
      return [...prev, n].sort((a, b) => a - b);
    });
  };

  const applyQuickInput = () => {
    setError(null);
    const raw = quickInput.trim();
    if (!raw) return;

    if (gameType === LottoGameType.EUROJACKPOT && raw.includes('+')) {
      const [left, right] = raw.split('+');
      const mainNums = Array.from(
        new Set(
          (left.match(/\d+/g) || [])
            .map(Number)
            .filter((n) => n >= cfg.mainMin && n <= cfg.mainMax)
        )
      )
        .slice(0, cfg.mainCount)
        .sort((a, b) => a - b);
      const euroNums = Array.from(
        new Set(
          (right.match(/\d+/g) || [])
            .map(Number)
            .filter((n) => n >= cfg.euroMin && n <= cfg.euroMax)
        )
      )
        .slice(0, cfg.euroCount)
        .sort((a, b) => a - b);
      if (mainNums.length > 0) setSelected(mainNums);
      if (euroNums.length > 0) setSelectedEuro(euroNums);
      return;
    }

    const nums = Array.from(
      new Set(
        (raw.match(/\d+/g) || [])
          .map(Number)
          .filter((n) => n >= cfg.mainMin && n <= cfg.mainMax)
      )
    )
      .slice(0, cfg.mainCount)
      .sort((a, b) => a - b);
    setSelected(nums);
  };

  const isReady =
    selected.length === cfg.mainCount &&
    (cfg.euroCount === 0 || selectedEuro.length === cfg.euroCount);

  const handleSave = () => {
    if (!isReady) {
      setError(
        cfg.euroCount > 0
          ? `Bitte genau ${cfg.mainCount} Hauptzahlen und ${cfg.euroCount} Eurozahlen wählen.`
          : `Bitte genau ${cfg.mainCount} Hauptzahlen wählen.`
      );
      return;
    }
    onSave(selected, selectedEuro);
    onDismiss();
  };

  const mainGrid = Array.from({ length: cfg.mainMax }, (_, i) => i + 1);
  const euroGrid = cfg.euroCount > 0 ? Array.from({ length: cfg.euroMax }, (_, i) => i + 1) : [];

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center bg-black/55 p-3 backdrop-blur-xs"
      onClick={onDismiss}
    >
      <div
        className="max-h-[90vh] w-full max-w-md overflow-y-auto rounded-3xl border border-[#CBD5E1] bg-white p-5 shadow-2xl dark:border-[#334155] dark:bg-[#11192E]"
        onClick={(e) => e.stopPropagation()}
      >
        <div className="mb-3 flex items-start justify-between gap-2">
          <div>
            <h2 className="font-display text-base font-bold text-[#0F172A] dark:text-[#F1F5F9]">
              {title}
            </h2>
            <p className="text-xs text-[#475569] dark:text-[#94A3B8]">
              {gameType === LottoGameType.LOTTO_6AUS49
                ? 'Tippfeld 1–49: Tippe 6 Zahlen an (wie auf deinem Lottoschein)'
                : 'Tippfeld 1–50: Tippe 5 Hauptzahlen und 2 Eurozahlen an'}
            </p>
          </div>
          <button
            type="button"
            onClick={onDismiss}
            aria-label="Abbrechen"
            className="flex h-8 w-8 shrink-0 items-center justify-center rounded-full text-[#475569] hover:bg-[#E8EEF8] dark:text-[#94A3B8] dark:hover:bg-[#1E293B]"
          >
            <X className="h-4.5 w-4.5" />
          </button>
        </div>

        <div className="mb-2 flex items-center justify-between text-xs font-semibold">
          <span className="text-[#0F172A] dark:text-[#F1F5F9]">
            {selected.length} von {cfg.mainCount} Hauptzahlen gewählt
          </span>
          <button
            type="button"
            onClick={() => {
              setSelected([]);
              setSelectedEuro([]);
            }}
            className="text-[#1D4ED8] hover:underline dark:text-[#93C5FD]"
          >
            Leeren
          </button>
        </div>

        {/* 7-column Tippfeld */}
        <div className="grid grid-cols-7 gap-1.5 rounded-2xl border border-[#E2E8F0] bg-[#F6F8FC] p-2.5 dark:border-[#1E293B] dark:bg-[#0B1120]">
          {mainGrid.map((num) => {
            const active = selected.includes(num);
            return (
              <button
                key={num}
                type="button"
                onClick={() => toggleMain(num)}
                className={`font-mono-num flex h-9 items-center justify-center rounded-lg border text-xs font-bold transition ${
                  active
                    ? 'border-[#D32F2F] bg-[#D32F2F] text-white shadow-xs'
                    : 'border-[#E2E8F0] bg-white text-[#0F172A] hover:border-[#D32F2F]/50 dark:border-[#1E293B] dark:bg-[#11192E] dark:text-[#F1F5F9]'
                }`}
              >
                {num}
              </button>
            );
          })}
        </div>

        {/* Eurozahlen Grid */}
        {euroGrid.length > 0 && (
          <div className="mt-4">
            <p className="mb-1.5 text-xs font-semibold text-[#0F172A] dark:text-[#F1F5F9]">
              Eurozahlen wählen ({selectedEuro.length} von {cfg.euroCount})
            </p>
            <div className="grid grid-cols-6 gap-1.5 rounded-2xl border border-[#E2E8F0] bg-[#F6F8FC] p-2.5 dark:border-[#1E293B] dark:bg-[#0B1120]">
              {euroGrid.map((num) => {
                const active = selectedEuro.includes(num);
                return (
                  <button
                    key={num}
                    type="button"
                    onClick={() => toggleEuro(num)}
                    className={`font-mono-num flex h-9 items-center justify-center rounded-lg border text-xs font-bold transition ${
                      active
                        ? 'border-[#1D4ED8] bg-[#1D4ED8] text-white shadow-xs dark:border-[#93C5FD] dark:bg-[#93C5FD] dark:text-[#0A2463]'
                        : 'border-[#E2E8F0] bg-white text-[#0F172A] hover:border-[#1D4ED8]/50 dark:border-[#1E293B] dark:bg-[#11192E] dark:text-[#F1F5F9]'
                    }`}
                  >
                    {num}
                  </button>
                );
              })}
            </div>
          </div>
        )}

        {/* Quick comma-separated input */}
        <div className="mt-4 space-y-1.5">
          <label className="block text-[11px] font-medium text-[#475569] dark:text-[#94A3B8]">
            {gameType === LottoGameType.LOTTO_6AUS49
              ? 'Oder kommagetrennt (z. B. 4, 11, 19, 27, 35, 44)'
              : 'Oder eingeben (z. B. 5, 14, 23, 38, 47 + 3, 11)'}
          </label>
          <div className="flex gap-2">
            <input
              type="text"
              value={quickInput}
              onChange={(e) => setQuickInput(e.target.value)}
              placeholder={
                gameType === LottoGameType.LOTTO_6AUS49
                  ? '4, 11, 19, 27, 35, 44'
                  : '5, 14, 23, 38, 47 + 3, 11'
              }
              className="min-w-0 flex-1 rounded-xl border border-[#CBD5E1] bg-[#F6F8FC] px-3 py-2 text-xs text-[#0F172A] outline-none focus:border-[#1D4ED8] dark:border-[#334155] dark:bg-[#0B1120] dark:text-[#F1F5F9]"
            />
            <button
              type="button"
              onClick={applyQuickInput}
              className="shrink-0 rounded-xl bg-[#E8EEF8] px-3 py-2 text-xs font-semibold text-[#1D4ED8] hover:bg-[#DBEAFE] dark:bg-[#1E293B] dark:text-[#93C5FD]"
            >
              Übernehmen
            </button>
          </div>
        </div>

        {error && (
          <p className="mt-3 rounded-xl bg-[#DC2626]/10 px-3 py-2 text-xs font-medium text-[#DC2626]">
            {error}
          </p>
        )}

        <div className="mt-5 flex justify-end gap-2">
          <button
            type="button"
            onClick={onDismiss}
            className="rounded-xl px-4 py-2 text-xs font-semibold text-[#475569] hover:bg-[#E8EEF8] dark:text-[#94A3B8]"
          >
            Abbrechen
          </button>
          <button
            type="button"
            onClick={handleSave}
            className="rounded-xl bg-[#1D4ED8] px-5 py-2 text-xs font-semibold text-white hover:bg-[#1E40AF] dark:bg-[#93C5FD] dark:text-[#0A2463]"
          >
            Speichern
          </button>
        </div>
      </div>
    </div>
  );
}
