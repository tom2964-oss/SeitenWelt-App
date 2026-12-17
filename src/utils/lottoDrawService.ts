import { FetchedLottoDraw, LottoGameType } from '../types/seitenwelt';
import {
  LOTTO_CONSTANTS,
  LottoDateUtils,
  normalizeEurozahlen,
  normalizeRow
} from './lottoEvaluator';

interface ProxyDrawPayload {
  gameType: string;
  datum?: string;
  ziehung?: string;
  superzahl?: number | null;
  zahl?: number[];
  eurozahl?: number[];
  spiel77?: string;
  super6?: string;
  error?: string;
}

export async function fetchLatestLottoDraw(
  gameType: LottoGameType
): Promise<FetchedLottoDraw> {
  const response = await fetch(`/api/lotto/draw/${gameType}`, {
    headers: { Accept: 'application/json' }
  });

  const payload = (await response.json().catch(() => ({}))) as ProxyDrawPayload;
  if (!response.ok) {
    throw new Error(
      payload.error || `Ziehungsdaten konnten nicht geladen werden (HTTP ${response.status}).`
    );
  }

  const cfgCount = gameType === LottoGameType.EUROJACKPOT ? 5 : 6;
  const mainNumbers = normalizeRow(payload.zahl || [], gameType);
  if (mainNumbers.length !== cfgCount) {
    throw new Error('Unvollständige Gewinnzahlen empfangen.');
  }

  const superzahl =
    gameType === LottoGameType.LOTTO_6AUS49 &&
    typeof payload.superzahl === 'number' &&
    payload.superzahl >= LOTTO_CONSTANTS.SUPERZAHL_MIN &&
    payload.superzahl <= LOTTO_CONSTANTS.SUPERZAHL_MAX
      ? payload.superzahl
      : null;

  const eurozahlen =
    gameType === LottoGameType.EUROJACKPOT
      ? normalizeEurozahlen(payload.eurozahl || [])
      : [];
  if (gameType === LottoGameType.EUROJACKPOT && eurozahlen.length !== 2) {
    throw new Error('Unvollständige Eurozahlen empfangen.');
  }

  const rawDate = (payload.datum || '').trim();
  const isoDate =
    LottoDateUtils.parseGermanOrIsoToIso(rawDate) || LottoDateUtils.todayIso();
  const displayDate = rawDate || LottoDateUtils.isoToGermanDisplay(isoDate);

  const s77 =
    gameType === LottoGameType.LOTTO_6AUS49
      ? (payload.spiel77 || '')
          .replace(/\D/g, '')
          .slice(-LOTTO_CONSTANTS.LOSNUMMER_MAX_LENGTH)
      : '';
  const s6 =
    gameType === LottoGameType.LOTTO_6AUS49
      ? (payload.super6 || '').replace(/\D/g, '').slice(-LOTTO_CONSTANTS.SUPER6_DIGITS)
      : '';

  return {
    gameType,
    drawResult: {
      winningNumbers: mainNumbers,
      superzahl,
      winningEurozahlen: eurozahlen,
      spiel77Number: s77.length === 7 ? s77 : '',
      super6Number: s6.length === 6 ? s6 : '',
      drawDateIso: isoDate,
      drawDateDisplay: displayDate
    },
    drawDate: displayDate,
    drawDateIso: isoDate,
    drawDay: (payload.ziehung || '').trim()
  };
}

export function formatDrawSummaryLabel(draw: FetchedLottoDraw): string {
  const parts = [draw.drawDay.trim(), draw.drawDate.trim()].filter(Boolean);
  return parts.length > 0 ? parts.join(', ') : 'Aktuelle Ziehung';
}
