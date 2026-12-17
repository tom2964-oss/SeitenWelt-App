import React, { useMemo, useState } from 'react';
import { CloudDownload, Loader2, Plus, Sparkles, Trash2, X } from 'lucide-react';
import {
  FetchedLottoDraw,
  LottoDrawResult,
  LottoDrawSchedule,
  LottoGameType,
  LottoTicketRow,
  LottoWinCategory,
  LOTTO_SCHEDULE_META,
  LOTTO_WIN_CATEGORY_META,
  SavedLottoTicket
} from '../../types/seitenwelt';
import {
  currentWeekDefaultLabel,
  evaluateTicket,
  formatEuroAmount,
  generateRow,
  LottoDateUtils,
  resolveGameType,
  resolveScheduleForGame,
  scheduleOptionsFor,
  ticketToLastDrawResult,
  ticketToRows
} from '../../utils/lottoEvaluator';
import { formatDrawSummaryLabel } from '../../utils/lottoDrawService';
import { makeId } from '../../utils/url';
import { LottoNumberBall } from './LottoNumberBall';
import { LottoNumberPickerDialog } from './LottoNumberPickerDialog';
import { LottoEvaluationCard } from './LottoEvaluationCard';

// 1. Game Choice Dialog
export function LottoGameChoiceDialog({
  onSelect,
  onDismiss
}: {
  onSelect: (gameType: LottoGameType) => void;
  onDismiss: () => void;
}) {
  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-4 backdrop-blur-xs"
      onClick={onDismiss}
    >
      <div
        className="w-full max-w-sm rounded-3xl border border-[#CBD5E1] bg-white p-5 shadow-2xl dark:border-[#334155] dark:bg-[#11192E]"
        onClick={(e) => e.stopPropagation()}
      >
        <div className="mb-3 flex items-center justify-between">
          <h2 className="font-display text-lg font-bold text-[#0F172A] dark:text-[#F1F5F9]">
            Spielart wählen
          </h2>
          <button
            type="button"
            onClick={onDismiss}
            className="flex h-8 w-8 items-center justify-center rounded-full text-[#475569] hover:bg-[#E8EEF8]"
          >
            <X className="h-4.5 w-4.5" />
          </button>
        </div>
        <p className="mb-4 text-xs text-[#475569] dark:text-[#94A3B8]">
          Für welche Lotterie möchtest du einen neuen Schein anlegen?
        </p>

        <div className="space-y-2.5">
          <button
            type="button"
            onClick={() => {
              onSelect(LottoGameType.LOTTO_6AUS49);
              onDismiss();
            }}
            className="w-full rounded-2xl border border-[#22C55E]/50 bg-[#F2FBF5] p-4 text-left transition hover:border-[#22C55E] dark:bg-[#0E2419]"
          >
            <p className="font-display text-sm font-bold text-[#0F172A] dark:text-[#F1F5F9]">
              LOTTO 6aus49
            </p>
            <p className="text-xs text-[#475569] dark:text-[#94A3B8]">6 aus 49 + Superzahl</p>
          </button>
          <button
            type="button"
            onClick={() => {
              onSelect(LottoGameType.EUROJACKPOT);
              onDismiss();
            }}
            className="w-full rounded-2xl border border-[#3B82F6]/50 bg-[#F3F8FF] p-4 text-left transition hover:border-[#3B82F6] dark:bg-[#101D36]"
          >
            <p className="font-display text-sm font-bold text-[#0F172A] dark:text-[#F1F5F9]">
              Eurojackpot
            </p>
            <p className="text-xs text-[#475569] dark:text-[#94A3B8]">
              5 aus 50 + 2 aus 12
            </p>
          </button>
        </div>
      </div>
    </div>
  );
}

