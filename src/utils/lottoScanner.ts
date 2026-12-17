import { LottoGameType, LottoParsedRow, LottoScanResult } from '../types/seitenwelt';
import { extractSuperzahlFromLosnummer, LOTTO_CONSTANTS } from './lottoEvaluator';

const DATE_REGEX = /\b\d{1,2}[./-]\d{1,2}[./-]\d{2,4}\b/g;
const TIME_REGEX = /\b\d{1,2}:\d{2}\b/g;
const PRICE_REGEX = /(?:\d+[.,]\d{2}\s*(?:€|eur)|€\s*\d+)/gi;
const LONG_DIGITS_REGEX = /\b\d{9,}\b/g;
const LOSNUMMER_KEYWORD_REGEX =
  /(losnummer|los-nr|los\s*nr|losnr|spielschein|schein-nr|scheinnr|auftrags?nr|super\s*6|spiel\s*77)/i;
const EUROJACKPOT_KEYWORD_REGEX =
  /(euro\s*jackpot|eurozahlen?|5\s*aus\s*50|2\s*aus\s*12|\bez\b)/i;
const LOTTO_6AUS49_KEYWORD_REGEX = /(6\s*aus\s*49|lotto\s*6|superzahl|\bsz\b)/i;
const EURO_LINE_SPLIT_REGEX = /(?:\+|\/|\||(?:\b(?:ez|eurozahlen?)\b\s*[:=\-]?))/i;
const EURO_ONLY_KEYWORD_REGEX = /^\s*(?:ez|eurozahlen?)\s*[:=\-]?\s*(.+)$/i;
const SEVEN_DIGIT_REGEX = /\b(\d{7})\b/;
const SEVEN_DIGIT_GLOBAL_REGEX = /\b\d{7}\b/g;
const SIX_TO_EIGHT_DIGIT_REGEX = /\b(\d{6,8})\b/;
const SUPERZAHL_KEYWORD_REGEX = /(?:superzahl|sz)\s*[:=\-]?\s*(\d)\b/i;
const LEADING_ROW_LABEL_REGEX = /^\s*(?:[A-La-l]|[0-9]{1,2}[.):\-])\s+/;
const NUMBER_TOKEN_REGEX = /\b\d{1,2}\b/g;

function detectGameTypeFromKeywords(lines: string[]): LottoGameType | null {
  const fullText = lines.join('\n');
  if (EUROJACKPOT_KEYWORD_REGEX.test(fullText)) return LottoGameType.EUROJACKPOT;
  if (LOTTO_6AUS49_KEYWORD_REGEX.test(fullText)) return LottoGameType.LOTTO_6AUS49;
  return null;
}

function extractLosnummer(lines: string[]): string {
  for (const line of lines) {
    if (LOSNUMMER_KEYWORD_REGEX.test(line)) {
      const cleaned = line.replace(DATE_REGEX, ' ');
      const sevenMatch = SEVEN_DIGIT_REGEX.exec(cleaned);
      if (sevenMatch) return sevenMatch[1];
      const spacedDigits = /(?:\d[\s\-]?){7}/.exec(cleaned)?.[0]?.replace(/\D/g, '');
      if (spacedDigits && spacedDigits.length === 7) return spacedDigits;
      const nearMatch = SIX_TO_EIGHT_DIGIT_REGEX.exec(cleaned);
      if (nearMatch) return nearMatch[1].slice(-7);
    }
  }
  for (const line of lines) {
    const cleaned = line
      .replace(DATE_REGEX, ' ')
      .replace(LONG_DIGITS_REGEX, ' ')
      .replace(PRICE_REGEX, ' ');
    const match = SEVEN_DIGIT_REGEX.exec(cleaned);
    if (match) return match[1];
  }
  return '';
}

function extractExplicitSuperzahl(lines: string[]): number | null {
  for (const line of lines) {
    const match = SUPERZAHL_KEYWORD_REGEX.exec(line);
    if (match) {
      const val = Number(match[1]);
      if (Number.isInteger(val) && val >= 0 && val <= 9) return val;
    }
  }
  return null;
}

function sanitizeLineForNumbers(rawLine: string): string {
  return rawLine
    .replace(DATE_REGEX, ' ')
    .replace(TIME_REGEX, ' ')
    .replace(PRICE_REGEX, ' ')
    .replace(LONG_DIGITS_REGEX, ' ')
    .replace(SEVEN_DIGIT_GLOBAL_REGEX, ' ')
    .replace(LEADING_ROW_LABEL_REGEX, '')
    .trim();
}

function extractNumbersInRange(text: string, min: number, max: number): number[] {
  const matches = text.match(NUMBER_TOKEN_REGEX) || [];
  return matches
    .map((m) => Number(m))
    .filter((n) => Number.isInteger(n) && n >= min && n <= max);
}

function isStrictlyAscending(list: number[]): boolean {
  for (let i = 0; i < list.length - 1; i++) {
    if (list[i] >= list[i + 1]) return false;
  }
  return true;
}

