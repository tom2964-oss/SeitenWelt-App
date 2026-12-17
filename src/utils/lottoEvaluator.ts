import {
  AddonLotteryEvaluation,
  AnnualLottoBalance,
  LottoDrawResult,
  LottoDrawSchedule,
  LottoEvaluationSummary,
  LottoGameType,
  LottoPrizeInfo,
  LottoRowEvaluation,
  LottoTicketRow,
  LottoWinCategory,
  LottoWinEntry,
  LOTTO_SCHEDULE_META,
  SavedLottoTicket
} from '../types/seitenwelt';
import { makeId } from './url';

export const LOTTO_CONSTANTS = {
  MIN_NUMBER: 1,
  MAX_NUMBER: 49,
  NUMBERS_PER_ROW: 6,
  EUROJACKPOT_MAIN_COUNT: 5,
  EUROJACKPOT_MAX_NUMBER: 50,
  EUROJACKPOT_EURO_COUNT: 2,
  EUROJACKPOT_EURO_MAX: 12,
  SUPERZAHL_MIN: 0,
  SUPERZAHL_MAX: 9,
  MAX_ROWS: 12,
  LOSNUMMER_MAX_LENGTH: 7,
  SUPER6_DIGITS: 6
};

export function getGameConfig(gameType: LottoGameType) {
  if (gameType === LottoGameType.EUROJACKPOT) {
    return {
      mainCount: 5,
      mainMin: 1,
      mainMax: 50,
      euroCount: 2,
      euroMin: 1,
      euroMax: 12,
      displayName: 'Eurojackpot'
    };
  }
  return {
    mainCount: 6,
    mainMin: 1,
    mainMax: 49,
    euroCount: 0,
    euroMin: 0,
    euroMax: 0,
    displayName: 'LOTTO 6aus49'
  };
}

export function resolveGameType(raw?: string | null): LottoGameType {
  return raw === LottoGameType.EUROJACKPOT
    ? LottoGameType.EUROJACKPOT
    : LottoGameType.LOTTO_6AUS49;
}

export function resolveScheduleForGame(
  raw: string | null | undefined,
  gameType: LottoGameType
): LottoDrawSchedule {
  const candidates = (Object.keys(LOTTO_SCHEDULE_META) as LottoDrawSchedule[]).filter(
    (s) => LOTTO_SCHEDULE_META[s].gameType === gameType
  );
  const found = candidates.find((c) => c === raw);
  if (found) return found;
  return gameType === LottoGameType.EUROJACKPOT
    ? LottoDrawSchedule.DI_FR
    : LottoDrawSchedule.MI_SA;
}

export function scheduleOptionsFor(gameType: LottoGameType): LottoDrawSchedule[] {
  return (Object.keys(LOTTO_SCHEDULE_META) as LottoDrawSchedule[]).filter(
    (s) => LOTTO_SCHEDULE_META[s].gameType === gameType
  );
}

export const LottoDateUtils = {
  currentYear(): number {
    return new Date().getFullYear();
  },

  todayIso(): string {
    const now = new Date();
    const y = now.getFullYear();
    const m = String(now.getMonth() + 1).padStart(2, '0');
    const d = String(now.getDate()).padStart(2, '0');
    return `${y}-${m}-${d}`;
  },

  parseGermanOrIsoToIso(rawDate?: string | null): string {
    const cleaned = (rawDate ?? '').trim();
    if (!cleaned) return '';
    if (/^\d{4}-\d{2}-\d{2}$/.test(cleaned)) return cleaned;
    const deMatch = /^(\d{1,2})\.(\d{1,2})\.(\d{4})$/.exec(cleaned);
    if (deMatch) {
      const day = Math.min(31, Math.max(1, Number(deMatch[1])));
      const month = Math.min(12, Math.max(1, Number(deMatch[2])));
      const year = Math.min(2100, Math.max(2000, Number(deMatch[3])));
      return `${String(year).padStart(4, '0')}-${String(month).padStart(2, '0')}-${String(day).padStart(2, '0')}`;
    }
    return '';
  },

  isoToGermanDisplay(isoDate?: string | null): string {
    const cleaned = (isoDate ?? '').trim();
    const match = /^(\d{4})-(\d{2})-(\d{2})$/.exec(cleaned);
    if (!match) return cleaned;
    return `${match[3]}.${match[2]}.${match[1]}`;
  },

  extractYear(rawDateOrIso?: string | null, fallbackYear = new Date().getFullYear()): number {
    const iso = LottoDateUtils.parseGermanOrIsoToIso(rawDateOrIso);
    if (iso.length >= 4) {
      const parsed = Number(iso.slice(0, 4));
      if (Number.isFinite(parsed) && parsed >= 2000) return parsed;
    }
    return fallbackYear;
  }
};

