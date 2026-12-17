import React, { useEffect, useMemo, useRef, useState } from 'react';
import {
  ArrowRight,
  Bookmark as BookmarkIcon,
  Calendar,
  Camera,
  CheckCircle2,
  ChevronRight,
  Clock,
  FileEdit,
  Globe,
  Lock,
  Mail,
  Plus,
  RotateCcw,
  Search,
  Settings,
  ShoppingBag,
  Star,
  Tv,
  UserCircle2
} from 'lucide-react';
import {
  AppDestination,
  BOOKMARK_CATEGORIES,
  Bookmark,
  BookmarkCategory
} from '../types/seitenwelt';
import { useSeitenWelt } from '../state/SeitenWeltContext';
import { CloverIcon } from '../components/CloverIcon';
import { AppLogoBadge } from '../components/AppLogoBadge';
import { extractHost } from '../utils/url';

interface DiscoverScreenProps {
  onOpenBookmarkDialog: () => void;
  onOpenGoogleAccountDialog: () => void;
  onOpenSafeFolder: () => void;
  onOpenShoppenFolder: () => void;
  onOpenTvFolder: () => void;
}

export function DiscoverScreen({
  onOpenBookmarkDialog,
  onOpenGoogleAccountDialog,
  onOpenSafeFolder,
  onOpenShoppenFolder,
  onOpenTvFolder
}: DiscoverScreenProps) {
  const {
    bookmarks,
    sessionHistory,
    todayEvents,
    isCalendarConnected,
    autoWinMatches,
    googleAccount,
    customBannerDataUrl,
    saveCustomBannerFile,
    resetCustomBanner,
    customLogoDataUrl,
    saveCustomLogoFile,
    launcherIconVariant,
    openUrlInBrowser,
    navigateTo,
    setShowNotizenOverlay
  } = useSeitenWelt();

  const bannerInputRef = useRef<HTMLInputElement>(null);
  const logoInputRef = useRef<HTMLInputElement>(null);
  const [omniboxInput, setOmniboxInput] = useState('');
  const [selectedCategory, setSelectedCategory] = useState<BookmarkCategory | null>(null);
  const [now, setNow] = useState(() => new Date());

  useEffect(() => {
    const timer = setInterval(() => setNow(new Date()), 15_000);
    return () => clearInterval(timer);
  }, []);

  const formattedTime = useMemo(
    () =>
      now.toLocaleTimeString('de-DE', {
        hour: '2-digit',
        minute: '2-digit'
      }),
    [now]
  );

  const formattedDate = useMemo(
    () =>
      now.toLocaleDateString('de-DE', {
        weekday: 'short',
        day: 'numeric',
        month: 'short'
      }),
    [now]
  );

  const filteredBookmarks = useMemo(() => {
    if (!selectedCategory) return bookmarks;
    return bookmarks.filter((b) => b.category === selectedCategory);
  }, [bookmarks, selectedCategory]);

  const todayStripText = useMemo(() => {
    if (!isCalendarConnected && todayEvents.length === 0) {
      return 'Tippen, um Kalender-Termine zu aktivieren';
    }
    if (todayEvents.length === 0) {
      return 'Heute stehen keine Termine an';
    }
    const summary = todayEvents
      .map((ev) => (ev.isAllDay ? `Ganztägig ${ev.title}` : `${ev.startTime} ${ev.title}`))
      .join(' • ');
    return `Heute: ${summary}`;
  }, [isCalendarConnected, todayEvents]);

  const handleOmniboxSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!omniboxInput.trim()) return;
    openUrlInBrowser(omniboxInput, null);
    setOmniboxInput('');
  };

  return (
    <div className="mx-auto w-full max-w-3xl space-y-5 px-4 py-4 pb-24 sm:px-6">
      {/* Header Row: Title, Live Clock, Settings */}
      <div className="space-y-2.5">
        <div className="flex items-center justify-between gap-3">
          <div className="flex min-w-0 flex-1 items-center gap-3">
            <input
              ref={logoInputRef}
              type="file"
              accept="image/*"
              className="hidden"
              onChange={(e) => {
                const file = e.target.files?.[0];
                if (file) {
                  void saveCustomLogoFile(file);
                }
                e.target.value = '';
              }}
            />
            <button
              type="button"
              onClick={() => logoInputRef.current?.click()}
              aria-label="App-Logo aus Galerie wählen"
              className="group relative shrink-0 overflow-hidden rounded-2xl border border-[#CBD5E1] shadow-xs transition hover:opacity-90 dark:border-[#334155]"
            >
              <AppLogoBadge
                variant={launcherIconVariant}
                customLogoDataUrl={customLogoDataUrl}
                className="h-11 w-11 rounded-2xl"
              />
              <span className="absolute right-0.5 bottom-0.5 flex h-4 w-4 items-center justify-center rounded-full bg-black/60 text-white">
                <Camera className="h-2.5 w-2.5" />
              </span>
            </button>
            <div className="min-w-0 flex-1">
              <h1 className="font-display truncate text-2xl font-bold tracking-tight text-[#0F172A] dark:text-[#F1F5F9]">
                Thomas Ob.
              </h1>
              <p className="truncate text-sm text-[#475569] dark:text-[#94A3B8]">
                Wohin möchtest du heute surfen?
              </p>
            </div>
          </div>

          <div className="flex shrink-0 items-center gap-2.5">
            <div className="text-right">
              <div className="font-mono-num text-base font-semibold leading-tight text-[#0F172A] dark:text-[#F1F5F9]">
                {formattedTime}
              </div>
              <div className="text-[11px] text-[#475569] dark:text-[#94A3B8]">
                {formattedDate}
              </div>
            </div>

            <button
              type="button"
              onClick={() => navigateTo(AppDestination.SETTINGS)}
              aria-label="Einstellungen öffnen"
              className="flex h-10 w-10 items-center justify-center rounded-full bg-[#E8EEF8] text-[#475569] transition hover:bg-[#DBEAFE] hover:text-[#1D4ED8] dark:bg-[#1E293B] dark:text-[#94A3B8] dark:hover:text-[#93C5FD]"
            >
              <Settings className="h-5 w-5" />
            </button>
          </div>
        </div>

        {/* Account Pill */}
        <div className="flex justify-end">
          <button
            type="button"
            onClick={() =>
              googleAccount.connected
                ? navigateTo(AppDestination.SETTINGS)
                : onOpenGoogleAccountDialog()
            }
            className={`inline-flex items-center gap-2 rounded-full border px-3.5 py-2 text-xs font-semibold shadow-xs transition ${
              googleAccount.connected
                ? 'border-[#059669]/50 bg-[#F3F8FF] text-[#0F172A] dark:bg-[#101D36] dark:text-[#F1F5F9]'
                : 'border-[#3B82F6]/45 bg-white text-[#0F172A] hover:bg-[#F3F8FF] dark:bg-[#11192E] dark:text-[#F1F5F9]'
            }`}
          >
            {googleAccount.connected ? (
              <CheckCircle2 className="h-4 w-4 text-[#059669]" />
            ) : (
              <UserCircle2 className="h-4 w-4 text-[#1A73E8] dark:text-[#93C5FD]" />
            )}
            <span className="max-w-[210px] truncate">
              {googleAccount.connected
                ? googleAccount.displayName || googleAccount.email || 'Konto verbunden'
                : 'Konto verbinden'}
            </span>
          </button>
        </div>
      </div>

      {/* Hero Omnibox Card */}
      <div className="rounded-3xl bg-gradient-to-br from-[#DBEAFE]/80 to-[#CCFBF1]/50 p-3.5 shadow-xs dark:from-[#1E3A8A]/45 dark:to-[#115E59]/30">
        <form onSubmit={handleOmniboxSubmit} className="relative flex items-center">
          <Search className="pointer-events-none absolute left-3.5 h-4.5 w-4.5 text-[#1D4ED8] dark:text-[#93C5FD]" />
          <input
            type="text"
            value={omniboxInput}
            onChange={(e) => setOmniboxInput(e.target.value)}
            placeholder="URL eingeben oder im Web suchen…"
            className="w-full rounded-2xl border border-transparent bg-white py-3 pr-11 pl-10 text-sm text-[#0F172A] shadow-xs outline-none transition focus:border-[#1D4ED8] dark:bg-[#11192E] dark:text-[#F1F5F9] dark:focus:border-[#93C5FD]"
          />
          {omniboxInput.trim() && (
            <button
              type="submit"
              aria-label="Webseite öffnen"
              className="absolute right-1.5 flex h-9 w-9 items-center justify-center rounded-xl text-[#1D4ED8] hover:bg-[#DBEAFE] dark:text-[#93C5FD] dark:hover:bg-[#1E3A8A]"
            >
              <ArrowRight className="h-4.5 w-4.5" />
            </button>
          )}
        </form>
      </div>

      {/* Banner Image Card */}
      <div className="relative overflow-hidden rounded-3xl border border-[#E2E8F0] bg-white shadow-xs dark:border-[#1E293B] dark:bg-[#11192E]">
        <img
          src={customBannerDataUrl || '/images/discover_banner.jpg'}
          alt="Startseiten-Bannerbild"
          className={`h-[380px] w-full object-cover sm:h-[400px] ${
            customBannerDataUrl ? 'object-center' : 'object-[50%_22%]'
          }`}
        />

        <input
          ref={bannerInputRef}
          type="file"
          accept="image/*"
          className="hidden"
          onChange={(e) => {
            const file = e.target.files?.[0];
            if (file) {
              void saveCustomBannerFile(file);
            }
            e.target.value = '';
          }}
        />

        <div className="absolute right-3 bottom-3 flex items-center gap-2">
          {customBannerDataUrl && (
            <button
              type="button"
              onClick={resetCustomBanner}
              aria-label="Standard-Banner wiederherstellen"
              className="flex h-8.5 w-8.5 items-center justify-center rounded-full border border-white/35 bg-black/50 text-white backdrop-blur-xs transition hover:bg-black/70"
            >
              <RotateCcw className="h-4 w-4" />
            </button>
          )}
          <button
            type="button"
            onClick={() => bannerInputRef.current?.click()}
            aria-label="Eigenes Banner-Bild auswählen"
            className="flex h-9.5 w-9.5 items-center justify-center rounded-full border border-white/40 bg-black/50 text-white backdrop-blur-xs transition hover:bg-black/70"
          >
            <Camera className="h-4.5 w-4.5" />
          </button>
        </div>
      </div>

      {/* Integrated Apps Section */}
      <section className="space-y-2.5">
        <h2 className="font-display text-lg font-bold text-[#0F172A] dark:text-[#F1F5F9]">
          Integrierte Apps
        </h2>

        {/* Today Events Strip */}
        <button
          type="button"
          onClick={() => navigateTo(AppDestination.CALENDAR)}
          className="flex w-full items-center gap-2 rounded-xl px-1.5 py-1.5 text-left transition hover:bg-[#E8EEF8]/60 dark:hover:bg-[#1E293B]/60"
        >
          <Calendar
            className={`h-4 w-4 shrink-0 ${
              todayEvents.length > 0
                ? 'text-[#1D4ED8] dark:text-[#93C5FD]'
                : 'text-[#475569] dark:text-[#94A3B8]'
            }`}
          />
          <span className="truncate text-xs font-medium text-[#475569] dark:text-[#94A3B8]">
            {todayStripText}
          </span>
        </button>

        <div className="space-y-2.5">
          {/* Google Calendar */}
          <button
            type="button"
            onClick={() => navigateTo(AppDestination.CALENDAR)}
            className="flex w-full items-center gap-3.5 rounded-2xl border-[1.5px] border-[#3B82F6]/45 bg-[#F3F8FF] p-3.5 text-left transition hover:border-[#3B82F6] dark:border-[#60A5FA]/55 dark:bg-[#101D36]"
          >
            <div className="flex h-12 w-12 shrink-0 items-center justify-center rounded-2xl border border-[#3B82F6]/40 bg-gradient-to-br from-[#DBEAFE] to-[#BFDBFE] text-[#1A73E8] dark:from-[#1E3A8A] dark:to-[#1D4ED8] dark:text-[#93C5FD]">
              <Calendar className="h-6 w-6" />
            </div>
            <div className="min-w-0 flex-1">
              <p className="text-sm font-bold text-[#0F172A] dark:text-[#F1F5F9]">
                Google Calendar
              </p>
              <p className="truncate text-xs text-[#475569] dark:text-[#94A3B8]">
                Termine ansehen, planen und verwalten
              </p>
            </div>
            <span className="inline-flex shrink-0 items-center gap-1 rounded-full bg-[#E0EDFF] px-3 py-1.5 text-xs font-semibold text-[#1E40AF] dark:bg-[#1E3A8A] dark:text-[#DBEAFE]">
              Öffnen
              <ChevronRight className="h-3.5 w-3.5" />
            </span>
          </button>

          {/* Gmail */}
          <button
            type="button"
            onClick={() => navigateTo(AppDestination.MAIL)}
            className="flex w-full items-center gap-3.5 rounded-2xl border-[1.5px] border-[#EA4335]/45 bg-[#FFF5F5] p-3.5 text-left transition hover:border-[#EA4335] dark:border-[#F87171]/55 dark:bg-[#2B1216]"
          >
            <div className="flex h-12 w-12 shrink-0 items-center justify-center rounded-2xl border border-[#EA4335]/40 bg-gradient-to-br from-[#FEE2E2] to-[#FECACA] text-[#D93025] dark:from-[#7F1D1D] dark:to-[#991B1B] dark:text-[#FCA5A5]">
              <Mail className="h-6 w-6" />
            </div>
            <div className="min-w-0 flex-1">
              <p className="text-sm font-bold text-[#0F172A] dark:text-[#F1F5F9]">Gmail</p>
              <p className="truncate text-xs text-[#475569] dark:text-[#94A3B8]">
                Posteingang lesen, suchen, schreiben und beantworten
              </p>
            </div>
            <span className="inline-flex shrink-0 items-center gap-1 rounded-full bg-[#FEE2E2] px-3 py-1.5 text-xs font-semibold text-[#991B1B] dark:bg-[#7F1D1D] dark:text-[#FEE2E2]">
              Öffnen
              <ChevronRight className="h-3.5 w-3.5" />
            </span>
          </button>

          {/* Lotto & Eurojackpot */}
          <button
            type="button"
            onClick={() => navigateTo(AppDestination.LOTTO)}
            className="flex w-full items-center gap-3.5 rounded-2xl border-[1.5px] border-[#22C55E]/50 bg-[#F2FBF5] p-3.5 text-left transition hover:border-[#22C55E] dark:border-[#34D399]/55 dark:bg-[#0E2419]"
          >
            <div className="flex h-12 w-12 shrink-0 items-center justify-center rounded-2xl border border-[#22C55E]/40 bg-gradient-to-br from-[#DCFCE7] via-[#BBF7D0] to-[#A7F3D0] dark:from-[#14532D] dark:via-[#166534] dark:to-[#065F46]">
              <CloverIcon className="h-7 w-7" />
            </div>
            <div className="min-w-0 flex-1">
              <div className="flex items-center gap-2">
                <p className="text-sm font-bold text-[#0F172A] dark:text-[#F1F5F9]">
                  Lotto &amp; Eurojackpot
                </p>
                {autoWinMatches.length > 0 && (
                  <span className="rounded-full bg-[#D32F2F] px-2 py-0.5 text-[10px] font-bold text-white">
                    Gewinn!
                  </span>
                )}
              </div>
              <p className="truncate text-xs text-[#475569] dark:text-[#94A3B8]">
                6aus49 &amp; Eurojackpot: Generator, OCR-Scanner &amp; Auswerter
              </p>
            </div>
            <span className="inline-flex shrink-0 items-center gap-1 rounded-full bg-[#DCFCE7] px-3 py-1.5 text-xs font-semibold text-[#166534] dark:bg-[#14532D] dark:text-[#BBF7D0]">
              Öffnen
              <ChevronRight className="h-3.5 w-3.5" />
            </span>
          </button>

          {/* Notizen & Blog */}
          <button
            type="button"
            onClick={() => setShowNotizenOverlay(true)}
            className="flex w-full items-center gap-3.5 rounded-2xl border-[1.5px] border-[#FBBF24]/55 bg-[#1C1D22] p-3.5 text-left transition hover:border-[#FBBF24]"
          >
            <div className="flex h-12 w-12 shrink-0 items-center justify-center rounded-2xl bg-[#FBBF24] text-black">
              <FileEdit className="h-6 w-6" />
            </div>
            <div className="min-w-0 flex-1">
              <p className="text-sm font-bold text-white">Notizen &amp; Blog</p>
              <p className="truncate text-xs text-[#9CA3AF]">
                Gedanken, Artikel und Entwürfe lokal verfassen
              </p>
            </div>
            <span className="inline-flex shrink-0 items-center gap-1 rounded-full bg-[#FBBF24]/20 px-3 py-1.5 text-xs font-semibold text-[#FBBF24]">
              Öffnen
              <ChevronRight className="h-3.5 w-3.5" />
            </span>
          </button>

          {/* Safe Folder */}
          <button
            type="button"
            onClick={onOpenSafeFolder}
            className="flex w-full items-center gap-3.5 rounded-2xl border-[1.5px] border-[#D97706]/55 bg-[#FFFBEB] p-3.5 text-left transition hover:border-[#D97706] dark:border-[#FBBF24]/55 dark:bg-[#2A1A08]"
          >
            <div className="flex h-12 w-12 shrink-0 items-center justify-center rounded-2xl border border-[#D97706]/45 bg-gradient-to-br from-[#FEF3C7] to-[#FDE68A] text-[#B45309] dark:border-[#FBBF24]/45 dark:from-[#5C3409] dark:to-[#78350F] dark:text-[#FBBF24]">
              <Lock className="h-6 w-6" />
            </div>
            <div className="min-w-0 flex-1">
              <p className="text-sm font-bold text-[#0F172A] dark:text-[#F1F5F9]">Safe</p>
              <p className="truncate text-xs text-[#475569] dark:text-[#94A3B8]">
                WireGuard &amp; 2FAS Auth (PIN-geschützt)
              </p>
            </div>
            <span className="inline-flex shrink-0 items-center gap-1 rounded-full bg-[#FEF3C7] px-3 py-1.5 text-xs font-semibold text-[#92400E] dark:bg-[#5C3409] dark:text-[#FBBF24]">
              2 Apps
              <ChevronRight className="h-3.5 w-3.5" />
            </span>
          </button>

          {/* Shoppen Folder */}
          <button
            type="button"
            onClick={onOpenShoppenFolder}
            className="flex w-full items-center gap-3.5 rounded-2xl border-[1.5px] border-[#EA580C]/55 bg-[#FFF7ED] p-3.5 text-left transition hover:border-[#EA580C] dark:border-[#FB923C]/55 dark:bg-[#2A1207]"
          >
            <div className="flex h-12 w-12 shrink-0 items-center justify-center rounded-2xl border border-[#EA580C]/45 bg-gradient-to-br from-[#FFEDD5] to-[#FED7AA] text-[#EA580C] dark:border-[#FB923C]/45 dark:from-[#5C230A] dark:to-[#7C2D12] dark:text-[#FB923C]">
              <ShoppingBag className="h-6 w-6" />
            </div>
            <div className="min-w-0 flex-1">
              <p className="text-sm font-bold text-[#0F172A] dark:text-[#F1F5F9]">Shoppen</p>
              <p className="truncate text-xs text-[#475569] dark:text-[#94A3B8]">
                Amazon, Temu, Klarna, AliExpress &amp; mehr
              </p>
            </div>
            <span className="inline-flex shrink-0 items-center gap-1 rounded-full bg-[#FFEDD5] px-3 py-1.5 text-xs font-semibold text-[#9A3412] dark:bg-[#5C230A] dark:text-[#FB923C]">
              5 Apps
              <ChevronRight className="h-3.5 w-3.5" />
            </span>
          </button>

          {/* TV Folder */}
          <button
            type="button"
            onClick={onOpenTvFolder}
            className="flex w-full items-center gap-3.5 rounded-2xl border-[1.5px] border-[#BE185D]/55 bg-[#FDF2F8] p-3.5 text-left transition hover:border-[#BE185D] dark:border-[#F472B6]/55 dark:bg-[#2A0E1E]"
          >
            <div className="flex h-12 w-12 shrink-0 items-center justify-center rounded-2xl border border-[#BE185D]/45 bg-gradient-to-br from-[#FCE7F3] to-[#FBCFE8] text-[#BE185D] dark:border-[#F472B6]/45 dark:from-[#5B163A] dark:to-[#831843] dark:text-[#F472B6]">
              <Tv className="h-6 w-6" />
            </div>
            <div className="min-w-0 flex-1">
              <p className="text-sm font-bold text-[#0F172A] dark:text-[#F1F5F9]">TV</p>
              <p className="truncate text-xs text-[#475569] dark:text-[#94A3B8]">
                Prime Video, Amazon Music, Disney+ &amp; Netflix
              </p>
            </div>
            <span className="inline-flex shrink-0 items-center gap-1 rounded-full bg-[#FCE7F3] px-3 py-1.5 text-xs font-semibold text-[#9D174D] dark:bg-[#5B163A] dark:text-[#F472B6]">
              4 Apps
              <ChevronRight className="h-3.5 w-3.5" />
            </span>
          </button>
        </div>
      </section>

      {/* Recently Visited Strip */}
      {sessionHistory.length > 0 && (
        <section className="space-y-2.5">
          <div className="flex items-center gap-2">
            <Clock className="h-4.5 w-4.5 text-[#1D4ED8] dark:text-[#93C5FD]" />
            <h2 className="font-display text-lg font-bold text-[#0F172A] dark:text-[#F1F5F9]">
              Kürzlich besucht
            </h2>
          </div>
          <div className="flex gap-2.5 overflow-x-auto pb-1">
            {sessionHistory.map((entry) => (
              <button
                key={entry.url}
                type="button"
                onClick={() => openUrlInBrowser(entry.url, entry.title)}
                className="flex min-w-[165px] max-w-[200px] shrink-0 items-center gap-2.5 rounded-2xl border border-[#E2E8F0] bg-white p-3 text-left transition hover:border-[#1D4ED8]/50 dark:border-[#1E293B] dark:bg-[#11192E]"
              >
                <div className="flex h-9 w-9 shrink-0 items-center justify-center rounded-xl bg-[#E8EEF8] text-[#1D4ED8] dark:bg-[#1E293B] dark:text-[#93C5FD]">
                  <Globe className="h-4 w-4" />
                </div>
                <div className="min-w-0 flex-1">
                  <p className="truncate text-xs font-semibold text-[#0F172A] dark:text-[#F1F5F9]">
                    {entry.title}
                  </p>
                  <p className="truncate text-[11px] text-[#475569] dark:text-[#94A3B8]">
                    {entry.domain}
                  </p>
                </div>
              </button>
            ))}
          </div>
        </section>
      )}

      {/* Meine Seiten (Bookmarks Quick Access) */}
      <section className="space-y-3">
        <div className="flex items-center justify-between">
          <h2 className="font-display text-lg font-bold text-[#0F172A] dark:text-[#F1F5F9]">
            Meine Seiten
          </h2>
          <button
            type="button"
            onClick={onOpenBookmarkDialog}
            className="inline-flex items-center gap-1 rounded-xl bg-[#DBEAFE] px-3 py-1.5 text-xs font-semibold text-[#0A2558] transition hover:bg-[#BFDBFE] dark:bg-[#1E3A8A] dark:text-[#DBEAFE]"
          >
            <Plus className="h-3.5 w-3.5" />
            Seite speichern
          </button>
        </div>

        {/* Category Filter Chips */}
        <div className="flex gap-2 overflow-x-auto pb-1">
          <button
            type="button"
            onClick={() => setSelectedCategory(null)}
            className={`shrink-0 rounded-xl border px-3 py-1.5 text-xs font-semibold transition ${
              selectedCategory === null
                ? 'border-[#1D4ED8] bg-[#1D4ED8] text-white dark:border-[#93C5FD] dark:bg-[#93C5FD] dark:text-[#0A2463]'
                : 'border-[#CBD5E1] bg-white text-[#475569] dark:border-[#334155] dark:bg-[#11192E] dark:text-[#94A3B8]'
            }`}
          >
            Alle
          </button>
          {BOOKMARK_CATEGORIES.map((cat) => (
            <button
              key={cat}
              type="button"
              onClick={() => setSelectedCategory(cat)}
              className={`shrink-0 rounded-xl border px-3 py-1.5 text-xs font-semibold transition ${
                selectedCategory === cat
                  ? 'border-[#1D4ED8] bg-[#1D4ED8] text-white dark:border-[#93C5FD] dark:bg-[#93C5FD] dark:text-[#0A2463]'
                  : 'border-[#CBD5E1] bg-white text-[#475569] dark:border-[#334155] dark:bg-[#11192E] dark:text-[#94A3B8]'
              }`}
            >
              {cat}
            </button>
          ))}
        </div>

        {filteredBookmarks.length === 0 ? (
          <div className="flex flex-col items-center rounded-3xl border border-dashed border-[#CBD5E1] bg-white/80 p-6 text-center dark:border-[#334155] dark:bg-[#11192E]/70">
            <div className="mb-3 flex h-12 w-12 items-center justify-center rounded-2xl bg-[#DBEAFE] text-[#1D4ED8] dark:bg-[#1E3A8A] dark:text-[#93C5FD]">
              <BookmarkIcon className="h-6 w-6" />
            </div>
            <p className="font-display text-base font-bold text-[#0F172A] dark:text-[#F1F5F9]">
              Noch keine eigenen Seiten
            </p>
            <p className="mt-1 max-w-sm text-xs text-[#475569] dark:text-[#94A3B8]">
              Gib oben eine Webadresse ein oder speichere deine eigenen Lieblingsseiten für den
              Schnellzugriff.
            </p>
            <button
              type="button"
              onClick={onOpenBookmarkDialog}
              className="mt-4 inline-flex items-center gap-1.5 rounded-xl bg-[#1D4ED8] px-4 py-2 text-xs font-semibold text-white hover:bg-[#1E40AF] dark:bg-[#93C5FD] dark:text-[#0A2463]"
            >
              <Plus className="h-4 w-4" />
              Als Lesezeichen speichern
            </button>
          </div>
        ) : (
          <div className="grid grid-cols-1 gap-2.5 sm:grid-cols-2">
            {filteredBookmarks.map((bm: Bookmark) => (
              <button
                key={bm.id}
                type="button"
                onClick={() => openUrlInBrowser(bm.url, bm.title)}
                className="flex items-center gap-3 rounded-2xl border border-[#E2E8F0] bg-white p-3.5 text-left transition hover:border-[#1D4ED8]/50 dark:border-[#1E293B] dark:bg-[#11192E]"
              >
                <div className="flex h-10 w-10 shrink-0 items-center justify-center rounded-xl bg-[#E8EEF8] text-[#1D4ED8] dark:bg-[#1E293B] dark:text-[#93C5FD]">
                  <Globe className="h-5 w-5" />
                </div>
                <div className="min-w-0 flex-1">
                  <div className="flex items-center gap-1.5">
                    <p className="truncate text-sm font-semibold text-[#0F172A] dark:text-[#F1F5F9]">
                      {bm.title}
                    </p>
                    {bm.favorite && (
                      <Star className="h-3.5 w-3.5 shrink-0 fill-[#D97706] text-[#D97706]" />
                    )}
                  </div>
                  <p className="truncate text-xs text-[#475569] dark:text-[#94A3B8]">
                    {extractHost(bm.url)} • {bm.category}
                  </p>
                </div>
                <span className="shrink-0 rounded-lg bg-[#E8EEF8] px-2.5 py-1 text-[11px] font-semibold text-[#1D4ED8] dark:bg-[#1E293B] dark:text-[#93C5FD]">
                  Öffnen
                </span>
              </button>
            ))}
          </div>
        )}
      </section>
    </div>
  );
}