// 2. Ticket Editor Dialog
export function LottoTicketEditorDialog({
  gameType,
  existingTicket,
  onSave,
  onDismiss
}: {
  gameType: LottoGameType;
  existingTicket?: SavedLottoTicket | null;
  onSave: (data: {
    id?: string;
    title: string;
    gameType: LottoGameType;
    rows: LottoTicketRow[];
    losnummer: string;
    superzahl: number | null;
    spiel77Enabled: boolean;
    super6Enabled: boolean;
    stakeEuros: number;
    drawSchedule: LottoDrawSchedule;
    weekLabel: string;
    durationWeeks: number;
  }) => { ok: boolean; error?: string };
  onDismiss: () => void;
}) {
  const is6aus49 = gameType === LottoGameType.LOTTO_6AUS49;
  const [title, setTitle] = useState(existingTicket?.title ?? '');
  const [rows, setRows] = useState<LottoTicketRow[]>(() =>
    existingTicket ? ticketToRows(existingTicket) : [generateRow(gameType)]
  );
  const [losnummer, setLosnummer] = useState(existingTicket?.losnummer ?? '');
  const [superzahl, setSuperzahl] = useState<number | null>(existingTicket?.superzahl ?? null);
  const [spiel77, setSpiel77] = useState(existingTicket?.spiel77Enabled ?? false);
  const [super6, setSuper6] = useState(existingTicket?.super6Enabled ?? false);
  const [stakeText, setStakeText] = useState(
    existingTicket && existingTicket.stakeEuros > 0
      ? existingTicket.stakeEuros.toFixed(2).replace('.', ',')
      : ''
  );
  const [schedule, setSchedule] = useState<LottoDrawSchedule>(() =>
    resolveScheduleForGame(existingTicket?.drawSchedule, gameType)
  );
  const [weekLabel, setWeekLabel] = useState(
    existingTicket?.weekLabel ?? currentWeekDefaultLabel()
  );
  const [durationWeeks, setDurationWeeks] = useState(existingTicket?.durationWeeks ?? 1);
  const [editingRowIdx, setEditingRowIdx] = useState<number | null>(null);
  const [addingRow, setAddingRow] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const scheduleOpts = scheduleOptionsFor(gameType);

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    const parsedStake = Number(stakeText.replace(',', '.')) || 0;
    const res = onSave({
      id: existingTicket?.id,
      title,
      gameType,
      rows,
      losnummer,
      superzahl,
      spiel77Enabled: spiel77,
      super6Enabled: super6,
      stakeEuros: parsedStake,
      drawSchedule: schedule,
      weekLabel,
      durationWeeks
    });
    if (!res.ok) {
      setError(res.error || 'Bitte Angaben prüfen');
      return;
    }
    onDismiss();
  };

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center bg-black/55 p-3 backdrop-blur-xs"
      onClick={onDismiss}
    >
      <div
        className="max-h-[90vh] w-full max-w-lg overflow-y-auto rounded-3xl border border-[#CBD5E1] bg-white p-5 shadow-2xl dark:border-[#334155] dark:bg-[#11192E]"
        onClick={(e) => e.stopPropagation()}
      >
        <div className="mb-4 flex items-center justify-between">
          <h2 className="font-display text-lg font-bold text-[#0F172A] dark:text-[#F1F5F9]">
            {existingTicket
              ? `${is6aus49 ? 'LOTTO 6aus49' : 'Eurojackpot'}-Schein bearbeiten`
              : `Neuen ${is6aus49 ? 'LOTTO 6aus49' : 'Eurojackpot'}-Schein anlegen`}
          </h2>
          <button
            type="button"
            onClick={onDismiss}
            className="flex h-8 w-8 items-center justify-center rounded-full text-[#475569] hover:bg-[#E8EEF8]"
          >
            <X className="h-4.5 w-4.5" />
          </button>
        </div>

        <form onSubmit={handleSubmit} className="space-y-4">
          <div>
            <label className="mb-1 block text-xs font-semibold text-[#475569] dark:text-[#94A3B8]">
              Schein-Bezeichnung
            </label>
            <input
              type="text"
              value={title}
              onChange={(e) => setTitle(e.target.value)}
              placeholder="z. B. Glücksschein KW 50"
              className="w-full rounded-xl border border-[#CBD5E1] bg-[#F6F8FC] px-3.5 py-2.5 text-sm text-[#0F172A] outline-none focus:border-[#1D4ED8] dark:border-[#334155] dark:bg-[#0B1120] dark:text-[#F1F5F9]"
            />
          </div>

          <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
            <div>
              <label className="mb-1 block text-xs font-semibold text-[#475569] dark:text-[#94A3B8]">
                Laufzeit-Woche / Zeitraum
              </label>
              <input
                type="text"
                value={weekLabel}
                onChange={(e) => setWeekLabel(e.target.value)}
                className="w-full rounded-xl border border-[#CBD5E1] bg-[#F6F8FC] px-3.5 py-2 text-xs text-[#0F172A] outline-none focus:border-[#1D4ED8] dark:border-[#334155] dark:bg-[#0B1120] dark:text-[#F1F5F9]"
              />
            </div>

            <div>
              <label className="mb-1 block text-xs font-semibold text-[#475569] dark:text-[#94A3B8]">
                Spieleinsatz in € (optional)
              </label>
              <input
                type="text"
                value={stakeText}
                onChange={(e) => setStakeText(e.target.value)}
                placeholder="automatisch berechnet"
                className="font-mono-num w-full rounded-xl border border-[#CBD5E1] bg-[#F6F8FC] px-3.5 py-2 text-xs text-[#0F172A] outline-none focus:border-[#1D4ED8] dark:border-[#334155] dark:bg-[#0B1120] dark:text-[#F1F5F9]"
              />
            </div>
          </div>

          {/* Schedule & Duration */}
          <div className="space-y-2">
            <label className="block text-xs font-semibold text-[#475569] dark:text-[#94A3B8]">
              Ziehungstage
            </label>
            <div className="flex flex-wrap gap-1.5">
              {scheduleOpts.map((opt) => (
                <button
                  key={opt}
                  type="button"
                  onClick={() => setSchedule(opt)}
                  className={`rounded-xl border px-3 py-1.5 text-xs font-semibold ${
                    schedule === opt
                      ? 'border-[#1D4ED8] bg-[#DBEAFE] text-[#0A2558] dark:border-[#93C5FD] dark:bg-[#1E3A8A] dark:text-[#DBEAFE]'
                      : 'border-[#E2E8F0] bg-[#F6F8FC] text-[#475569] dark:border-[#1E293B] dark:bg-[#0B1120] dark:text-[#94A3B8]'
                  }`}
                >
                  {LOTTO_SCHEDULE_META[opt].label}
                </button>
              ))}
            </div>
          </div>

          <div className="space-y-2">
            <label className="block text-xs font-semibold text-[#475569] dark:text-[#94A3B8]">
              Laufzeit:
            </label>
            <div className="flex flex-wrap gap-1.5">
              {[1, 2, 4, 8].map((w) => (
                <button
                  key={w}
                  type="button"
                  onClick={() => setDurationWeeks(w)}
                  className={`rounded-xl border px-3 py-1.5 text-xs font-semibold ${
                    durationWeeks === w
                      ? 'border-[#1D4ED8] bg-[#1D4ED8] text-white dark:border-[#93C5FD] dark:bg-[#93C5FD] dark:text-[#0A2463]'
                      : 'border-[#E2E8F0] bg-[#F6F8FC] text-[#475569] dark:border-[#1E293B] dark:bg-[#0B1120] dark:text-[#94A3B8]'
                  }`}
                >
                  {w === 1 ? '1 Woche' : `${w} Wochen`}
                </button>
              ))}
            </div>
          </div>

          {/* 6aus49 Losnummer & Addons */}
          {is6aus49 && (
            <div className="space-y-3 rounded-2xl border border-[#E2E8F0] bg-[#F6F8FC] p-3 dark:border-[#1E293B] dark:bg-[#0B1120]">
              <div>
                <label className="mb-1 block text-xs font-semibold text-[#475569] dark:text-[#94A3B8]">
                  Losnummer / Spielscheinnummer (optional)
                </label>
                <input
                  type="text"
                  inputMode="numeric"
                  maxLength={7}
                  value={losnummer}
                  onChange={(e) => {
                    const clean = e.target.value.replace(/\D/g, '').slice(0, 7);
                    setLosnummer(clean);
                    if (clean.length > 0) {
                      setSuperzahl(Number(clean[clean.length - 1]));
                    }
                  }}
                  placeholder="z. B. 4829103 (letzte Ziffer = Superzahl)"
                  className="font-mono-num w-full rounded-xl border border-[#CBD5E1] bg-white px-3 py-2 text-xs text-[#0F172A] outline-none dark:border-[#334155] dark:bg-[#11192E] dark:text-[#F1F5F9]"
                />
              </div>
              <div>
                <label className="mb-1 block text-xs font-semibold text-[#475569] dark:text-[#94A3B8]">
                  Superzahl (0–9):
                </label>
                <div className="grid grid-cols-10 gap-1">
                  {[0, 1, 2, 3, 4, 5, 6, 7, 8, 9].map((sz) => (
                    <button
                      key={sz}
                      type="button"
                      onClick={() => setSuperzahl(superzahl === sz ? null : sz)}
                      className={`font-mono-num h-7 rounded-lg border text-xs font-bold ${
                        superzahl === sz
                          ? 'border-[#B45309] bg-[#FEF3C7] text-[#B45309] dark:bg-[#78350F] dark:text-[#FCD34D]'
                          : 'border-[#CBD5E1] bg-white text-[#475569] dark:border-[#334155] dark:bg-[#11192E] dark:text-[#94A3B8]'
                      }`}
                    >
                      {sz}
                    </button>
                  ))}
                </div>
              </div>
              <div className="flex flex-wrap gap-3">
                <label className="flex cursor-pointer items-center gap-2 text-xs font-semibold text-[#0F172A] dark:text-[#F1F5F9]">
                  <input
                    type="checkbox"
                    checked={spiel77}
                    onChange={(e) => setSpiel77(e.target.checked)}
                    className="h-4 w-4 rounded accent-[#1D4ED8]"
                  />
                  Spiel 77
                </label>
                <label className="flex cursor-pointer items-center gap-2 text-xs font-semibold text-[#0F172A] dark:text-[#F1F5F9]">
                  <input
                    type="checkbox"
                    checked={super6}
                    onChange={(e) => setSuper6(e.target.checked)}
                    className="h-4 w-4 rounded accent-[#1D4ED8]"
                  />
                  SUPER 6
                </label>
              </div>
            </div>
          )}

          {/* Tipp-Reihen */}
          <div className="space-y-2">
            <div className="flex flex-wrap items-center justify-between gap-2">
              <span className="text-xs font-bold text-[#0F172A] dark:text-[#F1F5F9]">
                Deine Tipp-Reihen ({rows.length})
              </span>
              <div className="flex gap-1.5">
                <button
                  type="button"
                  onClick={() =>
                    rows.length < 12 && setRows((prev) => [...prev, generateRow(gameType)])
                  }
                  className="inline-flex items-center gap-1 rounded-xl bg-[#E8EEF8] px-2.5 py-1.5 text-[11px] font-semibold text-[#1D4ED8] dark:bg-[#1E293B] dark:text-[#93C5FD]"
                >
                  <Sparkles className="h-3 w-3" />+ Zufallsreihe
                </button>
                <button
                  type="button"
                  onClick={() => rows.length < 12 && setAddingRow(true)}
                  className="inline-flex items-center gap-1 rounded-xl bg-[#1D4ED8] px-2.5 py-1.5 text-[11px] font-semibold text-white dark:bg-[#93C5FD] dark:text-[#0A2463]"
                >
                  <Plus className="h-3 w-3" />
                  Zahlenfeld
                </button>
              </div>
            </div>

            <div className="space-y-2">
              {rows.map((r, idx) => (
                <div
                  key={r.id}
                  onClick={() => setEditingRowIdx(idx)}
                  className="flex cursor-pointer items-center justify-between gap-2 rounded-2xl border border-[#E2E8F0] bg-[#F6F8FC] p-2.5 dark:border-[#1E293B] dark:bg-[#0B1120]"
                >
                  <div className="flex flex-wrap items-center gap-1.5">
                    {r.numbers.map((n) => (
                      <LottoNumberBall key={n} number={n} size="sm" />
                    ))}
                    {r.eurozahlen.map((ez) => (
                      <LottoNumberBall key={`ez-${ez}`} number={ez} size="sm" isEurozahl />
                    ))}
                  </div>
                  <button
                    type="button"
                    onClick={(e) => {
                      e.stopPropagation();
                      if (rows.length > 1) setRows((prev) => prev.filter((_, i) => i !== idx));
                    }}
                    className="flex h-7 w-7 items-center justify-center rounded-lg text-[#DC2626] hover:bg-[#DC2626]/10"
                  >
                    <Trash2 className="h-3.5 w-3.5" />
                  </button>
                </div>
              ))}
            </div>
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
              className="rounded-xl px-4 py-2 text-xs font-semibold text-[#475569] hover:bg-[#E8EEF8]"
            >
              Abbrechen
            </button>
            <button
              type="submit"
              className="rounded-xl bg-[#1D4ED8] px-5 py-2 text-xs font-semibold text-white hover:bg-[#1E40AF] dark:bg-[#93C5FD] dark:text-[#0A2463]"
            >
              Schein dauerhaft speichern
            </button>
          </div>
        </form>
      </div>

      {(addingRow || editingRowIdx !== null) && (
        <LottoNumberPickerDialog
          gameType={gameType}
          isDrawMode={false}
          initialNumbers={editingRowIdx !== null ? rows[editingRowIdx]?.numbers || [] : []}
          initialEurozahlen={editingRowIdx !== null ? rows[editingRowIdx]?.eurozahlen || [] : []}
          onSave={(numbers, eurozahlen) => {
            if (editingRowIdx !== null) {
              setRows((prev) =>
                prev.map((row, idx) =>
                  idx === editingRowIdx ? { ...row, numbers, eurozahlen } : row
                )
              );
            } else {
              setRows((prev) => [...prev, { id: makeId(), numbers, eurozahlen }]);
            }
          }}
          onDismiss={() => {
            setAddingRow(false);
            setEditingRowIdx(null);
          }}
        />
      )}
    </div>
  );
}