export function currentWeekDefaultLabel(): string {
  const now = new Date();
  const startOfYear = new Date(now.getFullYear(), 0, 1);
  const diffDays = Math.floor((now.getTime() - startOfYear.getTime()) / 86_400_000);
  const week = Math.max(1, Math.ceil((diffDays + startOfYear.getDay() + 1) / 7));
  return `Aktuelle Woche (KW ${week})`;
}

export function normalizeRow(
  numbers: number[],
  gameType: LottoGameType = LottoGameType.LOTTO_6AUS49
): number[] {
  const cfg = getGameConfig(gameType);
  const seen = new Set<number>();
  const valid: number[] = [];
  for (const n of numbers) {
    if (Number.isInteger(n) && n >= cfg.mainMin && n <= cfg.mainMax && !seen.has(n)) {
      seen.add(n);
      valid.push(n);
      if (valid.length >= cfg.mainCount) break;
    }
  }
  return valid.sort((a, b) => a - b);
}

export function normalizeEurozahlen(numbers: number[]): number[] {
  const seen = new Set<number>();
  const valid: number[] = [];
  for (const n of numbers) {
    if (
      Number.isInteger(n) &&
      n >= 1 &&
      n <= LOTTO_CONSTANTS.EUROJACKPOT_EURO_MAX &&
      !seen.has(n)
    ) {
      seen.add(n);
      valid.push(n);
      if (valid.length >= LOTTO_CONSTANTS.EUROJACKPOT_EURO_COUNT) break;
    }
  }
  return valid.sort((a, b) => a - b);
}

function pickRandomDistinct(min: number, max: number, count: number): number[] {
  const pool: number[] = [];
  for (let i = min; i <= max; i++) pool.push(i);
  for (let i = pool.length - 1; i > 0; i--) {
    const j = Math.floor(Math.random() * (i + 1));
    [pool[i], pool[j]] = [pool[j], pool[i]];
  }
  return pool.slice(0, count).sort((a, b) => a - b);
}

export function generateRow(gameType: LottoGameType = LottoGameType.LOTTO_6AUS49): LottoTicketRow {
  const cfg = getGameConfig(gameType);
  return {
    id: makeId(),
    numbers: pickRandomDistinct(cfg.mainMin, cfg.mainMax, cfg.mainCount),
    eurozahlen:
      cfg.euroCount > 0 ? pickRandomDistinct(cfg.euroMin, cfg.euroMax, cfg.euroCount) : []
  };
}

export function generateRows(
  count: number,
  gameType: LottoGameType = LottoGameType.LOTTO_6AUS49
): LottoTicketRow[] {
  const safeCount = Math.min(LOTTO_CONSTANTS.MAX_ROWS, Math.max(1, count));
  return Array.from({ length: safeCount }, () => generateRow(gameType));
}

export function generateLosnummer(): string {
  let out = '';
  for (let i = 0; i < LOTTO_CONSTANTS.LOSNUMMER_MAX_LENGTH; i++) {
    out += Math.floor(Math.random() * 10).toString();
  }
  return out;
}

export function extractSuperzahlFromLosnummer(losnummer: string): number | null {
  const digitsOnly = losnummer.replace(/\D/g, '');
  if (!digitsOnly) return null;
  const last = Number(digitsOnly[digitsOnly.length - 1]);
  return Number.isInteger(last) && last >= 0 && last <= 9 ? last : null;
}

export function effectiveTicketSuperzahl(ticket: SavedLottoTicket): number | null {
  if (resolveGameType(ticket.gameType) !== LottoGameType.LOTTO_6AUS49) return null;
  if (ticket.superzahl !== null && ticket.superzahl >= 0 && ticket.superzahl <= 9) {
    return ticket.superzahl;
  }
  return extractSuperzahlFromLosnummer(ticket.losnummer);
}

export function resolveTicketStakeEuros(ticket: SavedLottoTicket): number {
  if (ticket.stakeEuros > 0) return ticket.stakeEuros;
  const type = resolveGameType(ticket.gameType);
  const base =
    type === LottoGameType.EUROJACKPOT ? ticket.rows.length * 2.0 : ticket.rows.length * 1.2;
  const addons = (ticket.spiel77Enabled ? 2.5 : 0) + (ticket.super6Enabled ? 1.25 : 0);
  return base + addons;
}

