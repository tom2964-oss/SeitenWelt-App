import React from 'react';
import { ExternalLink, ShoppingBag, X } from 'lucide-react';

interface ShoppenFolderDialogProps {
  onOpenUrl: (url: string, title: string) => void;
  onDismiss: () => void;
}

const SHOPPEN_APPS = [
  {
    name: 'Amazon',
    subtitle: 'amazon.de im Browser laden',
    url: 'https://www.amazon.de',
    badge: 'A'
  },
  {
    name: 'Böttcher AG',
    subtitle: 'bueromarkt-ag.de direkt im Browser öffnen',
    url: 'https://www.bueromarkt-ag.de',
    badge: 'B'
  },
  {
    name: 'Temu',
    subtitle: 'temu.com im Browser laden',
    url: 'https://temu.com',
    badge: 'T'
  },
  {
    name: 'Klarna',
    subtitle: 'klarna.com im Browser laden',
    url: 'https://klarna.com',
    badge: 'K'
  },
  {
    name: 'AliExpress',
    subtitle: 'aliexpress.com im Browser laden',
    url: 'https://aliexpress.com',
    badge: 'AE'
  }
];

export function ShoppenFolderDialog({ onOpenUrl, onDismiss }: ShoppenFolderDialogProps) {
  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-4 backdrop-blur-xs"
      onClick={onDismiss}
    >
      <div
        className="w-full max-w-md rounded-3xl border border-[#CBD5E1] bg-white p-5 shadow-2xl dark:border-[#334155] dark:bg-[#11192E]"
        onClick={(e) => e.stopPropagation()}
      >
        <div className="mb-4 flex items-center justify-between">
          <div className="flex items-center gap-3">
            <div className="flex h-11 w-11 items-center justify-center rounded-2xl bg-[#FFEDD5] text-[#EA580C] dark:bg-[#5C230A] dark:text-[#FB923C]">
              <ShoppingBag className="h-6 w-6" />
            </div>
            <div>
              <h2 className="font-display text-lg font-bold text-[#0F172A] dark:text-[#F1F5F9]">
                Shoppen
              </h2>
              <p className="text-xs text-[#475569] dark:text-[#94A3B8]">
                Website direkt im Browser öffnen
              </p>
            </div>
          </div>
          <button
            type="button"
            onClick={onDismiss}
            aria-label="Schließen"
            className="flex h-9 w-9 items-center justify-center rounded-full text-[#475569] hover:bg-[#E8EEF8] dark:text-[#94A3B8] dark:hover:bg-[#1E293B]"
          >
            <X className="h-5 w-5" />
          </button>
        </div>

        <div className="space-y-2.5">
          {SHOPPEN_APPS.map((item) => (
            <button
              key={item.name}
              type="button"
              onClick={() => {
                onOpenUrl(item.url, item.name);
                onDismiss();
              }}
              className="flex w-full items-center gap-3.5 rounded-2xl border border-[#E2E8F0] bg-[#F6F8FC] p-3 text-left transition hover:border-[#EA580C]/50 hover:bg-[#FFEDD5]/50 dark:border-[#1E293B] dark:bg-[#1E293B]/60 dark:hover:bg-[#5C230A]/40"
            >
              <div className="font-display flex h-10 w-10 shrink-0 items-center justify-center rounded-xl bg-[#FFEDD5] text-sm font-bold text-[#9A3412] dark:bg-[#5C230A] dark:text-[#FB923C]">
                {item.badge}
              </div>
              <div className="min-w-0 flex-1">
                <p className="text-sm font-semibold text-[#0F172A] dark:text-[#F1F5F9]">
                  {item.name}
                </p>
                <p className="truncate text-xs text-[#475569] dark:text-[#94A3B8]">
                  {item.subtitle}
                </p>
              </div>
              <ExternalLink className="h-4 w-4 shrink-0 text-[#475569] dark:text-[#94A3B8]" />
            </button>
          ))}
        </div>

        <div className="mt-4 flex justify-end">
          <button
            type="button"
            onClick={onDismiss}
            className="rounded-xl px-4 py-2 text-sm font-semibold text-[#475569] hover:bg-[#E8EEF8] dark:text-[#94A3B8] dark:hover:bg-[#1E293B]"
          >
            Schließen
          </button>
        </div>
      </div>
    </div>
  );
}
