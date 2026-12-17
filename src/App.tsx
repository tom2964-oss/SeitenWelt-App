import React, { useState } from 'react';
import {
  Bookmark as BookmarkIcon,
  Calendar,
  ChevronDown,
  ChevronUp,
  Compass,
  FileText,
  Globe,
  Mail,
  Trophy,
  X
} from 'lucide-react';
import { AppDestination, Bookmark } from './types/seitenwelt';
import { SeitenWeltProvider, useSeitenWelt } from './state/SeitenWeltContext';
import { formatEuroAmount } from './utils/lottoEvaluator';
import { hasSafePin } from './utils/safePin';
import { DiscoverScreen } from './screens/DiscoverScreen';
import { BrowserScreen } from './screens/BrowserScreen';
import { BookmarksScreen } from './screens/BookmarksScreen';
import { CalendarScreen } from './screens/CalendarScreen';
import { MailScreen } from './screens/MailScreen';
import { LottoScreen } from './screens/LottoScreen';
import { NotebookScreen } from './screens/NotebookScreen';
import { NotizenScreen } from './screens/NotizenScreen';
import { SettingsScreen } from './screens/SettingsScreen';
import { BookmarkDialog } from './components/BookmarkDialog';
import { SafeFolderDialog, SafePinDialog, SafePinModalMode } from './components/SafeDialogs';
import { ShoppenFolderDialog } from './components/ShoppenFolderDialog';
import { TvFolderDialog } from './components/TvFolderDialog';
import { GoogleAccountDialog } from './components/GoogleAccountDialog';
import { AppLogoBadge } from './components/AppLogoBadge';

const NAV_ITEMS: Array<{
  dest: AppDestination;
  label: string;
  icon: React.ComponentType<{ className?: string }>;
}> = [
  { dest: AppDestination.DISCOVER, label: 'Entdecken', icon: Compass },
  { dest: AppDestination.BROWSER, label: 'Browser', icon: Globe },
  { dest: AppDestination.BOOKMARKS, label: 'Lesezeichen', icon: BookmarkIcon },
  { dest: AppDestination.CALENDAR, label: 'Kalender', icon: Calendar },
  { dest: AppDestination.MAIL, label: 'Mail', icon: Mail },
  { dest: AppDestination.NOTEBOOK, label: 'Notizbuch', icon: FileText }
];