export function ticketToRows(ticket: SavedLottoTicket): LottoTicketRow[] {
  const type = resolveGameType(ticket.gameType);
  return ticket.rows.map((row, idx) => ({
    id: `${ticket.id}_${idx}`,
    numbers: normalizeRow(row.numbers, type),
    eurozahlen: type === LottoGameType.EUROJACKPOT ? normalizeEurozahlen(row.eurozahlen) : []
  }));
}

export function ticketToLastDrawResult(ticket: SavedLottoTicket): LottoDrawResult {
  return {
    winningNumbers: ticket.lastDrawNumbers || [],
    superzahl: ticket.lastDrawSuperzahl ?? null,
    winningEurozahlen: ticket.lastDrawEurozahlen || [],
    spiel77Number: ticket.lastDrawSpiel77 || '',
    super6Number: ticket.lastDrawSuper6 || '',
    drawDateIso: ticket.lastDrawDate || '',
    drawDateDisplay: LottoDateUtils.isoToGermanDisplay(ticket.lastDrawDate || '')
  };
}

export function resolveGewinnklasse(
  matchCount: number,
  superzahlMatched: boolean
): number | null {
  if (matchCount === 6 && superzahlMatched) return 1;
  if (matchCount === 6) return 2;
  if (matchCount === 5 && superzahlMatched) return 3;
  if (matchCount === 5) return 4;
  if (matchCount === 4 && superzahlMatched) return 5;
  if (matchCount === 4) return 6;
  if (matchCount === 3 && superzahlMatched) return 7;
  if (matchCount === 3) return 8;
  if (matchCount === 2 && superzahlMatched) return 9;
  return null;
}

export function resolveEurojackpotGewinnklasse(
  matchCount: number,
  eurozahlMatchCount: number
): number | null {
  if (matchCount === 5 && eurozahlMatchCount === 2) return 1;
  if (matchCount === 5 && eurozahlMatchCount === 1) return 2;
  if (matchCount === 5 && eurozahlMatchCount === 0) return 3;
  if (matchCount === 4 && eurozahlMatchCount === 2) return 4;
  if (matchCount === 4 && eurozahlMatchCount === 1) return 5;
  if (matchCount === 3 && eurozahlMatchCount === 2) return 6;
  if (matchCount === 4 && eurozahlMatchCount === 0) return 7;
  if (matchCount === 2 && eurozahlMatchCount === 2) return 8;
  if (matchCount === 3 && eurozahlMatchCount === 1) return 9;
  if (matchCount === 3 && eurozahlMatchCount === 0) return 10;
  if (matchCount === 1 && eurozahlMatchCount === 2) return 11;
  if (matchCount === 2 && eurozahlMatchCount === 1) return 12;
  return null;
}

export function countMatchedRightDigits(
  ticketDigits: string,
  drawnDigits: string,
  maxDigits: number
): number {
  const tClean = ticketDigits.replace(/\D/g, '');
  const dClean = drawnDigits.replace(/\D/g, '');
  if (tClean.length < maxDigits || dClean.length < maxDigits) return 0;
  const tSuffix = tClean.slice(-maxDigits);
  const dSuffix = dClean.slice(-maxDigits);
  let matched = 0;
  for (let idx = maxDigits - 1; idx >= 0; idx--) {
    if (tSuffix[idx] === dSuffix[idx]) matched++;
    else break;
  }
  return matched;
}

export function prizeInfoForSpiel77(klasse: number): LottoPrizeInfo | null {
  switch (klasse) {
    case 1:
      return { klasse: 1, label: '177.777+ € (Jackpot)', estimatedEuros: 177_777 };
    case 2:
      return { klasse: 2, label: '77.777,00 € (fest)', estimatedEuros: 77_777 };
    case 3:
      return { klasse: 3, label: '7.777,00 € (fest)', estimatedEuros: 7_777 };
    case 4:
      return { klasse: 4, label: '777,00 € (fest)', estimatedEuros: 777 };
    case 5:
      return { klasse: 5, label: '77,00 € (fest)', estimatedEuros: 77 };
    case 6:
      return { klasse: 6, label: '17,00 € (fest)', estimatedEuros: 17 };
    case 7:
      return { klasse: 7, label: '5,00 € (fest)', estimatedEuros: 5 };
    default:
      return null;
  }
}