// 3. Evaluate Saved Ticket Dialog
export function LottoEvaluateTicketDialog({
  ticket,
  onFetchLatest,
  onSaveEvaluation,
  onDismiss
}: {
  ticket: SavedLottoTicket;
  onFetchLatest: (gt: LottoGameType) => Promise<FetchedLottoDraw>;
  onSaveEvaluation: (ticketId: string, draw: LottoDrawResult, bestKlasse: number | null) => void;
  onDismiss: () => void;
}) {
  const gameType = resolveGameType(ticket.gameType);
  const [draw, setDraw] = useState<LottoDrawResult>(() => ticketToLastDrawResult(ticket));
  const [drawMeta, setDrawMeta] = useState<string | null>(
    ticket.lastDrawDate ? LottoDateUtils.isoToGermanDisplay(ticket.lastDrawDate) : null
  );
  const [fetching, setFetching] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [showPicker, setShowPicker] = useState(false);

  const summary = useMemo(
    () =>
      evaluateTicket({
        rows: ticketToRows(ticket),
        losnummer: ticket.losnummer,
        draw,
        gameType,
        explicitTicketSuperzahl: ticket.superzahl,
        spiel77Enabled: ticket.spiel77Enabled,
        super6Enabled: ticket.super6Enabled
      }),
    [draw, gameType, ticket]
  );

  const handleFetch = async () => {
    setFetching(true);
    setError(null);
    try {
      const fetched = await onFetchLatest(gameType);
      setDraw(fetched.drawResult);
      setDrawMeta(formatDrawSummaryLabel(fetched));
    } catch (e) {
      setError(
        e instanceof Error ? e.message : 'Aktuelle Ziehung konnte nicht geladen werden.'
      );
    } finally {
      setFetching(false);
    }
  };

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center bg-black/55 p-3 backdrop-blur-xs"
      onClick={onDismiss}
    >
      <div
        className="max-h-[90vh] w-full max-w-lg overflow-y-auto rounded-3xl border border-[#CBD5E1] bg-white p-5 shadow-2xl dark:border-[#334155] dark:bg-[#11192E]"
        onClick={(e) => e.stopPropagation()}
      >
        <div className="mb-3 flex items-center justify-between">
          <div>
            <h2 className="font-display text-lg font-bold text-[#0F172A] dark:text-[#F1F5F9]">
              Ziehung auswerten
            </h2>
            <p className="text-xs text-[#475569] dark:text-[#94A3B8]">{ticket.title}</p>
          </div>
          <button
            type="button"
            onClick={onDismiss}
            className="flex h-8 w-8 items-center justify-center rounded-full text-[#475569] hover:bg-[#E8EEF8]"
          >
            <X className="h-4.5 w-4.5" />
          </button>
        </div>

        <div className="mb-3 flex flex-wrap gap-2">
          <button
            type="button"
            onClick={() => void handleFetch()}
            disabled={fetching}
            className="inline-flex flex-1 items-center justify-center gap-2 rounded-2xl bg-[#1D4ED8] px-4 py-2.5 text-xs font-semibold text-white dark:bg-[#93C5FD] dark:text-[#0A2463]"
          >
            {fetching ? (
              <Loader2 className="h-4 w-4 animate-spin" />
            ) : (
              <CloudDownload className="h-4 w-4" />
            )}
            {fetching ? 'Lade Ziehung…' : 'Aktuelle Ziehung automatisch laden'}
          </button>
          <button
            type="button"
            onClick={() => setShowPicker(true)}
            className="rounded-2xl border border-[#CBD5E1] bg-[#F6F8FC] px-3.5 py-2.5 text-xs font-semibold text-[#0F172A] dark:border-[#334155] dark:bg-[#1E293B] dark:text-[#F1F5F9]"
          >
            Manuell wählen
          </button>
        </div>

        {error && (
          <p className="mb-3 rounded-xl bg-[#DC2626]/10 px-3 py-2 text-xs text-[#DC2626]">
            {error}
          </p>
        )}

        {drawMeta && (
          <p className="mb-2 text-xs font-semibold text-[#059669] dark:text-[#6EE7B7]">
            Ziehung: {drawMeta}
          </p>
        )}

        <LottoEvaluationCard gameType={gameType} summary={summary} hasRows />

        <div className="mt-4 flex justify-end gap-2">
          <button
            type="button"
            onClick={onDismiss}
            className="rounded-xl px-4 py-2 text-xs font-semibold text-[#475569]"
          >
            Schließen
          </button>
          {summary.isDrawComplete && (
            <button
              type="button"
              onClick={() => {
                onSaveEvaluation(
                  ticket.id,
                  draw,
                  summary.bestRowEvaluation?.gewinnklasse ?? null
                );
                onDismiss();
              }}
              className="rounded-xl bg-[#047857] px-4 py-2 text-xs font-semibold text-white hover:bg-[#065F46]"
            >
              Ergebnis am Schein speichern
            </button>
          )}
        </div>
      </div>

      {showPicker && (
        <LottoNumberPickerDialog
          gameType={gameType}
          isDrawMode
          initialNumbers={draw.winningNumbers}
          initialEurozahlen={draw.winningEurozahlen}
          onSave={(numbers, eurozahlen) =>
            setDraw((prev) => ({
              ...prev,
              winningNumbers: numbers,
              winningEurozahlen: eurozahlen,
              drawDateIso: prev.drawDateIso || LottoDateUtils.todayIso(),
              drawDateDisplay:
                prev.drawDateDisplay ||
                LottoDateUtils.isoToGermanDisplay(LottoDateUtils.todayIso())
            }))
          }
          onDismiss={() => setShowPicker(false)}
        />
      )}
    </div>
  );
}

