import {
  Bookmark,
  LottoWinEntry,
  NoteItem,
  NotizEintrag,
  SavedLottoTicket,
  SeitenWeltBackupPayload
} from '../types/seitenwelt';
import { LottoDateUtils } from './lottoEvaluator';

export function defaultBackupFileName(dateIso: string = LottoDateUtils.todayIso()): string {
  return `SeitenWelt_Backup_${dateIso}.json`;
}

export function buildBackupPayload(params: {
  bookmarks: Bookmark[];
  lottoTickets: SavedLottoTicket[];
  annualWinEntries: LottoWinEntry[];
  notes?: NotizEintrag[];
  notebookNotes?: NoteItem[];
}): SeitenWeltBackupPayload {
  return {
    version: 1,
    exportedAtDate: LottoDateUtils.todayIso(),
    exportedAtMillis: Date.now(),
    bookmarks: params.bookmarks,
    lottoTickets: params.lottoTickets,
    annualWinEntries: params.annualWinEntries,
    notes: params.notes ?? [],
    notebookNotes: params.notebookNotes ?? []
  };
}

export function downloadBackupJson(payload: SeitenWeltBackupPayload): void {
  const json = JSON.stringify(payload, null, 2);
  const blob = new Blob([json], { type: 'application/json;charset=utf-8' });
  const url = URL.createObjectURL(blob);
  const anchor = document.createElement('a');
  anchor.href = url;
  anchor.download = defaultBackupFileName(payload.exportedAtDate);
  document.body.appendChild(anchor);
  anchor.click();
  document.body.removeChild(anchor);
  setTimeout(() => URL.revokeObjectURL(url), 1000);
}

export function parseBackupJson(rawJson: string): SeitenWeltBackupPayload | null {
  if (!rawJson.trim()) return null;
  try {
    const parsed = JSON.parse(rawJson) as Partial<SeitenWeltBackupPayload>;
    if (!parsed || typeof parsed !== 'object') return null;
    return {
      version: typeof parsed.version === 'number' ? parsed.version : 1,
      exportedAtDate:
        typeof parsed.exportedAtDate === 'string'
          ? parsed.exportedAtDate
          : LottoDateUtils.todayIso(),
      exportedAtMillis:
        typeof parsed.exportedAtMillis === 'number' ? parsed.exportedAtMillis : Date.now(),
      bookmarks: Array.isArray(parsed.bookmarks) ? parsed.bookmarks : [],
      lottoTickets: Array.isArray(parsed.lottoTickets) ? parsed.lottoTickets : [],
      annualWinEntries: Array.isArray(parsed.annualWinEntries)
        ? parsed.annualWinEntries
        : [],
      notes: Array.isArray(parsed.notes) ? parsed.notes : [],
      notebookNotes: Array.isArray(parsed.notebookNotes) ? parsed.notebookNotes : []
    };
  } catch {
    return null;
  }
}