export function prizeInfoForSuper6(klasse: number): LottoPrizeInfo | null {
  switch (klasse) {
    case 1:
      return { klasse: 1, label: '100.000,00 € (fest)', estimatedEuros: 100_000 };
    case 2:
      return { klasse: 2, label: '6.666,00 € (fest)', estimatedEuros: 6_666 };
    case 3:
      return { klasse: 3, label: '666,00 € (fest)', estimatedEuros: 666 };
    case 4:
      return { klasse: 4, label: '66,00 € (fest)', estimatedEuros: 66 };
    case 5:
      return { klasse: 5, label: '6,00 € (fest)', estimatedEuros: 6 };
    case 6:
      return { klasse: 6, label: '2,50 € (fest)', estimatedEuros: 2.5 };
    default:
      return null;
  }
}

export function prizeInfoForKlasse(
  gameType: LottoGameType,
  klasse: number
): LottoPrizeInfo | null {
  if (gameType === LottoGameType.LOTTO_6AUS49) {
    switch (klasse) {
      case 1:
        return { klasse: 1, label: 'Jackpot (ca. 1.000.000+ €)', estimatedEuros: 1_000_000 };
      case 2:
        return { klasse: 2, label: 'ca. 500.000,00 €', estimatedEuros: 500_000 };
      case 3:
        return { klasse: 3, label: 'ca. 12.500,00 €', estimatedEuros: 12_500 };
      case 4:
        return { klasse: 4, label: 'ca. 4.200,00 €', estimatedEuros: 4_200 };
      case 5:
        return { klasse: 5, label: 'ca. 195,00 €', estimatedEuros: 195 };
      case 6:
        return { klasse: 6, label: 'ca. 50,00 €', estimatedEuros: 50 };
      case 7:
        return { klasse: 7, label: 'ca. 22,50 €', estimatedEuros: 22.5 };
      case 8:
        return { klasse: 8, label: 'ca. 11,10 €', estimatedEuros: 11.1 };
      case 9:
        return { klasse: 9, label: '6,00 € (fest)', estimatedEuros: 6 };
      default:
        return null;
    }
  }
  switch (klasse) {
    case 1:
      return { klasse: 1, label: 'Jackpot (10–120 Mio. €)', estimatedEuros: 10_000_000 };
    case 2:
      return { klasse: 2, label: 'ca. 500.000+ €', estimatedEuros: 500_000 };
    case 3:
      return { klasse: 3, label: 'ca. 120.000,00 €', estimatedEuros: 120_000 };
    case 4:
      return { klasse: 4, label: 'ca. 4.500,00 €', estimatedEuros: 4_500 };
    case 5:
      return { klasse: 5, label: 'ca. 280,00 €', estimatedEuros: 280 };
    case 6:
      return { klasse: 6, label: 'ca. 130,00 €', estimatedEuros: 130 };
    case 7:
      return { klasse: 7, label: 'ca. 95,00 €', estimatedEuros: 95 };
    case 8:
      return { klasse: 8, label: 'ca. 22,00 €', estimatedEuros: 22 };
    case 9:
      return { klasse: 9, label: 'ca. 18,00 €', estimatedEuros: 18 };
    case 10:
      return { klasse: 10, label: 'ca. 15,00 €', estimatedEuros: 15 };
    case 11:
      return { klasse: 11, label: 'ca. 11,00 €', estimatedEuros: 11 };
    case 12:
      return { klasse: 12, label: 'ca. 9,00 €', estimatedEuros: 9 };
    default:
      return null;
  }
}

export function evaluateSpiel77(
  ticketLosnummer: string,
  drawnSpiel77: string
): AddonLotteryEvaluation | null {
  const tClean = ticketLosnummer.replace(/\D/g, '').slice(-LOTTO_CONSTANTS.LOSNUMMER_MAX_LENGTH);
  const dClean = drawnSpiel77.replace(/\D/g, '').slice(-LOTTO_CONSTANTS.LOSNUMMER_MAX_LENGTH);
  if (
    tClean.length !== LOTTO_CONSTANTS.LOSNUMMER_MAX_LENGTH ||
    dClean.length !== LOTTO_CONSTANTS.LOSNUMMER_MAX_LENGTH
  ) {
    return null;
  }
  const matched = countMatchedRightDigits(tClean, dClean, LOTTO_CONSTANTS.LOSNUMMER_MAX_LENGTH);
  const klasse = matched >= 1 && matched <= 7 ? 8 - matched : null;
  return {
    category: LottoWinCategory.SPIEL_77,
    ticketNumber: tClean,
    drawnNumber: dClean,
    matchedRightDigits: matched,
    gewinnklasse: klasse,
    prizeInfo: klasse !== null ? prizeInfoForSpiel77(klasse) : null
  };
}

