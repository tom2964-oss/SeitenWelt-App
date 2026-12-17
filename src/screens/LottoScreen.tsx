import React, { useMemo, useRef, useState } from 'react';
import {
  ArrowLeft,
  Camera,
  Dices,
  FileText,
  Grid3X3,
  Loader2,
  Pencil,
  RotateCcw,
  Trash2,
  Upload
} from 'lucide-react';
import {
  AppDestination,
  LottoDrawResult,
  LottoGameType,
  LottoTicketRow
} from '../types/seitenwelt';
import { useSeitenWelt } from '../state/SeitenWeltContext';
import {
  evaluateTicket,
  extractSuperzahlFromLosnummer,
  generateLosnummer,
  generateRows,
  LottoDateUtils
} from '../utils/lottoEvaluator';
import { formatDrawSummaryLabel } from '../utils/lottoDrawService';
import { parseOcrText, scanTicketImageFile } from '../utils/lottoScanner';
import { makeId } from '../utils/url';
import { CloverIcon } from '../components/CloverIcon';
import { LottoNumberBall } from '../components/lotto/LottoNumberBall';
import { LottoNumberPickerDialog } from '../components/lotto/LottoNumberPickerDialog';
import { LottoDrawCard } from '../components/lotto/LottoDrawCard';
import { LottoEvaluationCard } from '../components/lotto/LottoEvaluationCard';
import { LottoMyTicketsSection } from '../components/lotto/LottoMyTicketsSection';

type LottoSubTab = 'SCANNER' | 'GENERATOR' | 'MY_TICKETS';

const EMPTY_DRAW: LottoDrawResult = {
  winningNumbers: [],
  superzahl: null,
  winningEurozahlen: [],
  spiel77Number: '',
  super6Number: '',
  drawDateIso: '',
  drawDateDisplay: ''
};

