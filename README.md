# 365D — The Better Me Project

A calm, private, browser-based 365-day wellbeing and activity tracker.

## Features

- Daily check-ins for walking, gentle movement, outdoor time, and a steady sleep routine
- Add up to four personal habits
- Log activities and their duration
- Mark a day as a rest day
- Write a short daily reflection
- Browse previous entries in a calendar
- View check-in and activity totals
- Export and import a JSON backup
- Responsive layout for phones and desktops

## Run locally

Requirements: Node.js 20 or newer.

```bash
npm install
npm run dev
```

Create a production build with:

```bash
npm run build
npm run preview
```

## Data and privacy

Entries are stored in the browser's local storage. They are not uploaded to a server by this app. Browser storage can be cleared, so export a JSON backup periodically and before changing devices or browsers.

The backup contains your habit names, activity log, dates, and notes. Keep it private. Importing a backup replaces the data currently stored in that browser.

## Project principles

- Consistency matters more than streaks.
- Rest days are valid.
- Activity should be comfortable and appropriate for the person doing it.
- The tracker is a reflection tool, not a medical or fitness assessment.

## Tech

React, Vite, and plain CSS.