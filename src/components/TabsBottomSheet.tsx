import React from 'react';
import { Globe, Plus, X } from 'lucide-react';
import { BrowserTab } from '../types/seitenwelt';
import { extractHost } from '../utils/url';

interface TabsBottomSheetProps {
  tabs: BrowserTab[];
  activeTabId: string;
  onSelectTab: (id: string) => void;
  onCloseTab: (id: string) => void;
  onNewTab: () => void;
  onDismiss: () => void;
}

export function TabsBottomSheet({
  tabs,
  activeTabId,
  onSelectTab,
  onCloseTab,
  onNewTab,
  onDismiss
}: TabsBottomSheetProps) {
  return (
    <div
      className="fixed inset-0 z-50 flex items-end justify-center bg-black/50 backdrop-blur-xs sm:items-center sm:p-4"
      onClick={onDismiss}
    >
      <div
        className="w-full max-w-lg rounded-t-3xl border border-[#CBD5E1] bg-white p-5 shadow-2xl sm:rounded-3xl dark:border-[#334155] dark:bg-[#11192E]"
        onClick={(e) => e.stopPropagation()}
      >
        <div className="mb-4 flex items-center justify-between">
          <h3 className="font-display text-lg font-bold text-[#0F172A] dark:text-[#F1F5F9]">
            Offene Tabs ({tabs.length})
          </h3>
          <div className="flex items-center gap-2">
            <button
              type="button"
              onClick={() => {
                onNewTab();
                onDismiss();
              }}
              className="inline-flex items-center gap-1.5 rounded-xl bg-[#1D4ED8] px-3.5 py-2 text-xs font-semibold text-white hover:bg-[#1E40AF] dark:bg-[#93C5FD] dark:text-[#0A2463]"
            >
              <Plus className="h-4 w-4" />
              Neuer Tab
            </button>
            <button
              type="button"
              onClick={onDismiss}
              className="flex h-9 w-9 items-center justify-center rounded-full text-[#475569] hover:bg-[#E8EEF8] dark:text-[#94A3B8] dark:hover:bg-[#1E293B]"
              aria-label="Schließen"
            >
              <X className="h-5 w-5" />
            </button>
          </div>
        </div>

        <div className="max-h-80 space-y-2 overflow-y-auto pr-1">
          {tabs.map((tab) => {
            const isActive = tab.id === activeTabId;
            return (
              <div
                key={tab.id}
                onClick={() => {
                  onSelectTab(tab.id);
                  onDismiss();
                }}
                className={`flex cursor-pointer items-center gap-3 rounded-2xl border p-3 transition ${
                  isActive
                    ? 'border-[#1D4ED8] bg-[#DBEAFE]/60 dark:border-[#93C5FD] dark:bg-[#1E3A8A]/50'
                    : 'border-[#E2E8F0] bg-[#F6F8FC] hover:bg-[#E8EEF8] dark:border-[#1E293B] dark:bg-[#1E293B]/60'
                }`}
              >
                <div className="flex h-10 w-10 shrink-0 items-center justify-center rounded-xl bg-white text-[#1D4ED8] shadow-xs dark:bg-[#0B1120] dark:text-[#93C5FD]">
                  <Globe className="h-5 w-5" />
                </div>
                <div className="min-w-0 flex-1">
                  <p className="truncate text-sm font-semibold text-[#0F172A] dark:text-[#F1F5F9]">
                    {tab.title || 'Neuer Tab'}
                  </p>
                  <p className="truncate text-xs text-[#475569] dark:text-[#94A3B8]">
                    {tab.url ? extractHost(tab.url) : 'Leerer Tab'}
                  </p>
                </div>
                <button
                  type="button"
                  onClick={(e) => {
                    e.stopPropagation();
                    onCloseTab(tab.id);
                  }}
                  className="flex h-9 w-9 shrink-0 items-center justify-center rounded-full text-[#475569] hover:bg-white/80 hover:text-[#DC2626] dark:text-[#94A3B8] dark:hover:bg-[#0B1120]"
                  aria-label="Tab schließen"
                >
                  <X className="h-4 w-4" />
                </button>
              </div>
            );
          })}
        </div>
      </div>
    </div>
  );
}
