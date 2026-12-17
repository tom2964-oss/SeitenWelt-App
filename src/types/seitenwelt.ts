export enum AppDestination {
  DISCOVER = 'DISCOVER',
  BROWSER = 'BROWSER',
  BOOKMARKS = 'BOOKMARKS',
  CALENDAR = 'CALENDAR',
  MAIL = 'MAIL',
  LOTTO = 'LOTTO',
  NOTEBOOK = 'NOTEBOOK',
  SETTINGS = 'SETTINGS'
}

export type ThemePreference = 'system' | 'light' | 'dark';

export type LauncherIconVariant = 'default' | 'emerald' | 'gold' | 'crimson';

export const LAUNCHER_ICON_VARIANTS: Array<{
  id: LauncherIconVariant;
  label: string;
  subtitle: string;
  accentHex: string;
}> = [
  { id: 'default', label: 'Klassik Blau', subtitle: 'Original-Logo', accentHex: '#1D4ED8' },
  { id: 'emerald', label: 'Smaragd-Glück', subtitle: 'Kleeblatt-Icon', accentHex: '#059669' },
  { id: 'gold', label: 'Gold-Amber', subtitle: 'Stern-Emblem', accentHex: '#D97706' },
  { id: 'crimson', label: 'Rubin-Nacht', subtitle: 'Globus-Icon', accentHex: '#BE123C' }
];

export enum BookmarkCategory {
  ALLGEMEIN = 'Allgemein',
  NACHRICHTEN = 'Nachrichten',
  WISSEN = 'Wissen',
  TECHNIK = 'Technik',
  ARBEIT = 'Arbeit',
  FREIZEIT = 'Freizeit'
}

export const BOOKMARK_CATEGORIES: BookmarkCategory[] = [
  BookmarkCategory.ALLGEMEIN,
  BookmarkCategory.NACHRICHTEN,
  BookmarkCategory.WISSEN,
  BookmarkCategory.TECHNIK,
  BookmarkCategory.ARBEIT,
  BookmarkCategory.FREIZEIT
];

export interface Bookmark {
  id: string;
  title: string;
  url: string;
  category: string;
  note: string;
  favorite: boolean;
  createdAtMillis: number;
  updatedAtMillis: number;
}

export interface BrowserTab {
  id: string;
  url: string;
  title: string;
  isLoading: boolean;
  isDesktopMode: boolean;
  history: string[];
  historyIndex: number;
}

export interface HistoryEntry {
  url: string;
  title: string;
  domain: string;
  visitedAtMillis: number;
}

export enum CalendarViewMode {
  WEEK = 'WEEK',
  MONTH = 'MONTH'
}

export interface CalendarColorCategory {
  colorId: string | null;
  label: string;
  hex: string;
}

export const CALENDAR_COLOR_PALETTE: Record<string, { label: string; hex: string }> = {
  '1': { label: 'Lavendel', hex: '#7986CB' },
  '2': { label: 'Privat (Salbei)', hex: '#33B679' },
  '3': { label: 'Freizeit (Traube)', hex: '#8E24AA' },
  '4': { label: 'Flamingo', hex: '#E67C73' },
  '5': { label: 'Banane', hex: '#F6BF26' },
  '6': { label: 'Projekt (Mandarine)', hex: '#F4511E' },
  '7': { label: 'Reisen (Pfau)', hex: '#039BE5' },
  '8': { label: 'Graphit', hex: '#616161' },
  '9': { label: 'Arbeit (Blaubeere)', hex: '#3F51B5' },
  '10': { label: 'Basilikum', hex: '#0B8043' },
  '11': { label: 'Wichtig (Tomate)', hex: '#D50000' }
};

export const CALENDAR_EDITOR_CATEGORIES: CalendarColorCategory[] = [
  { colorId: null, label: 'Standard', hex: '#1A73E8' },
  { colorId: '9', label: 'Arbeit', hex: '#3F51B5' },
  { colorId: '2', label: 'Privat', hex: '#33B679' },
  { colorId: '11', label: 'Wichtig', hex: '#D50000' },
  { colorId: '6', label: 'Projekt', hex: '#F4511E' },
  { colorId: '3', label: 'Freizeit', hex: '#8E24AA' },
  { colorId: '7', label: 'Reisen', hex: '#039BE5' }
];