export function LottoScreen({ initialTab = 'SCANNER' }: { initialTab?: LottoSubTab }) {
  const {
    navigateTo,
    autoWinMatches,
    fetchLatestDraw,
    showToast
  } = useSeitenWelt();

  const [activeTab, setActiveTab] = useState<LottoSubTab>(initialTab);
  const [gameType, setGameType] = useState<LottoGameType>(LottoGameType.LOTTO_6AUS49);

  // Scanner state per game type
  const [rowsByGame, setRowsByGame] = useState<Record<LottoGameType, LottoTicketRow[]>>({
    [LottoGameType.LOTTO_6AUS49]: [],
    [LottoGameType.EUROJACKPOT]: []
  });
  const [losnummer, setLosnummer] = useState('');
  const [spiel77Enabled, setSpiel77Enabled] = useState(false);
  const [super6Enabled, setSuper6Enabled] = useState(false);
  const [drawByGame, setDrawByGame] = useState<Record<LottoGameType, LottoDrawResult>>({
    [LottoGameType.LOTTO_6AUS49]: EMPTY_DRAW,
    [LottoGameType.EUROJACKPOT]: EMPTY_DRAW
  });
  const [drawMetaByGame, setDrawMetaByGame] = useState<Record<LottoGameType, string | null>>({
    [LottoGameType.LOTTO_6AUS49]: null,
    [LottoGameType.EUROJACKPOT]: null
  });
  const [isFetchingDraw, setIsFetchingDraw] = useState(false);
  const [fetchDrawError, setFetchDrawError] = useState<string | null>(null);

  // OCR / Upload
  const [isScanningOcr, setIsScanningOcr] = useState(false);
  const [previewImageUrl, setPreviewImageUrl] = useState<string | null>(null);
  const [rawOcrText, setRawOcrText] = useState('');
  const [showRawOcr, setShowRawOcr] = useState(false);

  // Generator state
  const [genCount, setGenCount] = useState(4);
  const [generatedRows, setGeneratedRows] = useState<LottoTicketRow[]>(() =>
    generateRows(4, LottoGameType.LOTTO_6AUS49)
  );
  const [generatedLosnummer, setGeneratedLosnummer] = useState(() => generateLosnummer());

  // Pickers
  const [pickerState, setPickerState] = useState<{
    open: boolean;
    isDrawMode: boolean;
    rowIdx: number | null;
  }>({ open: false, isDrawMode: false, rowIdx: null });

  const uploadInputRef = useRef<HTMLInputElement>(null);
  const cameraInputRef = useRef<HTMLInputElement>(null);

  const currentRows = rowsByGame[gameType];
  const currentDraw = drawByGame[gameType];
  const is6aus49 = gameType === LottoGameType.LOTTO_6AUS49;
  const ticketSuperzahl = is6aus49 ? extractSuperzahlFromLosnummer(losnummer) : null;

  const evaluationSummary = useMemo(
    () =>
      evaluateTicket({
        rows: currentRows,
        losnummer,
        draw: currentDraw,
        gameType,
        explicitTicketSuperzahl: ticketSuperzahl,
        spiel77Enabled: is6aus49 && spiel77Enabled,
        super6Enabled: is6aus49 && super6Enabled
      }),
    [currentDraw, currentRows, gameType, is6aus49, losnummer, spiel77Enabled, super6Enabled, ticketSuperzahl]
  );

  const handleFetchDraw = async () => {
    setIsFetchingDraw(true);
    setFetchDrawError(null);
    try {
      const fetched = await fetchLatestDraw(gameType);
      setDrawByGame((prev) => ({ ...prev, [gameType]: fetched.drawResult }));
      const label = formatDrawSummaryLabel(fetched);
      setDrawMetaByGame((prev) => ({ ...prev, [gameType]: label }));
      showToast(`Aktuelle Ziehung geladen (${label})`);
    } catch (e) {
      setFetchDrawError(
        e instanceof Error
          ? e.message
          : 'Aktuelle Ziehung konnte nicht geladen werden. Bitte Internetverbindung prüfen.'
      );
    } finally {
      setIsFetchingDraw(false);
    }
  };

  const applyOcrResult = (res: ReturnType<typeof parseOcrText>) => {
    const targetGame = res.detectedGameType ?? gameType;
    if (res.detectedGameType && res.detectedGameType !== gameType) {
      setGameType(res.detectedGameType);
    }
    setRawOcrText(res.rawText);

    if (res.losnummer) {
      setLosnummer(res.losnummer);
    } else if (res.detectedSuperzahl !== null) {
      setLosnummer(String(res.detectedSuperzahl));
    }

    if (res.rows.length > 0) {
      const mapped: LottoTicketRow[] = res.rows.map((r) => ({
        id: makeId(),
        numbers: r.numbers,
        eurozahlen: r.eurozahlen
      }));
      setRowsByGame((prev) => ({ ...prev, [targetGame]: mapped }));
      showToast(
        `${
          targetGame === LottoGameType.EUROJACKPOT ? 'Eurojackpot' : 'LOTTO 6aus49'
        } erkannt: ${mapped.length} Tipp-Reihe(n) per OCR ausgelesen`
      );
    } else {
      showToast(
        'Keine Tipp-Reihen erkannt. Bitte schärferes Foto wählen oder manuell eingeben.'
      );
    }
  };

  const handleFileScan = async (file: File | undefined) => {
    if (!file) return;
    if (previewImageUrl) URL.revokeObjectURL(previewImageUrl);
    setPreviewImageUrl(URL.createObjectURL(file));
    setIsScanningOcr(true);
    try {
      const res = await scanTicketImageFile(file, gameType);
      applyOcrResult(res);
    } catch {
      showToast('Foto konnte nicht ausgewertet werden.');
    } finally {
      setIsScanningOcr(false);
    }
  };

  const handleRollGenerator = () => {
    setGeneratedRows(generateRows(genCount, gameType));
    setGeneratedLosnummer(generateLosnummer());
  };

  const handleTransferGenerator = () => {
    setRowsByGame((prev) => ({ ...prev, [gameType]: generatedRows }));
    if (is6aus49) setLosnummer(generatedLosnummer);
    setActiveTab('SCANNER');
    showToast('Tipp-Reihen in den Schein-Prüfer übernommen');
  };

  return (
    <div className="mx-auto w-full max-w-3xl space-y-4 px-4 py-4 pb-24 sm:px-6">
      {/* Top Bar */}
      <div className="flex items-center gap-3">
        <button
          type="button"
          onClick={() => navigateTo(AppDestination.DISCOVER)}
          aria-label="Zurück zu Entdecken"
          className="flex h-10 w-10 shrink-0 items-center justify-center rounded-2xl bg-[#E8EEF8] text-[#0F172A] hover:bg-[#DBEAFE] dark:bg-[#1E293B] dark:text-[#F1F5F9]"
        >
          <ArrowLeft className="h-5 w-5" />
        </button>

        <div className="flex h-10 w-10 shrink-0 items-center justify-center rounded-2xl bg-[#DCFCE7] dark:bg-[#14532D]">
          <CloverIcon className="h-6 w-6" />
        </div>

        <div className="min-w-0 flex-1">
          <h1 className="font-display text-xl font-bold text-[#0F172A] dark:text-[#F1F5F9]">
            Lotto-Center
          </h1>
          <p className="truncate text-xs text-[#475569] dark:text-[#94A3B8]">
            6aus49 &amp; Eurojackpot • OCR-Scanner &amp; Auswerter
          </p>
        </div>
      </div>

      {/* 3 Sub-Tabs */}
      <div className="grid grid-cols-3 gap-1.5 rounded-2xl border border-[#E2E8F0] bg-white p-1.5 dark:border-[#1E293B] dark:bg-[#11192E]">
        <button
          type="button"
          onClick={() => setActiveTab('SCANNER')}
          className={`rounded-xl py-2 text-xs font-bold transition ${
            activeTab === 'SCANNER'
              ? 'bg-[#D32F2F] text-white shadow-xs'
              : 'text-[#475569] hover:bg-[#F6F8FC] dark:text-[#94A3B8] dark:hover:bg-[#1E293B]'
          }`}
        >
          Scanner
        </button>
        <button
          type="button"
          onClick={() => setActiveTab('GENERATOR')}
          className={`rounded-xl py-2 text-xs font-bold transition ${
            activeTab === 'GENERATOR'
              ? 'bg-[#D32F2F] text-white shadow-xs'
              : 'text-[#475569] hover:bg-[#F6F8FC] dark:text-[#94A3B8] dark:hover:bg-[#1E293B]'
          }`}
        >
          Generator
        </button>
        <button
          type="button"
          onClick={() => setActiveTab('MY_TICKETS')}
          className={`relative flex items-center justify-center gap-1.5 rounded-xl py-2 text-xs font-bold transition ${
            activeTab === 'MY_TICKETS'
              ? 'bg-[#D32F2F] text-white shadow-xs'
              : 'text-[#475569] hover:bg-[#F6F8FC] dark:text-[#94A3B8] dark:hover:bg-[#1E293B]'
          }`}
        >
          <span>Meine Scheine</span>
          {autoWinMatches.length > 0 && (
            <span className="h-2 w-2 animate-pulse rounded-full bg-[#22C55E]" />
          )}
        </button>
      </div>

      {/* Game Switcher for Scanner & Generator */}
      {activeTab !== 'MY_TICKETS' && (
        <div className="grid grid-cols-2 gap-2">
          <button
            type="button"
            onClick={() => {
              setGameType(LottoGameType.LOTTO_6AUS49);
              setGeneratedRows(generateRows(genCount, LottoGameType.LOTTO_6AUS49));
            }}
            className={`rounded-2xl border p-3 text-left transition ${
              gameType === LottoGameType.LOTTO_6AUS49
                ? 'border-[#22C55E] bg-[#F2FBF5] dark:bg-[#0E2419]'
                : 'border-[#E2E8F0] bg-white dark:border-[#1E293B] dark:bg-[#11192E]'
            }`}
          >
            <p className="font-display text-sm font-bold text-[#0F172A] dark:text-[#F1F5F9]">
              LOTTO 6aus49
            </p>
            <p className="text-[11px] text-[#475569] dark:text-[#94A3B8]">
              6 aus 49 + Superzahl
            </p>
          </button>

          <button
            type="button"
            onClick={() => {
              setGameType(LottoGameType.EUROJACKPOT);
              setGeneratedRows(generateRows(genCount, LottoGameType.EUROJACKPOT));
            }}
            className={`rounded-2xl border p-3 text-left transition ${
              gameType === LottoGameType.EUROJACKPOT
                ? 'border-[#1D4ED8] bg-[#F3F8FF] dark:bg-[#101D36]'
                : 'border-[#E2E8F0] bg-white dark:border-[#1E293B] dark:bg-[#11192E]'
            }`}
          >
            <p className="font-display text-sm font-bold text-[#0F172A] dark:text-[#F1F5F9]">
              Eurojackpot
            </p>
            <p className="text-[11px] text-[#475569] dark:text-[#94A3B8]">
              5 aus 50 + 2 aus 12
            </p>
          </button>
        </div>
      )}

      {/* TAB 1: SCANNER */}
      {activeTab === 'SCANNER' && (
        <div className="space-y-4">
          <div className="space-y-3 rounded-3xl border border-[#E2E8F0] bg-white p-4 shadow-xs dark:border-[#1E293B] dark:bg-[#11192E]">
            <div className="flex items-start justify-between gap-2">
              <div>
                <h3 className="font-display text-base font-bold text-[#0F172A] dark:text-[#F1F5F9]">
                  1. Lottoschein erfassen
                </h3>
                <p className="mt-0.5 text-xs text-[#475569] dark:text-[#94A3B8]">
                  Lade ein Foto hoch, fotografiere deinen Schein ab oder gib deine Tipp-Reihen
                  direkt ein.
                </p>
              </div>
              {currentRows.length > 0 && (
                <button
                  type="button"
                  onClick={() => {
                    setRowsByGame((prev) => ({ ...prev, [gameType]: [] }));
                    setLosnummer('');
                  }}
                  title="Schein leeren"
                  className="flex h-8 w-8 shrink-0 items-center justify-center rounded-xl text-[#475569] hover:bg-[#E8EEF8]"
                >
                  <RotateCcw className="h-4 w-4" />
                </button>
              )}
            </div>

            {/* OCR Upload & Camera Inputs */}
            <input
              ref={uploadInputRef}
              type="file"
              accept="image/*"
              className="hidden"
              onChange={(e) => {
                void handleFileScan(e.target.files?.[0]);
                e.target.value = '';
              }}
            />
            <input
              ref={cameraInputRef}
              type="file"
              accept="image/*"
              capture="environment"
              className="hidden"
              onChange={(e) => {
                void handleFileScan(e.target.files?.[0]);
                e.target.value = '';
              }}
            />

            <div className="grid grid-cols-2 gap-2">
              <button
                type="button"
                disabled={isScanningOcr}
                onClick={() => uploadInputRef.current?.click()}
                className="inline-flex items-center justify-center gap-2 rounded-2xl border border-[#CBD5E1] bg-[#F6F8FC] px-3 py-2.5 text-xs font-semibold text-[#0F172A] hover:bg-[#E8EEF8] dark:border-[#334155] dark:bg-[#1E293B] dark:text-[#F1F5F9]"
              >
                <Upload className="h-4 w-4 text-[#1D4ED8] dark:text-[#93C5FD]" />
                Foto hochladen
              </button>
              <button
                type="button"
                disabled={isScanningOcr}
                onClick={() => cameraInputRef.current?.click()}
                className="inline-flex items-center justify-center gap-2 rounded-2xl border border-[#CBD5E1] bg-[#F6F8FC] px-3 py-2.5 text-xs font-semibold text-[#0F172A] hover:bg-[#E8EEF8] dark:border-[#334155] dark:bg-[#1E293B] dark:text-[#F1F5F9]"
              >
                <Camera className="h-4 w-4 text-[#1D4ED8] dark:text-[#93C5FD]" />
                Abfotografieren
              </button>
            </div>

            {isScanningOcr && (
              <div className="flex items-center gap-2 rounded-2xl bg-[#DBEAFE]/60 p-3 text-xs font-semibold text-[#1D4ED8] dark:bg-[#1E3A8A]/40 dark:text-[#93C5FD]">
                <Loader2 className="h-4 w-4 animate-spin" />
                Texterkennung (OCR) liest Schein aus…
              </div>
            )}

            {previewImageUrl && (
              <img
                src={previewImageUrl}
                alt="Vorschau des Spielscheins"
                className="max-h-44 w-full rounded-2xl border border-[#E2E8F0] object-contain bg-[#F6F8FC] dark:border-[#1E293B] dark:bg-[#0B1120]"
              />
            )}

            {/* Losnummer + Addons for 6aus49 */}
            {is6aus49 && (
              <div className="space-y-2 rounded-2xl bg-[#F6F8FC] p-3 dark:bg-[#0B1120]">
                <label className="block text-xs font-semibold text-[#475569] dark:text-[#94A3B8]">
                  Losnummer / Spielscheinnummer (optional)
                </label>
                <input
                  type="text"
                  inputMode="numeric"
                  maxLength={7}
                  value={losnummer}
                  onChange={(e) => setLosnummer(e.target.value.replace(/\D/g, '').slice(0, 7))}
                  placeholder="z. B. 4829103 (letzte Ziffer = Superzahl)"
                  className="font-mono-num w-full rounded-xl border border-[#CBD5E1] bg-white px-3 py-2 text-xs text-[#0F172A] outline-none dark:border-[#334155] dark:bg-[#11192E] dark:text-[#F1F5F9]"
                />
                <div className="flex flex-wrap items-center justify-between gap-2 pt-1">
                  <div className="flex gap-4">
                    <label className="flex cursor-pointer items-center gap-1.5 text-xs font-semibold text-[#0F172A] dark:text-[#F1F5F9]">
                      <input
                        type="checkbox"
                        checked={spiel77Enabled}
                        onChange={(e) => setSpiel77Enabled(e.target.checked)}
                        className="h-4 w-4 rounded accent-[#1D4ED8]"
                      />
                      Spiel 77
                    </label>
                    <label className="flex cursor-pointer items-center gap-1.5 text-xs font-semibold text-[#0F172A] dark:text-[#F1F5F9]">
                      <input
                        type="checkbox"
                        checked={super6Enabled}
                        onChange={(e) => setSuper6Enabled(e.target.checked)}
                        className="h-4 w-4 rounded accent-[#1D4ED8]"
                      />
                      SUPER 6
                    </label>
                  </div>
                  {ticketSuperzahl !== null && (
                    <span className="rounded-lg bg-[#FEF3C7] px-2.5 py-1 text-xs font-bold text-[#B45309] dark:bg-[#78350F] dark:text-[#FCD34D]">
                      Schein-Superzahl: {ticketSuperzahl}
                    </span>
                  )}
                </div>
              </div>
            )}

            {/* Ticket Rows */}
            <div className="flex items-center justify-between">
              <span className="text-xs font-bold text-[#0F172A] dark:text-[#F1F5F9]">
                Deine Tipp-Reihen ({currentRows.length})
              </span>
              <button
                type="button"
                onClick={() =>
                  currentRows.length < 12 &&
                  setPickerState({ open: true, isDrawMode: false, rowIdx: null })
                }
                className="inline-flex items-center gap-1.5 rounded-xl bg-[#1D4ED8] px-3 py-1.5 text-xs font-semibold text-white dark:bg-[#93C5FD] dark:text-[#0A2463]"
              >
                <Grid3X3 className="h-3.5 w-3.5" />+ Reihe hinzufügen
              </button>
            </div>

            {currentRows.length === 0 ? (
              <p className="rounded-2xl border border-dashed border-[#CBD5E1] p-4 text-center text-xs text-[#475569] dark:border-[#334155] dark:text-[#94A3B8]">
                Noch keine Tipp-Reihen vorhanden. Scanne ein Foto oder wähle deine Zahlen direkt im
                Tippfeld 1–49 bzw. 1–50.
              </p>
            ) : (
              <div className="space-y-2">
                {currentRows.map((row, idx) => (
                  <div
                    key={row.id}
                    className="flex items-center justify-between gap-2 rounded-2xl border border-[#E2E8F0] bg-[#F6F8FC] p-2.5 dark:border-[#1E293B] dark:bg-[#0B1120]"
                  >
                    <div className="flex flex-wrap items-center gap-1.5">
                      <span className="mr-1 text-[11px] font-bold text-[#475569] dark:text-[#94A3B8]">
                        R{idx + 1}
                      </span>
                      {row.numbers.map((n) => (
                        <LottoNumberBall key={n} number={n} size="sm" />
                      ))}
                      {row.eurozahlen.map((ez) => (
                        <LottoNumberBall key={`ez-${ez}`} number={ez} size="sm" isEurozahl />
                      ))}
                    </div>
                    <div className="flex shrink-0 items-center gap-1">
                      <button
                        type="button"
                        onClick={() =>
                          setPickerState({ open: true, isDrawMode: false, rowIdx: idx })
                        }
                        aria-label="Reihe bearbeiten"
                        className="flex h-7 w-7 items-center justify-center rounded-lg text-[#475569] hover:bg-white dark:text-[#94A3B8]"
                      >
                        <Pencil className="h-3.5 w-3.5" />
                      </button>
                      <button
                        type="button"
                        onClick={() =>
                          setRowsByGame((prev) => ({
                            ...prev,
                            [gameType]: prev[gameType].filter((_, i) => i !== idx)
                          }))
                        }
                        aria-label="Reihe löschen"
                        className="flex h-7 w-7 items-center justify-center rounded-lg text-[#DC2626] hover:bg-[#DC2626]/10"
                      >
                        <Trash2 className="h-3.5 w-3.5" />
                      </button>
                    </div>
                  </div>
                ))}
              </div>
            )}

            {/* OCR Text Toggle / Manual OCR Parse */}
            <div className="pt-1">
              <button
                type="button"
                onClick={() => setShowRawOcr((v) => !v)}
                className="inline-flex items-center gap-1.5 text-xs font-semibold text-[#1D4ED8] hover:underline dark:text-[#93C5FD]"
              >
                <FileText className="h-3.5 w-3.5" />
                Erkannten OCR-Text anzeigen / einfügen
              </button>
              {showRawOcr && (
                <div className="mt-2 space-y-2">
                  <textarea
                    value={rawOcrText}
                    onChange={(e) => setRawOcrText(e.target.value)}
                    rows={4}
                    placeholder="Schein-Text oder OCR-Ausgabe hier einfügen…"
                    className="w-full rounded-xl border border-[#CBD5E1] bg-[#F6F8FC] p-2.5 text-xs text-[#0F172A] outline-none dark:border-[#334155] dark:bg-[#0B1120] dark:text-[#F1F5F9]"
                  />
                  <button
                    type="button"
                    onClick={() => applyOcrResult(parseOcrText(rawOcrText, gameType))}
                    className="rounded-xl bg-[#E8EEF8] px-3 py-1.5 text-xs font-semibold text-[#1D4ED8] dark:bg-[#1E293B] dark:text-[#93C5FD]"
                  >
                    Text auswerten
                  </button>
                </div>
              )}
            </div>
          </div>

          <LottoDrawCard
            gameType={gameType}
            draw={currentDraw}
            drawMetaLabel={drawMetaByGame[gameType]}
            isFetchingDraw={isFetchingDraw}
            fetchError={fetchDrawError}
            onFetchLatest={() => void handleFetchDraw()}
            onOpenDrawPicker={() => setPickerState({ open: true, isDrawMode: true, rowIdx: null })}
            onUpdateSuperzahl={(sz) =>
              setDrawByGame((prev) => ({
                ...prev,
                [gameType]: { ...prev[gameType], superzahl: sz }
              }))
            }
            onUpdateSpiel77={(val) =>
              setDrawByGame((prev) => ({
                ...prev,
                [gameType]: { ...prev[gameType], spiel77Number: val }
              }))
            }
            onUpdateSuper6={(val) =>
              setDrawByGame((prev) => ({
                ...prev,
                [gameType]: { ...prev[gameType], super6Number: val }
              }))
            }
            onUpdateDrawDate={(val) =>
              setDrawByGame((prev) => ({
                ...prev,
                [gameType]: {
                  ...prev[gameType],
                  drawDateDisplay: val,
                  drawDateIso: LottoDateUtils.parseGermanOrIsoToIso(val)
                }
              }))
            }
            onClearDraw={() => {
              setDrawByGame((prev) => ({ ...prev, [gameType]: EMPTY_DRAW }));
              setDrawMetaByGame((prev) => ({ ...prev, [gameType]: null }));
            }}
          />

          <LottoEvaluationCard
            gameType={gameType}
            summary={evaluationSummary}
            hasRows={currentRows.length > 0}
          />
        </div>
      )}

      {/* TAB 2: GENERATOR */}
      {activeTab === 'GENERATOR' && (
        <div className="space-y-4 rounded-3xl border border-[#E2E8F0] bg-white p-4 shadow-xs dark:border-[#1E293B] dark:bg-[#11192E]">
          <div>
            <h3 className="font-display text-base font-bold text-[#0F172A] dark:text-[#F1F5F9]">
              Zufallszahlen würfeln
            </h3>
            <p className="mt-0.5 text-xs text-[#475569] dark:text-[#94A3B8]">
              {is6aus49
                ? 'Erstelle 1 bis 6 Tipp-Reihen (6 aus 49) inklusive Losnummer.'
                : 'Erstelle 1 bis 6 Tipp-Reihen (5 aus 50 + 2 Eurozahlen aus 12).'}
            </p>
          </div>

          <div className="space-y-2">
            <label className="block text-xs font-semibold text-[#0F172A] dark:text-[#F1F5F9]">
              Anzahl Tipp-Reihen: {genCount}
            </label>
            <div className="flex gap-1.5">
              {[1, 2, 3, 4, 5, 6].map((cnt) => (
                <button
                  key={cnt}
                  type="button"
                  onClick={() => {
                    setGenCount(cnt);
                    setGeneratedRows(generateRows(cnt, gameType));
                  }}
                  className={`font-mono-num flex h-9 flex-1 items-center justify-center rounded-xl border text-xs font-bold ${
                    genCount === cnt
                      ? 'border-[#D32F2F] bg-[#D32F2F] text-white'
                      : 'border-[#CBD5E1] bg-[#F6F8FC] text-[#0F172A] dark:border-[#334155] dark:bg-[#0B1120] dark:text-[#F1F5F9]'
                  }`}
                >
                  {cnt}
                </button>
              ))}
            </div>
          </div>

          <button
            type="button"
            onClick={handleRollGenerator}
            className="inline-flex w-full items-center justify-center gap-2 rounded-2xl bg-[#D32F2F] px-4 py-3 text-xs font-bold text-white shadow-xs hover:bg-[#B71C1C]"
          >
            <Dices className="h-4.5 w-4.5" />
            Zahlen würfeln
          </button>

          {is6aus49 && (
            <div className="flex flex-wrap items-center justify-between gap-2 rounded-2xl bg-[#F6F8FC] px-3.5 py-2.5 text-xs dark:bg-[#0B1120]">
              <span className="font-mono-num font-bold text-[#0F172A] dark:text-[#F1F5F9]">
                Losnummer: {generatedLosnummer}
              </span>
              <span className="rounded-lg bg-[#FEF3C7] px-2.5 py-1 font-bold text-[#B45309] dark:bg-[#78350F] dark:text-[#FCD34D]">
                Superzahl: {extractSuperzahlFromLosnummer(generatedLosnummer)}
              </span>
            </div>
          )}

          <div className="space-y-2">
            {generatedRows.map((row, idx) => (
              <div
                key={row.id}
                className="flex flex-wrap items-center gap-1.5 rounded-2xl border border-[#E2E8F0] bg-[#F6F8FC] p-2.5 dark:border-[#1E293B] dark:bg-[#0B1120]"
              >
                <span className="mr-1 text-[11px] font-bold text-[#475569] dark:text-[#94A3B8]">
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

          <button
            type="button"
            onClick={handleTransferGenerator}
            className="w-full rounded-2xl border border-[#1D4ED8] bg-[#DBEAFE]/50 px-4 py-2.5 text-xs font-bold text-[#0A2558] hover:bg-[#DBEAFE] dark:border-[#93C5FD] dark:bg-[#1E3A8A]/50 dark:text-[#DBEAFE]"
          >
            In Schein-Prüfer übernehmen
          </button>
        </div>
      )}

      {/* TAB 3: MY TICKETS */}
      {activeTab === 'MY_TICKETS' && <LottoMyTicketsSection />}

      {pickerState.open && (
        <LottoNumberPickerDialog
          gameType={gameType}
          isDrawMode={pickerState.isDrawMode}
          initialNumbers={
            pickerState.isDrawMode
              ? currentDraw.winningNumbers
              : pickerState.rowIdx !== null
                ? currentRows[pickerState.rowIdx]?.numbers || []
                : []
          }
          initialEurozahlen={
            pickerState.isDrawMode
              ? currentDraw.winningEurozahlen
              : pickerState.rowIdx !== null
                ? currentRows[pickerState.rowIdx]?.eurozahlen || []
                : []
          }
          onSave={(numbers, eurozahlen) => {
            if (pickerState.isDrawMode) {
              setDrawByGame((prev) => ({
                ...prev,
                [gameType]: {
                  ...prev[gameType],
                  winningNumbers: numbers,
                  winningEurozahlen: eurozahlen,
                  drawDateIso: prev[gameType].drawDateIso || LottoDateUtils.todayIso(),
                  drawDateDisplay:
                    prev[gameType].drawDateDisplay ||
                    LottoDateUtils.isoToGermanDisplay(LottoDateUtils.todayIso())
                }
              }));
            } else if (pickerState.rowIdx !== null) {
              setRowsByGame((prev) => ({
                ...prev,
                [gameType]: prev[gameType].map((r, i) =>
                  i === pickerState.rowIdx ? { ...r, numbers, eurozahlen } : r
                )
              }));
            } else {
              setRowsByGame((prev) => ({
                ...prev,
                [gameType]: [
                  ...prev[gameType],
                  { id: makeId(), numbers, eurozahlen }
                ]
              }));
            }
          }}
          onDismiss={() => setPickerState({ open: false, isDrawMode: false, rowIdx: null })}
        />
      )}
    </div>
  );
}
