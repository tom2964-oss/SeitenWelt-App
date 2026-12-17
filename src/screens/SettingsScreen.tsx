import React, { useRef } from 'react';
import {
  ArrowLeft,
  Camera,
  CheckCircle2,
  Database,
  Download,
  LogOut,
  Monitor,
  Moon,
  RefreshCw,
  RotateCcw,
  Sun,
  Upload,
  UserCircle2
} from 'lucide-react';
import {
  AppDestination,
  LAUNCHER_ICON_VARIANTS,
  ThemePreference
} from '../types/seitenwelt';
import { useSeitenWelt } from '../state/SeitenWeltContext';
import { AppLogoBadge } from '../components/AppLogoBadge';

interface SettingsScreenProps {
  onOpenGoogleAccountDialog: () => void;
}

export function SettingsScreen({ onOpenGoogleAccountDialog }: SettingsScreenProps) {
  const {
    navigateTo,
    appSettings,
    setThemePreference,
    setAutoCheckLottoOnStart,
    setDesktopModeDefault,
    bookmarks,
    notizen,
    notebookNotes,
    savedTickets,
    annualWinEntries,
    googleAccount,
    disconnectGoogleAccount,
    isAutoCheckingLotto,
    runAutoCheckLottoWins,
    exportBackup,
    importBackupJson,
    clearSessionHistory,
    customLogoDataUrl,
    saveCustomLogoFile,
    resetCustomLogo,
    launcherIconVariant,
    setLauncherIconVariant
  } = useSeitenWelt();

  const totalNotesCount = notizen.length + notebookNotes.length;

  const fileInputRef = useRef<HTMLInputElement>(null);
  const logoFileInputRef = useRef<HTMLInputElement>(null);

  const handleImportFile = async (file: File | undefined) => {
    if (!file) return;
    const text = await file.text();
    importBackupJson(text);
  };

  return (
    <div className="mx-auto w-full max-w-3xl space-y-4 px-4 py-4 pb-24 sm:px-6">
      {/* Header */}
      <div className="flex items-center gap-3">
        <button
          type="button"
          onClick={() => navigateTo(AppDestination.DISCOVER)}
          aria-label="Zurück zu Entdecken"
          className="flex h-10 w-10 items-center justify-center rounded-2xl bg-[#E8EEF8] text-[#0F172A] hover:bg-[#DBEAFE] dark:bg-[#1E293B] dark:text-[#F1F5F9]"
        >
          <ArrowLeft className="h-5 w-5" />
        </button>
        <div>
          <h1 className="font-display text-2xl font-bold text-[#0F172A] dark:text-[#F1F5F9]">
            Einstellungen
          </h1>
          <p className="text-xs text-[#475569] dark:text-[#94A3B8]">
            Lokale Speicherung, Lotto-Prüfung &amp; Backup
          </p>
        </div>
      </div>

      {/* Theme, Custom Logo & Launcher Icon Switcher */}
      <div className="space-y-4 rounded-3xl border border-[#E2E8F0] bg-white p-4 dark:border-[#1E293B] dark:bg-[#11192E]">
        <h2 className="font-display text-base font-bold text-[#0F172A] dark:text-[#F1F5F9]">
          App-Erscheinungsbild
        </h2>
        <div className="grid grid-cols-3 gap-2">
          {(
            [
              { id: 'system', label: 'System', icon: Monitor },
              { id: 'light', label: 'Hell', icon: Sun },
              { id: 'dark', label: 'Dunkel', icon: Moon }
            ] as Array<{ id: ThemePreference; label: string; icon: React.ComponentType<{ className?: string }> }>
          ).map(({ id, label, icon: Icon }) => {
            const active = appSettings.themePreference === id;
            return (
              <button
                key={id}
                type="button"
                onClick={() => setThemePreference(id)}
                className={`flex items-center justify-center gap-1.5 rounded-2xl border py-2.5 text-xs font-semibold transition ${
                  active
                    ? 'border-[#1D4ED8] bg-[#DBEAFE] text-[#0A2558] dark:border-[#93C5FD] dark:bg-[#1E3A8A] dark:text-[#DBEAFE]'
                    : 'border-[#E2E8F0] bg-[#F6F8FC] text-[#475569] dark:border-[#1E293B] dark:bg-[#0B1120] dark:text-[#94A3B8]'
                }`}
              >
                <Icon className="h-4 w-4" />
                {label}
              </button>
            );
          })}
        </div>

        <div className="h-px bg-[#E2E8F0] dark:bg-[#1E293B]" />

        {/* Custom Header Logo */}
        <div className="flex items-center gap-3.5">
          <input
            ref={logoFileInputRef}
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
            onClick={() => logoFileInputRef.current?.click()}
            className="shrink-0 overflow-hidden rounded-2xl border border-[#CBD5E1] shadow-xs dark:border-[#334155]"
          >
            <AppLogoBadge
              variant={launcherIconVariant}
              customLogoDataUrl={customLogoDataUrl}
              className="h-14 w-14 rounded-2xl"
            />
          </button>
          <div className="min-w-0 flex-1 space-y-2">
            <div>
              <p className="text-xs font-bold text-[#0F172A] dark:text-[#F1F5F9]">
                Eigenes App-Logo (Header)
              </p>
              <p className="text-[11px] text-[#475569] dark:text-[#94A3B8]">
                Wähle ein eigenes Bild aus der Galerie.
              </p>
            </div>
            <div className="flex flex-wrap gap-2">
              <button
                type="button"
                onClick={() => logoFileInputRef.current?.click()}
                className="inline-flex items-center gap-1.5 rounded-xl bg-[#E8EEF8] px-3 py-1.5 text-xs font-semibold text-[#1D4ED8] hover:bg-[#DBEAFE] dark:bg-[#1E293B] dark:text-[#93C5FD]"
              >
                <Camera className="h-3.5 w-3.5" />
                Logo aus Galerie wählen
              </button>
              {customLogoDataUrl && (
                <button
                  type="button"
                  onClick={resetCustomLogo}
                  className="inline-flex items-center gap-1 rounded-xl border border-[#CBD5E1] px-2.5 py-1.5 text-xs font-semibold text-[#475569] hover:bg-[#F6F8FC] dark:border-[#334155] dark:text-[#94A3B8]"
                >
                  <RotateCcw className="h-3.5 w-3.5" />
                  Zurücksetzen
                </button>
              )}
            </div>
          </div>
        </div>

        <div className="h-px bg-[#E2E8F0] dark:bg-[#1E293B]" />

        {/* Launcher Icon Variants */}
        <div className="space-y-2">
          <p className="text-xs font-bold text-[#0F172A] dark:text-[#F1F5F9]">
            Startbildschirm-Icon (Launcher-Varianten)
          </p>
          <div className="grid grid-cols-2 gap-2">
            {LAUNCHER_ICON_VARIANTS.map((variant) => {
              const active = launcherIconVariant === variant.id;
              return (
                <button
                  key={variant.id}
                  type="button"
                  onClick={() => setLauncherIconVariant(variant.id)}
                  className={`flex items-center gap-2.5 rounded-2xl border p-2.5 text-left transition ${
                    active
                      ? 'border-[#1D4ED8] bg-[#EFF6FF] dark:border-[#93C5FD] dark:bg-[#1E3A8A]/45'
                      : 'border-[#E2E8F0] bg-[#F6F8FC] hover:border-[#CBD5E1] dark:border-[#1E293B] dark:bg-[#0B1120]'
                  }`}
                >
                  <AppLogoBadge variant={variant.id} className="h-9 w-9 shrink-0 rounded-xl" />
                  <div className="min-w-0 flex-1">
                    <p className="truncate text-xs font-semibold text-[#0F172A] dark:text-[#F1F5F9]">
                      {variant.label}
                    </p>
                    <p className="truncate text-[10px] text-[#475569] dark:text-[#94A3B8]">
                      {variant.subtitle}
                    </p>
                  </div>
                </button>
              );
            })}
          </div>
        </div>
      </div>

      {/* Google Account Section */}
      <div className="space-y-3 rounded-3xl border border-[#E2E8F0] bg-white p-4 dark:border-[#1E293B] dark:bg-[#11192E]">
        <div className="flex items-center gap-2.5">
          {googleAccount.connected ? (
            <CheckCircle2 className="h-5 w-5 text-[#059669]" />
          ) : (
            <UserCircle2 className="h-5 w-5 text-[#1A73E8] dark:text-[#93C5FD]" />
          )}
          <h2 className="font-display text-base font-bold text-[#0F172A] dark:text-[#F1F5F9]">
            Konto für Calendar &amp; Mail
          </h2>
        </div>

        {googleAccount.connected ? (
          <div className="space-y-2.5">
            <p className="text-xs text-[#475569] dark:text-[#94A3B8]">
              Angemeldet als{' '}
              <strong className="text-[#0F172A] dark:text-[#F1F5F9]">
                {googleAccount.displayName} ({googleAccount.email})
              </strong>
            </p>
            <button
              type="button"
              onClick={disconnectGoogleAccount}
              className="inline-flex items-center gap-1.5 rounded-xl border border-[#DC2626]/40 px-3.5 py-2 text-xs font-semibold text-[#DC2626] hover:bg-[#DC2626]/10"
            >
              <LogOut className="h-3.5 w-3.5" />
              Abmelden
            </button>
          </div>
        ) : (
          <div className="space-y-2.5">
            <p className="text-xs text-[#475569] dark:text-[#94A3B8]">
              Hinterlege dein Konto für den lokalen Kalender- und Postfach-Bereich in Thomas Ob.
            </p>
            <button
              type="button"
              onClick={onOpenGoogleAccountDialog}
              className="rounded-xl bg-[#1A73E8] px-4 py-2 text-xs font-semibold text-white hover:bg-[#1557B0]"
            >
              Konto einrichten
            </button>
          </div>
        )}
      </div>

      {/* Persistent Storage Stats */}
      <div className="space-y-2 rounded-3xl border border-[#E2E8F0] bg-white p-4 dark:border-[#1E293B] dark:bg-[#11192E]">
        <div className="flex items-center gap-2">
          <Database className="h-5 w-5 text-[#1D4ED8] dark:text-[#93C5FD]" />
          <h2 className="font-display text-base font-bold text-[#0F172A] dark:text-[#F1F5F9]">
            Dauerhafter Gerätespeicher
          </h2>
        </div>
        <p className="text-xs text-[#475569] dark:text-[#94A3B8]">
          Alle Lesezeichen, Notizen, Tabs, Lottoscheine und Jahres-Gewinnbilanzen bleiben dauerhaft
          lokal auf deinem Gerät gespeichert.
        </p>
        <p className="font-mono-num pt-1 text-xs font-bold text-[#1D4ED8] dark:text-[#93C5FD]">
          {bookmarks.length} Lesezeichen • {totalNotesCount} Notizen • {savedTickets.length}{' '}
          Lottoscheine • {annualWinEntries.length} Gewinne
        </p>
        <div className="pt-1">
          <button
            type="button"
            onClick={clearSessionHistory}
            className="text-xs font-semibold text-[#DC2626] hover:underline"
          >
            Sitzungsverlauf leeren
          </button>
        </div>
      </div>

      {/* Lotto Auto-Check & Browser Defaults */}
      <div className="space-y-3 rounded-3xl border border-[#E2E8F0] bg-white p-4 dark:border-[#1E293B] dark:bg-[#11192E]">
        <h2 className="font-display text-base font-bold text-[#0F172A] dark:text-[#F1F5F9]">
          Lotto-Automatik &amp; Browser
        </h2>

        <label className="flex cursor-pointer items-start justify-between gap-3">
          <div>
            <p className="text-sm font-semibold text-[#0F172A] dark:text-[#F1F5F9]">
              Gewinne automatisch prüfen
            </p>
            <p className="text-xs text-[#475569] dark:text-[#94A3B8]">
              Beim App-Start automatisch neueste Quoten &amp; Zahlen abgleichen.
            </p>
          </div>
          <input
            type="checkbox"
            checked={appSettings.autoCheckLottoOnStart}
            onChange={(e) => setAutoCheckLottoOnStart(e.target.checked)}
            className="mt-1 h-4 w-4 accent-[#1D4ED8]"
          />
        </label>

        <button
          type="button"
          onClick={() => void runAutoCheckLottoWins(true)}
          disabled={isAutoCheckingLotto || savedTickets.length === 0}
          className="inline-flex items-center gap-1.5 rounded-xl bg-[#E8EEF8] px-3.5 py-2 text-xs font-semibold text-[#1D4ED8] disabled:opacity-50 dark:bg-[#1E293B] dark:text-[#93C5FD]"
        >
          <RefreshCw className={`h-3.5 w-3.5 ${isAutoCheckingLotto ? 'animate-spin' : ''}`} />
          Scheine jetzt abgleichen
        </button>

        <div className="h-px bg-[#E2E8F0] dark:bg-[#1E293B]" />

        <label className="flex cursor-pointer items-center justify-between gap-3">
          <span className="text-sm font-semibold text-[#0F172A] dark:text-[#F1F5F9]">
            Desktop-Modus für neue Tabs aktivieren
          </span>
          <input
            type="checkbox"
            checked={appSettings.desktopModeDefault}
            onChange={(e) => setDesktopModeDefault(e.target.checked)}
            className="h-4 w-4 accent-[#1D4ED8]"
          />
        </label>
      </div>

      {/* JSON Backup Export / Import */}
      <div className="space-y-3 rounded-3xl border border-[#E2E8F0] bg-white p-4 dark:border-[#1E293B] dark:bg-[#11192E]">
        <h2 className="font-display text-base font-bold text-[#0F172A] dark:text-[#F1F5F9]">
          Datensicherung (Lokal)
        </h2>
        <p className="text-xs text-[#475569] dark:text-[#94A3B8]">
          Exportiere alle Lesezeichen, Notizen &amp; Blog-Einträge, Lottoscheine und
          Jahres-Gewinnbilanzen als JSON-Datei oder importiere ein Backup ohne Duplikate.
        </p>

        <input
          ref={fileInputRef}
          type="file"
          accept="application/json,.json"
          className="hidden"
          onChange={(e) => {
            void handleImportFile(e.target.files?.[0]);
            e.target.value = '';
          }}
        />

        <div className="flex flex-wrap gap-2">
          <button
            type="button"
            onClick={exportBackup}
            className="inline-flex flex-1 items-center justify-center gap-2 rounded-2xl bg-[#1D4ED8] px-4 py-2.5 text-xs font-semibold text-white hover:bg-[#1E40AF] dark:bg-[#93C5FD] dark:text-[#0A2463]"
          >
            <Download className="h-4 w-4" />
            Backup exportieren
          </button>
          <button
            type="button"
            onClick={() => fileInputRef.current?.click()}
            className="inline-flex flex-1 items-center justify-center gap-2 rounded-2xl border border-[#CBD5E1] bg-[#F6F8FC] px-4 py-2.5 text-xs font-semibold text-[#0F172A] hover:bg-[#E8EEF8] dark:border-[#334155] dark:bg-[#1E293B] dark:text-[#F1F5F9]"
          >
            <Upload className="h-4 w-4" />
            Backup importieren
          </button>
        </div>
      </div>
    </div>
  );
}
