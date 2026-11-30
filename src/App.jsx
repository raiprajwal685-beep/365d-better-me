import { useEffect, useMemo, useRef, useState } from "react";

const STORAGE_KEY = "365d-better-me-v1";
const DEFAULT_HABITS = [
  { id: "walk", label: "Went for a walk", detail: "Any comfortable amount of walking" },
  { id: "mobility", label: "Moved or stretched", detail: "Gentle movement counts" },
  { id: "outside", label: "Spent time outdoors", detail: "Fresh air, sunlight, or a fun outdoor activity" },
  { id: "sleep", label: "Kept a steady sleep routine", detail: "Aim for enough rest, not perfection" }
];

const todayISO = () => {
  const d = new Date();
  const local = new Date(d.getTime() - d.getTimezoneOffset() * 60000);
  return local.toISOString().slice(0, 10);
};
const dateFromISO = (value) => new Date(value + "T12:00:00");
const shiftDate = (value, amount) => {
  const d = dateFromISO(value);
  d.setDate(d.getDate() + amount);
  return toISO(d);
};
const toISO = (date) => {
  const d = new Date(date.getTime() - date.getTimezoneOffset() * 60000);
  return d.toISOString().slice(0, 10);
};
const formatDate = (value, options = { weekday: "long", month: "long", day: "numeric" }) =>
  dateFromISO(value).toLocaleDateString(undefined, options);
const makeEmptyDay = () => ({ checked: {}, activities: [], note: "", restDay: false });

function loadSavedState() {
  try {
    const raw = localStorage.getItem(STORAGE_KEY);
    if (!raw) return null;
    const parsed = JSON.parse(raw);
    if (parsed?.version !== 1 || typeof parsed.days !== "object") return null;
    return parsed;
  } catch {
    return null;
  }
}

function downloadBackup(state) {
  const blob = new Blob([JSON.stringify({ ...state, exportedAt: new Date().toISOString() }, null, 2)], {
    type: "application/json"
  });
  const url = URL.createObjectURL(blob);
  const link = document.createElement("a");
  link.href = url;
  link.download = `365d-backup-${todayISO()}.json`;
  link.click();
  URL.revokeObjectURL(url);
}

function Stat({ label, value, suffix = "" }) {
  return (
    <div className="stat">
      <span className="stat-value">{value}{suffix}</span>
      <span className="stat-label">{label}</span>
    </div>
  );
}