// 4. Manual Win Entry Dialog
export function LottoManualWinDialog({
  ticket,
  onSave,
  onDismiss
}: {
  ticket: SavedLottoTicket;
  onSave: (data: {
    ticketId: string;
    ticketTitle: string;
    category: LottoWinCategory;
    drawDateIso: string;
    amountEuros: number;
    gewinnklasse: number | null;
    note: string;
    replaceAutoForDraw: boolean;
  }) => void;
  onDismiss: () => void;
}) {
  const gameType = resolveGameType(ticket.gameType);
  const categories =
    gameType === LottoGameType.EUROJACKPOT
      ? [LottoWinCategory.EUROJACKPOT]
      : [LottoWinCategory.LOTTO_6AUS49, LottoWinCategory.SPIEL_77, LottoWinCategory.SUPER_6];

  const [category, setCategory] = useState<LottoWinCategory>(categories[0]);
  const [dateInput, setDateInput] = useState(
    LottoDateUtils.isoToGermanDisplay(ticket.lastDrawDate || LottoDateUtils.todayIso())
  );
  const [amountInput, setAmountInput] = useState('');
  const [klasseInput, setKlasseInput] = useState('');
  const [note, setNote] = useState('');
  const [replaceAuto, setReplaceAuto] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    const normalizedAmt = Number(amountInput.replace(/\./g, '').replace(',', '.'));
    if (!Number.isFinite(normalizedAmt) || normalizedAmt < 0) {
      setError('Bitte einen gültigen Gewinnbetrag eingeben (z. B. 12,50).');
      return;
    }
    const parsedKlasse = Number(klasseInput);
    onSave({
      ticketId: ticket.id,
      ticketTitle: ticket.title,
      category,
      drawDateIso: LottoDateUtils.parseGermanOrIsoToIso(dateInput) || LottoDateUtils.todayIso(),
      amountEuros: normalizedAmt,
      gewinnklasse:
        Number.isInteger(parsedKlasse) && parsedKlasse >= 1 && parsedKlasse <= 12
          ? parsedKlasse
          : null,
      note,
      replaceAutoForDraw: replaceAuto
    });
    onDismiss();
  };

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center bg-black/55 p-4 backdrop-blur-xs"
      onClick={onDismiss}
    >
      <div
        className="w-full max-w-md rounded-3xl border border-[#CBD5E1] bg-white p-5 shadow-2xl dark:border-[#334155] dark:bg-[#11192E]"
        onClick={(e) => e.stopPropagation()}
      >
        <div className="mb-3 flex items-center justify-between">
          <h2 className="font-display text-lg font-bold text-[#0F172A] dark:text-[#F1F5F9]">
            Gewinn manuell eintragen
          </h2>
          <button
            type="button"
            onClick={onDismiss}
            className="flex h-8 w-8 items-center justify-center rounded-full text-[#475569]"
          >
            <X className="h-4.5 w-4.5" />
          </button>
        </div>

        <form onSubmit={handleSubmit} className="space-y-3">
          <div>
            <label className="mb-1 block text-xs font-semibold text-[#475569] dark:text-[#94A3B8]">
              Lotterie / Spielart
            </label>
            <div className="flex flex-wrap gap-1.5">
              {categories.map((cat) => (
                <button
                  key={cat}
                  type="button"
                  onClick={() => setCategory(cat)}
                  className={`rounded-xl border px-3 py-1.5 text-xs font-semibold ${
                    category === cat
                      ? 'border-[#166534] bg-[#DCFCE7] text-[#166534] dark:bg-[#14532D] dark:text-[#BBF7D0]'
                      : 'border-[#E2E8F0] bg-[#F6F8FC] text-[#475569] dark:border-[#1E293B] dark:bg-[#0B1120] dark:text-[#94A3B8]'
                  }`}
                >
                  {LOTTO_WIN_CATEGORY_META[cat].displayName}
                </button>
              ))}
            </div>
          </div>

          <div className="grid grid-cols-2 gap-2.5">
            <div>
              <label className="mb-1 block text-xs font-semibold text-[#475569] dark:text-[#94A3B8]">
                Ziehungstag (TT.MM.JJJJ)
              </label>
              <input
                type="text"
                value={dateInput}
                onChange={(e) => setDateInput(e.target.value)}
                className="font-mono-num w-full rounded-xl border border-[#CBD5E1] bg-[#F6F8FC] px-3 py-2 text-xs text-[#0F172A] dark:border-[#334155] dark:bg-[#0B1120] dark:text-[#F1F5F9]"
              />
            </div>
            <div>
              <label className="mb-1 block text-xs font-semibold text-[#475569] dark:text-[#94A3B8]">
                Gewinnbetrag (EUR)
              </label>
              <input
                type="text"
                value={amountInput}
                onChange={(e) => {
                  setAmountInput(e.target.value);
                  setError(null);
                }}
                placeholder="z. B. 12,50"
                className="font-mono-num w-full rounded-xl border border-[#CBD5E1] bg-[#F6F8FC] px-3 py-2 text-xs text-[#0F172A] dark:border-[#334155] dark:bg-[#0B1120] dark:text-[#F1F5F9]"
              />
            </div>
          </div>

          <div>
            <label className="mb-1 block text-xs font-semibold text-[#475569] dark:text-[#94A3B8]">
              Gewinnklasse (optional, 1–12)
            </label>
            <input
              type="text"
              inputMode="numeric"
              value={klasseInput}
              onChange={(e) => setKlasseInput(e.target.value.replace(/\D/g, '').slice(0, 2))}
              placeholder="z. B. 8"
              className="font-mono-num w-full rounded-xl border border-[#CBD5E1] bg-[#F6F8FC] px-3 py-2 text-xs text-[#0F172A] dark:border-[#334155] dark:bg-[#0B1120] dark:text-[#F1F5F9]"
            />
          </div>

          <div>
            <label className="mb-1 block text-xs font-semibold text-[#475569] dark:text-[#94A3B8]">
              Notiz (optional)
            </label>
            <input
              type="text"
              value={note}
              onChange={(e) => setNote(e.target.value)}
              placeholder={`z. B. ${formatEuroAmount(12.5)} ausgezahlt`}
              className="w-full rounded-xl border border-[#CBD5E1] bg-[#F6F8FC] px-3 py-2 text-xs text-[#0F172A] dark:border-[#334155] dark:bg-[#0B1120] dark:text-[#F1F5F9]"
            />
          </div>

          <label className="flex cursor-pointer items-center gap-2 text-xs text-[#0F172A] dark:text-[#F1F5F9]">
            <input
              type="checkbox"
              checked={replaceAuto}
              onChange={(e) => setReplaceAuto(e.target.checked)}
              className="h-4 w-4 rounded accent-[#166534]"
            />
            Automatischen Eintrag dieses Ziehungstags ersetzen
          </label>

          {error && (
            <p className="rounded-xl bg-[#DC2626]/10 px-3 py-2 text-xs text-[#DC2626]">
              {error}
            </p>
          )}

          <div className="flex justify-end gap-2 pt-2">
            <button
              type="button"
              onClick={onDismiss}
              className="rounded-xl px-4 py-2 text-xs font-semibold text-[#475569]"
            >
              Abbrechen
            </button>
            <button
              type="submit"
              className="rounded-xl bg-[#166534] px-4 py-2 text-xs font-semibold text-white hover:bg-[#14532D]"
            >
              Gewinn speichern
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