export const CALENDAR_REMINDER_OPTIONS: Array<{ minutes: number | null; label: string }> = [
  { minutes: null, label: 'Keine Erinnerung' },
  { minutes: 10, label: '10 Min. vorher' },
  { minutes: 30, label: '30 Min. vorher' },
  { minutes: 60, label: '1 Std. vorher' },
  { minutes: 1440, label: '1 Tag vorher' }
];

export interface CalendarEvent {
  id: string;
  title: string;
  description: string;
  location: string;
  htmlLink?: string | null;
  startIso: string; // YYYY-MM-DD
  startTime: string; // HH:mm
  endIso: string;
  endTime: string; // HH:mm
  isAllDay: boolean;
  colorId: string | null;
  reminderMinutes: number | null;
}

export interface MailMessage {
  id: string;
  threadId: string;
  senderName: string;
  senderEmail: string;
  to: string;
  subject: string;
  snippet: string;
  body: string;
  dateMillis: number;
  formattedDate: string;
  isUnread: boolean;
}

export interface StoredGoogleAccount {
  email: string;
  displayName: string;
  connected: boolean;
}

export interface StoredAppSettings {
  themePreference: ThemePreference;
  desktopModeDefault: boolean;
  clearHistoryOnExit: boolean;
  selectedLottoYear: number;
  autoCheckLottoOnStart: boolean;
  lastAutoLottoCheckDateIso: string;
}

// --- LOTTO TYPES ---

export enum LottoGameType {
  LOTTO_6AUS49 = 'LOTTO_6AUS49',
  EUROJACKPOT = 'EUROJACKPOT'
}

export enum LottoWinCategory {
  LOTTO_6AUS49 = 'LOTTO_6AUS49',
  SPIEL_77 = 'SPIEL_77',
  SUPER_6 = 'SUPER_6',
  EUROJACKPOT = 'EUROJACKPOT'
}

export const LOTTO_WIN_CATEGORY_META: Record<
  LottoWinCategory,
  { displayName: string; isSachsenAnhalt: boolean }
> = {
  [LottoWinCategory.LOTTO_6AUS49]: { displayName: 'LOTTO 6aus49', isSachsenAnhalt: true },
  [LottoWinCategory.SPIEL_77]: { displayName: 'Spiel 77', isSachsenAnhalt: true },
  [LottoWinCategory.SUPER_6]: { displayName: 'SUPER 6', isSachsenAnhalt: true },
  [LottoWinCategory.EUROJACKPOT]: { displayName: 'Eurojackpot', isSachsenAnhalt: false }
};

export enum LottoDrawSchedule {
  MI_ONLY = 'MI_ONLY',
  SA_ONLY = 'SA_ONLY',
  MI_SA = 'MI_SA',
  DI_ONLY = 'DI_ONLY',
  FR_ONLY = 'FR_ONLY',
  DI_FR = 'DI_FR'
}

export const LOTTO_SCHEDULE_META: Record<
  LottoDrawSchedule,
  { label: string; gameType: LottoGameType }
> = {
  [LottoDrawSchedule.MI_ONLY]: { label: 'Mittwoch', gameType: LottoGameType.LOTTO_6AUS49 },
  [LottoDrawSchedule.SA_ONLY]: { label: 'Samstag', gameType: LottoGameType.LOTTO_6AUS49 },
  [LottoDrawSchedule.MI_SA]: { label: 'Mittwoch & Samstag', gameType: LottoGameType.LOTTO_6AUS49 },
  [LottoDrawSchedule.DI_ONLY]: { label: 'Dienstag', gameType: LottoGameType.EUROJACKPOT },
  [LottoDrawSchedule.FR_ONLY]: { label: 'Freitag', gameType: LottoGameType.EUROJACKPOT },
  [LottoDrawSchedule.DI_FR]: { label: 'Dienstag & Freitag', gameType: LottoGameType.EUROJACKPOT }
};

export interface LottoPrizeInfo {
  klasse: number;
  label: string;
  estimatedEuros: number;
}

export interface SavedLottoRow {
  numbers: number[];
  eurozahlen: number[];
}

