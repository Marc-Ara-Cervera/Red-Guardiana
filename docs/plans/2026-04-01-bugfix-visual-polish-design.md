# Design: Bug Fixes, Visual Corrections & Animation Polish
**Date:** 2026-04-01  
**Scope:** Option B — Bugs + Visual + Animations (no new features, no security refactor)

---

## Context

Red Guardiana is a community safety Android TFG app. The codebase has completed Phases 1–3 (map, SOS, escort, reports). This design covers the stabilisation pass before the TFG demo: fixing confirmed bugs, resolving visual regressions, and adding UI animations.

---

## Section 1 — Bug Fixes

### B1 · FeedbackDialog infinite recomposition
**File:** `ui/FeedbackDialog.kt:84`  
`rating = 5` is a state mutation inside the Composable body (guardian branch). This triggers infinite recomposition when `isGuardian = true`.  
**Fix:** Initialise state conditionally: `var rating by remember { mutableStateOf(if (isGuardian) 5 else 0) }`. Remove the in-body assignment.

### B2 · SosScreen non-reactive label
**File:** `ui/screens/SosScreen.kt:233`  
`viewModel.isGuardian.value` bypasses Compose state observation; the label never updates on guardian status change.  
**Fix:** Use the already-collected `isGuardian` from `collectAsState()` available in the same scope.

### B3 · MapScreen @OptIn misplaced
**File:** `ui/MapScreen.kt:311`  
`@OptIn(ExperimentalMaterial3Api::class)` is placed inside the function body before an `if` block instead of on the function declaration.  
**Fix:** Move annotation to `fun MapScreen(...)` declaration.

### B4 · Alert banner overlaps search bar
**File:** `ui/MapScreen.kt:251–305`  
Both the alert banner and search bar use `Alignment.TopCenter` + `padding(top = 16.dp)`. When a banner is active they stack on top of each other.  
**Fix:** Make search bar `padding(top)` dynamic: `if (activeAlertMode != null) 72.dp else 16.dp`, animated with `animateDpAsState`.

### B5 · Silent Firebase onCancelled handlers
**File:** `MainViewModel.kt` — all 7 listener definitions  
Every `onCancelled` override is empty `{}`. Network and permission errors are silently swallowed.  
**Fix:** Add `Log.e(TAG, "Listener cancelled: ${error.message}", error.toException())` to each.

---

## Section 2 — Visual Corrections

### V1 · Status bar icons invisible in dark system mode
**File:** `ui/theme/Theme.kt:43`  
`isAppearanceLightStatusBars = !darkTheme` sets white icons on the light surface background when the system is in dark mode.  
**Fix:** `isAppearanceLightStatusBars = true` (app always uses light theme).

### V2 · onSurfaceVariant eliminates text hierarchy
**File:** `ui/theme/Color.kt:13`  
`onSurfaceVariant` is set to the same near-black `0xFF191C1C` as `onSurface`. All secondary text renders at full contrast, destroying visual hierarchy throughout the app.  
**Fix:** `val OnSurfaceVariantColor = Color(0xFF404944)` — a mid-tone grey-green consistent with the green palette.

### V3 · ReportsScreen bottom panel floats above edge
**File:** `ui/screens/ReportsScreen.kt:95–99`  
The outer `Box` wrapping the bottom panel has `padding(bottom = 16.dp)`, causing the `Surface` to float 16dp above the screen edge. The `Scaffold` already handles nav bar insets.  
**Fix:** Remove the `padding(bottom = 16.dp)` from the outer `Box`.

### V4 · Deprecated Divider in ProfileScreen
**File:** `ui/screens/ProfileScreen.kt:304, 306, 308`  
`Divider` is deprecated in Material 3.  
**Fix:** Replace all three with `HorizontalDivider`.

### V5 · bitmapDescriptorFromVector creates new Bitmap on every recomposition
**File:** `ui/MapScreen.kt:158, 169, 184, 219`  
Four `bitmapDescriptorFromVector` calls execute on every map recomposition, leaking Bitmap objects.  
**Fix:** Wrap each call with `remember(context) { bitmapDescriptorFromVector(context, R.drawable.xxx) }`.

---

## Section 3 — Dead Code Cleanup

### C1 · ControlsOverlay.kt is never called
`ui/ControlsOverlay.kt` contains the full escort/alert overlay logic but is not referenced anywhere in the current navigation structure (functionality moved to `SosScreen` and map overlays).  
**Fix:** Delete the file.

### C2 · Global `items` val in BottomNavigationBar
`val items = listOf(...)` is a package-level variable.  
**Fix:** Move inside `BottomNavigationBar()` as a local `val`.

---

## Section 4 — Animations & Polish

### A1–A2 · BottomNavigationBar tab transitions
Icon colour, label colour, and selected-item background alpha transition instantly.  
**Fix:** `animateColorAsState(targetValue, spring(dampingRatio = Spring.DampingRatioMediumBouncy))` for colours; `animateFloatAsState` for background alpha.

### A3 · Alert banner entrance/exit
Banner appears/disappears with no transition.  
**Fix:** Wrap in `AnimatedVisibility(visible = activeAlertMode != null)` with `slideInVertically { -it } + fadeIn` / `slideOutVertically { -it } + fadeOut`.

### A4 · Search bar position shift when banner appears
Search bar jumps position when banner appears (also fixes B4 visually).  
**Fix:** `animateDpAsState` on `padding(top)` (shared solution with B4).

### A5 · Star rating scale feedback in FeedbackDialog
Stars are selected with no visual feedback beyond icon swap.  
**Fix:** `animateFloatAsState` on `scale` modifier per star: selected stars scale to `1.2f`, unselected to `1.0f`.

### A6 · SOS button pulse animation
The critical SOS button has no visual weight in idle state.  
**Fix:** `infiniteRepeatable` + `animateFloatAsState` producing a gentle scale pulse (`0.97f` → `1.0f`) to draw attention without being distracting.

### A7 · ReportsScreen bottom panel entrance
Panel appears instantly on screen load.  
**Fix:** `AnimatedVisibility` with `slideInVertically { it / 2 } + fadeIn`.

### A8 · Guardian status dot colour transition in ProfileScreen
The green/grey dot switches colour instantly.  
**Fix:** `animateColorAsState` on the dot background colour.

---

## Files Affected

| File | Changes |
|------|---------|
| `ui/FeedbackDialog.kt` | B1, A5 |
| `ui/MapScreen.kt` | B3, B4, V5, A3, A4 |
| `ui/screens/SosScreen.kt` | B2, A6 |
| `ui/screens/ReportsScreen.kt` | V3, A7 |
| `ui/screens/ProfileScreen.kt` | V4, A8 |
| `ui/theme/Theme.kt` | V1 |
| `ui/theme/Color.kt` | V2 |
| `ui/components/BottomNavigationBar.kt` | C2, A1, A2 |
| `MainViewModel.kt` | B5 |
| `ui/ControlsOverlay.kt` | **DELETE** (C1) |