export function evaluateSuper6(
  ticketLosnummer: string,
  drawnSuper6: string
): AddonLotteryEvaluation | null {
  const tClean = ticketLosnummer.replace(/\D/g, '').slice(-LOTTO_CONSTANTS.SUPER6_DIGITS);
  const dClean = drawnSuper6.replace(/\D/g, '').slice(-LOTTO_CONSTANTS.SUPER6_DIGITS);
  if (
    tClean.length !== LOTTO_CONSTANTS.SUPER6_DIGITS ||
    dClean.length !== LOTTO_CONSTANTS.SUPER6_DIGITS
  ) {
    return null;
  }
  const matched = countMatchedRightDigits(tClean, dClean, LOTTO_CONSTANTS.SUPER6_DIGITS);
  const klasse = matched >= 1 && matched <= 6 ? 7 - matched : null;
  return {
    category: LottoWinCategory.SUPER_6,
    ticketNumber: tClean,
    drawnNumber: dClean,
    matchedRightDigits: matched,
    gewinnklasse: klasse,
    prizeInfo: klasse !== null ? prizeInfoForSuper6(klasse) : null
  };
}

export function formatEuroAmount(amount: number): string {
  const safe = Number.isFinite(amount) ? amount : 0;
  if (safe >= 1_000_000) {
    const mio = safe / 1_000_000;
    return `${mio.toLocaleString('de-DE', {
      minimumFractionDigits: 2,
      maximumFractionDigits: 2
    })} Mio. €`;
  }
  return `${safe.toLocaleString('de-DE', {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2
  })} €`;
}

