import React from 'react';
import { Award, CheckCircle2, Info } from 'lucide-react';
import { LottoEvaluationSummary, LottoGameType } from '../../types/seitenwelt';
import { formatEuroAmount } from '../../utils/lottoEvaluator';
import { LottoNumberBall } from './LottoNumberBall';

interface LottoEvaluationCardProps {
  gameType: LottoGameType;
  summary: LottoEvaluationSummary;
  hasRows: boolean;
}

export function LottoEvaluationCard({
  gameType,
  summary,
  hasRows
}: LottoEvaluationCardProps) {
  const is6aus49 = gameType === LottoGameType.LOTTO_6AUS49;

  return (
    <div className="space-y-3 rounded-3xl border border-[#E2E8F0] bg-white p-4 shadow-xs dark:border-[#1E293B] dark:bg-[#11192E]">
      <h3 className="font-display text-base font-bold text-[#0F172A] dark:text-[#F1F5F9]">
        3. Auswertung &amp; Treffer
      </h3>

      {!hasRows || !summary.isDrawComplete ? (
        <div className="flex items-start gap-2.5 rounded-2xl bg-[#F6F8FC] p-3.5 text-xs text-[#475569] dark:bg-[#0B1120] dark:text-[#94A3B8]">
          <Info className="mt-0.5 h-4 w-4 shrink-0 text-[#1D4ED8] dark:text-[#93C5FD]" />
          <p>
            {is6aus49
              ? 'Gib mindestens eine Tipp-Reihe und alle 6 Gewinnzahlen ein, um die Auswertung zu sehen.'
              : 'Gib mindestens eine Tipp-Reihe sowie 5 Gewinnzahlen und 2 Eurozahlen ein, um die Auswertung zu sehen.'}
          </p>
        </div>
      ) : (
        <div className="space-y-3">
          {/* Summary Banner */}
          <div
            className={`rounded-2xl border p-3.5 ${
              summary.hasAnyWin
                ? 'border-[#047857]/40 bg-[#D1FAE5]/60 dark:border-[#6EE7B7]/40 dark:bg-[#064E3B]/50'
                : 'border-[#E2E8F0] bg-[#F6F8FC] dark:border-[#1E293B] dark:bg-[#0B1120]'
            }`}
          >
            <div className="flex items-center justify-between gap-2">
              <div className="flex items-center gap-2">
                {summary.hasAnyWin ? (
                  <Award className="h-5 w-5 text-[#047857] dark:text-[#6EE7B7]" />
                ) : (
                  <CheckCircle2 className="h-5 w-5 text-[#475569] dark:text-[#94A3B8]" />
                )}
                <span className="font-display text-sm font-bold text-[#0F172A] dark:text-[#F1F5F9]">
                  {summary.hasAnyWin
                    ? `Geschätzter Gesamtgewinn: ${formatEuroAmount(summary.totalEstimatedWinEuros)}`
                    : 'Kein Gewinn in dieser Ziehung'}
                </span>
              </div>
            </div>

            <p className="mt-1 text-xs text-[#475569] dark:text-[#94A3B8]">
              {summary.winningRowsCount > 0
                ? `${summary.winningRowsCount} von ${summary.evaluations.length} Reihen mit Gewinnklasse`
                : `Bisher kein Gewinnrang in ${summary.evaluations.length} geprüften Reihen`}
              {summary.hasAnyWin && ' • Richtwerte (offizielle Quoten variieren je Ziehung)'}
            </p>

            {is6aus49 && (
              <p className="mt-1 text-xs font-medium text-[#B45309] dark:text-[#FCD34D]">
                {summary.ticketSuperzahl !== null
                  ? summary.superzahlMatched
                    ? `Superzahl ${summary.ticketSuperzahl} getroffen!`
                    : `Schein-Superzahl: ${summary.ticketSuperzahl} (nicht getroffen)`
                  : 'Keine Losnummer / Schein-Superzahl hinterlegt'}
              </p>
            )}
          </div>

          {/* Addon Lottery Badges */}
          {(summary.spiel77Evaluation || summary.super6Evaluation) && (
            <div className="grid grid-cols-1 gap-2 sm:grid-cols-2">
              {summary.spiel77Evaluation && (
                <div className="rounded-2xl border border-[#E2E8F0] bg-[#F6F8FC] p-3 text-xs dark:border-[#1E293B] dark:bg-[#0B1120]">
                  <div className="flex items-center justify-between font-bold text-[#0F172A] dark:text-[#F1F5F9]">
                    <span>Spiel 77</span>
                    {summary.spiel77Evaluation.prizeInfo && (
                      <span className="text-[#047857] dark:text-[#6EE7B7]">
                        {summary.spiel77Evaluation.prizeInfo.label}
                      </span>
                    )}
                  </div>
                  <p className="mt-0.5 text-[#475569] dark:text-[#94A3B8]">
                    {summary.spiel77Evaluation.matchedRightDigits > 0
                      ? `Spiel 77: ${summary.spiel77Evaluation.matchedRightDigits} Endziffer(n)`
                      : 'Spiel 77: Kein Endziffern-Treffer'}
                  </p>
                </div>
              )}
              {summary.super6Evaluation && (
                <div className="rounded-2xl border border-[#E2E8F0] bg-[#F6F8FC] p-3 text-xs dark:border-[#1E293B] dark:bg-[#0B1120]">
                  <div className="flex items-center justify-between font-bold text-[#0F172A] dark:text-[#F1F5F9]">
                    <span>SUPER 6</span>
                    {summary.super6Evaluation.prizeInfo && (
                      <span className="text-[#047857] dark:text-[#6EE7B7]">
                        {summary.super6Evaluation.prizeInfo.label}
                      </span>
                    )}
                  </div>
                  <p className="mt-0.5 text-[#475569] dark:text-[#94A3B8]">
                    {summary.super6Evaluation.matchedRightDigits > 0
                      ? `SUPER 6: ${summary.super6Evaluation.matchedRightDigits} Endziffer(n)`
                      : 'SUPER 6: Kein Endziffern-Treffer'}
                  </p>
                </div>
              )}
            </div>
          )}

          {/* Row-by-row breakdown */}
          <div className="space-y-2">
            {summary.evaluations.map((ev) => {
              const matchedSet = new Set(ev.matchedNumbers);
              const matchedEzSet = new Set(ev.matchedEurozahlen);
              return (
                <div
                  key={ev.row.id}
                  className="rounded-2xl border border-[#E2E8F0] bg-[#F6F8FC] p-3 dark:border-[#1E293B] dark:bg-[#0B1120]"
                >
                  <div className="mb-2 flex items-center justify-between text-xs">
                    <span className="font-bold text-[#0F172A] dark:text-[#F1F5F9]">
                      Reihe {ev.rowIndex} •{' '}
                      {is6aus49
                        ? ev.superzahlMatched
                          ? `${ev.matchCount} Richtige + SZ`
                          : `${ev.matchCount} Richtige`
                        : `${ev.matchCount} Richtige + ${ev.eurozahlMatchCount} EZ`}
                    </span>
                    {ev.gewinnklasse !== null ? (
                      <span className="rounded-lg bg-[#D1FAE5] px-2 py-0.5 font-bold text-[#047857] dark:bg-[#064E3B] dark:text-[#6EE7B7]">
                        GK {ev.gewinnklasse} • {ev.prizeInfo?.label}
                      </span>
                    ) : (
                      <span className="text-[#475569] dark:text-[#94A3B8]">–</span>
                    )}
                  </div>
                  <div className="flex flex-wrap items-center gap-1.5">
                    {ev.row.numbers.map((n) => (
                      <LottoNumberBall
                        key={n}
                        number={n}
                        size="sm"
                        isMatched={matchedSet.has(n)}
                      />
                    ))}
                    {ev.row.eurozahlen.map((ez) => (
                      <LottoNumberBall
                        key={`e-${ez}`}
                        number={ez}
                        size="sm"
                        isEurozahl={!matchedEzSet.has(ez)}
                        isMatched={matchedEzSet.has(ez)}
                      />
                    ))}
                  </div>
                </div>
              );
            })}
          </div>
        </div>
      )}
    </div>
  );
}
