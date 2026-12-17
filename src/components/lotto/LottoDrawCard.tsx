import React from 'react';
import { CloudDownload, Grid3X3, Loader2, RotateCcw } from 'lucide-react';
import { LottoDrawResult, LottoGameType } from '../../types/seitenwelt';
import { LottoNumberBall } from './LottoNumberBall';

interface LottoDrawCardProps {
  gameType: LottoGameType;
  draw: LottoDrawResult;
  drawMetaLabel: string | null;
  isFetchingDraw: boolean;
  fetchError: string | null;
  onFetchLatest: () => void;
  onOpenDrawPicker: () => void;
  onUpdateSuperzahl: (sz: number | null) => void;
  onUpdateSpiel77: (val: string) => void;
  onUpdateSuper6: (val: string) => void;
  onUpdateDrawDate: (val: string) => void;
  onClearDraw: () => void;
}

export function LottoDrawCard({
  gameType,
  draw,
  drawMetaLabel,
  isFetchingDraw,
  fetchError,
  onFetchLatest,
  onOpenDrawPicker,
  onUpdateSuperzahl,
  onUpdateSpiel77,
  onUpdateSuper6,
  onUpdateDrawDate,
  onClearDraw
}: LottoDrawCardProps) {
  const is6aus49 = gameType === LottoGameType.LOTTO_6AUS49;

  return (
    <div className="space-y-3 rounded-3xl border border-[#E2E8F0] bg-white p-4 shadow-xs dark:border-[#1E293B] dark:bg-[#11192E]">
      <div className="flex items-start justify-between gap-2">
        <div>
          <h3 className="font-display text-base font-bold text-[#0F172A] dark:text-[#F1F5F9]">
            2. Offizielle Gewinnzahlen
          </h3>
          <p className="mt-0.5 text-xs text-[#475569] dark:text-[#94A3B8]">
            {is6aus49
              ? 'Lade automatisch die neueste Ziehung oder wähle die 6 Gewinnzahlen (1–49) und Superzahl (0–9).'
              : 'Lade automatisch die neueste Ziehung oder wähle die 5 Gewinnzahlen (1–50) und 2 Eurozahlen (1–12).'}
          </p>
        </div>
        {(draw.winningNumbers.length > 0 || draw.superzahl !== null) && (
          <button
            type="button"
            onClick={onClearDraw}
            title="Zurücksetzen"
            className="flex h-8 w-8 shrink-0 items-center justify-center rounded-xl text-[#475569] hover:bg-[#E8EEF8] dark:text-[#94A3B8]"
          >
            <RotateCcw className="h-4 w-4" />
          </button>
        )}
      </div>

      {/* Fetch Live + Manual Picker */}
      <div className="flex flex-wrap gap-2">
        <button
          type="button"
          onClick={onFetchLatest}
          disabled={isFetchingDraw}
          className="inline-flex flex-1 items-center justify-center gap-2 rounded-2xl bg-[#1D4ED8] px-4 py-2.5 text-xs font-semibold text-white transition hover:bg-[#1E40AF] disabled:opacity-60 dark:bg-[#93C5FD] dark:text-[#0A2463]"
        >
          {isFetchingDraw ? (
            <Loader2 className="h-4 w-4 animate-spin" />
          ) : (
            <CloudDownload className="h-4 w-4" />
          )}
          {isFetchingDraw
            ? 'Aktuelle Ziehung wird geladen…'
            : 'Aktuelle Ziehung automatisch laden'}
        </button>

        <button
          type="button"
          onClick={onOpenDrawPicker}
          className="inline-flex items-center justify-center gap-1.5 rounded-2xl border border-[#CBD5E1] bg-[#F6F8FC] px-3.5 py-2.5 text-xs font-semibold text-[#0F172A] hover:bg-[#E8EEF8] dark:border-[#334155] dark:bg-[#1E293B] dark:text-[#F1F5F9]"
        >
          <Grid3X3 className="h-4 w-4" />
          Zahlenfeld
        </button>
      </div>

      {fetchError && (
        <p className="rounded-xl bg-[#DC2626]/10 px-3 py-2 text-xs font-medium text-[#DC2626]">
          {fetchError}
        </p>
      )}

      {drawMetaLabel && (
        <p className="text-xs font-semibold text-[#059669] dark:text-[#6EE7B7]">
          Offizielle Ziehung: {drawMetaLabel}
        </p>
      )}

      {/* Winning Numbers Display */}
      {draw.winningNumbers.length > 0 && (
        <div className="flex flex-wrap items-center gap-2 rounded-2xl bg-[#F6F8FC] p-3 dark:bg-[#0B1120]">
          {draw.winningNumbers.map((num) => (
            <LottoNumberBall key={num} number={num} />
          ))}
          {is6aus49 && draw.superzahl !== null && (
            <>
              <span className="px-1 text-xs font-bold text-[#475569] dark:text-[#94A3B8]">
                SZ
              </span>
              <LottoNumberBall number={draw.superzahl} isSuperzahl />
            </>
          )}
          {!is6aus49 &&
            draw.winningEurozahlen.map((ez) => (
              <LottoNumberBall key={`ez-${ez}`} number={ez} isEurozahl />
            ))}
        </div>
      )}

      {/* Superzahl Quick Picker for 6aus49 */}
      {is6aus49 && (
        <div className="space-y-1.5">
          <label className="block text-xs font-semibold text-[#475569] dark:text-[#94A3B8]">
            Offizielle Superzahl (0–9):
          </label>
          <div className="grid grid-cols-10 gap-1">
            {[0, 1, 2, 3, 4, 5, 6, 7, 8, 9].map((sz) => {
              const active = draw.superzahl === sz;
              return (
                <button
                  key={sz}
                  type="button"
                  onClick={() => onUpdateSuperzahl(active ? null : sz)}
                  className={`font-mono-num flex h-8 items-center justify-center rounded-lg border text-xs font-bold transition ${
                    active
                      ? 'border-[#B45309] bg-[#FEF3C7] text-[#B45309] dark:border-[#FCD34D] dark:bg-[#78350F] dark:text-[#FCD34D]'
                      : 'border-[#E2E8F0] bg-[#F6F8FC] text-[#475569] dark:border-[#1E293B] dark:bg-[#0B1120] dark:text-[#94A3B8]'
                  }`}
                >
                  {sz}
                </button>
              );
            })}
          </div>
        </div>
      )}

      {/* Addon Numbers + Draw Date */}
      <div className="grid grid-cols-1 gap-2 sm:grid-cols-3">
        <div>
          <label className="mb-1 block text-[11px] font-medium text-[#475569] dark:text-[#94A3B8]">
            Ziehungstag (TT.MM.JJJJ)
          </label>
          <input
            type="text"
            value={draw.drawDateDisplay || draw.drawDateIso}
            onChange={(e) => onUpdateDrawDate(e.target.value)}
            placeholder="z. B. 14.12.2026"
            className="font-mono-num w-full rounded-xl border border-[#CBD5E1] bg-[#F6F8FC] px-3 py-2 text-xs text-[#0F172A] outline-none focus:border-[#1D4ED8] dark:border-[#334155] dark:bg-[#0B1120] dark:text-[#F1F5F9]"
          />
        </div>
        {is6aus49 && (
          <>
            <div>
              <label className="mb-1 block text-[11px] font-medium text-[#475569] dark:text-[#94A3B8]">
                Spiel 77 (7 Ziffern, optional)
              </label>
              <input
                type="text"
                inputMode="numeric"
                maxLength={7}
                value={draw.spiel77Number}
                onChange={(e) => onUpdateSpiel77(e.target.value.replace(/\D/g, '').slice(0, 7))}
                placeholder="1234567"
                className="font-mono-num w-full rounded-xl border border-[#CBD5E1] bg-[#F6F8FC] px-3 py-2 text-xs text-[#0F172A] outline-none focus:border-[#1D4ED8] dark:border-[#334155] dark:bg-[#0B1120] dark:text-[#F1F5F9]"
              />
            </div>
            <div>
              <label className="mb-1 block text-[11px] font-medium text-[#475569] dark:text-[#94A3B8]">
                SUPER 6 (6 Ziffern, optional)
              </label>
              <input
                type="text"
                inputMode="numeric"
                maxLength={6}
                value={draw.super6Number}
                onChange={(e) => onUpdateSuper6(e.target.value.replace(/\D/g, '').slice(0, 6))}
                placeholder="123456"
                className="font-mono-num w-full rounded-xl border border-[#CBD5E1] bg-[#F6F8FC] px-3 py-2 text-xs text-[#0F172A] outline-none focus:border-[#1D4ED8] dark:border-[#334155] dark:bg-[#0B1120] dark:text-[#F1F5F9]"
              />
            </div>
          </>
        )}
      </div>
    </div>
  );
}
