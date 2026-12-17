import React, { useState } from 'react';
import { Award, Pencil, Plus, Ticket, Trash2 } from 'lucide-react';
import {
  LottoGameType,
  LOTTO_SCHEDULE_META,
  SavedLottoTicket
} from '../../types/seitenwelt';
import { useSeitenWelt } from '../../state/SeitenWeltContext';
import {
  effectiveTicketSuperzahl,
  formatEuroAmount,
  resolveGameType,
  resolveScheduleForGame,
  resolveTicketStakeEuros
} from '../../utils/lottoEvaluator';
import { LottoNumberBall } from './LottoNumberBall';
import { LottoAnnualCounterCard } from './LottoAnnualCounterCard';
import {
  LottoEvaluateTicketDialog,
  LottoGameChoiceDialog,
  LottoManualWinDialog,
  LottoTicketEditorDialog
} from './LottoSavedTicketDialogs';

export function LottoMyTicketsSection() {
  const {
    savedTickets,
    selectedAnnualBalance,
    appSettings,
    setSelectedLottoYear,
    deleteWinEntry,
    saveTicket,
    deleteTicket,
    saveDrawEvaluationForTicket,
    saveManualWinEntry,
    fetchLatestDraw
  } = useSeitenWelt();

  const [showGameChoice, setShowGameChoice] = useState(false);
  const [editorGameType, setEditorGameType] = useState<LottoGameType | null>(null);
  const [editingTicket, setEditingTicket] = useState<SavedLottoTicket | null>(null);
  const [evaluatingTicket, setEvaluatingTicket] = useState<SavedLottoTicket | null>(null);
  const [manualWinTicket, setManualWinTicket] = useState<SavedLottoTicket | null>(null);

  return (
    <div className="space-y-4">
      <LottoAnnualCounterCard
        balance={selectedAnnualBalance}
        selectedYear={appSettings.selectedLottoYear}
        onSelectYear={setSelectedLottoYear}
        onDeleteEntry={deleteWinEntry}
      />

      {/* Section Header */}
      <div className="flex items-center justify-between gap-2">
        <div>
          <h2 className="font-display text-lg font-bold text-[#0F172A] dark:text-[#F1F5F9]">
            Meine Lottoscheine
          </h2>
          <p className="text-xs text-[#475569] dark:text-[#94A3B8]">
            Lege Tippscheine dauerhaft ab und werte wöchentliche Ziehungen direkt aus.
          </p>
        </div>
        <button
          type="button"
          onClick={() => setShowGameChoice(true)}
          className="inline-flex shrink-0 items-center gap-1.5 rounded-2xl bg-[#1D4ED8] px-3.5 py-2 text-xs font-semibold text-white shadow-xs hover:bg-[#1E40AF] dark:bg-[#93C5FD] dark:text-[#0A2463]"
        >
          <Plus className="h-4 w-4" />
          Neuer Schein
        </button>
      </div>

      {/* Ticket List */}
      {savedTickets.length === 0 ? (
        <div className="flex flex-col items-center rounded-3xl border border-dashed border-[#CBD5E1] bg-white p-6 text-center dark:border-[#334155] dark:bg-[#11192E]">
          <div className="mb-3 flex h-12 w-12 items-center justify-center rounded-2xl bg-[#DCFCE7] text-[#166534] dark:bg-[#14532D] dark:text-[#BBF7D0]">
            <Ticket className="h-6 w-6" />
          </div>
          <h3 className="font-display text-base font-bold text-[#0F172A] dark:text-[#F1F5F9]">
            Noch keine Lottoscheine gespeichert
          </h3>
          <p className="mt-1 max-w-sm text-xs text-[#475569] dark:text-[#94A3B8]">
            Tippe auf „+ Neuer Schein“, wähle LOTTO 6aus49 oder Eurojackpot und speichere deine
            Tipp-Reihen samt Laufzeit dauerhaft.
          </p>
        </div>
      ) : (
        <div className="space-y-3">
          {savedTickets.map((ticket) => {
            const gt = resolveGameType(ticket.gameType);
            const schedule = resolveScheduleForGame(ticket.drawSchedule, gt);
            const sz = effectiveTicketSuperzahl(ticket);
            const stake = resolveTicketStakeEuros(ticket);

            return (
              <div
                key={ticket.id}
                className="space-y-3 rounded-3xl border border-[#E2E8F0] bg-white p-4 shadow-xs dark:border-[#1E293B] dark:bg-[#11192E]"
              >
                <div className="flex items-start justify-between gap-2">
                  <div className="min-w-0 flex-1">
                    <div className="flex flex-wrap items-center gap-1.5">
                      <h3 className="font-display truncate text-base font-bold text-[#0F172A] dark:text-[#F1F5F9]">
                        {ticket.title}
                      </h3>
                      <span
                        className={`rounded-lg px-2 py-0.5 text-[10px] font-bold ${
                          gt === LottoGameType.EUROJACKPOT
                            ? 'bg-[#DBEAFE] text-[#1E40AF] dark:bg-[#1E3A8A] dark:text-[#DBEAFE]'
                            : 'bg-[#DCFCE7] text-[#166534] dark:bg-[#14532D] dark:text-[#BBF7D0]'
                        }`}
                      >
                        {gt === LottoGameType.EUROJACKPOT ? 'Eurojackpot' : '6aus49'}
                      </span>
                      <span className="rounded-lg bg-[#E8EEF8] px-2 py-0.5 text-[10px] font-semibold text-[#475569] dark:bg-[#1E293B] dark:text-[#94A3B8]">
                        {ticket.durationWeeks} Wo.
                      </span>
                    </div>
                    <p className="mt-0.5 text-xs text-[#475569] dark:text-[#94A3B8]">
                      {LOTTO_SCHEDULE_META[schedule].label} • {ticket.weekLabel} • Einsatz:{' '}
                      {formatEuroAmount(stake)}
                    </p>
                  </div>

                  <div className="flex shrink-0 items-center gap-1">
                    <button
                      type="button"
                      onClick={() => {
                        setEditingTicket(ticket);
                        setEditorGameType(gt);
                      }}
                      aria-label="Schein bearbeiten"
                      className="flex h-8 w-8 items-center justify-center rounded-xl text-[#475569] hover:bg-[#E8EEF8] dark:text-[#94A3B8]"
                    >
                      <Pencil className="h-4 w-4" />
                    </button>
                    <button
                      type="button"
                      onClick={() => deleteTicket(ticket.id)}
                      aria-label="Schein löschen"
                      className="flex h-8 w-8 items-center justify-center rounded-xl text-[#DC2626] hover:bg-[#DC2626]/10"
                    >
                      <Trash2 className="h-4 w-4" />
                    </button>
                  </div>
                </div>

                {/* Rows Preview */}
                <div className="space-y-1.5">
                  {ticket.rows.map((row, idx) => (
                    <div
                      key={idx}
                      className="flex flex-wrap items-center gap-1.5 rounded-2xl bg-[#F6F8FC] px-2.5 py-2 dark:bg-[#0B1120]"
                    >
                      <span className="mr-1 text-[11px] font-semibold text-[#475569] dark:text-[#94A3B8]">
                        R{idx + 1}
                      </span>
                      {row.numbers.map((n) => (
                        <LottoNumberBall key={n} number={n} size="sm" />
                      ))}
                      {row.eurozahlen.map((ez) => (
                        <LottoNumberBall key={`ez-${ez}`} number={ez} size="sm" isEurozahl />
                      ))}
                    </div>
                  ))}
                </div>

                {/* Metadata badges */}
                <div className="flex flex-wrap items-center gap-2 text-[11px]">
                  {gt === LottoGameType.LOTTO_6AUS49 && sz !== null && (
                    <span className="rounded-lg bg-[#FEF3C7] px-2 py-1 font-semibold text-[#B45309] dark:bg-[#78350F] dark:text-[#FCD34D]">
                      Superzahl: {sz}
                    </span>
                  )}
                  {ticket.spiel77Enabled && (
                    <span className="rounded-lg bg-[#E8EEF8] px-2 py-1 font-semibold text-[#0F172A] dark:bg-[#1E293B] dark:text-[#F1F5F9]">
                      Spiel 77
                    </span>
                  )}
                  {ticket.super6Enabled && (
                    <span className="rounded-lg bg-[#E8EEF8] px-2 py-1 font-semibold text-[#0F172A] dark:bg-[#1E293B] dark:text-[#F1F5F9]">
                      SUPER 6
                    </span>
                  )}
                  {ticket.lastDrawDate && (
                    <span
                      className={`rounded-lg px-2 py-1 font-semibold ${
                        ticket.lastBestKlasse
                          ? 'bg-[#D1FAE5] text-[#047857] dark:bg-[#064E3B] dark:text-[#6EE7B7]'
                          : 'bg-[#E8EEF8] text-[#475569] dark:bg-[#1E293B] dark:text-[#94A3B8]'
                      }`}
                    >
                      {ticket.lastBestKlasse
                        ? `Letzte Prüfung: Gewinnklasse ${ticket.lastBestKlasse}`
                        : 'Letzte Prüfung: Kein Gewinnrang'}
                    </span>
                  )}
                </div>

                {/* Actions */}
                <div className="flex flex-wrap gap-2 pt-1">
                  <button
                    type="button"
                    onClick={() => setEvaluatingTicket(ticket)}
                    className="inline-flex flex-1 items-center justify-center gap-1.5 rounded-2xl bg-[#1D4ED8] px-3.5 py-2 text-xs font-semibold text-white hover:bg-[#1E40AF] dark:bg-[#93C5FD] dark:text-[#0A2463]"
                  >
                    <Award className="h-4 w-4" />
                    Ziehung auswerten
                  </button>
                  <button
                    type="button"
                    onClick={() => setManualWinTicket(ticket)}
                    className="rounded-2xl border border-[#CBD5E1] bg-[#F6F8FC] px-3.5 py-2 text-xs font-semibold text-[#0F172A] hover:bg-[#E8EEF8] dark:border-[#334155] dark:bg-[#1E293B] dark:text-[#F1F5F9]"
                  >
                    Gewinn eintragen
                  </button>
                </div>
              </div>
            );
          })}
        </div>
      )}

      {showGameChoice && (
        <LottoGameChoiceDialog
          onSelect={(gt) => {
            setEditingTicket(null);
            setEditorGameType(gt);
          }}
          onDismiss={() => setShowGameChoice(false)}
        />
      )}

      {editorGameType && (
        <LottoTicketEditorDialog
          gameType={editorGameType}
          existingTicket={editingTicket}
          onSave={saveTicket}
          onDismiss={() => {
            setEditorGameType(null);
            setEditingTicket(null);
          }}
        />
      )}

      {evaluatingTicket && (
        <LottoEvaluateTicketDialog
          ticket={evaluatingTicket}
          onFetchLatest={fetchLatestDraw}
          onSaveEvaluation={saveDrawEvaluationForTicket}
          onDismiss={() => setEvaluatingTicket(null)}
        />
      )}

      {manualWinTicket && (
        <LottoManualWinDialog
          ticket={manualWinTicket}
          onSave={saveManualWinEntry}
          onDismiss={() => setManualWinTicket(null)}
        />
      )}
    </div>
  );
}
