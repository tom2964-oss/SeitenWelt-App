import React, { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react';
import {
  AnnualLottoBalance,
  AppDestination,
  Bookmark,
  BookmarkCategory,
  BrowserTab,
  CalendarEvent,
  CalendarViewMode,
  FetchedLottoDraw,
  HistoryEntry,
  LauncherIconVariant,
  LottoAutoWinMatch,
  LottoDrawResult,
  LottoDrawSchedule,
  LottoGameType,
  LottoTicketRow,
  LottoWinCategory,
  LottoWinEntry,
  MailMessage,
  NoteItem,
  NotizEintrag,
  SavedLottoTicket,
  SeitenWeltBackupPayload,
  StoredAppSettings,
  StoredGoogleAccount,
  ThemePreference
} from '../types/seitenwelt';
import { extractHost, makeId, normalizeInputToUrl, sanitizeHttpUrl } from '../utils/url';
import {
  computeAnnualBalanceForYear,
  currentWeekDefaultLabel,
  evaluateTicket,
  extractSuperzahlFromLosnummer,
  LottoDateUtils,
  LOTTO_CONSTANTS,
  normalizeEurozahlen,
  normalizeRow,
  resolveGameType,
  resolveScheduleForGame,
  ticketToRows
} from '../utils/lottoEvaluator';
import { fetchLatestLottoDraw, formatDrawSummaryLabel } from '../utils/lottoDrawService';
import { buildBackupPayload, downloadBackupJson, parseBackupJson } from '../utils/backup';

const STORAGE_KEYS = {
  BOOKMARKS: 'seitenwelt_bookmarks_v1',
  TABS: 'seitenwelt_tabs_v1',
  ACTIVE_TAB: 'seitenwelt_active_tab_v1',
  HISTORY: 'seitenwelt_history_v1',
  SETTINGS: 'seitenwelt_settings_v1',
  TICKETS: 'seitenwelt_lotto_tickets_v1',
  WIN_ENTRIES: 'seitenwelt_lotto_win_entries_v1',
  GOOGLE_ACCOUNT: 'seitenwelt_google_account_v1',
  CALENDAR_CONNECTED: 'seitenwelt_calendar_connected_v1',
  CALENDAR_EVENTS: 'seitenwelt_calendar_events_v1',
  GMAIL_CONNECTED: 'seitenwelt_gmail_connected_v1',
  MAIL_MESSAGES: 'seitenwelt_mail_messages_v1',
  NOTIZEN_BLOG: 'notizen_blog_prefs',
  NOTEBOOK: 'seitenwelt_notebook',
  CUSTOM_BANNER: 'seitenwelt_custom_banner_v1',
  CUSTOM_LOGO: 'seitenwelt_custom_logo_v1',
  LAUNCHER_VARIANT: 'seitenwelt_launcher_variant_v1'
} as const;

function readJson<T>(key: string, fallback: T): T {
  try {
    const raw = localStorage.getItem(key);
    if (!raw) return fallback;
    return JSON.parse(raw) as T;
  } catch {
    return fallback;
  }
}

function writeJson(key: string, value: unknown): void {
  try {
    localStorage.setItem(key, JSON.stringify(value));
  } catch {
    // Ignore storage quota errors cleanly
  }
}

function createEmptyTab(): BrowserTab {
  return {
    id: makeId(),
    url: '',
    title: 'Neuer Tab',
    isLoading: false,
    isDesktopMode: false,
    history: [],
    historyIndex: -1
  };
}

function defaultSettings(): StoredAppSettings {
  return {
    themePreference: 'system',
    desktopModeDefault: false,
    clearHistoryOnExit: false,
    selectedLottoYear: LottoDateUtils.currentYear(),
    autoCheckLottoOnStart: true,
    lastAutoLottoCheckDateIso: ''
  };
}

function loadInitialNotizen(): NotizEintrag[] {
  try {
    const raw = localStorage.getItem(STORAGE_KEYS.NOTIZEN_BLOG);
    if (!raw) {
      return [
        {
          id: 1,
          titel: 'Erste Notiz',
          inhalt: 'Hier kannst du deine Gedanken und Blog-Texte schreiben.',
          datum: new Date().toLocaleDateString('de-DE')
        }
      ];
    }
    const parsed = JSON.parse(raw) as NotizEintrag[];
    return Array.isArray(parsed) ? parsed : [];
  } catch {
    return [];
  }
}

function resizeImageFileToDataUrl(file: File, maxDim = 1600): Promise<string> {
  return new Promise((resolve, reject) => {
    const reader = new FileReader();
    reader.onerror = () => reject(new Error('Datei konnte nicht gelesen werden.'));
    reader.onload = () => {
      const result = typeof reader.result === 'string' ? reader.result : '';
      if (!result) {
        reject(new Error('Leeres Bild.'));
        return;
      }
      const img = new Image();
      img.onerror = () => reject(new Error('Bild konnte nicht geladen werden.'));
      img.onload = () => {
        const w = img.naturalWidth || img.width;
        const h = img.naturalHeight || img.height;
        if (!w || !h) {
          resolve(result);
          return;
        }
        const maxSide = Math.max(w, h);
        const scale = maxSide > maxDim ? maxDim / maxSide : 1;
        const targetW = Math.max(1, Math.round(w * scale));
        const targetH = Math.max(1, Math.round(h * scale));
        const canvas = document.createElement('canvas');
        canvas.width = targetW;
        canvas.height = targetH;
        const ctx = canvas.getContext('2d');
        if (!ctx) {
          resolve(result);
          return;
        }
        ctx.drawImage(img, 0, 0, targetW, targetH);
        resolve(canvas.toDataURL('image/jpeg', 0.86));
      };
      img.src = result;
    };
    reader.readAsDataURL(file);
  });
}

export function getTodayEventsFromList(events: CalendarEvent[]): CalendarEvent[] {
  const todayIso = LottoDateUtils.todayIso();
  return events
    .filter((ev) => ev.startIso <= todayIso && ev.endIso >= todayIso)
    .sort((a, b) => {
      if (a.isAllDay !== b.isAllDay) return a.isAllDay ? -1 : 1;
      return a.startTime.localeCompare(b.startTime);
    });
}

interface SeitenWeltContextValue {
  currentDestination: AppDestination;
  navigateTo: (dest: AppDestination) => void;
  showNotizenOverlay: boolean;
  setShowNotizenOverlay: (show: boolean) => void;

  // Theme & Settings
  appSettings: StoredAppSettings;
  isDarkTheme: boolean;
  setThemePreference: (pref: ThemePreference) => void;
  setAutoCheckLottoOnStart: (enabled: boolean) => void;
  setDesktopModeDefault: (enabled: boolean) => void;
  setSelectedLottoYear: (year: number) => void;

  // Bookmarks
  bookmarks: Bookmark[];
  addBookmark: (input: {
    title: string;
    url: string;
    category: BookmarkCategory;
    note: string;
    favorite: boolean;
  }) => { ok: boolean; error?: string };
  updateBookmark: (
    id: string,
    input: {
      title: string;
      url: string;
      category: BookmarkCategory;
      note: string;
      favorite: boolean;
    }
  ) => { ok: boolean; error?: string };
  toggleBookmarkFavorite: (id: string) => void;
  deleteBookmark: (id: string) => void;

  // Browser & Tabs & History
  tabs: BrowserTab[];
  activeTabId: string;
  activeTab: BrowserTab;
  sessionHistory: HistoryEntry[];
  openUrlInBrowser: (rawInput: string, titleHint?: string | null) => void;
  openNewTab: () => void;
  selectTab: (tabId: string) => void;
  closeTab: (tabId: string) => void;
  goBackInTab: () => void;
  goForwardInTab: () => void;
  reloadTab: () => void;
  toggleTabDesktopMode: () => void;
  clearSessionHistory: () => void;

  // Google Account, Calendar & Mail
  googleAccount: StoredGoogleAccount;
  isCalendarConnected: boolean;
  isGmailConnected: boolean;
  calendarViewMode: CalendarViewMode;
  setCalendarViewMode: (mode: CalendarViewMode) => void;
  selectedDateIso: string;
  setSelectedDateIso: (iso: string) => void;
  calendarEvents: CalendarEvent[];
  todayEvents: CalendarEvent[];
  connectGoogleAccount: (email: string, displayName: string) => void;
  disconnectGoogleAccount: () => void;
  connectCalendar: () => void;
  disconnectCalendar: () => void;
  createCalendarEvent: (ev: Omit<CalendarEvent, 'id'>) => void;
  updateCalendarEvent: (ev: CalendarEvent) => void;
  deleteCalendarEvent: (id: string) => void;

  mailMessages: MailMessage[];
  mailSearchQuery: string;
  setMailSearchQuery: (q: string) => void;
  connectGmail: () => void;
  disconnectGmail: () => void;
  markMailRead: (id: string, read: boolean) => void;
  sendMailMessage: (input: { to: string; subject: string; body: string; threadId?: string }) => void;
  deleteMailMessage: (id: string) => void;

  // Lotto State & Actions
  savedTickets: SavedLottoTicket[];
  annualWinEntries: LottoWinEntry[];
  selectedAnnualBalance: AnnualLottoBalance;
  autoWinMatches: LottoAutoWinMatch[];
  isAutoCheckingLotto: boolean;
  runAutoCheckLottoWins: (force?: boolean) => Promise<void>;
  saveTicket: (input: {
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
  deleteTicket: (ticketId: string) => void;
  saveDrawEvaluationForTicket: (
    ticketId: string,
    draw: LottoDrawResult,
    bestKlasse: number | null
  ) => void;
  saveManualWinEntry: (input: {
    ticketId: string;
    ticketTitle: string;
    category: LottoWinCategory;
    drawDateIso: string;
    amountEuros: number;
    gewinnklasse: number | null;
    note: string;
    replaceAutoForDraw: boolean;
  }) => void;
  deleteWinEntry: (entryId: string) => void;
  fetchLatestDraw: (gameType: LottoGameType) => Promise<FetchedLottoDraw>;

  // Notes, Custom Banner & Custom App Logo
  notizen: NotizEintrag[];
  setNotizen: React.Dispatch<React.SetStateAction<NotizEintrag[]>>;
  notebookNotes: NoteItem[];
  setNotebookNotes: React.Dispatch<React.SetStateAction<NoteItem[]>>;
  customBannerDataUrl: string | null;
  saveCustomBannerFile: (file: File) => Promise<void>;
  resetCustomBanner: () => void;
  customLogoDataUrl: string | null;
  saveCustomLogoFile: (file: File) => Promise<void>;
  resetCustomLogo: () => void;
  launcherIconVariant: LauncherIconVariant;
  setLauncherIconVariant: (variant: LauncherIconVariant) => void;

  // Backup
  exportBackup: () => {
    bookmarkCount: number;
    noteCount: number;
    ticketCount: number;
    winEntryCount: number;
  };
  importBackupJson: (
    rawJson: string
  ) => {
    ok: boolean;
    bookmarks?: number;
    notes?: number;
    tickets?: number;
    winEntries?: number;
    error?: string;
  };

  // Toast
  toastMessage: string | null;
  showToast: (msg: string) => void;
  dismissToast: () => void;
}

const SeitenWeltContext = createContext<SeitenWeltContextValue | null>(null);

export function SeitenWeltProvider({ children }: { children: React.ReactNode }) {
  const [currentDestination, setCurrentDestination] = useState<AppDestination>(
    AppDestination.DISCOVER
  );
  const [showNotizenOverlay, setShowNotizenOverlay] = useState(false);

  const [appSettings, setAppSettings] = useState<StoredAppSettings>(() => ({
    ...defaultSettings(),
    ...readJson<Partial<StoredAppSettings>>(STORAGE_KEYS.SETTINGS, {})
  }));

  const [systemDark, setSystemDark] = useState<boolean>(() => {
    if (typeof window === 'undefined' || !window.matchMedia) return false;
    return window.matchMedia('(prefers-color-scheme: dark)').matches;
  });

  useEffect(() => {
    if (typeof window === 'undefined' || !window.matchMedia) return;
    const mq = window.matchMedia('(prefers-color-scheme: dark)');
    const handler = (e: MediaQueryListEvent) => setSystemDark(e.matches);
    mq.addEventListener('change', handler);
    return () => mq.removeEventListener('change', handler);
  }, []);

  const isDarkTheme = useMemo(() => {
    if (appSettings.themePreference === 'dark') return true;
    if (appSettings.themePreference === 'light') return false;
    return systemDark;
  }, [appSettings.themePreference, systemDark]);

  useEffect(() => {
    document.documentElement.classList.toggle('dark', isDarkTheme);
  }, [isDarkTheme]);

  useEffect(() => {
    writeJson(STORAGE_KEYS.SETTINGS, appSettings);
  }, [appSettings]);

  const [bookmarks, setBookmarks] = useState<Bookmark[]>(() =>
    readJson<Bookmark[]>(STORAGE_KEYS.BOOKMARKS, [])
  );
  useEffect(() => {
    writeJson(STORAGE_KEYS.BOOKMARKS, bookmarks);
  }, [bookmarks]);

  const [notizen, setNotizen] = useState<NotizEintrag[]>(() => loadInitialNotizen());
  useEffect(() => {
    writeJson(STORAGE_KEYS.NOTIZEN_BLOG, notizen);
  }, [notizen]);

  const [notebookNotes, setNotebookNotes] = useState<NoteItem[]>(() => {
    const saved = readJson<NoteItem[]>(STORAGE_KEYS.NOTEBOOK, []);
    return Array.isArray(saved) ? saved : [];
  });
  useEffect(() => {
    writeJson(STORAGE_KEYS.NOTEBOOK, notebookNotes);
  }, [notebookNotes]);

  const [customBannerDataUrl, setCustomBannerDataUrl] = useState<string | null>(() => {
    try {
      const val = localStorage.getItem(STORAGE_KEYS.CUSTOM_BANNER);
      return val && val.startsWith('data:image/') ? val : null;
    } catch {
      return null;
    }
  });

  const [customLogoDataUrl, setCustomLogoDataUrl] = useState<string | null>(() => {
    try {
      const val = localStorage.getItem(STORAGE_KEYS.CUSTOM_LOGO);
      return val && val.startsWith('data:image/') ? val : null;
    } catch {
      return null;
    }
  });

  const [launcherIconVariant, setLauncherIconVariantState] = useState<LauncherIconVariant>(() => {
    try {
      const val = localStorage.getItem(STORAGE_KEYS.LAUNCHER_VARIANT);
      if (val === 'emerald' || val === 'gold' || val === 'crimson' || val === 'default') {
        return val;
      }
      return 'default';
    } catch {
      return 'default';
    }
  });

  const [tabs, setTabs] = useState<BrowserTab[]>(() => {
    const saved = readJson<BrowserTab[]>(STORAGE_KEYS.TABS, []);
    return saved.length > 0 ? saved : [createEmptyTab()];
  });
  const [activeTabId, setActiveTabId] = useState<string>(() => {
    const savedId = readJson<string>(STORAGE_KEYS.ACTIVE_TAB, '');
    return savedId;
  });

  useEffect(() => {
    if (!tabs.some((t) => t.id === activeTabId)) {
      setActiveTabId(tabs[0]?.id || '');
    }
    writeJson(STORAGE_KEYS.TABS, tabs);
  }, [tabs, activeTabId]);

  useEffect(() => {
    if (activeTabId) writeJson(STORAGE_KEYS.ACTIVE_TAB, activeTabId);
  }, [activeTabId]);

  const activeTab = useMemo(
    () => tabs.find((t) => t.id === activeTabId) || tabs[0] || createEmptyTab(),
    [tabs, activeTabId]
  );

  const [sessionHistory, setSessionHistory] = useState<HistoryEntry[]>(() =>
    readJson<HistoryEntry[]>(STORAGE_KEYS.HISTORY, [])
  );
  useEffect(() => {
    writeJson(STORAGE_KEYS.HISTORY, sessionHistory);
  }, [sessionHistory]);

  // Toast
  const [toastMessage, setToastMessage] = useState<string | null>(null);
  const showToast = useCallback((msg: string) => {
    setToastMessage(msg);
  }, []);
  const dismissToast = useCallback(() => setToastMessage(null), []);

  useEffect(() => {
    if (!toastMessage) return;
    const t = setTimeout(() => setToastMessage(null), 3500);
    return () => clearTimeout(t);
  }, [toastMessage]);

  const navigateTo = useCallback((dest: AppDestination) => {
    setShowNotizenOverlay(false);
    setCurrentDestination(dest);
  }, []);

  // Theme & Settings mutators
  const setThemePreference = useCallback((pref: ThemePreference) => {
    setAppSettings((prev) => ({ ...prev, themePreference: pref }));
  }, []);

  const setAutoCheckLottoOnStart = useCallback((enabled: boolean) => {
    setAppSettings((prev) => ({ ...prev, autoCheckLottoOnStart: enabled }));
  }, []);

  const setDesktopModeDefault = useCallback((enabled: boolean) => {
    setAppSettings((prev) => ({ ...prev, desktopModeDefault: enabled }));
  }, []);

  const setSelectedLottoYear = useCallback((year: number) => {
    const safeYear = Math.min(2100, Math.max(2020, year));
    setAppSettings((prev) => ({ ...prev, selectedLottoYear: safeYear }));
  }, []);

  // Bookmarks CRUD
  const addBookmark = useCallback(
    (input: {
      title: string;
      url: string;
      category: BookmarkCategory;
      note: string;
      favorite: boolean;
    }) => {
      const cleanTitle = input.title.trim().slice(0, 120);
      const cleanUrl = sanitizeHttpUrl(input.url);
      if (!cleanTitle) return { ok: false, error: 'Bitte gib einen Titel ein (max. 120 Zeichen).' };
      if (!cleanUrl || !/^https?:\/\//i.test(cleanUrl)) {
        return { ok: false, error: 'Bitte gib eine gültige Webadresse ein.' };
      }
      const now = Date.now();
      const newBm: Bookmark = {
        id: makeId(),
        title: cleanTitle,
        url: cleanUrl,
        category: input.category,
        note: input.note.trim().slice(0, 300),
        favorite: input.favorite,
        createdAtMillis: now,
        updatedAtMillis: now
      };
      setBookmarks((prev) => [newBm, ...prev]);
      showToast('Lesezeichen lokal gespeichert');
      return { ok: true };
    },
    [showToast]
  );

  const updateBookmark = useCallback(
    (
      id: string,
      input: {
        title: string;
        url: string;
        category: BookmarkCategory;
        note: string;
        favorite: boolean;
      }
    ) => {
      const cleanTitle = input.title.trim().slice(0, 120);
      const cleanUrl = sanitizeHttpUrl(input.url);
      if (!cleanTitle) return { ok: false, error: 'Bitte gib einen Titel ein (max. 120 Zeichen).' };
      if (!cleanUrl || !/^https?:\/\//i.test(cleanUrl)) {
        return { ok: false, error: 'Bitte gib eine gültige Webadresse ein.' };
      }
      setBookmarks((prev) =>
        prev.map((bm) =>
          bm.id === id
            ? {
                ...bm,
                title: cleanTitle,
                url: cleanUrl,
                category: input.category,
                note: input.note.trim().slice(0, 300),
                favorite: input.favorite,
                updatedAtMillis: Date.now()
              }
            : bm
        )
      );
      showToast('Lesezeichen aktualisiert');
      return { ok: true };
    },
    [showToast]
  );

  const toggleBookmarkFavorite = useCallback((id: string) => {
    setBookmarks((prev) =>
      prev.map((bm) =>
        bm.id === id ? { ...bm, favorite: !bm.favorite, updatedAtMillis: Date.now() } : bm
      )
    );
  }, []);

  const deleteBookmark = useCallback(
    (id: string) => {
      setBookmarks((prev) => prev.filter((bm) => bm.id !== id));
      showToast('Lesezeichen entfernt');
    },
    [showToast]
  );

  // Browser & Tabs
  const recordHistory = useCallback((url: string, title: string) => {
    const cleanUrl = url.trim();
    if (!cleanUrl) return;
    const domain = extractHost(cleanUrl);
    const entry: HistoryEntry = {
      url: cleanUrl,
      title: title.trim() || domain,
      domain,
      visitedAtMillis: Date.now()
    };
    setSessionHistory((prev) => {
      const filtered = prev.filter((h) => h.url.toLowerCase() !== cleanUrl.toLowerCase());
      return [entry, ...filtered].slice(0, 15);
    });
  }, []);

  const openUrlInBrowser = useCallback(
    (rawInput: string, titleHint?: string | null) => {
      const normalized = normalizeInputToUrl(rawInput);
      if (!normalized) return;
      const host = extractHost(normalized);
      const displayTitle = titleHint?.trim() || host;

      setTabs((prev) =>
        prev.map((tab) => {
          if (tab.id !== activeTabId) return tab;
          const nextHistory = tab.history.slice(0, tab.historyIndex + 1);
          if (nextHistory[nextHistory.length - 1] !== normalized) {
            nextHistory.push(normalized);
          }
          return {
            ...tab,
            url: normalized,
            title: displayTitle,
            isLoading: true,
            history: nextHistory,
            historyIndex: nextHistory.length - 1
          };
        })
      );
      recordHistory(normalized, displayTitle);
      setShowNotizenOverlay(false);
      setCurrentDestination(AppDestination.BROWSER);

      setTimeout(() => {
        setTabs((prev) =>
          prev.map((t) => (t.id === activeTabId ? { ...t, isLoading: false } : t))
        );
      }, 650);
    },
    [activeTabId, recordHistory]
  );

  const openNewTab = useCallback(() => {
    const tab = createEmptyTab();
    tab.isDesktopMode = appSettings.desktopModeDefault;
    setTabs((prev) => [...prev, tab]);
    setActiveTabId(tab.id);
    setCurrentDestination(AppDestination.BROWSER);
  }, [appSettings.desktopModeDefault]);

  const selectTab = useCallback((tabId: string) => {
    setActiveTabId(tabId);
    setCurrentDestination(AppDestination.BROWSER);
  }, []);

  const closeTab = useCallback(
    (tabId: string) => {
      setTabs((prev) => {
        const remaining = prev.filter((t) => t.id !== tabId);
        if (remaining.length === 0) {
          const fresh = createEmptyTab();
          setActiveTabId(fresh.id);
          return [fresh];
        }
        if (tabId === activeTabId) {
          setActiveTabId(remaining[remaining.length - 1].id);
        }
        return remaining;
      });
    },
    [activeTabId]
  );

  const goBackInTab = useCallback(() => {
    setTabs((prev) =>
      prev.map((tab) => {
        if (tab.id !== activeTabId || tab.historyIndex <= 0) return tab;
        const nextIdx = tab.historyIndex - 1;
        const nextUrl = tab.history[nextIdx];
        return {
          ...tab,
          url: nextUrl,
          title: extractHost(nextUrl),
          historyIndex: nextIdx
        };
      })
    );
  }, [activeTabId]);

  const goForwardInTab = useCallback(() => {
    setTabs((prev) =>
      prev.map((tab) => {
        if (tab.id !== activeTabId || tab.historyIndex >= tab.history.length - 1) return tab;
        const nextIdx = tab.historyIndex + 1;
        const nextUrl = tab.history[nextIdx];
        return {
          ...tab,
          url: nextUrl,
          title: extractHost(nextUrl),
          historyIndex: nextIdx
        };
      })
    );
  }, [activeTabId]);

  const reloadTab = useCallback(() => {
    setTabs((prev) =>
      prev.map((tab) => (tab.id === activeTabId ? { ...tab, isLoading: true } : tab))
    );
    setTimeout(() => {
      setTabs((prev) =>
        prev.map((t) => (t.id === activeTabId ? { ...t, isLoading: false } : t))
      );
    }, 450);
  }, [activeTabId]);

  const toggleTabDesktopMode = useCallback(() => {
    setTabs((prev) =>
      prev.map((tab) =>
        tab.id === activeTabId ? { ...tab, isDesktopMode: !tab.isDesktopMode } : tab
      )
    );
  }, [activeTabId]);

  const clearSessionHistory = useCallback(() => {
    setSessionHistory([]);
    showToast('Sitzungsverlauf gelöscht');
  }, [showToast]);

  // Google Account, Calendar & Mail (local interactive workspace)
  const [googleAccount, setGoogleAccount] = useState<StoredGoogleAccount>(() =>
    readJson<StoredGoogleAccount>(STORAGE_KEYS.GOOGLE_ACCOUNT, {
      email: '',
      displayName: '',
      connected: false
    })
  );
  useEffect(() => {
    writeJson(STORAGE_KEYS.GOOGLE_ACCOUNT, googleAccount);
  }, [googleAccount]);

  const [isCalendarConnected, setIsCalendarConnected] = useState<boolean>(() =>
    readJson<boolean>(STORAGE_KEYS.CALENDAR_CONNECTED, false)
  );
  useEffect(() => {
    writeJson(STORAGE_KEYS.CALENDAR_CONNECTED, isCalendarConnected);
  }, [isCalendarConnected]);

  const [isGmailConnected, setIsGmailConnected] = useState<boolean>(() =>
    readJson<boolean>(STORAGE_KEYS.GMAIL_CONNECTED, false)
  );
  useEffect(() => {
    writeJson(STORAGE_KEYS.GMAIL_CONNECTED, isGmailConnected);
  }, [isGmailConnected]);

  const [calendarViewMode, setCalendarViewMode] = useState<CalendarViewMode>(
    CalendarViewMode.MONTH
  );
  const [selectedDateIso, setSelectedDateIso] = useState<string>(() => LottoDateUtils.todayIso());

  const [calendarEvents, setCalendarEvents] = useState<CalendarEvent[]>(() =>
    readJson<CalendarEvent[]>(STORAGE_KEYS.CALENDAR_EVENTS, [])
  );
  useEffect(() => {
    writeJson(STORAGE_KEYS.CALENDAR_EVENTS, calendarEvents);
  }, [calendarEvents]);

  const todayEvents = useMemo(() => getTodayEventsFromList(calendarEvents), [calendarEvents]);

  const connectGoogleAccount = useCallback(
    (email: string, displayName: string) => {
      const cleanEmail = email.trim();
      const cleanName = displayName.trim() || cleanEmail.split('@')[0] || 'Thomas Ob.';
      setGoogleAccount({
        email: cleanEmail,
        displayName: cleanName,
        connected: true
      });
      setIsCalendarConnected(true);
      setIsGmailConnected(true);
      showToast('Konto lokal verbunden – Kalender & Postfach sind bereit');
    },
    [showToast]
  );

  const disconnectGoogleAccount = useCallback(() => {
    setGoogleAccount({ email: '', displayName: '', connected: false });
    setIsCalendarConnected(false);
    setIsGmailConnected(false);
    showToast('Vom Konto abgemdet'.replace('abgemdet', 'abgemeldet'));
  }, [showToast]);

  const connectCalendar = useCallback(() => {
    setIsCalendarConnected(true);
    showToast('Kalender aktiviert');
  }, [showToast]);

  const disconnectCalendar = useCallback(() => {
    setIsCalendarConnected(false);
  }, []);

  const createCalendarEvent = useCallback(
    (ev: Omit<CalendarEvent, 'id'>) => {
      const next: CalendarEvent = { ...ev, id: makeId() };
      setCalendarEvents((prev) => [...prev, next]);
      showToast('Termin gespeichert');
    },
    [showToast]
  );

  const updateCalendarEvent = useCallback(
    (ev: CalendarEvent) => {
      setCalendarEvents((prev) => prev.map((item) => (item.id === ev.id ? ev : item)));
      showToast('Termin aktualisiert');
    },
    [showToast]
  );

  const deleteCalendarEvent = useCallback(
    (id: string) => {
      setCalendarEvents((prev) => prev.filter((item) => item.id !== id));
      showToast('Termin gelöscht');
    },
    [showToast]
  );

  // Mail state
  const [mailMessages, setMailMessages] = useState<MailMessage[]>(() =>
    readJson<MailMessage[]>(STORAGE_KEYS.MAIL_MESSAGES, [])
  );
  useEffect(() => {
    writeJson(STORAGE_KEYS.MAIL_MESSAGES, mailMessages);
  }, [mailMessages]);

  const [mailSearchQuery, setMailSearchQuery] = useState('');

  const connectGmail = useCallback(() => {
    setIsGmailConnected(true);
    showToast('Postfach aktiviert');
  }, [showToast]);

  const disconnectGmail = useCallback(() => {
    setIsGmailConnected(false);
  }, []);

  const markMailRead = useCallback((id: string, read: boolean) => {
    setMailMessages((prev) =>
      prev.map((m) => (m.id === id ? { ...m, isUnread: !read } : m))
    );
  }, []);

  const sendMailMessage = useCallback(
    (input: { to: string; subject: string; body: string; threadId?: string }) => {
      const now = Date.now();
      const formattedDate = new Date(now).toLocaleDateString('de-DE', {
        day: '2-digit',
        month: '2-digit',
        hour: '2-digit',
        minute: '2-digit'
      });
      const msg: MailMessage = {
        id: makeId(),
        threadId: input.threadId || makeId(),
        senderName: googleAccount.displayName || 'Ich (Entwurf/Gesendet)',
        senderEmail: googleAccount.email || 'lokal@seitenwelt.app',
        to: input.to.trim(),
        subject: input.subject.trim(),
        snippet: input.body.trim().slice(0, 120),
        body: input.body.trim(),
        dateMillis: now,
        formattedDate,
        isUnread: false
      };
      setMailMessages((prev) => [msg, ...prev]);
      showToast('Nachricht im lokalen Postfach gespeichert');
    },
    [googleAccount.displayName, googleAccount.email, showToast]
  );

  const deleteMailMessage = useCallback(
    (id: string) => {
      setMailMessages((prev) => prev.filter((m) => m.id !== id));
      showToast('E-Mail entfernt');
    },
    [showToast]
  );

  // Lotto State & Logic
  const [savedTickets, setSavedTickets] = useState<SavedLottoTicket[]>(() =>
    readJson<SavedLottoTicket[]>(STORAGE_KEYS.TICKETS, [])
  );
  useEffect(() => {
    writeJson(STORAGE_KEYS.TICKETS, savedTickets);
  }, [savedTickets]);

  const [annualWinEntries, setAnnualWinEntries] = useState<LottoWinEntry[]>(() =>
    readJson<LottoWinEntry[]>(STORAGE_KEYS.WIN_ENTRIES, [])
  );
  useEffect(() => {
    writeJson(STORAGE_KEYS.WIN_ENTRIES, annualWinEntries);
  }, [annualWinEntries]);

  const selectedAnnualBalance = useMemo(
    () => computeAnnualBalanceForYear(appSettings.selectedLottoYear, annualWinEntries),
    [appSettings.selectedLottoYear, annualWinEntries]
  );

  const [autoWinMatches, setAutoWinMatches] = useState<LottoAutoWinMatch[]>([]);
  const [isAutoCheckingLotto, setIsAutoCheckingLotto] = useState(false);

  const recordEvaluationWinsForTicket = useCallback(
    (ticket: SavedLottoTicket, draw: LottoDrawResult) => {
      const gameType = resolveGameType(ticket.gameType);
      const drawDateIso =
        LottoDateUtils.parseGermanOrIsoToIso(draw.drawDateIso || draw.drawDateDisplay) ||
        LottoDateUtils.todayIso();
      const drawYear = LottoDateUtils.extractYear(drawDateIso);

      const summary = evaluateTicket({
        rows: ticketToRows(ticket),
        losnummer: ticket.losnummer,
        draw,
        gameType,
        explicitTicketSuperzahl:
          ticket.superzahl !== null && ticket.superzahl >= 0 && ticket.superzahl <= 9
            ? ticket.superzahl
            : extractSuperzahlFromLosnummer(ticket.losnummer),
        spiel77Enabled: ticket.spiel77Enabled,
        super6Enabled: ticket.super6Enabled
      });

      setAnnualWinEntries((prev) => {
        const hasManualOverride = prev.some(
          (e) => e.ticketId === ticket.id && e.drawDateIso === drawDateIso && e.isManual
        );
        if (hasManualOverride) return prev;

        const filtered = prev.filter(
          (e) => !(e.ticketId === ticket.id && e.drawDateIso === drawDateIso && !e.isManual)
        );
        const now = Date.now();
        const toInsert: LottoWinEntry[] = [];

        if (summary.mainWinEuros > 0) {
          const mainCat =
            gameType === LottoGameType.EUROJACKPOT
              ? LottoWinCategory.EUROJACKPOT
              : LottoWinCategory.LOTTO_6AUS49;
          toInsert.push({
            id: `auto_${ticket.id}_${mainCat}_${drawDateIso}`,
            ticketId: ticket.id,
            ticketTitle: ticket.title,
            year: drawYear,
            drawDateIso,
            category: mainCat,
            amountEuros: summary.mainWinEuros,
            gewinnklasse: summary.bestRowEvaluation?.gewinnklasse ?? null,
            isManual: false,
            note: `Automatischer Abgleich (${LottoDateUtils.isoToGermanDisplay(drawDateIso)})`,
            updatedAtMillis: now
          });
        }

        const s77Eval = summary.spiel77Evaluation;
        const s77Win = s77Eval?.prizeInfo?.estimatedEuros ?? 0;
        if (s77Win > 0 && s77Eval) {
          toInsert.push({
            id: `auto_${ticket.id}_${LottoWinCategory.SPIEL_77}_${drawDateIso}`,
            ticketId: ticket.id,
            ticketTitle: ticket.title,
            year: drawYear,
            drawDateIso,
            category: LottoWinCategory.SPIEL_77,
            amountEuros: s77Win,
            gewinnklasse: s77Eval.gewinnklasse,
            isManual: false,
            note: `Spiel 77 (${s77Eval.matchedRightDigits} Endziffern)`,
            updatedAtMillis: now
          });
        }

        const s6Eval = summary.super6Evaluation;
        const s6Win = s6Eval?.prizeInfo?.estimatedEuros ?? 0;
        if (s6Win > 0 && s6Eval) {
          toInsert.push({
            id: `auto_${ticket.id}_${LottoWinCategory.SUPER_6}_${drawDateIso}`,
            ticketId: ticket.id,
            ticketTitle: ticket.title,
            year: drawYear,
            drawDateIso,
            category: LottoWinCategory.SUPER_6,
            amountEuros: s6Win,
            gewinnklasse: s6Eval.gewinnklasse,
            isManual: false,
            note: `SUPER 6 (${s6Eval.matchedRightDigits} Endziffern)`,
            updatedAtMillis: now
          });
        }

        return [...toInsert, ...filtered];
      });
    },
    []
  );

  const saveTicket = useCallback(
    (input: {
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
    }) => {
      const cleanedRows = input.rows.slice(0, LOTTO_CONSTANTS.MAX_ROWS).flatMap((r) => {
        const main = normalizeRow(r.numbers, input.gameType);
        const euro =
          input.gameType === LottoGameType.EUROJACKPOT ? normalizeEurozahlen(r.eurozahlen) : [];
        const mainNeed = input.gameType === LottoGameType.EUROJACKPOT ? 5 : 6;
        const euroNeed = input.gameType === LottoGameType.EUROJACKPOT ? 2 : 0;
        if (main.length === mainNeed && euro.length === euroNeed) {
          return [{ numbers: main, eurozahlen: euro }];
        }
        return [];
      });

      if (cleanedRows.length === 0) {
        return { ok: false, error: 'Mindestens eine vollständige Tipp-Reihe ist erforderlich.' };
      }

      const cleanTitle =
        input.title.trim().slice(0, 80) ||
        (input.gameType === LottoGameType.EUROJACKPOT
          ? 'Eurojackpot-Schein'
          : 'LOTTO 6aus49-Schein');
      const cleanLos =
        input.gameType === LottoGameType.LOTTO_6AUS49
          ? input.losnummer.replace(/\D/g, '').slice(0, 7)
          : '';
      const cleanSz =
        input.gameType === LottoGameType.LOTTO_6AUS49
          ? input.superzahl !== null && input.superzahl >= 0 && input.superzahl <= 9
            ? input.superzahl
            : extractSuperzahlFromLosnummer(cleanLos)
          : null;

      const now = Date.now();
      const isEdit = Boolean(input.id);

      setSavedTickets((prev) => {
        const existing = isEdit ? prev.find((t) => t.id === input.id) : undefined;
        const nextTicket: SavedLottoTicket = {
          id: existing?.id || makeId(),
          title: cleanTitle,
          gameType: input.gameType,
          rows: cleanedRows,
          losnummer: cleanLos,
          superzahl: cleanSz,
          spiel77Enabled: input.gameType === LottoGameType.LOTTO_6AUS49 && input.spiel77Enabled,
          super6Enabled: input.gameType === LottoGameType.LOTTO_6AUS49 && input.super6Enabled,
          stakeEuros: Math.min(5000, Math.max(0, input.stakeEuros || 0)),
          drawSchedule: resolveScheduleForGame(input.drawSchedule, input.gameType),
          weekLabel: input.weekLabel.trim().slice(0, 60) || currentWeekDefaultLabel(),
          durationWeeks: Math.min(52, Math.max(1, input.durationWeeks || 1)),
          lastDrawNumbers: existing?.lastDrawNumbers ?? [],
          lastDrawSuperzahl: existing?.lastDrawSuperzahl ?? null,
          lastDrawEurozahlen: existing?.lastDrawEurozahlen ?? [],
          lastDrawSpiel77: existing?.lastDrawSpiel77 ?? '',
          lastDrawSuper6: existing?.lastDrawSuper6 ?? '',
          lastDrawDate: existing?.lastDrawDate ?? '',
          lastBestKlasse: existing?.lastBestKlasse ?? null,
          createdAtMillis: existing?.createdAtMillis ?? now,
          updatedAtMillis: now
        };
        if (existing) {
          return prev.map((t) => (t.id === existing.id ? nextTicket : t));
        }
        return [nextTicket, ...prev];
      });

      showToast(isEdit ? 'Lottoschein aktualisiert' : 'Lottoschein dauerhaft gespeichert');
      return { ok: true };
    },
    [showToast]
  );

  const deleteTicket = useCallback(
    (ticketId: string) => {
      setSavedTickets((prev) => prev.filter((t) => t.id !== ticketId));
      setAutoWinMatches((prev) => prev.filter((m) => m.ticket.id !== ticketId));
      showToast('Lottoschein gelöscht');
    },
    [showToast]
  );

  const saveDrawEvaluationForTicket = useCallback(
    (ticketId: string, draw: LottoDrawResult, bestKlasse: number | null) => {
      let updatedTicket: SavedLottoTicket | null = null;
      const cleanDrawDateIso =
        LottoDateUtils.parseGermanOrIsoToIso(draw.drawDateIso || draw.drawDateDisplay) ||
        LottoDateUtils.todayIso();

      setSavedTickets((prev) =>
        prev.map((ticket) => {
          if (ticket.id !== ticketId) return ticket;
          const gameType = resolveGameType(ticket.gameType);
          updatedTicket = {
            ...ticket,
            lastDrawNumbers: normalizeRow(draw.winningNumbers, gameType),
            lastDrawSuperzahl:
              gameType === LottoGameType.LOTTO_6AUS49 ? draw.superzahl : null,
            lastDrawEurozahlen:
              gameType === LottoGameType.EUROJACKPOT
                ? normalizeEurozahlen(draw.winningEurozahlen)
                : [],
            lastDrawSpiel77:
              gameType === LottoGameType.LOTTO_6AUS49
                ? draw.spiel77Number.replace(/\D/g, '').slice(-7)
                : '',
            lastDrawSuper6:
              gameType === LottoGameType.LOTTO_6AUS49
                ? draw.super6Number.replace(/\D/g, '').slice(-6)
                : '',
            lastDrawDate: cleanDrawDateIso,
            lastBestKlasse: bestKlasse,
            updatedAtMillis: Date.now()
          };
          return updatedTicket;
        })
      );

      if (updatedTicket) {
        recordEvaluationWinsForTicket(updatedTicket, {
          ...draw,
          drawDateIso: cleanDrawDateIso
        });
      }
      showToast('Ziehungs-Auswertung gespeichert');
    },
    [recordEvaluationWinsForTicket, showToast]
  );

  const saveManualWinEntry = useCallback(
    (input: {
      ticketId: string;
      ticketTitle: string;
      category: LottoWinCategory;
      drawDateIso: string;
      amountEuros: number;
      gewinnklasse: number | null;
      note: string;
      replaceAutoForDraw: boolean;
    }) => {
      const cleanDateIso =
        LottoDateUtils.parseGermanOrIsoToIso(input.drawDateIso) || LottoDateUtils.todayIso();
      const year = LottoDateUtils.extractYear(cleanDateIso);
      const entryId = `manual_${input.ticketId}_${input.category}_${cleanDateIso}`;

      setAnnualWinEntries((prev) => {
        const base = input.replaceAutoForDraw
          ? prev.filter(
              (e) =>
                !(
                  e.ticketId === input.ticketId &&
                  e.drawDateIso === cleanDateIso &&
                  !e.isManual
                )
            )
          : prev;
        const filtered = base.filter((e) => e.id !== entryId);
        const newEntry: LottoWinEntry = {
          id: entryId,
          ticketId: input.ticketId,
          ticketTitle: input.ticketTitle.trim().slice(0, 80),
          year,
          drawDateIso: cleanDateIso,
          category: input.category,
          amountEuros: Math.max(0, input.amountEuros),
          gewinnklasse:
            input.gewinnklasse !== null && input.gewinnklasse >= 1 && input.gewinnklasse <= 12
              ? input.gewinnklasse
              : null,
          isManual: true,
          note: input.note.trim().slice(0, 160) || 'Manuell eingetragen',
          updatedAtMillis: Date.now()
        };
        return [newEntry, ...filtered];
      });
      showToast('Gewinn in Jahresbilanz gespeichert');
    },
    [showToast]
  );

  const deleteWinEntry = useCallback(
    (entryId: string) => {
      setAnnualWinEntries((prev) => prev.filter((e) => e.id !== entryId));
      showToast('Gewinneintrag aus Jahresbilanz entfernt');
    },
    [showToast]
  );

  const runAutoCheckLottoWins = useCallback(
    async (force = false) => {
      if (savedTickets.length === 0) {
        setAutoWinMatches([]);
        return;
      }
      if (!force && !appSettings.autoCheckLottoOnStart) return;

      setIsAutoCheckingLotto(true);
      try {
        const neededGames = new Set(
          savedTickets.map((t) => resolveGameType(t.gameType))
        );
        const drawByGame: Partial<Record<LottoGameType, FetchedLottoDraw>> = {};

        await Promise.all(
          Array.from(neededGames).map(async (gt) => {
            try {
              drawByGame[gt] = await fetchLatestLottoDraw(gt);
            } catch {
              // Silent in background auto-check
            }
          })
        );

        const matches: LottoAutoWinMatch[] = [];
        for (const ticket of savedTickets) {
          const gt = resolveGameType(ticket.gameType);
          const fetched = drawByGame[gt];
          if (!fetched) continue;

          const summary = evaluateTicket({
            rows: ticketToRows(ticket),
            losnummer: ticket.losnummer,
            draw: fetched.drawResult,
            gameType: gt,
            explicitTicketSuperzahl:
              ticket.superzahl ?? extractSuperzahlFromLosnummer(ticket.losnummer),
            spiel77Enabled: ticket.spiel77Enabled,
            super6Enabled: ticket.super6Enabled
          });

          if (summary.hasAnyWin) {
            matches.push({
              ticket,
              drawResult: fetched.drawResult,
              drawDateLabel: formatDrawSummaryLabel(fetched),
              summary
            });
            recordEvaluationWinsForTicket(ticket, fetched.drawResult);
          }
        }
        setAutoWinMatches(matches);
      } finally {
        setIsAutoCheckingLotto(false);
      }
    },
    [appSettings.autoCheckLottoOnStart, recordEvaluationWinsForTicket, savedTickets]
  );

  // Trigger initial background auto-check once if tickets exist
  useEffect(() => {
    if (savedTickets.length > 0 && appSettings.autoCheckLottoOnStart) {
      void runAutoCheckLottoWins(false);
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  const saveCustomBannerFile = useCallback(
    async (file: File) => {
      try {
        const dataUrl = await resizeImageFileToDataUrl(file);
        try {
          localStorage.setItem(STORAGE_KEYS.CUSTOM_BANNER, dataUrl);
        } catch {
          // Ignore quota issues cleanly
        }
        setCustomBannerDataUrl(dataUrl);
        showToast('Eigenes Banner-Bild gespeichert');
      } catch {
        showToast('Bild konnte nicht geladen werden.');
      }
    },
    [showToast]
  );

  const resetCustomBanner = useCallback(() => {
    try {
      localStorage.removeItem(STORAGE_KEYS.CUSTOM_BANNER);
    } catch {
      // Ignore
    }
    setCustomBannerDataUrl(null);
    showToast('Standard-Banner wiederhergestellt');
  }, [showToast]);

  const saveCustomLogoFile = useCallback(
    async (file: File) => {
      try {
        const dataUrl = await resizeImageFileToDataUrl(file, 512);
        try {
          localStorage.setItem(STORAGE_KEYS.CUSTOM_LOGO, dataUrl);
        } catch {
          // Ignore quota issues cleanly
        }
        setCustomLogoDataUrl(dataUrl);
        showToast('Eigenes App-Logo gespeichert');
      } catch {
        showToast('Logo konnte nicht geladen werden.');
      }
    },
    [showToast]
  );

  const resetCustomLogo = useCallback(() => {
    try {
      localStorage.removeItem(STORAGE_KEYS.CUSTOM_LOGO);
    } catch {
      // Ignore
    }
    setCustomLogoDataUrl(null);
    showToast('Standard-Logo wiederhergestellt');
  }, [showToast]);

  const setLauncherIconVariant = useCallback(
    (variant: LauncherIconVariant) => {
      try {
        localStorage.setItem(STORAGE_KEYS.LAUNCHER_VARIANT, variant);
      } catch {
        // Ignore
      }
      setLauncherIconVariantState(variant);
      showToast('App-Icon-Variante ausgewählt');
    },
    [showToast]
  );

  // Backup export & import
  const exportBackup = useCallback(() => {
    const noteCount = notizen.length + notebookNotes.length;
    const payload = buildBackupPayload({
      bookmarks,
      lottoTickets: savedTickets,
      annualWinEntries,
      notes: notizen,
      notebookNotes
    });
    downloadBackupJson(payload);
    showToast(
      `Backup exportiert: ${bookmarks.length} Lesezeichen, ${noteCount} Notizen, ${savedTickets.length} Scheine, ${annualWinEntries.length} Gewinne`
    );
    return {
      bookmarkCount: bookmarks.length,
      noteCount,
      ticketCount: savedTickets.length,
      winEntryCount: annualWinEntries.length
    };
  }, [annualWinEntries, bookmarks, notebookNotes, notizen, savedTickets, showToast]);

  const importBackupJson = useCallback(
    (rawJson: string) => {
      const payload: SeitenWeltBackupPayload | null = parseBackupJson(rawJson);
      if (!payload) {
        showToast('Backup-Datei konnte nicht eingelesen werden.');
        return { ok: false, error: 'Ungültiges Backup-Dateiformat.' };
      }

      // Duplicate-free Bookmark import
      let addedBookmarks = 0;
      setBookmarks((prev) => {
        const existingIds = new Set(prev.map((b) => b.id));
        const existingUrls = new Set(prev.map((b) => b.url.trim().toLowerCase()));
        const toAdd: Bookmark[] = [];
        const now = Date.now();
        for (const raw of payload.bookmarks) {
          const cleanTitle = (raw.title || '').trim().slice(0, 120);
          const cleanUrl = sanitizeHttpUrl(raw.url || '');
          if (!cleanTitle || !cleanUrl) continue;
          const id = (raw.id || '').trim() || makeId();
          const urlKey = cleanUrl.toLowerCase();
          if (existingIds.has(id) || existingUrls.has(urlKey)) continue;
          existingIds.add(id);
          existingUrls.add(urlKey);
          toAdd.push({
            id,
            title: cleanTitle,
            url: cleanUrl,
            category: raw.category || BookmarkCategory.ALLGEMEIN,
            note: (raw.note || '').trim().slice(0, 300),
            favorite: Boolean(raw.favorite),
            createdAtMillis: raw.createdAtMillis > 0 ? raw.createdAtMillis : now,
            updatedAtMillis: raw.updatedAtMillis > 0 ? raw.updatedAtMillis : now
          });
        }
        addedBookmarks = toAdd.length;
        return [...toAdd, ...prev];
      });

      // Duplicate-free Notizen & Blog import
      let addedBlogNotes = 0;
      const incomingBlogNotes = Array.isArray(payload.notes) ? payload.notes : [];
      if (incomingBlogNotes.length > 0) {
        setNotizen((prev) => {
          const existingIds = new Set(prev.map((n) => n.id));
          const existingSigs = new Set(
            prev.map((n) => `${(n.titel || '').trim().toLowerCase()}|${(n.inhalt || '').trim()}`)
          );
          const toAdd: NotizEintrag[] = [];
          for (const raw of incomingBlogNotes) {
            const cleanTitle = (raw.titel || '').trim();
            const cleanBody = (raw.inhalt || '').trim();
            if (!cleanTitle && !cleanBody) continue;
            const sig = `${cleanTitle.toLowerCase()}|${cleanBody}`;
            const candidateId =
              typeof raw.id === 'number' && raw.id > 0 ? raw.id : Date.now() + toAdd.length;
            if (existingIds.has(candidateId) || existingSigs.has(sig)) continue;
            existingIds.add(candidateId);
            existingSigs.add(sig);
            toAdd.push({
              id: candidateId,
              titel: raw.titel || '',
              inhalt: raw.inhalt || '',
              datum: raw.datum || new Date().toLocaleDateString('de-DE')
            });
          }
          addedBlogNotes = toAdd.length;
          return [...toAdd, ...prev];
        });
      }

      // Duplicate-free Mein Notizbuch import
      let addedNotebookNotes = 0;
      const incomingNotebook = Array.isArray(payload.notebookNotes) ? payload.notebookNotes : [];
      if (incomingNotebook.length > 0) {
        setNotebookNotes((prev) => {
          const existingIds = new Set(prev.map((n) => n.id));
          const existingSigs = new Set(
            prev.map((n) => `${(n.title || '').trim().toLowerCase()}|${(n.content || '').trim()}`)
          );
          const toAdd: NoteItem[] = [];
          for (const raw of incomingNotebook) {
            const cleanTitle = (raw.title || '').trim();
            const cleanContent = (raw.content || '').trim();
            if (!cleanTitle && !cleanContent) continue;
            const sig = `${cleanTitle.toLowerCase()}|${cleanContent}`;
            const candidateId = (raw.id || '').trim() || makeId();
            if (existingIds.has(candidateId) || existingSigs.has(sig)) continue;
            existingIds.add(candidateId);
            existingSigs.add(sig);
            toAdd.push({
              id: candidateId,
              title: raw.title || 'Notiz',
              content: raw.content || '',
              date: raw.date || new Date().toLocaleDateString('de-DE')
            });
          }
          addedNotebookNotes = toAdd.length;
          return [...toAdd, ...prev];
        });
      }

      // Duplicate-free Ticket + WinEntry import
      let addedTickets = 0;
      let addedEntries = 0;
      const idRemap: Record<string, string> = {};

      const ticketSig = (t: SavedLottoTicket) => {
        const rowsSig = (t.rows || [])
          .map((r) => `${(r.numbers || []).join(',')}|${(r.eurozahlen || []).join(',')}`)
          .join(';');
        return `${t.gameType}|${(t.title || '').trim().toLowerCase()}|${rowsSig}|${t.losnummer || ''}|${t.weekLabel || ''}`;
      };

      setSavedTickets((prev) => {
        const existingIds = new Set(prev.map((t) => t.id));
        const existingSigs = new Set(prev.map(ticketSig));
        const toAdd: SavedLottoTicket[] = [];
        const now = Date.now();

        for (const raw of payload.lottoTickets) {
          const gt = resolveGameType(raw.gameType);
          const cleanedRows = (raw.rows || []).slice(0, 12).flatMap((r) => {
            const main = normalizeRow(r.numbers || [], gt);
            const euro = gt === LottoGameType.EUROJACKPOT ? normalizeEurozahlen(r.eurozahlen || []) : [];
            const needMain = gt === LottoGameType.EUROJACKPOT ? 5 : 6;
            const needEuro = gt === LottoGameType.EUROJACKPOT ? 2 : 0;
            return main.length === needMain && euro.length === needEuro
              ? [{ numbers: main, eurozahlen: euro }]
              : [];
          });
          if (cleanedRows.length === 0) continue;

          const candidateId = (raw.id || '').trim() || makeId();
          const norm: SavedLottoTicket = {
            ...raw,
            id: candidateId,
            gameType: gt,
            rows: cleanedRows,
            createdAtMillis: raw.createdAtMillis > 0 ? raw.createdAtMillis : now,
            updatedAtMillis: raw.updatedAtMillis > 0 ? raw.updatedAtMillis : now
          };
          const sig = ticketSig(norm);
          const matching = prev.find((p) => p.id === candidateId || ticketSig(p) === sig);
          if (matching) {
            idRemap[candidateId] = matching.id;
            continue;
          }
          if (existingIds.has(candidateId) || existingSigs.has(sig)) continue;
          existingIds.add(candidateId);
          existingSigs.add(sig);
          toAdd.push(norm);
        }
        addedTickets = toAdd.length;
        return [...toAdd, ...prev];
      });

      setAnnualWinEntries((prev) => {
        const keyOf = (e: LottoWinEntry) =>
          `${e.ticketId}|${e.year}|${e.drawDateIso}|${e.category}|${e.isManual}`;
        const existingIds = new Set(prev.map((e) => e.id));
        const existingKeys = new Set(prev.map(keyOf));
        const toAdd: LottoWinEntry[] = [];

        for (const raw of payload.annualWinEntries) {
          const mappedId = idRemap[raw.ticketId] || raw.ticketId;
          const cleanDate =
            LottoDateUtils.parseGermanOrIsoToIso(raw.drawDateIso) ||
            `${String(Math.min(2100, Math.max(2020, raw.year || LottoDateUtils.currentYear()))).padStart(4, '0')}-01-01`;
          const cleanYear =
            raw.year >= 2020 && raw.year <= 2100
              ? raw.year
              : LottoDateUtils.extractYear(cleanDate);
          const cid =
            (raw.id || '').trim() ||
            `${raw.isManual ? 'manual' : 'auto'}_${mappedId}_${raw.category}_${cleanDate}`;
          const cleaned: LottoWinEntry = {
            ...raw,
            id: cid,
            ticketId: mappedId,
            year: cleanYear,
            drawDateIso: cleanDate
          };
          const k = keyOf(cleaned);
          if (existingIds.has(cid) || existingKeys.has(k)) continue;
          existingIds.add(cid);
          existingKeys.add(k);
          toAdd.push(cleaned);
        }
        addedEntries = toAdd.length;
        return [...toAdd, ...prev];
      });

      const totalAddedNotes = addedBlogNotes + addedNotebookNotes;
      showToast(
        `Import ohne Duplikate: ${addedBookmarks} Lesezeichen, ${totalAddedNotes} Notizen, ${addedTickets} Scheine, ${addedEntries} Gewinne`
      );
      return {
        ok: true,
        bookmarks: addedBookmarks,
        notes: totalAddedNotes,
        tickets: addedTickets,
        winEntries: addedEntries
      };
    },
    [showToast]
  );

  const value: SeitenWeltContextValue = {
    currentDestination,
    navigateTo,
    showNotizenOverlay,
    setShowNotizenOverlay,
    appSettings,
    isDarkTheme,
    setThemePreference,
    setAutoCheckLottoOnStart,
    setDesktopModeDefault,
    setSelectedLottoYear,
    bookmarks,
    addBookmark,
    updateBookmark,
    toggleBookmarkFavorite,
    deleteBookmark,
    tabs,
    activeTabId,
    activeTab,
    sessionHistory,
    openUrlInBrowser,
    openNewTab,
    selectTab,
    closeTab,
    goBackInTab,
    goForwardInTab,
    reloadTab,
    toggleTabDesktopMode,
    clearSessionHistory,
    googleAccount,
    isCalendarConnected,
    isGmailConnected,
    calendarViewMode,
    setCalendarViewMode,
    selectedDateIso,
    setSelectedDateIso,
    calendarEvents,
    todayEvents,
    connectGoogleAccount,
    disconnectGoogleAccount,
    connectCalendar,
    disconnectCalendar,
    createCalendarEvent,
    updateCalendarEvent,
    deleteCalendarEvent,
    mailMessages,
    mailSearchQuery,
    setMailSearchQuery,
    connectGmail,
    disconnectGmail,
    markMailRead,
    sendMailMessage,
    deleteMailMessage,
    savedTickets,
    annualWinEntries,
    selectedAnnualBalance,
    autoWinMatches,
    isAutoCheckingLotto,
    runAutoCheckLottoWins,
    saveTicket,
    deleteTicket,
    saveDrawEvaluationForTicket,
    saveManualWinEntry,
    deleteWinEntry,
    fetchLatestDraw: fetchLatestLottoDraw,
    notizen,
    setNotizen,
    notebookNotes,
    setNotebookNotes,
    customBannerDataUrl,
    saveCustomBannerFile,
    resetCustomBanner,
    customLogoDataUrl,
    saveCustomLogoFile,
    resetCustomLogo,
    launcherIconVariant,
    setLauncherIconVariant,
    exportBackup,
    importBackupJson,
    toastMessage,
    showToast,
    dismissToast
  };

  return <SeitenWeltContext.Provider value={value}>{children}</SeitenWeltContext.Provider>;
}

export function useSeitenWelt(): SeitenWeltContextValue {
  const ctx = useContext(SeitenWeltContext);
  if (!ctx) throw new Error('useSeitenWelt must be used inside SeitenWeltProvider');
  return ctx;
}