export default function App() {
  const [saved] = useState(loadSavedState);
  const [startDate, setStartDate] = useState(saved?.startDate || todayISO());
  const [habits, setHabits] = useState(saved?.habits || DEFAULT_HABITS);
  const [days, setDays] = useState(saved?.days || {});
  const [selectedDate, setSelectedDate] = useState(todayISO());
  const [activityName, setActivityName] = useState("");
  const [activityMinutes, setActivityMinutes] = useState("15");
  const [newHabit, setNewHabit] = useState("");
  const [showSettings, setShowSettings] = useState(false);
  const [toast, setToast] = useState("");
  const importRef = useRef(null);

  useEffect(() => {
    localStorage.setItem(STORAGE_KEY, JSON.stringify({ version: 1, startDate, habits, days }));
  }, [startDate, habits, days]);

  const currentDay = days[selectedDate] || makeEmptyDay();
  const completedCount = habits.filter((habit) => currentDay.checked[habit.id]).length;
  const checkedInDays = Object.values(days).filter((day) =>
    day.restDay || Object.values(day.checked || {}).some(Boolean) || (day.activities || []).length > 0 || day.note?.trim()
  ).length;
  const activityCount = Object.values(days).reduce((sum, day) => sum + (day.activities || []).length, 0);
  const totalMinutes = Object.values(days).reduce(
    (sum, day) => sum + (day.activities || []).reduce((n, item) => n + (Number(item.minutes) || 0), 0), 0
  );
  const dayNumber = Math.max(1, Math.min(365, Math.floor((dateFromISO(selectedDate) - dateFromISO(startDate)) / 86400000) + 1));
  const elapsed = Math.max(0, Math.min(365, Math.floor((dateFromISO(todayISO()) - dateFromISO(startDate)) / 86400000) + 1));
  const progress = Math.round((elapsed / 365) * 100);

  const updateDay = (patch) => {
    setDays((previous) => ({
      ...previous,
      [selectedDate]: { ...makeEmptyDay(), ...previous[selectedDate], ...patch }
    }));
  };

  const toggleHabit = (id) => {
    const checked = { ...currentDay.checked, [id]: !currentDay.checked[id] };
    updateDay({ checked, restDay: false });
  };

  const addActivity = (event) => {
    event.preventDefault();
    const name = activityName.trim();
    const minutes = Number(activityMinutes);
    if (!name || !Number.isFinite(minutes) || minutes < 1 || minutes > 600) return;
    updateDay({
      activities: [...currentDay.activities, { id: crypto.randomUUID(), name, minutes }]
    });
    setActivityName("");
    setActivityMinutes("15");
  };

  const removeActivity = (id) => {
    updateDay({ activities: currentDay.activities.filter((item) => item.id !== id) });
  };

  const addHabit = (event) => {
    event.preventDefault();
    const label = newHabit.trim();
    if (!label || habits.length >= 8) return;
    setHabits((previous) => [...previous, { id: `custom-${Date.now()}`, label, detail: "A habit you chose" }]);
    setNewHabit("");
  };

  const removeHabit = (id) => {
    setHabits((previous) => previous.filter((habit) => habit.id !== id));
  };

  const importBackup = async (event) => {
    const file = event.target.files?.[0];
    if (!file) return;
    try {
      const parsed = JSON.parse(await file.text());
      if (parsed?.version !== 1 || typeof parsed.days !== "object" || !Array.isArray(parsed.habits)) {
        throw new Error("This file is not a valid 365D backup.");
      }
      if (!window.confirm("Import this backup and replace the data currently saved in this browser?")) return;
      setStartDate(parsed.startDate || todayISO());
      setHabits(parsed.habits);
      setDays(parsed.days);
      setSelectedDate(todayISO());
      setToast("Backup imported.");
    } catch (error) {
      window.alert(error.message || "Could not read that backup.");
    } finally {
      event.target.value = "";
    }
  };

  const monthLabel = useMemo(
    () => dateFromISO(selectedDate).toLocaleDateString(undefined, { month: "long", year: "numeric" }),
    [selectedDate]
  );

  const monthCells = useMemo(() => {
    const date = dateFromISO(selectedDate);
    const first = new Date(date.getFullYear(), date.getMonth(), 1, 12);
    const offset = (first.getDay() + 6) % 7;
    const count = new Date(date.getFullYear(), date.getMonth() + 1, 0).getDate();
    return [
      ...Array(offset).fill(null),
      ...Array.from({ length: count }, (_, i) => toISO(new Date(date.getFullYear(), date.getMonth(), i + 1, 12)))
    ];
  }, [selectedDate]);

  const changeMonth = (amount) => {
    const d = dateFromISO(selectedDate);
    d.setMonth(d.getMonth() + amount, 1);
    setSelectedDate(toISO(d));
  };

  useEffect(() => {
    if (!toast) return;
    const timer = setTimeout(() => setToast(""), 2600);
    return () => clearTimeout(timer);
  }, [toast]);

  return (
    <div className="app-shell">
      <header className="topbar">
        <a className="brand" href="#" onClick={(e) => { e.preventDefault(); setSelectedDate(todayISO()); }}>
          <span className="brand-mark">365</span>
          <span><strong>365D</strong><small>THE BETTER ME PROJECT</small></span>
        </a>
        <button className="icon-button" onClick={() => setShowSettings((value) => !value)} aria-label="Open settings">
          <span aria-hidden="true">⚙</span>
        </button>
      </header>

      <main>
        <section className="hero">
          <div className="hero-copy">
            <p className="eyebrow">ONE YEAR. SMALL STEPS.</p>
            <h1>Build a life that<br /><em>feels better.</em></h1>
            <p className="hero-subtitle">A simple place to record movement, rest, and the small things that make your days better.</p>
            <button className="primary-button" onClick={() => setSelectedDate(todayISO())}>Open today <span>↗</span></button>
          </div>
          <div className="year-progress" role="group" aria-label={`${progress}% of the year elapsed`}>
            <strong>{progress}<small>%</small></strong>
            <span>YEAR ELAPSED</span>
            <div className="progress-track" role="progressbar" aria-valuenow={progress} aria-valuemin="0" aria-valuemax="100">
              <div className="progress-fill" style={{ width: `${progress}%` }} />
            </div>
          </div>
        </section>

        <section className="stats-grid" aria-label="Your progress">
          <Stat label="Days checked in" value={checkedInDays} />
          <Stat label="Activities logged" value={activityCount} />
          <Stat label="Active minutes logged" value={totalMinutes} suffix="m" />
          <Stat label="Current day" value={dayNumber} suffix="/365" />
        </section>

        <div className="section-heading">
          <div><p className="eyebrow">YOUR DAILY LOG</p><h2>Show up for today.</h2></div>
          <button className="text-button" onClick={() => setSelectedDate(todayISO())}>Back to today ↗</button>
        </div>

        <div className="workspace">
          <section className="panel daily-panel">
            <div className="panel-heading">
              <div>
                <span className="date-kicker">DAY {dayNumber} OF 365</span>
                <h3>{formatDate(selectedDate)}</h3>
              </div>
              <div className="date-arrows">
                <button onClick={() => setSelectedDate((d) => shiftDate(d, -1))} aria-label="Previous day">←</button>
                <button onClick={() => setSelectedDate((d) => shiftDate(d, 1))} aria-label="Next day">→</button>
              </div>
            </div>

            <div className="habit-header">
              <span>DAILY CHECK-IN</span>
              <span>{completedCount}/{habits.length}</span>
            </div>
            <div className="habit-list">
              {habits.map((habit) => (
                <label className={`habit-row ${currentDay.checked[habit.id] ? "is-checked" : ""}`} key={habit.id}>
                  <input type="checkbox" checked={!!currentDay.checked[habit.id]} onChange={() => toggleHabit(habit.id)} />
                  <span className="custom-check">{currentDay.checked[habit.id] ? "✓" : ""}</span>
                  <span className="habit-copy"><strong>{habit.label}</strong><small>{habit.detail}</small></span>
                  {!DEFAULT_HABITS.some((item) => item.id === habit.id) && (
                    <button type="button" className="remove-habit" onClick={(e) => { e.preventDefault(); removeHabit(habit.id); }} aria-label={`Remove ${habit.label}`}>×</button>
                  )}
                </label>
              ))}
            </div>
            <form className="add-habit-form" onSubmit={addHabit}>
              <input value={newHabit} onChange={(e) => setNewHabit(e.target.value)} placeholder="Add your own habit…" maxLength={48} />
              <button type="submit" disabled={!newHabit.trim() || habits.length >= 8}>Add</button>
            </form>
            <button
              className={`rest-toggle ${currentDay.restDay ? "rest-selected" : ""}`}
              onClick={() => updateDay({ restDay: !currentDay.restDay, checked: currentDay.restDay ? currentDay.checked : {} })}
            >
              <span>☁</span>
              {currentDay.restDay ? "Rest day selected" : "Mark this as a rest day"}
            </button>
            <p className="small-note">Rest is part of progress. You do not need to earn it.</p>
          </section>

          <div className="right-column">
            <section className="panel activity-panel">
              <div className="panel-heading compact">
                <div><span className="date-kicker">MOVEMENT & FUN</span><h3>What did you do?</h3></div>
                <span className="panel-symbol">↗</span>
              </div>
              <form className="activity-form" onSubmit={addActivity}>
                <input value={activityName} onChange={(e) => setActivityName(e.target.value)} placeholder="e.g. Walk, cycling, playing…" maxLength={60} />
                <div className="activity-form-bottom">
                  <label><input type="number" min="1" max="600" value={activityMinutes} onChange={(e) => setActivityMinutes(e.target.value)} aria-label="Duration in minutes" /> <span>minutes</span></label>
                  <button type="submit" disabled={!activityName.trim()}>Log activity +</button>
                </div>
              </form>
              {currentDay.activities.length > 0 ? (
                <ul className="activity-list">
                  {currentDay.activities.map((item) => (
                    <li key={item.id}><span className="activity-dot" /><span>{item.name}</span><strong>{item.minutes}m</strong><button onClick={() => removeActivity(item.id)} aria-label={`Remove ${item.name}`}>×</button></li>
                  ))}
                </ul>
              ) : <p className="empty-state">Your activities will appear here. Keep it comfortable and enjoyable.</p>}
            </section>

            <section className="panel note-panel">
              <div className="panel-heading compact">
                <div><span className="date-kicker">A QUICK REFLECTION</span><h3>How was your day?</h3></div>
                <span className="panel-symbol">✎</span>
              </div>
              <textarea value={currentDay.note} onChange={(e) => updateDay({ note: e.target.value })} placeholder="Something you noticed, enjoyed, or want to remember…" maxLength={1000} />
              <div className="note-footer"><span>Private on this device</span><span>{currentDay.note.length}/1000</span></div>
            </section>
          </div>
        </div>

        <section className="history-section">
          <div className="section-heading history-heading">
            <div><p className="eyebrow">LOOK BACK</p><h2>Your calendar.</h2></div>
            <div className="month-controls"><button onClick={() => changeMonth(-1)} aria-label="Previous month">←</button><strong>{monthLabel}</strong><button onClick={() => changeMonth(1)} aria-label="Next month">→</button></div>
          </div>
          <div className="calendar panel">
            <div className="calendar-grid calendar-weekdays">
              {["MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN"].map((day) => <span key={day}>{day}</span>)}
            </div>
            <div className="calendar-grid">
              {monthCells.map((date, index) => {
                const entry = date ? days[date] : null;
                const hasEntry = !!entry && (entry.restDay || Object.values(entry.checked || {}).some(Boolean) || (entry.activities || []).length > 0 || !!entry.note?.trim());
                return date ? (
                  <button key={date} className={`calendar-day ${selectedDate === date ? "selected" : ""} ${hasEntry ? "has-entry" : ""} ${date === todayISO() ? "is-today" : ""}`} onClick={() => setSelectedDate(date)}>
                    <span>{dateFromISO(date).getDate()}</span>{hasEntry && <i />}
                  </button>
                ) : <span className="calendar-blank" key={`blank-${index}`} />;
              })}
            </div>
            <div className="calendar-legend"><span><i className="legend-dot" /> Logged something</span><span><i className="legend-ring" /> Today</span></div>
          </div>
        </section>

        {showSettings && (
          <section className="panel settings-panel">
            <div className="panel-heading compact"><div><span className="date-kicker">PROJECT SETTINGS</span><h3>Your 365 days</h3></div><button className="close-button" onClick={() => setShowSettings(false)}>×</button></div>
            <label className="setting-field">Start date <input type="date" value={startDate} onChange={(e) => setStartDate(e.target.value || todayISO())} /></label>
            <div className="backup-actions">
              <button className="primary-button" onClick={() => downloadBackup({ version: 1, startDate, habits, days })}>Export backup ↓</button>
              <button className="secondary-button" onClick={() => importRef.current?.click()}>Import backup ↑</button>
              <input ref={importRef} type="file" accept="application/json,.json" hidden onChange={importBackup} />
            </div>
            <p className="small-note">Your entries are saved in this browser only. Export a backup before changing browsers or clearing site data. Importing replaces the current saved data.</p>
          </section>
        )}

        <footer className="footer">
          <span>365D <i>·</i> SMALL STEPS, REAL LIFE</span>
          <span>Missed a day? Continue from where you are.</span>
        </footer>
      </main>
      {toast && <div className="toast" role="status">{toast}</div>}
    </div>
  );
}