import React, { useMemo, useState } from 'react';
import { Globe, Pencil, Plus, Search, Star, Trash2 } from 'lucide-react';
import { BOOKMARK_CATEGORIES, Bookmark, BookmarkCategory } from '../types/seitenwelt';
import { useSeitenWelt } from '../state/SeitenWeltContext';
import { extractHost } from '../utils/url';

interface BookmarksScreenProps {
  onAddBookmark: () => void;
  onEditBookmark: (bookmark: Bookmark) => void;
}

export function BookmarksScreen({ onAddBookmark, onEditBookmark }: BookmarksScreenProps) {
  const { bookmarks, openUrlInBrowser, toggleBookmarkFavorite, deleteBookmark } = useSeitenWelt();
  const [searchQuery, setSearchQuery] = useState('');
  const [onlyFavorites, setOnlyFavorites] = useState(false);
  const [selectedCategory, setSelectedCategory] = useState<BookmarkCategory | null>(null);

  const filteredBookmarks = useMemo(() => {
    const q = searchQuery.trim().toLowerCase();
    return bookmarks.filter((bm) => {
      if (onlyFavorites && !bm.favorite) return false;
      if (selectedCategory && bm.category !== selectedCategory) return false;
      if (!q) return true;
      return (
        bm.title.toLowerCase().includes(q) ||
        bm.url.toLowerCase().includes(q) ||
        bm.note.toLowerCase().includes(q)
      );
    });
  }, [bookmarks, onlyFavorites, selectedCategory, searchQuery]);

  return (
    <div className="mx-auto w-full max-w-3xl space-y-4 px-4 py-4 pb-24 sm:px-6">
      {/* Header */}
      <div className="flex items-center justify-between gap-3">
        <div>
          <h1 className="font-display text-2xl font-bold text-[#0F172A] dark:text-[#F1F5F9]">
            Meine Lesezeichen
          </h1>
          <p className="text-xs text-[#475569] dark:text-[#94A3B8]">
            {bookmarks.length} gespeicherte Internetseiten
          </p>
        </div>

        <button
          type="button"
          onClick={onAddBookmark}
          className="inline-flex items-center gap-1.5 rounded-2xl bg-[#1D4ED8] px-4 py-2.5 text-xs font-semibold text-white shadow-sm transition hover:bg-[#1E40AF] dark:bg-[#93C5FD] dark:text-[#0A2463]"
        >
          <Plus className="h-4 w-4" />
          Seite speichern
        </button>
      </div>

      {/* Search */}
      <div className="relative">
        <Search className="pointer-events-none absolute top-1/2 left-3.5 h-4 w-4 -translate-y-1/2 text-[#475569] dark:text-[#94A3B8]" />
        <input
          type="text"
          value={searchQuery}
          onChange={(e) => setSearchQuery(e.target.value)}
          placeholder="Lesezeichen durchsuchen…"
          className="w-full rounded-2xl border border-[#CBD5E1] bg-white py-2.5 pr-4 pl-10 text-sm text-[#0F172A] outline-none focus:border-[#1D4ED8] dark:border-[#334155] dark:bg-[#11192E] dark:text-[#F1F5F9]"
        />
      </div>

      {/* Filter chips */}
      <div className="flex gap-2 overflow-x-auto pb-1">
        <button
          type="button"
          onClick={() => setOnlyFavorites((v) => !v)}
          className={`inline-flex shrink-0 items-center gap-1.5 rounded-xl border px-3 py-1.5 text-xs font-semibold transition ${
            onlyFavorites
              ? 'border-[#D97706] bg-[#FEF3C7] text-[#451A03] dark:bg-[#78350F] dark:text-[#FEF3C7]'
              : 'border-[#CBD5E1] bg-white text-[#475569] dark:border-[#334155] dark:bg-[#11192E] dark:text-[#94A3B8]'
          }`}
        >
          <Star className={`h-3.5 w-3.5 ${onlyFavorites ? 'fill-[#D97706] text-[#D97706]' : ''}`} />
          Favoriten
        </button>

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

      {/* Empty state or list */}
      {filteredBookmarks.length === 0 ? (
        <div className="flex flex-col items-center rounded-3xl border border-[#E2E8F0] bg-white p-6 text-center dark:border-[#1E293B] dark:bg-[#11192E]">
          <img
            src="/images/img_bookmarks_empty.jpg"
            alt="Illustration von schwebenden Browser-Lesezeichen"
            className="mb-4 h-40 w-full max-w-xs rounded-2xl object-cover"
          />
          <h3 className="font-display text-base font-bold text-[#0F172A] dark:text-[#F1F5F9]">
            Noch keine Lesezeichen
          </h3>
          <p className="mt-1 max-w-sm text-xs text-[#475569] dark:text-[#94A3B8]">
            Füge deine eigenen Internetseiten über das Plus-Symbol oder direkt beim Surfen hinzu.
          </p>
        </div>
      ) : (
        <div className="space-y-2.5">
          {filteredBookmarks.map((bm) => (
            <div
              key={bm.id}
              onClick={() => openUrlInBrowser(bm.url, bm.title)}
              className="flex cursor-pointer items-start gap-3 rounded-2xl border border-[#E2E8F0] bg-white p-3.5 transition hover:border-[#1D4ED8]/45 dark:border-[#1E293B] dark:bg-[#11192E]"
            >
              <div className="mt-0.5 flex h-10 w-10 shrink-0 items-center justify-center rounded-xl bg-[#E8EEF8] text-[#1D4ED8] dark:bg-[#1E293B] dark:text-[#93C5FD]">
                <Globe className="h-5 w-5" />
              </div>

              <div className="min-w-0 flex-1">
                <div className="flex items-center gap-2">
                  <h3 className="truncate text-sm font-bold text-[#0F172A] dark:text-[#F1F5F9]">
                    {bm.title}
                  </h3>
                  <span className="shrink-0 rounded-md bg-[#E8EEF8] px-2 py-0.5 text-[10px] font-semibold text-[#475569] dark:bg-[#1E293B] dark:text-[#94A3B8]">
                    {bm.category}
                  </span>
                </div>
                <p className="truncate text-xs text-[#1D4ED8] dark:text-[#93C5FD]">
                  {extractHost(bm.url)}
                </p>
                {bm.note && (
                  <p className="mt-1 line-clamp-2 text-xs text-[#475569] dark:text-[#94A3B8]">
                    {bm.note}
                  </p>
                )}
              </div>

              <div
                className="flex shrink-0 items-center gap-1"
                onClick={(e) => e.stopPropagation()}
              >
                <button
                  type="button"
                  onClick={() => toggleBookmarkFavorite(bm.id)}
                  aria-label="Favorit umschalten"
                  className="flex h-9 w-9 items-center justify-center rounded-xl text-[#475569] hover:bg-[#E8EEF8] dark:text-[#94A3B8] dark:hover:bg-[#1E293B]"
                >
                  <Star
                    className={`h-4 w-4 ${
                      bm.favorite ? 'fill-[#D97706] text-[#D97706]' : ''
                    }`}
                  />
                </button>
                <button
                  type="button"
                  onClick={() => onEditBookmark(bm)}
                  aria-label="Bearbeiten"
                  className="flex h-9 w-9 items-center justify-center rounded-xl text-[#475569] hover:bg-[#E8EEF8] dark:text-[#94A3B8] dark:hover:bg-[#1E293B]"
                >
                  <Pencil className="h-4 w-4" />
                </button>
                <button
                  type="button"
                  onClick={() => deleteBookmark(bm.id)}
                  aria-label="Löschen"
                  className="flex h-9 w-9 items-center justify-center rounded-xl text-[#DC2626] hover:bg-[#DC2626]/10"
                >
                  <Trash2 className="h-4 w-4" />
                </button>
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