export function evaluateTicket(params: {
  rows: LottoTicketRow[];
  losnummer: string;
  draw: LottoDrawResult;
  gameType?: LottoGameType;
  explicitTicketSuperzahl?: number | null;
  spiel77Enabled?: boolean;
  super6Enabled?: boolean;
}): LottoEvaluationSummary {
  const {
    rows,
    losnummer,
    draw,
    gameType = LottoGameType.LOTTO_6AUS49,
    explicitTicketSuperzahl = null,
    spiel77Enabled = false,
    super6Enabled = false
  } = params;

  const cfg = getGameConfig(gameType);
  const normalizedWinning = normalizeRow(draw.winningNumbers, gameType);
  const winningSet = new Set(normalizedWinning);
  const normalizedWinningEuro =
    gameType === LottoGameType.EUROJACKPOT ? normalizeEurozahlen(draw.winningEurozahlen) : [];
  const winningEuroSet = new Set(normalizedWinningEuro);

  const isDrawComplete =
    gameType === LottoGameType.LOTTO_6AUS49
      ? normalizedWinning.length === cfg.mainCount
      : normalizedWinning.length === cfg.mainCount &&
        normalizedWinningEuro.length === cfg.euroCount;

  const ticketSuperzahl =
    gameType === LottoGameType.LOTTO_6AUS49
      ? explicitTicketSuperzahl !== null &&
        explicitTicketSuperzahl >= 0 &&
        explicitTicketSuperzahl <= 9
        ? explicitTicketSuperzahl
        : extractSuperzahlFromLosnummer(losnummer)
      : null;

  const superzahlMatched =
    gameType === LottoGameType.LOTTO_6AUS49 &&
    ticketSuperzahl !== null &&
    draw.superzahl !== null &&
    ticketSuperzahl === draw.superzahl;

  const evaluations: LottoRowEvaluation[] = rows.map((row, index) => {
    const normalizedRow = normalizeRow(row.numbers, gameType);
    const normalizedRowEuro =
      gameType === LottoGameType.EUROJACKPOT ? normalizeEurozahlen(row.eurozahlen) : [];
    const matched = normalizedRow.filter((n) => winningSet.has(n));
    const matchedEuro = normalizedRowEuro.filter((e) => winningEuroSet.has(e));

    const klasse = isDrawComplete
      ? gameType === LottoGameType.LOTTO_6AUS49
        ? resolveGewinnklasse(matched.length, superzahlMatched)
        : resolveEurojackpotGewinnklasse(matched.length, matchedEuro.length)
      : null;

    return {
      row: { ...row, numbers: normalizedRow, eurozahlen: normalizedRowEuro },
      rowIndex: index + 1,
      matchedNumbers: matched,
      matchCount: matched.length,
      ticketSuperzahl,
      superzahlMatched,
      matchedEurozahlen: matchedEuro,
      eurozahlMatchCount: matchedEuro.length,
      gewinnklasse: klasse,
      prizeInfo: klasse !== null ? prizeInfoForKlasse(gameType, klasse) : null
    };
  });

  let bestRow: LottoRowEvaluation | null = null;
  for (const item of evaluations) {
    if (!bestRow) {
      bestRow = item;
      continue;
    }
    const itemScore = item.gewinnklasse !== null ? 100 - item.gewinnklasse : -1;
    const bestScore = bestRow.gewinnklasse !== null ? 100 - bestRow.gewinnklasse : -1;
    if (itemScore !== bestScore) {
      if (itemScore > bestScore) bestRow = item;
      continue;
    }
    if (item.matchCount !== bestRow.matchCount) {
      if (item.matchCount > bestRow.matchCount) bestRow = item;
      continue;
    }
    if (gameType === LottoGameType.LOTTO_6AUS49) {
      if (item.superzahlMatched && !bestRow.superzahlMatched) bestRow = item;
    } else if (item.eurozahlMatchCount > bestRow.eurozahlMatchCount) {
      bestRow = item;
    }
  }

  const winningRowsCount = evaluations.filter((e) => e.gewinnklasse !== null).length;
  const mainWinEuros = evaluations.reduce(
    (sum, e) => sum + (e.prizeInfo?.estimatedEuros ?? 0),
    0
  );

  const spiel77Evaluation = spiel77Enabled
    ? evaluateSpiel77(losnummer, draw.spiel77Number)
    : null;
  const super6Evaluation = super6Enabled
    ? evaluateSuper6(losnummer, draw.super6Number)
    : null;

  const totalEstimatedWinEuros =
    mainWinEuros +
    (spiel77Evaluation?.prizeInfo?.estimatedEuros ?? 0) +
    (super6Evaluation?.prizeInfo?.estimatedEuros ?? 0);

  const hasAnyWin =
    winningRowsCount > 0 ||
    spiel77Evaluation?.gewinnklasse !== null && spiel77Evaluation !== null ||
    super6Evaluation?.gewinnklasse !== null && super6Evaluation !== null;

  return {
    gameType,
    evaluations,
    isDrawComplete,
    winningRowsCount,
    bestRowEvaluation: bestRow,
    ticketSuperzahl,
    superzahlMatched,
    spiel77Evaluation,
    super6Evaluation,
    mainWinEuros,
    totalEstimatedWinEuros,
    hasAnyWin:
      winningRowsCount > 0 ||
      Boolean(spiel77Evaluation && spiel77Evaluation.gewinnklasse !== null) ||
      Boolean(super6Evaluation && super6Evaluation.gewinnklasse !== null)
  };
}

export function computeAnnualBalanceForYear(
  year: number,
  allEntries: LottoWinEntry[]
): AnnualLottoBalance {
  const yearEntries = allEntries
    .filter((e) => e.year === year)
    .slice()
    .sort((a, b) => {
      const aDate = a.drawDateIso || `${String(Math.min(2100, Math.max(2000, a.year))).padStart(4, '0')}-01-01`;
      const bDate = b.drawDateIso || `${String(Math.min(2100, Math.max(2000, b.year))).padStart(4, '0')}-01-01`;
      return bDate.localeCompare(aDate);
    });

  const safeSum = (cat: LottoWinCategory) =>
    yearEntries
      .filter((e) => e.category === cat)
      .reduce((sum, e) => sum + (Number.isFinite(e.amountEuros) ? e.amountEuros : 0), 0);

  const lotto6aus49Euros = safeSum(LottoWinCategory.LOTTO_6AUS49);
  const spiel77Euros = safeSum(LottoWinCategory.SPIEL_77);
  const super6Euros = safeSum(LottoWinCategory.SUPER_6);
  const eurojackpotEuros = safeSum(LottoWinCategory.EUROJACKPOT);
  const sachsenAnhaltEuros = lotto6aus49Euros + spiel77Euros + super6Euros;

  return {
    year,
    totalEuros: sachsenAnhaltEuros + eurojackpotEuros,
    sachsenAnhaltEuros,
    lotto6aus49Euros,
    spiel77Euros,
    super6Euros,
    eurojackpotEuros,
    winCount: yearEntries.length,
    entries: yearEntries
  };
}