function findBestSixNumberGroup(numbers: number[]): number[] | null {
  for (let start = 0; start <= numbers.length - LOTTO_CONSTANTS.NUMBERS_PER_ROW; start++) {
    const window = numbers.slice(start, start + LOTTO_CONSTANTS.NUMBERS_PER_ROW);
    if (isStrictlyAscending(window)) return window;
  }
  if (
    numbers.length === LOTTO_CONSTANTS.NUMBERS_PER_ROW + 1 &&
    numbers[0] >= 1 &&
    numbers[0] <= 12
  ) {
    const tail = numbers.slice(1);
    if (new Set(tail).size === LOTTO_CONSTANTS.NUMBERS_PER_ROW) {
      return [...tail].sort((a, b) => a - b);
    }
  }
  const distinct = Array.from(new Set(numbers));
  if (distinct.length === LOTTO_CONSTANTS.NUMBERS_PER_ROW) {
    return distinct.sort((a, b) => a - b);
  }
  return null;
}

function findBestFiveNumberGroup(numbers: number[]): number[] | null {
  if (numbers.length < LOTTO_CONSTANTS.EUROJACKPOT_MAIN_COUNT) return null;
  if (
    numbers.length === LOTTO_CONSTANTS.EUROJACKPOT_MAIN_COUNT + 1 &&
    numbers[0] >= 1 &&
    numbers[0] <= 12
  ) {
    const tail = numbers.slice(1);
    if (new Set(tail).size === LOTTO_CONSTANTS.EUROJACKPOT_MAIN_COUNT) {
      return [...tail].sort((a, b) => a - b);
    }
  }
  for (
    let start = 0;
    start <= numbers.length - LOTTO_CONSTANTS.EUROJACKPOT_MAIN_COUNT;
    start++
  ) {
    const window = numbers.slice(start, start + LOTTO_CONSTANTS.EUROJACKPOT_MAIN_COUNT);
    if (isStrictlyAscending(window)) return window;
  }
  const distinct = Array.from(new Set(numbers));
  if (distinct.length === LOTTO_CONSTANTS.EUROJACKPOT_MAIN_COUNT) {
    return distinct.sort((a, b) => a - b);
  }
  return null;
}

function extract6aus49Rows(lines: string[]): LottoParsedRow[] {
  const rows: LottoParsedRow[] = [];
  const seen = new Set<string>();

  for (const rawLine of lines) {
    if (rows.length >= LOTTO_CONSTANTS.MAX_ROWS) break;
    const sanitized = sanitizeLineForNumbers(rawLine);
    if (!sanitized) continue;

    const numbers = extractNumbersInRange(sanitized, 1, 49);
    if (numbers.length < LOTTO_CONSTANTS.NUMBERS_PER_ROW) continue;

    const candidate = findBestSixNumberGroup(numbers);
    if (!candidate) continue;

    const key = candidate.join(',');
    if (!seen.has(key)) {
      seen.add(key);
      rows.push({ numbers: candidate, eurozahlen: [] });
    }
  }
  return rows;
}

function parseSingleEurojackpotLine(sanitized: string): LottoParsedRow | null {
  const splitMatch = EURO_LINE_SPLIT_REGEX.exec(sanitized);
  if (splitMatch) {
    const leftPart = sanitized.slice(0, splitMatch.index);
    const rightPart = sanitized.slice(splitMatch.index + splitMatch[0].length);
    const leftNumbers = extractNumbersInRange(leftPart, 1, 50);
    const rightDistinct = Array.from(new Set(extractNumbersInRange(rightPart, 1, 12)));
    const main = findBestFiveNumberGroup(leftNumbers);
    if (main && rightDistinct.length >= 2) {
      return {
        numbers: main,
        eurozahlen: rightDistinct.slice(0, 2).sort((a, b) => a - b)
      };
    }
  }

  const allIn50 = extractNumbersInRange(sanitized, 1, 50);
  if (allIn50.length < LOTTO_CONSTANTS.EUROJACKPOT_MAIN_COUNT) return null;

  if (allIn50.length === 8 && allIn50[0] >= 1 && allIn50[0] <= 12) {
    const main = allIn50.slice(1, 6);
    const euro = allIn50.slice(6, 8);
    if (
      isStrictlyAscending(main) &&
      euro.every((e) => e >= 1 && e <= 12) &&
      new Set(euro).size === 2
    ) {
      return { numbers: main, eurozahlen: [...euro].sort((a, b) => a - b) };
    }
  }

  if (allIn50.length >= 7) {
    for (let start = 0; start <= allIn50.length - 7; start++) {
      const main = allIn50.slice(start, start + 5);
      const euro = allIn50.slice(start + 5, start + 7);
      if (
        isStrictlyAscending(main) &&
        euro.every((e) => e >= 1 && e <= 12) &&
        isStrictlyAscending(euro)
      ) {
        return { numbers: main, eurozahlen: euro };
      }
    }
    for (let start = 0; start <= allIn50.length - 7; start++) {
      const main = allIn50.slice(start, start + 5);
      const euro = allIn50.slice(start + 5, start + 7);
      if (
        isStrictlyAscending(main) &&
        euro.every((e) => e >= 1 && e <= 12) &&
        new Set(euro).size === 2
      ) {
        return { numbers: main, eurozahlen: [...euro].sort((a, b) => a - b) };
      }
    }
  }

  const fiveOnly = findBestFiveNumberGroup(allIn50);
  if (fiveOnly && allIn50.length <= 6) {
    return { numbers: fiveOnly, eurozahlen: [] };
  }

  return null;
}

