import React, { useMemo, useState } from 'react';
import {
  Calendar as CalendarIcon,
  ChevronLeft,
  ChevronRight,
  Clock,
  ExternalLink,
  MapPin,
  Pencil,
  Plus,
  Trash2
} from 'lucide-react';
import {
  CALENDAR_COLOR_PALETTE,
  CalendarEvent,
  CalendarViewMode
} from '../types/seitenwelt';
import { useSeitenWelt } from '../state/SeitenWeltContext';
import { LottoDateUtils } from '../utils/lottoEvaluator';
import { CalendarEventEditorDialog } from '../components/CalendarEventEditorDialog';

function addDaysIso(iso: string, delta: number): string {
  const [y, m, d] = iso.split('-').map(Number);
  const dt = new Date(y, (m || 1) - 1, d || 1);
  dt.setDate(dt.getDate() + delta);
  return `${dt.getFullYear()}-${String(dt.getMonth() + 1).padStart(2, '0')}-${String(
    dt.getDate()
  ).padStart(2, '0')}`;
}

function getMonthGrid(iso: string): Array<{ iso: string; inMonth: boolean; dayNum: number }> {
  const [y, m] = iso.split('-').map(Number);
  const first = new Date(y, (m || 1) - 1, 1);
  const mondayIdx = (first.getDay() + 6) % 7; // Mon = 0 .. Sun = 6
  const startDt = new Date(y, (m || 1) - 1, 1 - mondayIdx);
  const cells: Array<{ iso: string; inMonth: boolean; dayNum: number }> = [];

  for (let i = 0; i < 42; i++) {
    const dt = new Date(startDt.getFullYear(), startDt.getMonth(), startDt.getDate() + i);
    const cellIso = `${dt.getFullYear()}-${String(dt.getMonth() + 1).padStart(2, '0')}-${String(
      dt.getDate()
    ).padStart(2, '0')}`;
    cells.push({
      iso: cellIso,
      inMonth: dt.getMonth() === (m || 1) - 1,
      dayNum: dt.getDate()
    });
  }
  return cells;
}

function getWeekDays(iso: string): string[] {
  const [y, m, d] = iso.split('-').map(Number);
  const dt = new Date(y, (m || 1) - 1, d || 1);
  const mondayIdx = (dt.getDay() + 6) % 7;
  const start = addDaysIso(iso, -mondayIdx);
  return Array.from({ length: 7 }, (_, i) => addDaysIso(start, i));
}

