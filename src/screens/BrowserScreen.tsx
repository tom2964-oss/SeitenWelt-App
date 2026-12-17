import React, { useEffect, useState } from 'react';
import {
  ArrowLeft,
  ArrowRight,
  ExternalLink,
  Globe,
  Home,
  Lock,
  Monitor,
  MoreVertical,
  RotateCw,
  Share2,
  ShieldAlert,
  Star
} from 'lucide-react';
import { AppDestination } from '../types/seitenwelt';
import { useSeitenWelt } from '../state/SeitenWeltContext';
import { isHttpsUrl } from '../utils/url';
import { TabsBottomSheet } from '../components/TabsBottomSheet';

interface BrowserScreenProps {
  onSaveCurrentBookmark: (url: string, title: string) => void;
}

export function BrowserScreen({ onSaveCurrentBookmark }: BrowserScreenProps) {
  const {
    tabs,
    activeTabId,
    activeTab,
    bookmarks,
    openUrlInBrowser,
    openNewTab,
    selectTab,
    closeTab,
    goBackInTab,
    goForwardInTab,
    reloadTab,
    toggleTabDesktopMode,
    navigateTo,
    showToast
  } = useSeitenWelt();

  const [urlInput, setUrlInput] = useState(activeTab.url);
  const [showTabsSheet, setShowTabsSheet] = useState(false);
  const [showMenu, setShowMenu] = useState(false);

  useEffect(() => {
    setUrlInput(activeTab.url);
  }, [activeTab.id, activeTab.url]);

  const isBookmarked = Boolean(
    activeTab.url &&
      bookmarks.some((b) => b.url.trim().toLowerCase() === activeTab.url.trim().toLowerCase())
  );

  const canGoBack = activeTab.historyIndex > 0;
  const canGoForward =
    activeTab.historyIndex >= 0 && activeTab.historyIndex < activeTab.history.length - 1;
  const secure = activeTab.url ? isHttpsUrl(activeTab.url) : true;

  const handleUrlSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!urlInput.trim()) return;
    openUrlInBrowser(urlInput, null);
  };

  const handleShare = async () => {
    setShowMenu(false);
    if (!activeTab.url) return;
    try {
      if (navigator.share) {
        await navigator.share({ title: activeTab.title, url: activeTab.url });
      } else if (navigator.clipboard) {
        await navigator.clipboard.writeText(activeTab.url);
        showToast('Link in Zwischenablage kopiert');
      }
    } catch {
      // User cancelled share
    }
  };

  return (
    <div className="flex h-full min-h-[calc(100vh-2rem)] flex-col bg-[#F6F8FC] dark:bg-[#0B1120]">
      {/* Browser Top Toolbar */}
      <div className="relative z-20 border-b border-[#E2E8F0] bg-white px-3 py-2.5 shadow-xs dark:border-[#1E293B] dark:bg-[#11192E]">
        <div className="mx-auto flex max-w-5xl flex-wrap items-center gap-1.5 sm:flex-nowrap">
          {/* Navigation buttons */}
          <div className="flex items-center gap-0.5">
            <button
              type="button"
              onClick={goBackInTab}
              disabled={!canGoBack}
              aria-label="Zurück"
              className="flex h-9 w-9 items-center justify-center rounded-xl text-[#0F172A] transition hover:bg-[#E8EEF8] disabled:opacity-35 dark:text-[#F1F5F9] dark:hover:bg-[#1E293B]"
            >
              <ArrowLeft className="h-4.5 w-4.5" />
            </button>
            <button
              type="button"
              onClick={goForwardInTab}
              disabled={!canGoForward}
              aria-label="Vorwärts"
              className="flex h-9 w-9 items-center justify-center rounded-xl text-[#0F172A] transition hover:bg-[#E8EEF8] disabled:opacity-35 dark:text-[#F1F5F9] dark:hover:bg-[#1E293B]"
            >
              <ArrowRight className="h-4.5 w-4.5" />
            </button>
            <button
              type="button"
              onClick={reloadTab}
              disabled={!activeTab.url}
              aria-label="Neu laden"
              className="flex h-9 w-9 items-center justify-center rounded-xl text-[#0F172A] transition hover:bg-[#E8EEF8] disabled:opacity-35 dark:text-[#F1F5F9] dark:hover:bg-[#1E293B]"
            >
              <RotateCw className={`h-4 w-4 ${activeTab.isLoading ? 'animate-spin' : ''}`} />
            </button>
            <button
              type="button"
              onClick={() => navigateTo(AppDestination.DISCOVER)}
              aria-label="Zur Startseite"
              className="flex h-9 w-9 items-center justify-center rounded-xl text-[#0F172A] transition hover:bg-[#E8EEF8] dark:text-[#F1F5F9] dark:hover:bg-[#1E293B]"
            >
              <Home className="h-4.5 w-4.5" />
            </button>
          </div>

          {/* URL Omnibox */}
          <form onSubmit={handleUrlSubmit} className="relative flex min-w-[160px] flex-1 items-center">
            <span className="pointer-events-none absolute left-3 flex items-center">
              {secure ? (
                <Lock className="h-3.5 w-3.5 text-[#059669]" />
              ) : (
                <ShieldAlert className="h-3.5 w-3.5 text-[#D97706]" />
              )}
            </span>
            <input
              type="text"
              value={urlInput}
              onChange={(e) => setUrlInput(e.target.value)}
              placeholder="Adresse oder Suchbegriff"
              className="w-full rounded-xl border border-[#CBD5E1] bg-[#F6F8FC] py-2 pr-3 pl-8 text-xs font-medium text-[#0F172A] outline-none focus:border-[#1D4ED8] dark:border-[#334155] dark:bg-[#0B1120] dark:text-[#F1F5F9] dark:focus:border-[#93C5FD]"
            />
          </form>

          {/* Actions: Tabs, Bookmark, More */}
          <div className="flex items-center gap-1">
            <button
              type="button"
              onClick={() => setShowTabsSheet(true)}
              aria-label="Tabs anzeigen"
              className="font-mono-num flex h-9 min-w-[36px] items-center justify-center rounded-xl border border-[#CBD5E1] bg-[#F6F8FC] px-2 text-xs font-bold text-[#0F172A] hover:bg-[#E8EEF8] dark:border-[#334155] dark:bg-[#0B1120] dark:text-[#F1F5F9]"
            >
              {tabs.length}
            </button>

            <button
              type="button"
              onClick={() => {
                if (!activeTab.url) return;
                if (isBookmarked) {
                  showToast('Diese Seite ist bereits gespeichert');
                } else {
                  onSaveCurrentBookmark(activeTab.url, activeTab.title);
                }
              }}
              disabled={!activeTab.url}
              aria-label="Lesezeichen speichern"
              className="flex h-9 w-9 items-center justify-center rounded-xl text-[#475569] hover:bg-[#E8EEF8] disabled:opacity-35 dark:text-[#94A3B8] dark:hover:bg-[#1E293B]"
            >
              <Star
                className={`h-4.5 w-4.5 ${
                  isBookmarked ? 'fill-[#D97706] text-[#D97706]' : ''
                }`}
              />
            </button>

            <div className="relative">
              <button
                type="button"
                onClick={() => setShowMenu((v) => !v)}
                aria-label="Weitere Optionen"
                className="flex h-9 w-9 items-center justify-center rounded-xl text-[#475569] hover:bg-[#E8EEF8] dark:text-[#94A3B8] dark:hover:bg-[#1E293B]"
              >
                <MoreVertical className="h-4.5 w-4.5" />
              </button>

              {showMenu && (
                <div
                  className="absolute top-11 right-0 z-30 w-56 rounded-2xl border border-[#CBD5E1] bg-white p-1.5 shadow-xl dark:border-[#334155] dark:bg-[#11192E]"
                  onMouseLeave={() => setShowMenu(false)}
                >
                  <button
                    type="button"
                    onClick={() => {
                      toggleTabDesktopMode();
                      setShowMenu(false);
                    }}
                    className="flex w-full items-center justify-between rounded-xl px-3 py-2 text-xs font-medium text-[#0F172A] hover:bg-[#E8EEF8] dark:text-[#F1F5F9] dark:hover:bg-[#1E293B]"
                  >
                    <span className="flex items-center gap-2">
                      <Monitor className="h-4 w-4" />
                      Desktop-Webseite
                    </span>
                    <span className="text-[11px] font-bold text-[#1D4ED8] dark:text-[#93C5FD]">
                      {activeTab.isDesktopMode ? 'AN' : 'AUS'}
                    </span>
                  </button>

                  {activeTab.url && (
                    <>
                      <button
                        type="button"
                        onClick={() => void handleShare()}
                        className="flex w-full items-center gap-2 rounded-xl px-3 py-2 text-xs font-medium text-[#0F172A] hover:bg-[#E8EEF8] dark:text-[#F1F5F9] dark:hover:bg-[#1E293B]"
                      >
                        <Share2 className="h-4 w-4" />
                        Link teilen
                      </button>

                      <a
                        href={activeTab.url}
                        target="_blank"
                        rel="noopener noreferrer"
                        onClick={() => setShowMenu(false)}
                        className="flex w-full items-center gap-2 rounded-xl px-3 py-2 text-xs font-medium text-[#0F172A] hover:bg-[#E8EEF8] dark:text-[#F1F5F9] dark:hover:bg-[#1E293B]"
                      >
                        <ExternalLink className="h-4 w-4" />
                        In externer App öffnen
                      </a>
                    </>
                  )}
                </div>
              )}
            </div>
          </div>
        </div>
      </div>

      {/* Browser Viewport */}
      {!activeTab.url ? (
        <div className="flex flex-1 flex-col items-center justify-center px-6 py-12 text-center">
          <div className="mb-4 flex h-16 w-16 items-center justify-center rounded-3xl bg-[#DBEAFE] text-[#1D4ED8] dark:bg-[#1E3A8A] dark:text-[#93C5FD]">
            <Globe className="h-8 w-8" />
          </div>
          <h2 className="font-display text-xl font-bold text-[#0F172A] dark:text-[#F1F5F9]">
            Neuer Tab
          </h2>
          <p className="mt-1.5 max-w-sm text-sm text-[#475569] dark:text-[#94A3B8]">
            Gib oben eine Webadresse oder einen Suchbegriff ein, um eine Seite zu laden.
          </p>
        </div>
      ) : (
        <div className="flex flex-1 flex-col overflow-hidden">
          <div className="flex items-center justify-between gap-2 border-b border-[#E2E8F0] bg-[#E8EEF8]/70 px-3 py-1.5 text-[11px] text-[#475569] dark:border-[#1E293B] dark:bg-[#1E293B]/60 dark:text-[#94A3B8]">
            <span className="truncate">
              Vorschau: <strong className="text-[#0F172A] dark:text-[#F1F5F9]">{activeTab.url}</strong>
            </span>
            <a
              href={activeTab.url}
              target="_blank"
              rel="noopener noreferrer"
              className="inline-flex shrink-0 items-center gap-1 rounded-lg bg-white px-2.5 py-1 font-semibold text-[#1D4ED8] shadow-xs hover:bg-[#DBEAFE] dark:bg-[#11192E] dark:text-[#93C5FD]"
            >
              In neuem Tab öffnen
              <ExternalLink className="h-3 w-3" />
            </a>
          </div>

          <div className="relative flex-1 bg-white">
            <iframe
              key={`${activeTab.id}-${activeTab.url}-${activeTab.isDesktopMode ? 'd' : 'm'}`}
              src={activeTab.url}
              title={activeTab.title}
              className="h-full min-h-[65vh] w-full border-0"
              sandbox="allow-same-origin allow-scripts allow-forms allow-popups"
            />
          </div>
        </div>
      )}

      {showTabsSheet && (
        <TabsBottomSheet
          tabs={tabs}
          activeTabId={activeTabId}
          onSelectTab={selectTab}
          onCloseTab={closeTab}
          onNewTab={openNewTab}
          onDismiss={() => setShowTabsSheet(false)}
        />
      )}
    </div>
  );
}
