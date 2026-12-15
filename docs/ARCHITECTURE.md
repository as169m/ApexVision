# Apex Vision — System Architecture & Specification

## 1. Architecture Overview
Apex Vision follows **Clean Architecture + MVVM** with strict offline-first persistence:
- **UI Layer (`com.example.ui`)**: Jetpack Compose + Material Design 3 + 15 selectable themes (`Cormorant Garamond` display serif + `Plus Jakarta Sans` UI sans) + Adaptive Navigation (`NavigationBar` on phones, `NavigationRail` on tablets/foldables).
- **State Layer (`ApexVisionViewModel`)**: Reactive `StateFlow<ApexUiState>` combining Room `Flow` streams, Jetpack DataStore preferences, live Focus Timer, and Android `TextToSpeech` playback state.
- **Domain Engines (`com.example.engine`)**:
  - `GoalProgressEngine`: Deterministic formulas for Completion, Numeric, Financial (`BigDecimal`), Reduction, Weighted Milestones, and Habit-based goals plus pace projections (explicitly labeled as estimates).
  - `GoalHierarchyEngine`: Multi-level parent-child linking (Lifetime → 10-Yr → 5-Yr → 3-Yr → Yearly → Half-Yearly → Quarterly → Monthly → Weekly → Daily) with graph cycle prevention.
  - `GoalDecompositionEngine`: Mathematical breakdown of remaining targets into quarterly/monthly/weekly/daily pacing and 25/50/75/100% milestone checkpoints.
  - `HabitAnalyticsEngine`: Current/longest streaks, 28-day heatmap, and nonjudgmental Grace Skips.
  - `BackupEncryptionEngine`: Portable `PBKDF2WithHmacSHA256` (65,536 iterations) + `AES/GCM/NoPadding` (256-bit) authenticated encryption. Passphrase is never embedded in the export.
  - `AffirmationTtsPlayer`: Native Android `TextToSpeech` supporting English (`en-US`), Hindi (`hi-IN`), and Marathi (`mr-IN`) locales with adjustable speed and playlist playback.
  - `ReminderScheduler`: Battery-respecting `AlarmManager.setInexactRepeating` + `NotificationChannel` + `BootRescheduleReceiver` (`BOOT_COMPLETED`, `TIMEZONE_CHANGED`, `TIME_SET`).

## 2. Room SQLite Database Schema (`ApexVisionDatabase`)
19 normalized tables with foreign keys, cascade rules, and unique indexes:
`life_categories`, `goals`, `goal_milestones`, `goal_actions`, `goal_progress_entries`, `goal_obstacles`, `habits`, `habit_completions` (unique `(habitId, epochDay)`), `affirmations`, `manifestation_sessions`, `future_self_letters`, `vision_boards`, `vision_board_elements`, `journal_entries`, `life_balance_assessments`, `bucket_list_items`, `focus_sessions`, `achievements`, `reminder_rules`.

## 3. Permissions Matrix (Least-Privilege / Google Play Compliant)
- `POST_NOTIFICATIONS`: Requested at runtime on Android 13+ only when scheduling or testing reminders.
- `RECEIVE_BOOT_COMPLETED`: Restores enabled local reminders after device reboot.
- `VIBRATE`: Notification haptics.
- **Zero Storage Permissions**: Photo selection uses Android Photo Picker (`PickVisualMedia`); encrypted backup export/import uses Storage Access Framework (`CreateDocument` / `OpenDocument`).