export function CalendarScreen() {
  const {
    isCalendarConnected,
    connectCalendar,
    calendarViewMode,
    setCalendarViewMode,
    selectedDateIso,
    setSelectedDateIso,
    calendarEvents,
    createCalendarEvent,
    updateCalendarEvent,
    deleteCalendarEvent,
    openUrlInBrowser
  } = useSeitenWelt();

  const [editorOpen, setEditorOpen] = useState(false);
  const [editingEvent, setEditingEvent] = useState<CalendarEvent | null>(null);

  const todayIso = LottoDateUtils.todayIso();

  const selectedMonthLabel = useMemo(() => {
    const [y, m, d] = selectedDateIso.split('-').map(Number);
    return new Date(y, (m || 1) - 1, d || 1).toLocaleDateString('de-DE', {
      month: 'long',
      year: 'numeric'
    });
  }, [selectedDateIso]);

  const monthCells = useMemo(() => getMonthGrid(selectedDateIso), [selectedDateIso]);
  const weekDays = useMemo(() => getWeekDays(selectedDateIso), [selectedDateIso]);

  const eventsByDay = useMemo(() => {
    const map: Record<string, CalendarEvent[]> = {};
    for (const ev of calendarEvents) {
      if (!map[ev.startIso]) map[ev.startIso] = [];
      map[ev.startIso].push(ev);
    }
    for (const k of Object.keys(map)) {
      map[k].sort((a, b) => a.startTime.localeCompare(b.startTime));
    }
    return map;
  }, [calendarEvents]);

  const visibleEvents = useMemo(() => {
    if (calendarViewMode === CalendarViewMode.MONTH) {
      return eventsByDay[selectedDateIso] || [];
    }
    return weekDays.flatMap((dayIso) => eventsByDay[dayIso] || []);
  }, [calendarViewMode, eventsByDay, selectedDateIso, weekDays]);

  const shiftPeriod = (dir: -1 | 1) => {
    if (calendarViewMode === CalendarViewMode.WEEK) {
      setSelectedDateIso(addDaysIso(selectedDateIso, dir * 7));
    } else {
      const [y, m] = selectedDateIso.split('-').map(Number);
      const dt = new Date(y, (m || 1) - 1 + dir, 1);
      setSelectedDateIso(
        `${dt.getFullYear()}-${String(dt.getMonth() + 1).padStart(2, '0')}-01`
      );
    }
  };

  return (
    <div className="mx-auto w-full max-w-3xl space-y-4 px-4 py-4 pb-24 sm:px-6">
      {/* Header */}
      <div className="flex items-center justify-between gap-2">
        <div>
          <h1 className="font-display text-2xl font-bold text-[#0F172A] dark:text-[#F1F5F9]">
            Google Calendar
          </h1>
          <p className="text-xs text-[#475569] dark:text-[#94A3B8]">
            Deine kommenden Termine im Überblick
          </p>
        </div>

        <div className="flex items-center gap-2">
          <button
            type="button"
            onClick={() => openUrlInBrowser('https://calendar.google.com', 'Google Calendar')}
            aria-label="Google Calendar im Browser öffnen"
            className="inline-flex items-center gap-1.5 rounded-xl border border-[#CBD5E1] bg-white px-3 py-2 text-xs font-semibold text-[#1A73E8] hover:bg-[#F3F8FF] dark:border-[#334155] dark:bg-[#11192E] dark:text-[#93C5FD]"
          >
            <ExternalLink className="h-3.5 w-3.5" />
            Web
          </button>

          {isCalendarConnected && (
            <button
              type="button"
              onClick={() => {
                setEditingEvent(null);
                setEditorOpen(true);
              }}
              className="inline-flex items-center gap-1.5 rounded-xl bg-[#1A73E8] px-3.5 py-2 text-xs font-semibold text-white hover:bg-[#1557B0]"
            >
              <Plus className="h-4 w-4" />
              Neuer Termin
            </button>
          )}
        </div>
      </div>

      {!isCalendarConnected ? (
        <div className="flex flex-col items-center rounded-3xl border border-[#3B82F6]/35 bg-[#F3F8FF] p-6 text-center dark:bg-[#101D36]">
          <div className="mb-3 flex h-14 w-14 items-center justify-center rounded-2xl bg-[#DBEAFE] text-[#1A73E8] dark:bg-[#1E3A8A] dark:text-[#93C5FD]">
            <CalendarIcon className="h-7 w-7" />
          </div>
          <h2 className="font-display text-lg font-bold text-[#0F172A] dark:text-[#F1F5F9]">
            Kalender aktivieren
          </h2>
          <p className="mt-1 max-w-sm text-xs text-[#475569] dark:text-[#94A3B8]">
            Aktiviere deinen lokalen Terminplaner in Thomas Ob. oder öffne Google Calendar direkt
            im Browser.
          </p>
          <div className="mt-4 flex flex-wrap justify-center gap-2">
            <button
              type="button"
              onClick={connectCalendar}
              className="rounded-xl bg-[#1A73E8] px-4 py-2.5 text-xs font-semibold text-white hover:bg-[#1557B0]"
            >
              Kalender starten
            </button>
            <button
              type="button"
              onClick={() => openUrlInBrowser('https://calendar.google.com', 'Google Calendar')}
              className="rounded-xl border border-[#CBD5E1] bg-white px-4 py-2.5 text-xs font-semibold text-[#0F172A] dark:border-[#334155] dark:bg-[#11192E] dark:text-[#F1F5F9]"
            >
              Im Browser öffnen
            </button>
          </div>
        </div>
      ) : (
        <>
          {/* Controls Bar */}
          <div className="flex flex-wrap items-center justify-between gap-2 rounded-2xl border border-[#E2E8F0] bg-white p-3 dark:border-[#1E293B] dark:bg-[#11192E]">
            <div className="flex items-center gap-1.5">
              <button
                type="button"
                onClick={() => shiftPeriod(-1)}
                aria-label="Vorheriger Zeitraum"
                className="flex h-8 w-8 items-center justify-center rounded-xl text-[#0F172A] hover:bg-[#E8EEF8] dark:text-[#F1F5F9]"
              >
                <ChevronLeft className="h-4 w-4" />
              </button>
              <span className="min-w-[130px] text-center font-display text-sm font-bold capitalize text-[#0F172A] dark:text-[#F1F5F9]">
                {selectedMonthLabel}
              </span>
              <button
                type="button"
                onClick={() => shiftPeriod(1)}
                aria-label="Nächster Zeitraum"
                className="flex h-8 w-8 items-center justify-center rounded-xl text-[#0F172A] hover:bg-[#E8EEF8] dark:text-[#F1F5F9]"
              >
                <ChevronRight className="h-4 w-4" />
              </button>
            </div>

            <div className="flex items-center gap-1.5">
              <button
                type="button"
                onClick={() => setSelectedDateIso(todayIso)}
                className="rounded-xl border border-[#CBD5E1] px-2.5 py-1.5 text-xs font-semibold text-[#1A73E8] hover:bg-[#F3F8FF] dark:border-[#334155] dark:text-[#93C5FD]"
              >
                Heute
              </button>
              <div className="flex rounded-xl bg-[#F6F8FC] p-0.5 dark:bg-[#0B1120]">
                <button
                  type="button"
                  onClick={() => setCalendarViewMode(CalendarViewMode.MONTH)}
                  className={`rounded-lg px-2.5 py-1 text-xs font-semibold ${
                    calendarViewMode === CalendarViewMode.MONTH
                      ? 'bg-[#1A73E8] text-white'
                      : 'text-[#475569] dark:text-[#94A3B8]'
                  }`}
                >
                  Monat
                </button>
                <button
                  type="button"
                  onClick={() => setCalendarViewMode(CalendarViewMode.WEEK)}
                  className={`rounded-lg px-2.5 py-1 text-xs font-semibold ${
                    calendarViewMode === CalendarViewMode.WEEK
                      ? 'bg-[#1A73E8] text-white'
                      : 'text-[#475569] dark:text-[#94A3B8]'
                  }`}
                >
                  Woche
                </button>
              </div>
            </div>
          </div>

          {/* Month Grid */}
          {calendarViewMode === CalendarViewMode.MONTH && (
            <div className="rounded-3xl border border-[#E2E8F0] bg-white p-3 dark:border-[#1E293B] dark:bg-[#11192E]">
              <div className="mb-1.5 grid grid-cols-7 text-center text-[11px] font-bold text-[#475569] dark:text-[#94A3B8]">
                {['Mo', 'Di', 'Mi', 'Do', 'Fr', 'Sa', 'So'].map((d) => (
                  <div key={d} className="py-1">
                    {d}
                  </div>
                ))}
              </div>
              <div className="grid grid-cols-7 gap-1">
                {monthCells.map((cell) => {
                  const isToday = cell.iso === todayIso;
                  const isSelected = cell.iso === selectedDateIso;
                  const dayEvents = eventsByDay[cell.iso] || [];
                  return (
                    <button
                      key={cell.iso}
                      type="button"
                      onClick={() => setSelectedDateIso(cell.iso)}
                      className={`flex h-11 flex-col items-center justify-center rounded-xl text-xs transition ${
                        isSelected
                          ? 'bg-[#1A73E8] font-bold text-white'
                          : isToday
                            ? 'border border-[#1A73E8] bg-[#DBEAFE]/50 font-bold text-[#1A73E8] dark:text-[#93C5FD]'
                            : cell.inMonth
                              ? 'text-[#0F172A] hover:bg-[#F6F8FC] dark:text-[#F1F5F9] dark:hover:bg-[#1E293B]'
                              : 'text-[#94A3B8]/60'
                      }`}
                    >
                      <span className="font-mono-num">{cell.dayNum}</span>
                      {dayEvents.length > 0 && (
                        <div className="mt-0.5 flex gap-0.5">
                          {dayEvents.slice(0, 3).map((ev) => (
                            <span
                              key={ev.id}
                              className="h-1.5 w-1.5 rounded-full"
                              style={{
                                backgroundColor: isSelected
                                  ? '#FFFFFF'
                                  : (ev.colorId && CALENDAR_COLOR_PALETTE[ev.colorId]?.hex) ||
                                    '#1A73E8'
                              }}
                            />
                          ))}
                        </div>
                      )}
                    </button>
                  );
                })}
              </div>
            </div>
          )}

          {/* Selected Day / Week Events */}
          <div className="space-y-2.5">
            <div className="flex items-center justify-between">
              <h3 className="font-display text-sm font-bold text-[#0F172A] dark:text-[#F1F5F9]">
                {calendarViewMode === CalendarViewMode.MONTH
                  ? `Termine am ${LottoDateUtils.isoToGermanDisplay(selectedDateIso)}`
                  : 'Termine in dieser Woche'}
              </h3>
              <button
                type="button"
                onClick={() => {
                  setEditingEvent(null);
                  setEditorOpen(true);
                }}
                className="text-xs font-semibold text-[#1A73E8] hover:underline dark:text-[#93C5FD]"
              >
                + Termin erstellen
              </button>
            </div>

            {visibleEvents.length === 0 ? (
              <div className="rounded-2xl border border-dashed border-[#CBD5E1] bg-white p-6 text-center text-xs text-[#475569] dark:border-[#334155] dark:bg-[#11192E] dark:text-[#94A3B8]">
                {calendarViewMode === CalendarViewMode.MONTH
                  ? 'Keine Termine an diesem Tag'
                  : 'Keine Termine in dieser Woche'}
              </div>
            ) : (
              visibleEvents.map((ev) => {
                const accent =
                  (ev.colorId && CALENDAR_COLOR_PALETTE[ev.colorId]?.hex) || '#1A73E8';
                return (
                  <div
                    key={ev.id}
                    className="flex items-start gap-3 rounded-2xl border border-[#E2E8F0] bg-white p-3.5 dark:border-[#1E293B] dark:bg-[#11192E]"
                  >
                    <span
                      className="mt-1 h-10 w-1.5 shrink-0 rounded-full"
                      style={{ backgroundColor: accent }}
                    />
                    <div className="min-w-0 flex-1">
                      <p className="text-sm font-bold text-[#0F172A] dark:text-[#F1F5F9]">
                        {ev.title}
                      </p>
                      <div className="mt-0.5 flex flex-wrap items-center gap-2 text-xs text-[#475569] dark:text-[#94A3B8]">
                        <span className="inline-flex items-center gap-1">
                          <Clock className="h-3.5 w-3.5" />
                          {LottoDateUtils.isoToGermanDisplay(ev.startIso)} •{' '}
                          {ev.isAllDay ? 'Ganztägig' : `${ev.startTime}–${ev.endTime}`}
                        </span>
                        {ev.location && (
                          <span className="inline-flex items-center gap-1">
                            <MapPin className="h-3.5 w-3.5" />
                            {ev.location}
                          </span>
                        )}
                      </div>
                      {ev.description && (
                        <p className="mt-1 text-xs text-[#475569] dark:text-[#94A3B8]">
                          {ev.description}
                        </p>
                      )}
                    </div>
                    <div className="flex shrink-0 items-center gap-1">
                      <button
                        type="button"
                        onClick={() => {
                          setEditingEvent(ev);
                          setEditorOpen(true);
                        }}
                        aria-label="Termin bearbeiten"
                        className="flex h-8 w-8 items-center justify-center rounded-lg text-[#475569] hover:bg-[#E8EEF8]"
                      >
                        <Pencil className="h-3.5 w-3.5" />
                      </button>
                      <button
                        type="button"
                        onClick={() => deleteCalendarEvent(ev.id)}
                        aria-label="Termin löschen"
                        className="flex h-8 w-8 items-center justify-center rounded-lg text-[#DC2626] hover:bg-[#DC2626]/10"
                      >
                        <Trash2 className="h-3.5 w-3.5" />
                      </button>
                    </div>
                  </div>
                );
              })
            )}
          </div>
        </>
      )}

      {editorOpen && (
        <CalendarEventEditorDialog
          existing={editingEvent}
          defaultDateIso={selectedDateIso}
          onSave={(data, existingId) => {
            if (existingId) {
              updateCalendarEvent({ ...data, id: existingId });
            } else {
              createCalendarEvent(data);
            }
          }}
          onDismiss={() => {
            setEditorOpen(false);
            setEditingEvent(null);
          }}
        />
      )}
    </div>
  );
}