export interface SavedLottoTicket {
  id: string;
  title: string;
  gameType: LottoGameType | string;
  rows: SavedLottoRow[];
  losnummer: string;
  superzahl: number | null;
  spiel77Enabled: boolean;
  super6Enabled: boolean;
  stakeEuros: number;
  drawSchedule: LottoDrawSchedule | string;
  weekLabel: string;
  durationWeeks: number;
  lastDrawNumbers: number[];
  lastDrawSuperzahl: number | null;
  lastDrawEurozahlen: number[];
  lastDrawSpiel77: string;
  lastDrawSuper6: string;
  lastDrawDate: string;
  lastBestKlasse: number | null;
  createdAtMillis: number;
  updatedAtMillis: number;
}

export interface LottoTicketRow {
  id: string;
  numbers: number[];
  eurozahlen: number[];
}

export interface LottoDrawResult {
  winningNumbers: number[];
  superzahl: number | null;
  winningEurozahlen: number[];
  spiel77Number: string;
  super6Number: string;
  drawDateIso: string;
  drawDateDisplay: string;
}

export interface LottoRowEvaluation {
  row: LottoTicketRow;
  rowIndex: number;
  matchedNumbers: number[];
  matchCount: number;
  ticketSuperzahl: number | null;
  superzahlMatched: boolean;
  matchedEurozahlen: number[];
  eurozahlMatchCount: number;
  gewinnklasse: number | null;
  prizeInfo: LottoPrizeInfo | null;
}

export interface AddonLotteryEvaluation {
  category: LottoWinCategory;
  ticketNumber: string;
  drawnNumber: string;
  matchedRightDigits: number;
  gewinnklasse: number | null;
  prizeInfo: LottoPrizeInfo | null;
}

export interface LottoEvaluationSummary {
  gameType: LottoGameType;
  evaluations: LottoRowEvaluation[];
  isDrawComplete: boolean;
  winningRowsCount: number;
  bestRowEvaluation: LottoRowEvaluation | null;
  ticketSuperzahl: number | null;
  superzahlMatched: boolean;
  spiel77Evaluation: AddonLotteryEvaluation | null;
  super6Evaluation: AddonLotteryEvaluation | null;
  mainWinEuros: number;
  totalEstimatedWinEuros: number;
  hasAnyWin: boolean;
}

export interface LottoWinEntry {
  id: string;
  ticketId: string;
  ticketTitle: string;
  year: number;
  drawDateIso: string;
  category: LottoWinCategory;
  amountEuros: number;
  gewinnklasse: number | null;
  isManual: boolean;
  note: string;
  updatedAtMillis: number;
}

export interface AnnualLottoBalance {
  year: number;
  totalEuros: number;
  sachsenAnhaltEuros: number;
  lotto6aus49Euros: number;
  spiel77Euros: number;
  super6Euros: number;
  eurojackpotEuros: number;
  winCount: number;
  entries: LottoWinEntry[];
}

export interface FetchedLottoDraw {
  gameType: LottoGameType;
  drawResult: LottoDrawResult;
  drawDate: string;
  drawDateIso: string;
  drawDay: string;
}

export interface LottoAutoWinMatch {
  ticket: SavedLottoTicket;
  drawResult: LottoDrawResult;
  drawDateLabel: string;
  summary: LottoEvaluationSummary;
}

export interface LottoParsedRow {
  numbers: number[];
  eurozahlen: number[];
}

export interface LottoScanResult {
  detectedGameType: LottoGameType | null;
  rows: LottoParsedRow[];
  losnummer: string;
  detectedSuperzahl: number | null;
  rawText: string;
}

export interface NotizEintrag {
  id: number;
  titel: string;
  inhalt: string;
  datum: string;
}

export interface NoteItem {
  id: string;
  title: string;
  content: string;
  date: string;
}

export interface SeitenWeltBackupPayload {
  version: number;
  exportedAtDate: string;
  exportedAtMillis: number;
  bookmarks: Bookmark[];
  lottoTickets: SavedLottoTicket[];
  annualWinEntries: LottoWinEntry[];
  notes?: NotizEintrag[];
  notebookNotes?: NoteItem[];
}
