import React, { useState } from 'react';
import { ChevronDown, ChevronLeft, ChevronRight, ChevronUp, Trash2, Trophy } from 'lucide-react';
import { AnnualLottoBalance, LOTTO_WIN_CATEGORY_META } from '../../types/seitenwelt';
import { formatEuroAmount, LottoDateUtils } from '../../utils/lottoEvaluator';

interface LottoAnnualCounterCardProps {
  balance: AnnualLottoBalance;
  selectedYear: number;
  onSelectYear: (year: number) => void;
  onDeleteEntry: (entryId: string) => void;
}

export function LottoAnnualCounterCard({
  balance,
  selectedYear,
  onSelectYear,
  onDeleteEntry
}: LottoAnnualCounterCardProps) {
  const [expanded, setExpanded] = useState(false);

  return (
    <div className="space-y-3 rounded-3xl border-[1.5px] border-[#22C55E]/45 bg-[#F2FBF5] p-4 shadow-xs dark:border-[#34D399]/50 dark:bg-[#0E2419]">
      {/* Header + Year Switcher */}
      <div className="flex items-center justify-between gap-2">
        <div className="flex items-center gap-2.5">
          <div className="flex h-10 w-10 shrink-0 items-center justify-center rounded-2xl bg-[#DCFCE7] text-[#166534] dark:bg-[#14532D] dark:text-[#BBF7D0]">
            <Trophy className="h-5 w-5" />
          </div>
          <div>
            <h3 className="font-display text-base font-bold text-[#0F172A] dark:text-[#F1F5F9]">
              Gewinnbilanz {selectedYear}
            </h3>
            <p className="text-[11px] text-[#475569] dark:text-[#94A3B8]">
              Neustart am 01.01. • Nach Ziehungsdatum erfasst
            </p>
          </div>
        </div>

        <div className="flex items-center gap-1 rounded-xl border border-[#22C55E]/35 bg-white px-1 py-1 dark:bg-[#11192E]">
          <button
            type="button"
            onClick={() => onSelectYear(Math.max(2020, selectedYear - 1))}
            aria-label="Vorheriges Jahr"
            className="flex h-7 w-7 items-center justify-center rounded-lg text-[#0F172A] hover:bg-[#DCFCE7] dark:text-[#F1F5F9] dark:hover:bg-[#14532D]"
          >
            <ChevronLeft className="h-4 w-4" />
          </button>
          <span className="font-mono-num px-1.5 text-xs font-bold text-[#0F172A] dark:text-[#F1F5F9]">
            {selectedYear}
          </span>
          <button
            type="button"
            onClick={() => onSelectYear(Math.min(2100, selectedYear + 1))}
            aria-label="Nächstes Jahr"
            className="flex h-7 w-7 items-center justify-center rounded-lg text-[#0F172A] hover:bg-[#DCFCE7] dark:text-[#F1F5F9] dark:hover:bg-[#14532D]"
          >
            <ChevronRight className="h-4 w-4" />
          </button>
        </div>
      </div>

      {/* Total Prize Box */}
      <div className="rounded-2xl border border-[#22C55E]/35 bg-white p-3.5 dark:bg-[#11192E]">
        <p className="text-xs font-medium text-[#475569] dark:text-[#94A3B8]">
          Gesamtgewinn {selectedYear}
        </p>
        <p className="font-mono-num mt-0.5 text-2xl font-bold text-[#166534] dark:text-[#6EE7B7]">
          {formatEuroAmount(balance.totalEuros)}
        </p>
        <div className="mt-2.5 grid grid-cols-2 gap-2 border-t border-[#E2E8F0] pt-2.5 text-xs dark:border-[#1E293B]">
          <div>
            <span className="text-[#475569] dark:text-[#94A3B8]">LOTTO 6aus49:</span>{' '}
            <strong className="font-mono-num text-[#0F172A] dark:text-[#F1F5F9]">
              {formatEuroAmount(balance.lotto6aus49Euros)}
            </strong>
          </div>
          <div>
            <span className="text-[#475569] dark:text-[#94A3B8]">Eurojackpot:</span>{' '}
            <strong className="font-mono-num text-[#0F172A] dark:text-[#F1F5F9]">
              {formatEuroAmount(balance.eurojackpotEuros)}
            </strong>
          </div>
          <div>
            <span className="text-[#475569] dark:text-[#94A3B8]">Spiel 77:</span>{' '}
            <strong className="font-mono-num text-[#0F172A] dark:text-[#F1F5F9]">
              {formatEuroAmount(balance.spiel77Euros)}
            </strong>
          </div>
          <div>
            <span className="text-[#475569] dark:text-[#94A3B8]">SUPER 6:</span>{' '}
            <strong className="font-mono-num text-[#0F172A] dark:text-[#F1F5F9]">
              {formatEuroAmount(balance.super6Euros)}
            </strong>
          </div>
        </div>
      </div>

      {/* Expandable Entries */}
      <button
        type="button"
        onClick={() => setExpanded((v) => !v)}
        className="flex w-full items-center justify-between rounded-xl px-2 py-1 text-xs font-semibold text-[#166534] hover:bg-[#DCFCE7]/70 dark:text-[#BBF7D0] dark:hover:bg-[#14532D]/50"
      >
        <span>Erfasste Gewinne ({balance.winCount})</span>
        {expanded ? <ChevronUp className="h-4 w-4" /> : <ChevronDown className="h-4 w-4" />}
      </button>

      {expanded && (
        <div className="space-y-2">
          {balance.entries.length === 0 ? (
            <p className="rounded-xl bg-white/80 p-3 text-center text-xs text-[#475569] dark:bg-[#11192E] dark:text-[#94A3B8]">
              Im Jahr {selectedYear} wurden noch keine Gewinne verbucht.
            </p>
          ) : (
            balance.entries.map((entry) => (
              <div
                key={entry.id}
                className="flex items-center justify-between gap-2 rounded-2xl border border-[#E2E8F0] bg-white p-3 text-xs dark:border-[#1E293B] dark:bg-[#11192E]"
              >
                <div className="min-w-0 flex-1">
                  <div className="flex items-center gap-1.5">
                    <span className="truncate font-bold text-[#0F172A] dark:text-[#F1F5F9]">
                      {entry.ticketTitle || LOTTO_WIN_CATEGORY_META[entry.category]?.displayName}
                    </span>
                    <span
                      className={`rounded-md px-1.5 py-0.5 text-[10px] font-bold ${
                        entry.isManual
                          ? 'bg-[#FEF3C7] text-[#92400E] dark:bg-[#78350F] dark:text-[#FEF3C7]'
                          : 'bg-[#DBEAFE] text-[#1E40AF] dark:bg-[#1E3A8A] dark:text-[#DBEAFE]'
                      }`}
                    >
                      {entry.isManual ? 'Manuell' : 'Auto'}
                    </span>
                  </div>
                  <p className="mt-0.5 text-[11px] text-[#475569] dark:text-[#94A3B8]">
                    {LOTTO_WIN_CATEGORY_META[entry.category]?.displayName} •{' '}
                    {LottoDateUtils.isoToGermanDisplay(entry.drawDateIso)}
                    {entry.note ? ` • ${entry.note}` : ''}
                  </p>
                </div>

                <div className="flex shrink-0 items-center gap-2">
                  <span className="font-mono-num font-bold text-[#047857] dark:text-[#6EE7B7]">
                    {formatEuroAmount(entry.amountEuros)}
                  </span>
                  <button
                    type="button"
                    onClick={() => onDeleteEntry(entry.id)}
                    aria-label="Gewinneintrag löschen"
                    className="flex h-7 w-7 items-center justify-center rounded-lg text-[#DC2626] hover:bg-[#DC2626]/10"
                  >
                    <Trash2 className="h-3.5 w-3.5" />
                  </button>
                </div>
              </div>
            ))
          )}
        </div>
      )}
    </div>
  );
}
