import React, { useState } from 'react';
import { X } from 'lucide-react';
import {
  CALENDAR_EDITOR_CATEGORIES,
  CALENDAR_REMINDER_OPTIONS,
  CalendarEvent
} from '../types/seitenwelt';
import { LottoDateUtils } from '../utils/lottoEvaluator';

interface CalendarEventEditorDialogProps {
  existing?: CalendarEvent | null;
  defaultDateIso?: string;
  onSave: (ev: Omit<CalendarEvent, 'id'>, existingId?: string) => void;
  onDismiss: () => void;
}

export function CalendarEventEditorDialog({
  existing,
  defaultDateIso,
  onSave,
  onDismiss
}: CalendarEventEditorDialogProps) {
  const fallbackIso = defaultDateIso || LottoDateUtils.todayIso();

  const [title, setTitle] = useState(existing?.title ?? '');
  const [dateIso, setDateIso] = useState(existing?.startIso ?? fallbackIso);
  const [isAllDay, setIsAllDay] = useState(existing?.isAllDay ?? false);
  const [startTime, setStartTime] = useState(existing?.startTime ?? '09:00');
  const [endTime, setEndTime] = useState(existing?.endTime ?? '10:00');
  const [location, setLocation] = useState(existing?.location ?? '');
  const [description, setDescription] = useState(existing?.description ?? '');
  const [colorId, setColorId] = useState<string | null>(existing?.colorId ?? null);
  const [reminderMinutes, setReminderMinutes] = useState<number | null>(
    existing?.reminderMinutes ?? null
  );
  const [error, setError] = useState<string | null>(null);

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    const cleanTitle = title.trim().slice(0, 200);
    if (!cleanTitle) {
      setError('Bitte gib einen Termintitel ein (max. 200 Zeichen).');
      return;
    }
    if (!isAllDay && endTime <= startTime) {
      setError('Die Endzeit muss nach der Startzeit liegen.');
      return;
    }
    onSave(
      {
        title: cleanTitle,
        description: description.trim(),
        location: location.trim(),
        startIso: dateIso,
        endIso: dateIso,
        startTime: isAllDay ? '00:00' : startTime,
        endTime: isAllDay ? '23:59' : endTime,
        isAllDay,
        colorId,
        reminderMinutes
      },
      existing?.id
    );
    onDismiss();
  };

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-4 backdrop-blur-xs"
      onClick={onDismiss}
    >
      <div
        className="max-h-[90vh] w-full max-w-md overflow-y-auto rounded-3xl border border-[#CBD5E1] bg-white p-5 shadow-2xl dark:border-[#334155] dark:bg-[#11192E]"
        onClick={(e) => e.stopPropagation()}
      >
        <div className="mb-4 flex items-center justify-between">
          <h2 className="font-display text-lg font-bold text-[#0F172A] dark:text-[#F1F5F9]">
            {existing ? 'Termin bearbeiten' : 'Neuer Termin'}
          </h2>
          <button
            type="button"
            onClick={onDismiss}
            className="flex h-8 w-8 items-center justify-center rounded-full text-[#475569] hover:bg-[#E8EEF8]"
          >
            <X className="h-4.5 w-4.5" />
          </button>
        </div>

        <form onSubmit={handleSubmit} className="space-y-3.5">
          <div>
            <label className="mb-1 block text-xs font-semibold text-[#475569] dark:text-[#94A3B8]">
              Titel
            </label>
            <input
              type="text"
              value={title}
              onChange={(e) => {
                setTitle(e.target.value);
                setError(null);
              }}
              placeholder="z. B. Projektbesprechung"
              className="w-full rounded-xl border border-[#CBD5E1] bg-[#F6F8FC] px-3.5 py-2.5 text-sm text-[#0F172A] outline-none focus:border-[#1A73E8] dark:border-[#334155] dark:bg-[#0B1120] dark:text-[#F1F5F9]"
            />
          </div>

          <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
            <div>
              <label className="mb-1 block text-xs font-semibold text-[#475569] dark:text-[#94A3B8]">
                Datum
              </label>
              <input
                type="date"
                value={dateIso}
                onChange={(e) => setDateIso(e.target.value)}
                className="font-mono-num w-full rounded-xl border border-[#CBD5E1] bg-[#F6F8FC] px-3 py-2 text-xs text-[#0F172A] dark:border-[#334155] dark:bg-[#0B1120] dark:text-[#F1F5F9]"
              />
            </div>

            <div className="flex items-end pb-1">
              <label className="flex cursor-pointer items-center gap-2 text-xs font-semibold text-[#0F172A] dark:text-[#F1F5F9]">
                <input
                  type="checkbox"
                  checked={isAllDay}
                  onChange={(e) => setIsAllDay(e.target.checked)}
                  className="h-4 w-4 rounded accent-[#1A73E8]"
                />
                Ganztägiger Termin
              </label>
            </div>
          </div>

          {!isAllDay && (
            <div className="grid grid-cols-2 gap-3">
              <div>
                <label className="mb-1 block text-xs font-semibold text-[#475569] dark:text-[#94A3B8]">
                  Beginn
                </label>
                <input
                  type="time"
                  value={startTime}
                  onChange={(e) => {
                    setStartTime(e.target.value);
                    setError(null);
                  }}
                  className="font-mono-num w-full rounded-xl border border-[#CBD5E1] bg-[#F6F8FC] px-3 py-2 text-xs text-[#0F172A] dark:border-[#334155] dark:bg-[#0B1120] dark:text-[#F1F5F9]"
                />
              </div>
              <div>
                <label className="mb-1 block text-xs font-semibold text-[#475569] dark:text-[#94A3B8]">
                  Ende
                </label>
                <input
                  type="time"
                  value={endTime}
                  onChange={(e) => {
                    setEndTime(e.target.value);
                    setError(null);
                  }}
                  className="font-mono-num w-full rounded-xl border border-[#CBD5E1] bg-[#F6F8FC] px-3 py-2 text-xs text-[#0F172A] dark:border-[#334155] dark:bg-[#0B1120] dark:text-[#F1F5F9]"
                />
              </div>
            </div>
          )}

          <div>
            <label className="mb-1 block text-xs font-semibold text-[#475569] dark:text-[#94A3B8]">
              Ort (optional)
            </label>
            <input
              type="text"
              value={location}
              onChange={(e) => setLocation(e.target.value)}
              placeholder="z. B. Büro oder Videocall"
              className="w-full rounded-xl border border-[#CBD5E1] bg-[#F6F8FC] px-3.5 py-2 text-xs text-[#0F172A] dark:border-[#334155] dark:bg-[#0B1120] dark:text-[#F1F5F9]"
            />
          </div>

          <div>
            <label className="mb-1 block text-xs font-semibold text-[#475569] dark:text-[#94A3B8]">
              Beschreibung (optional)
            </label>
            <textarea
              value={description}
              onChange={(e) => setDescription(e.target.value)}
              rows={2}
              placeholder="Notizen zum Termin…"
              className="w-full resize-none rounded-xl border border-[#CBD5E1] bg-[#F6F8FC] px-3.5 py-2 text-xs text-[#0F172A] dark:border-[#334155] dark:bg-[#0B1120] dark:text-[#F1F5F9]"
            />
          </div>

          <div>
            <label className="mb-1.5 block text-xs font-semibold text-[#475569] dark:text-[#94A3B8]">
              Farbkategorie
            </label>
            <div className="flex flex-wrap gap-1.5">
              {CALENDAR_EDITOR_CATEGORIES.map((cat) => {
                const selected = colorId === cat.colorId;
                return (
                  <button
                    key={cat.label}
                    type="button"
                    onClick={() => setColorId(cat.colorId)}
                    className={`inline-flex items-center gap-1.5 rounded-xl border px-2.5 py-1 text-xs font-semibold ${
                      selected
                        ? 'border-[#0F172A] bg-[#E8EEF8] text-[#0F172A] dark:border-white dark:bg-[#1E293B] dark:text-white'
                        : 'border-[#E2E8F0] bg-[#F6F8FC] text-[#475569] dark:border-[#1E293B] dark:bg-[#0B1120] dark:text-[#94A3B8]'
                    }`}
                  >
                    <span
                      className="h-2.5 w-2.5 rounded-full"
                      style={{ backgroundColor: cat.hex }}
                    />
                    {cat.label}
                  </button>
                );
              })}
            </div>
          </div>

          <div>
            <label className="mb-1.5 block text-xs font-semibold text-[#475569] dark:text-[#94A3B8]">
              Erinnerung
            </label>
            <select
              value={reminderMinutes ?? ''}
              onChange={(e) =>
                setReminderMinutes(e.target.value ? Number(e.target.value) : null)
              }
              className="w-full rounded-xl border border-[#CBD5E1] bg-[#F6F8FC] px-3 py-2 text-xs text-[#0F172A] dark:border-[#334155] dark:bg-[#0B1120] dark:text-[#F1F5F9]"
            >
              {CALENDAR_REMINDER_OPTIONS.map((opt) => (
                <option key={opt.label} value={opt.minutes ?? ''}>
                  {opt.label}
                </option>
              ))}
            </select>
          </div>

          {error && (
            <p className="rounded-xl bg-[#DC2626]/10 px-3 py-2 text-xs text-[#DC2626]">
              {error}
            </p>
          )}

          <div className="flex justify-end gap-2 pt-2">
            <button
              type="button"
              onClick={onDismiss}
              className="rounded-xl px-4 py-2 text-xs font-semibold text-[#475569]"
            >
              Abbrechen
            </button>
            <button
              type="submit"
              className="rounded-xl bg-[#1A73E8] px-5 py-2 text-xs font-semibold text-white hover:bg-[#1557B0]"
            >
              {existing ? 'Änderungen speichern' : 'Erstellen'}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