function SeitenWeltShell() {
  const {
    currentDestination,
    navigateTo,
    showNotizenOverlay,
    setShowNotizenOverlay,
    autoWinMatches,
    toastMessage,
    dismissToast,
    showToast,
    addBookmark,
    updateBookmark,
    openUrlInBrowser,
    googleAccount,
    connectGoogleAccount,
    customLogoDataUrl,
    launcherIconVariant
  } = useSeitenWelt();

  // Collapsible mobile bottom bar (defaults to false, toggled via BottomNavToggleHandle)
  const [isBottomBarVisible, setIsBottomBarVisible] = useState(false);

  // Dialog states
  const [bookmarkModal, setBookmarkModal] = useState<{
    open: boolean;
    existing: Bookmark | null;
    initialUrl: string;
    initialTitle: string;
  }>({ open: false, existing: null, initialUrl: '', initialTitle: '' });

  const [safePinMode, setSafePinMode] = useState<SafePinModalMode | null>(null);
  const [showSafeFolder, setShowSafeFolder] = useState(false);
  const [showShoppenFolder, setShowShoppenFolder] = useState(false);
  const [showTvFolder, setShowTvFolder] = useState(false);
  const [showGoogleDialog, setShowGoogleDialog] = useState(false);

  const handleOpenSafe = () => {
    setSafePinMode(hasSafePin() ? 'UNLOCK' : 'SETUP');
  };

  if (showNotizenOverlay) {
    return <NotizenScreen onBack={() => setShowNotizenOverlay(false)} />;
  }

  const totalAutoWins = autoWinMatches.reduce(
    (sum, m) => sum + m.summary.totalEstimatedWinEuros,
    0
  );

  return (
    <div className="flex min-h-screen w-full bg-[#F6F8FC] text-[#0F172A] dark:bg-[#0B1120] dark:text-[#F1F5F9]">
      {/* Desktop Left Navigation Rail (>= 640px) */}
      <aside className="hidden w-20 shrink-0 flex-col items-center gap-2 border-r border-[#E2E8F0] bg-white py-5 sm:flex dark:border-[#1E293B] dark:bg-[#11192E]">
        <div className="mb-3 overflow-hidden rounded-2xl border border-[#CBD5E1] shadow-xs dark:border-[#334155]">
          <AppLogoBadge
            variant={launcherIconVariant}
            customLogoDataUrl={customLogoDataUrl}
            className="h-11 w-11 rounded-2xl"
          />
        </div>

        {NAV_ITEMS.map(({ dest, label, icon: Icon }) => {
          const active = currentDestination === dest;
          return (
            <button
              key={dest}
              type="button"
              onClick={() => navigateTo(dest)}
              className={`flex w-16 flex-col items-center gap-1 rounded-2xl py-2.5 text-[10px] font-semibold transition ${
                active
                  ? 'bg-[#DBEAFE] text-[#1D4ED8] dark:bg-[#1E3A8A] dark:text-[#93C5FD]'
                  : 'text-[#475569] hover:bg-[#F6F8FC] dark:text-[#94A3B8] dark:hover:bg-[#1E293B]'
              }`}
            >
              <Icon className="h-5 w-5" />
              <span className="truncate px-1">{label}</span>
            </button>
          );
        })}
      </aside>

      {/* Main Content Area */}
      <div className="relative flex min-w-0 flex-1 flex-col">
        {/* Pulsing Top Lotto Win Notification Banner */}
        {autoWinMatches.length > 0 && currentDestination !== AppDestination.LOTTO && (
          <button
            type="button"
            onClick={() => navigateTo(AppDestination.LOTTO)}
            className="mx-4 mt-3 flex items-center justify-between gap-3 rounded-2xl border border-[#22C55E] bg-gradient-to-r from-[#166534] to-[#059669] px-4 py-2.5 text-left text-white shadow-md sm:mx-6"
          >
            <div className="flex items-center gap-2.5">
              <Trophy className="h-5 w-5 shrink-0 animate-bounce text-[#FCD34D]" />
              <div>
                <p className="text-xs font-bold">
                  Glückwunsch! Du hast gewonnen – Hier tippen für Details
                </p>
                <p className="text-[11px] text-white/90">
                  {autoWinMatches.length} Schein(e) • {formatEuroAmount(totalAutoWins)}
                </p>
              </div>
            </div>
          </button>
        )}

        {/* Active Screen */}
        <main
          className="flex-1"
          onClick={() => {
            if (isBottomBarVisible) setIsBottomBarVisible(false);
          }}
        >
          {currentDestination === AppDestination.DISCOVER && (
            <DiscoverScreen
              onOpenBookmarkDialog={() =>
                setBookmarkModal({
                  open: true,
                  existing: null,
                  initialUrl: '',
                  initialTitle: ''
                })
              }
              onOpenGoogleAccountDialog={() => setShowGoogleDialog(true)}
              onOpenSafeFolder={handleOpenSafe}
              onOpenShoppenFolder={() => setShowShoppenFolder(true)}
              onOpenTvFolder={() => setShowTvFolder(true)}
            />
          )}

          {currentDestination === AppDestination.BROWSER && (
            <BrowserScreen
              onSaveCurrentBookmark={(url, title) =>
                setBookmarkModal({
                  open: true,
                  existing: null,
                  initialUrl: url,
                  initialTitle: title
                })
              }
            />
          )}

          {currentDestination === AppDestination.BOOKMARKS && (
            <BookmarksScreen
              onAddBookmark={() =>
                setBookmarkModal({
                  open: true,
                  existing: null,
                  initialUrl: '',
                  initialTitle: ''
                })
              }
              onEditBookmark={(bm) =>
                setBookmarkModal({
                  open: true,
                  existing: bm,
                  initialUrl: bm.url,
                  initialTitle: bm.title
                })
              }
            />
          )}

          {currentDestination === AppDestination.CALENDAR && <CalendarScreen />}
          {currentDestination === AppDestination.MAIL && <MailScreen />}
          {currentDestination === AppDestination.LOTTO && <LottoScreen />}
          {currentDestination === AppDestination.NOTEBOOK && <NotebookScreen />}
          {currentDestination === AppDestination.SETTINGS && (
            <SettingsScreen onOpenGoogleAccountDialog={() => setShowGoogleDialog(true)} />
          )}
        </main>

        {/* Mobile Floating BottomNavToggleHandle (< 640px) */}
        <div className="fixed inset-x-0 bottom-3 z-40 flex flex-col items-center px-3 sm:hidden">
          {!isBottomBarVisible ? (
            <button
              type="button"
              onClick={() => setIsBottomBarVisible(true)}
              aria-label="Navigationsleiste einblenden"
              className="flex items-center gap-1.5 rounded-full border border-[#CBD5E1] bg-white/95 px-4 py-2 text-xs font-semibold text-[#0F172A] shadow-lg backdrop-blur-md dark:border-[#334155] dark:bg-[#11192E]/95 dark:text-[#F1F5F9]"
            >
              <ChevronUp className="h-4 w-4 text-[#1D4ED8] dark:text-[#93C5FD]" />
              <span>Menü</span>
            </button>
          ) : (
            <div className="w-full max-w-md rounded-3xl border border-[#CBD5E1] bg-white/95 p-2 shadow-2xl backdrop-blur-md dark:border-[#334155] dark:bg-[#11192E]/95">
              <div className="mb-1 flex justify-center">
                <button
                  type="button"
                  onClick={() => setIsBottomBarVisible(false)}
                  aria-label="Navigationsleiste ausblenden"
                  className="flex h-6 w-14 items-center justify-center rounded-full text-[#475569] hover:bg-[#E8EEF8] dark:text-[#94A3B8]"
                >
                  <ChevronDown className="h-4 w-4" />
                </button>
              </div>
              <div className="grid grid-cols-6 gap-1">
                {NAV_ITEMS.map(({ dest, label, icon: Icon }) => {
                  const active = currentDestination === dest;
                  return (
                    <button
                      key={dest}
                      type="button"
                      onClick={() => {
                        navigateTo(dest);
                        setIsBottomBarVisible(false);
                      }}
                      className={`flex flex-col items-center gap-0.5 rounded-2xl py-2 text-[10px] font-semibold transition ${
                        active
                          ? 'bg-[#DBEAFE] text-[#1D4ED8] dark:bg-[#1E3A8A] dark:text-[#93C5FD]'
                          : 'text-[#475569] dark:text-[#94A3B8]'
                      }`}
                    >
                      <Icon className="h-4.5 w-4.5" />
                      <span className="max-w-full truncate px-0.5">{label}</span>
                    </button>
                  );
                })}
              </div>
            </div>
          )}
        </div>
      </div>

      {/* Toast Notification */}
      {toastMessage && (
        <div className="fixed right-4 bottom-16 z-50 flex max-w-sm items-center gap-2.5 rounded-2xl border border-[#334155] bg-[#0F172A] px-4 py-3 text-xs font-semibold text-white shadow-xl sm:bottom-5">
          <span className="flex-1">{toastMessage}</span>
          <button
            type="button"
            onClick={dismissToast}
            className="rounded-full p-0.5 text-white/70 hover:text-white"
          >
            <X className="h-3.5 w-3.5" />
          </button>
        </div>
      )}

      {/* Modals */}
      {bookmarkModal.open && (
        <BookmarkDialog
          existing={bookmarkModal.existing}
          initialUrl={bookmarkModal.initialUrl}
          initialTitle={bookmarkModal.initialTitle}
          onSave={(data) =>
            bookmarkModal.existing
              ? updateBookmark(bookmarkModal.existing.id, data)
              : addBookmark(data)
          }
          onDismiss={() =>
            setBookmarkModal({
              open: false,
              existing: null,
              initialUrl: '',
              initialTitle: ''
            })
          }
        />
      )}

      {safePinMode && (
        <SafePinDialog
          mode={safePinMode}
          onSuccess={() => {
            if (safePinMode === 'SETUP') {
              showToast('Safe-PIN gespeichert');
            } else if (safePinMode === 'CHANGE') {
              showToast('Safe-PIN geändert');
            }
            setSafePinMode(null);
            setShowSafeFolder(true);
          }}
          onDismiss={() => setSafePinMode(null)}
        />
      )}

      {showSafeFolder && (
        <SafeFolderDialog
          onOpenUrl={openUrlInBrowser}
          onChangePin={() => {
            setShowSafeFolder(false);
            setSafePinMode('CHANGE');
          }}
          onDismiss={() => setShowSafeFolder(false)}
        />
      )}

      {showShoppenFolder && (
        <ShoppenFolderDialog
          onOpenUrl={openUrlInBrowser}
          onDismiss={() => setShowShoppenFolder(false)}
        />
      )}

      {showTvFolder && (
        <TvFolderDialog
          onOpenUrl={openUrlInBrowser}
          onDismiss={() => setShowTvFolder(false)}
        />
      )}

      {showGoogleDialog && (
        <GoogleAccountDialog
          initialEmail={googleAccount.email}
          initialName={googleAccount.displayName}
          onConnect={connectGoogleAccount}
          onDismiss={() => setShowGoogleDialog(false)}
        />
      )}
    </div>
  );
}

export default function App() {
  return (
    <SeitenWeltProvider>
      <SeitenWeltShell />
    </SeitenWeltProvider>
  );
}