function parseTrailingEurozahlenLine(sanitized: string): number[] {
  const explicitMatch = EURO_ONLY_KEYWORD_REGEX.exec(sanitized);
  const target = explicitMatch?.[1] || sanitized;
  const distinct = Array.from(new Set(extractNumbersInRange(target, 1, 12)));
  if (explicitMatch && distinct.length >= 2) {
    return distinct.slice(0, 2).sort((a, b) => a - b);
  }
  const allIn50 = extractNumbersInRange(sanitized, 1, 50);
  if (
    allIn50.length === 2 &&
    allIn50.every((e) => e >= 1 && e <= 12) &&
    new Set(allIn50).size === 2
  ) {
    return [...allIn50].sort((a, b) => a - b);
  }
  return [];
}

function extractEurojackpotRows(lines: string[]): LottoParsedRow[] {
  const rows: LottoParsedRow[] = [];
  const seen = new Set<string>();
  let idx = 0;

  while (idx < lines.length && rows.length < LOTTO_CONSTANTS.MAX_ROWS) {
    const sanitized = sanitizeLineForNumbers(lines[idx]);
    if (!sanitized || EURO_ONLY_KEYWORD_REGEX.test(sanitized)) {
      idx++;
      continue;
    }

    const parsed = parseSingleEurojackpotLine(sanitized);
    if (parsed) {
      let finalRow = parsed;
      if (finalRow.eurozahlen.length === 0 && idx + 1 < lines.length) {
        const nextEuro = parseTrailingEurozahlenLine(sanitizeLineForNumbers(lines[idx + 1]));
        if (nextEuro.length === LOTTO_CONSTANTS.EUROJACKPOT_EURO_COUNT) {
          finalRow = { ...finalRow, eurozahlen: nextEuro };
          idx++;
        }
      }
      const key = `${finalRow.numbers.join(',')}|${finalRow.eurozahlen.join(',')}`;
      if (!seen.has(key)) {
        seen.add(key);
        rows.push(finalRow);
      }
    }
    idx++;
  }

  return rows;
}

export function parseOcrText(
  rawText: String | string,
  preferredGameType: LottoGameType = LottoGameType.LOTTO_6AUS49
): LottoScanResult {
  const text = String(rawText);
  const lines = text
    .split(/\r?\n/)
    .map((l) => l.trim())
    .filter(Boolean);

  const losnummer = extractLosnummer(lines);
  const keywordGameType = detectGameTypeFromKeywords(lines);
  const euroRows = extractEurojackpotRows(lines);
  const lotto649Rows = extract6aus49Rows(lines);

  let resolvedGameType: LottoGameType = preferredGameType;
  if (keywordGameType) {
    resolvedGameType = keywordGameType;
  } else if (
    euroRows.length > 0 &&
    euroRows.some((r) => r.eurozahlen.length === 2 || r.numbers.includes(50))
  ) {
    resolvedGameType = LottoGameType.EUROJACKPOT;
  } else if (lotto649Rows.length > 0 && euroRows.length === 0) {
    resolvedGameType = LottoGameType.LOTTO_6AUS49;
  } else if (euroRows.length > 0 && lotto649Rows.length === 0) {
    resolvedGameType = LottoGameType.EUROJACKPOT;
  }

  const finalRows =
    resolvedGameType === LottoGameType.EUROJACKPOT ? euroRows : lotto649Rows;
  const detectedSuperzahl =
    resolvedGameType === LottoGameType.LOTTO_6AUS49
      ? extractSuperzahlFromLosnummer(losnummer) ?? extractExplicitSuperzahl(lines)
      : null;

  return {
    detectedGameType: keywordGameType ?? (finalRows.length > 0 ? resolvedGameType : null),
    rows: finalRows,
    losnummer: resolvedGameType === LottoGameType.LOTTO_6AUS49 ? losnummer : '',
    detectedSuperzahl,
    rawText: text
  };
}

export async function scanTicketImageFile(
  file: File,
  preferredGameType: LottoGameType = LottoGameType.LOTTO_6AUS49
): Promise<LottoScanResult> {
  const { createWorker } = await import('tesseract.js');
  const worker = await createWorker('deu+eng').catch(async () => createWorker('eng'));
  try {
    const {
      data: { text }
    } = await worker.recognize(file);
    return parseOcrText(text || '', preferredGameType);
  } finally {
    await worker.terminate();
  }
}
