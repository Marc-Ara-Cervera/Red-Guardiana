# Bug Fixes, Visual Polish & Animations — Implementation Plan

> **For Claude:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task.

**Goal:** Fix 5 confirmed bugs, 5 visual regressions, remove dead code, and add 8 UI animations across the Red Guardiana app without adding new features.

**Architecture:** Pure Compose UI changes — no new data layer, no new ViewModels, no new routes. All animation uses `androidx.compose.animation.*` APIs already in the dependency graph. Changes are isolated per file.

**Tech Stack:** Kotlin, Jetpack Compose, Material 3, Firebase Realtime Database, Google Maps Compose

---

## Task 1: Fix theme — status bar icons + text hierarchy

**Files:**
- Modify: `app/src/main/java/com/tfg/redguardiana/ui/theme/Color.kt`
- Modify: `app/src/main/java/com/tfg/redguardiana/ui/theme/Theme.kt`

**Step 1: Add OnSurfaceVariant color to Color.kt**

In `Color.kt`, add after `OnPrimaryColor`:
```kotlin
val OnSurfaceVariantColor = Color(0xFF404944)
```

**Step 2: Wire the new color in Theme.kt**

In `LightColorScheme`, change:
```kotlin
// BEFORE
onSurfaceVariant = OnSurfaceColor

// AFTER
onSurfaceVariant = OnSurfaceVariantColor
```

**Step 3: Fix status bar icon visibility**

In `Theme.kt`, change line 43:
```kotlin
// BEFORE
WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme

// AFTER
WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = true
```

**Step 4: Build to verify no compilation errors**

```bash
./gradlew assembleDebug
```
Expected: BUILD SUCCESSFUL

**Step 5: Commit**

```bash
git add app/src/main/java/com/tfg/redguardiana/ui/theme/Color.kt
git add app/src/main/java/com/tfg/redguardiana/ui/theme/Theme.kt
git commit -m "fix(theme): correct onSurfaceVariant color and status bar icon visibility"
```

---

## Task 2: Fix simple bugs — SosScreen reactivity, MapScreen @OptIn, Firebase silent errors

**Files:**
- Modify: `app/src/main/java/com/tfg/redguardiana/ui/screens/SosScreen.kt`
- Modify: `app/src/main/java/com/tfg/redguardiana/ui/MapScreen.kt`
- Modify: `app/src/main/java/com/tfg/redguardiana/MainViewModel.kt`

**Step 1: Fix SosScreen non-reactive label (SosScreen.kt:233)**

Change:
```kotlin
// BEFORE
val statusText = if (viewModel.isGuardian.value) "MODO GUARDIÁN ACTIVO" else "TU GUARDIÁN MÁS CERCANO"

// AFTER
val statusText = if (isGuardian) "MODO GUARDIÁN ACTIVO" else "TU GUARDIÁN MÁS CERCANO"
```
The `isGuardian` variable is already collected via `collectAsState()` at the top of `SosScreen`.

**Step 2: Fix @OptIn placement (MapScreen.kt)**

Move `@OptIn(ExperimentalMaterial3Api::class)` from inside the function body to the function declaration:
```kotlin
// BEFORE
@Composable
fun MapScreen(viewModel: MainViewModel) {
    ...
    @OptIn(ExperimentalMaterial3Api::class)
    if (showHavensSheet) {

// AFTER
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapScreen(viewModel: MainViewModel) {
    ...
    if (showHavensSheet) {
```

**Step 3: Add Log.e to all Firebase onCancelled handlers (MainViewModel.kt)**

There are 7 empty `onCancelled` overrides. Replace ALL of them with the same pattern:
```kotlin
// BEFORE (all 7 occurrences)
override fun onCancelled(error: DatabaseError) {}

// AFTER (all 7 occurrences)
override fun onCancelled(error: DatabaseError) {
    Log.e(TAG, "Firebase listener cancelled: ${error.message}", error.toException())
}
```
The `Log` import is already present (`import android.util.Log`).

**Step 4: Build**

```bash
./gradlew assembleDebug
```
Expected: BUILD SUCCESSFUL

**Step 5: Commit**

```bash
git add app/src/main/java/com/tfg/redguardiana/ui/screens/SosScreen.kt
git add app/src/main/java/com/tfg/redguardiana/ui/MapScreen.kt
git add app/src/main/java/com/tfg/redguardiana/MainViewModel.kt
git commit -m "fix: reactive isGuardian label, @OptIn placement, log Firebase cancellations"
```

---

## Task 3: Fix FeedbackDialog + star animation

**Files:**
- Modify: `app/src/main/java/com/tfg/redguardiana/ui/FeedbackDialog.kt`

**Step 1: Fix infinite recomposition (B1)**

Replace line 41:
```kotlin
// BEFORE
var rating by remember { mutableStateOf(0) }

// AFTER
var rating by remember { mutableStateOf(if (isGuardian) 5 else 0) }
```

In the `else` branch for guardians (around line 83), remove the direct mutation:
```kotlin
// BEFORE
} else {
    rating = 5   // ← DELETE THIS LINE
    Text("Confirma que el acompañamiento ha finalizado correctamente.", ...)
}

// AFTER
} else {
    Text("Confirma que el acompañamiento ha finalizado correctamente.", ...)
}
```

**Step 2: Add star scale animation (A5)**

Add the necessary imports at the top of the file:
```kotlin
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.ui.graphics.graphicsLayer
```

Replace the star rendering loop (lines 71–80):
```kotlin
// BEFORE
for (i in 1..5) {
    Icon(
        imageVector = if (i <= rating) Icons.Filled.Star else Icons.Outlined.StarBorder,
        contentDescription = "Rating $i",
        tint = Color(0xFFFFC107),
        modifier = Modifier
            .size(40.dp)
            .clickable { rating = i }
    )
}

// AFTER
for (i in 1..5) {
    val starScale by animateFloatAsState(
        targetValue = if (i <= rating) 1.2f else 1.0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "starScale_$i"
    )
    Icon(
        imageVector = if (i <= rating) Icons.Filled.Star else Icons.Outlined.StarBorder,
        contentDescription = "Rating $i",
        tint = Color(0xFFFFC107),
        modifier = Modifier
            .size(40.dp)
            .graphicsLayer { scaleX = starScale; scaleY = starScale }
            .clickable { rating = i }
    )
}
```

**Step 3: Build**

```bash
./gradlew assembleDebug
```
Expected: BUILD SUCCESSFUL

**Step 4: Commit**

```bash
git add app/src/main/java/com/tfg/redguardiana/ui/FeedbackDialog.kt
git commit -m "fix(feedback): eliminate recomposition loop + add star scale animation"
```

---

## Task 4: MapScreen — fix banner/search overlap + animations

**Files:**
- Modify: `app/src/main/java/com/tfg/redguardiana/ui/MapScreen.kt`

**Step 1: Add animation imports**

Add to the import block:
```kotlin
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
```

**Step 2: Animate the search bar top padding (A4 + B4)**

Just before the search bar `Box`, add the animated padding value:
```kotlin
val searchBarTopPadding by animateDpAsState(
    targetValue = if (activeAlertMode != null) 72.dp else 16.dp,
    animationSpec = tween(durationMillis = 300),
    label = "searchBarTopPadding"
)
```

In the search bar Box, replace the hardcoded `padding(top = 16.dp, ...)`:
```kotlin
// BEFORE
Box(
    modifier = Modifier
        .align(Alignment.TopCenter)
        .padding(top = 16.dp, start = 16.dp, end = 16.dp)
        .fillMaxWidth()
)

// AFTER
Box(
    modifier = Modifier
        .align(Alignment.TopCenter)
        .padding(top = searchBarTopPadding, start = 16.dp, end = 16.dp)
        .fillMaxWidth()
)
```

**Step 3: Wrap alert banner in AnimatedVisibility (A3)**

Replace the `if (activeAlertMode != null) { Column(...) { ... } }` block with:
```kotlin
AnimatedVisibility(
    visible = activeAlertMode != null,
    enter = slideInVertically { -it } + fadeIn(animationSpec = tween(250)),
    exit = slideOutVertically { -it } + fadeOut(animationSpec = tween(250)),
    modifier = Modifier
        .align(Alignment.TopCenter)
        .padding(top = 16.dp, start = 16.dp, end = 16.dp)
        .fillMaxWidth()
) {
    val bannerColor = if (activeAlertMode == "red") Color(0xFFF44336) else Color(0xFFFF9800)
    val bannerText = if (activeAlertMode == "red") "🆘 MODO SOS ACTIVO" else "⚠️ MODO PRECAUCIÓN ACTIVO"
    Button(
        onClick = { viewModel.cancelAlert() },
        colors = ButtonDefaults.buttonColors(containerColor = bannerColor),
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = "$bannerText  —  Pulsa para desactivar",
            color = Color.White,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 13.sp
        )
    }
}
```

**Step 4: Cache bitmap descriptors with remember (V5)**

Inside the `GoogleMap { }` content lambda, wrap all 4 `bitmapDescriptorFromVector` calls in `remember`:

```kotlin
// BEFORE
val safeHavenIcon = bitmapDescriptorFromVector(context, R.drawable.ic_safe_haven)

// AFTER
val safeHavenIcon = remember(context) { bitmapDescriptorFromVector(context, R.drawable.ic_safe_haven) }
```

```kotlin
// BEFORE
val guardianIcon = if (context.resources.getIdentifier(...) != 0) {
    bitmapDescriptorFromVector(context, R.drawable.ic_green_dot_marker)
} else {
    BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_GREEN)
}

// AFTER
val guardianIcon = remember(context) {
    if (context.resources.getIdentifier("ic_green_dot_marker", "drawable", context.packageName) != 0) {
        bitmapDescriptorFromVector(context, R.drawable.ic_green_dot_marker)
    } else {
        BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_GREEN)
    }
}
```

```kotlin
// BEFORE (inside staticReports section)
val reportIcon = bitmapDescriptorFromVector(context, R.drawable.ic_report_pin)

// AFTER
val reportIcon = remember(context) { bitmapDescriptorFromVector(context, R.drawable.ic_report_pin) }
```

For the alert dot icons (inside the `activeAlertPins.forEach` loop), pre-cache both variants before the loop:
```kotlin
// Add BEFORE the activeAlertPins.forEach { } loop:
val redAlertIcon = remember(context) { bitmapDescriptorFromVector(context, R.drawable.ic_red_dot_marker) }
val orangeAlertIcon = remember(context) { bitmapDescriptorFromVector(context, R.drawable.ic_orange_dot_marker) }

// Inside the loop, REPLACE:
// val alertDotIcon = bitmapDescriptorFromVector(context, dotIconRes)
// WITH:
val alertDotIcon = if (pin.type == "red") redAlertIcon else orangeAlertIcon
```
Also remove the `val (color, dotIconRes) = ...` destructuring and the `dotIconRes` reference in the loop since `alertDotIcon` now handles the icon selection directly. Keep `color` for the Circle.

**Step 5: Build**

```bash
./gradlew assembleDebug
```
Expected: BUILD SUCCESSFUL

**Step 6: Commit**

```bash
git add app/src/main/java/com/tfg/redguardiana/ui/MapScreen.kt
git commit -m "fix(map): banner/search overlap, animate banner entrance, cache bitmap descriptors"
```

---

## Task 5: ReportsScreen — fix panel padding + entrance animation

**Files:**
- Modify: `app/src/main/java/com/tfg/redguardiana/ui/screens/ReportsScreen.kt`

**Step 1: Add animation imports**

```kotlin
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.runtime.LaunchedEffect
```

**Step 2: Add panelVisible state variable after other state declarations**

```kotlin
var panelVisible by remember { mutableStateOf(false) }

LaunchedEffect(Unit) {
    panelVisible = true
}
```

**Step 3: Fix bottom padding (V3) + wrap panel in AnimatedVisibility (A7)**

Replace the bottom panel `Box`:
```kotlin
// BEFORE
Box(
    modifier = Modifier
        .fillMaxWidth()
        .align(Alignment.BottomCenter)
        .padding(bottom = 16.dp)   // ← REMOVE THIS
) {
    Surface(...) { ... }
}

// AFTER
AnimatedVisibility(
    visible = panelVisible,
    enter = slideInVertically(animationSpec = tween(400)) { it / 2 } + fadeIn(tween(400)),
    modifier = Modifier
        .fillMaxWidth()
        .align(Alignment.BottomCenter)
) {
    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        shadowElevation = 16.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        // same Column content as before, unchanged
    }
}
```

**Step 4: Build**

```bash
./gradlew assembleDebug
```
Expected: BUILD SUCCESSFUL

**Step 5: Commit**

```bash
git add app/src/main/java/com/tfg/redguardiana/ui/screens/ReportsScreen.kt
git commit -m "fix(reports): remove floating panel padding, add entrance animation"
```

---

## Task 6: ProfileScreen — HorizontalDivider + guardian dot animation

**Files:**
- Modify: `app/src/main/java/com/tfg/redguardiana/ui/screens/ProfileScreen.kt`

**Step 1: Add animation imports**

```kotlin
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
```

**Step 2: Replace deprecated Divider (V4)**

Replace all 3 occurrences:
```kotlin
// BEFORE
Divider(modifier = Modifier.padding(horizontal = 24.dp), color = MaterialTheme.colorScheme.surfaceVariant)

// AFTER
HorizontalDivider(modifier = Modifier.padding(horizontal = 24.dp), color = MaterialTheme.colorScheme.surfaceVariant)
```
`HorizontalDivider` is in the same `androidx.compose.material3` package — no new import needed.

**Step 3: Animate guardian status dot color (A8)**

Find the guardian status dot `Box` in the profile card (inside the `Row` that contains "Modo Guardián" text). Add animated color before the Box:

```kotlin
// Add before the Row containing the status dot:
val guardianDotColor by animateColorAsState(
    targetValue = if (isGuardian) MaterialTheme.colorScheme.primary else Color.Gray,
    animationSpec = tween(durationMillis = 400),
    label = "guardianDotColor"
)

// Replace the Box background:
// BEFORE
Box(
    modifier = Modifier
        .size(12.dp)
        .background(if (isGuardian) MaterialTheme.colorScheme.primary else Color.Gray, CircleShape)
)

// AFTER
Box(
    modifier = Modifier
        .size(12.dp)
        .background(guardianDotColor, CircleShape)
)
```

**Step 4: Build**

```bash
./gradlew assembleDebug
```
Expected: BUILD SUCCESSFUL

**Step 5: Commit**

```bash
git add app/src/main/java/com/tfg/redguardiana/ui/screens/ProfileScreen.kt
git commit -m "fix(profile): replace deprecated Divider, animate guardian status dot"
```

---

## Task 7: BottomNavigationBar — move items, animate selection

**Files:**
- Modify: `app/src/main/java/com/tfg/redguardiana/ui/components/BottomNavigationBar.kt`

**Step 1: Add animation imports**

```kotlin
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
```

**Step 2: Move global `items` val inside `BottomNavigationBar` (C2)**

```kotlin
// BEFORE — at file level (line 57)
val items = listOf(
    BottomNavItem.Map,
    BottomNavItem.SOS,
    BottomNavItem.Reports,
    BottomNavItem.Profile
)

// AFTER — delete the top-level val, add inside the function:
@Composable
fun BottomNavigationBar(navController: NavController) {
    val items = listOf(               // ← moved here
        BottomNavItem.Map,
        BottomNavItem.SOS,
        BottomNavItem.Reports,
        BottomNavItem.Profile
    )
    val navBackStackEntry = ...
```

**Step 3: Animate icon colour, label colour and background alpha in NavItem (A1 + A2)**

Replace the static colour and `bgColor` assignments in `NavItem`:

```kotlin
// BEFORE
val contentColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
val bgColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f) else Color.Transparent

// AFTER
val animatedContentColor by animateColorAsState(
    targetValue = if (isSelected) MaterialTheme.colorScheme.primary
                  else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
    animationSpec = spring(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = Spring.StiffnessMedium
    ),
    label = "navItemColor"
)
val animatedBgAlpha by animateFloatAsState(
    targetValue = if (isSelected) 0.2f else 0f,
    animationSpec = tween(durationMillis = 250),
    label = "navItemBgAlpha"
)
val bgColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = animatedBgAlpha)
```

Replace all uses of `contentColor` with `animatedContentColor`:
```kotlin
// Icon tint
tint = animatedContentColor

// Text color
color = animatedContentColor
```

**Step 4: Build**

```bash
./gradlew assembleDebug
```
Expected: BUILD SUCCESSFUL

**Step 5: Commit**

```bash
git add app/src/main/java/com/tfg/redguardiana/ui/components/BottomNavigationBar.kt
git commit -m "refactor(navbar): move items local, animate tab selection colour and background"
```

---

## Task 8: SosScreen — SOS button pulse animation

**Files:**
- Modify: `app/src/main/java/com/tfg/redguardiana/ui/screens/SosScreen.kt`

**Step 1: Add animation imports**

```kotlin
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.graphicsLayer
```

**Step 2: Create infinite pulse transition**

Add after the state declarations at the top of `SosScreen`:
```kotlin
val infiniteTransition = rememberInfiniteTransition(label = "sosPulse")
val pulseScale by infiniteTransition.animateFloat(
    initialValue = 1.0f,
    targetValue = 0.97f,
    animationSpec = infiniteRepeatable(
        animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
        repeatMode = RepeatMode.Reverse
    ),
    label = "sosScale"
)
```

**Step 3: Apply scale to the SOS Button**

Find the red SOS `Button` and add `graphicsLayer` to its modifier:
```kotlin
// BEFORE
modifier = Modifier
    .fillMaxWidth()
    .shadow(20.dp, ...)

// AFTER
modifier = Modifier
    .fillMaxWidth()
    .graphicsLayer { scaleX = pulseScale; scaleY = pulseScale }
    .shadow(20.dp, ...)
```

**Step 4: Build**

```bash
./gradlew assembleDebug
```
Expected: BUILD SUCCESSFUL

**Step 5: Commit**

```bash
git add app/src/main/java/com/tfg/redguardiana/ui/screens/SosScreen.kt
git commit -m "feat(sos): add subtle pulse animation to SOS button"
```

---

## Task 9: Delete dead code — ControlsOverlay.kt

**Files:**
- Delete: `app/src/main/java/com/tfg/redguardiana/ui/ControlsOverlay.kt`

**Step 1: Verify the file is not referenced anywhere**

```bash
grep -r "ControlsOverlay" app/src/main/java/
```
Expected output: only the definition inside `ControlsOverlay.kt` itself (no callers).

**Step 2: Delete the file**

```bash
rm app/src/main/java/com/tfg/redguardiana/ui/ControlsOverlay.kt
```

**Step 3: Build**

```bash
./gradlew assembleDebug
```
Expected: BUILD SUCCESSFUL — the file had no callers so removal is safe.

**Step 4: Commit**

```bash
git add -A
git commit -m "chore: remove dead ControlsOverlay.kt (functionality moved to SosScreen)"
```

---

## Task 10: Save memory + final verification

**Step 1: Full clean build**

```bash
./gradlew clean assembleDebug
```
Expected: BUILD SUCCESSFUL, 0 errors, 0 warnings about deprecated APIs.

**Step 2: Verify all 12 changes are present**

- [ ] `Color.kt` — `OnSurfaceVariantColor = Color(0xFF404944)` exists
- [ ] `Theme.kt` — `onSurfaceVariant = OnSurfaceVariantColor`, `isAppearanceLightStatusBars = true`
- [ ] `MainViewModel.kt` — all 7 `onCancelled` have `Log.e`
- [ ] `SosScreen.kt` — uses `isGuardian` (not `.value`), has pulse animation
- [ ] `MapScreen.kt` — `@OptIn` on function declaration, `AnimatedVisibility` for banner, `animateDpAsState` for search bar, 4× `remember` for bitmaps
- [ ] `FeedbackDialog.kt` — `mutableStateOf(if (isGuardian) 5 else 0)`, no inline `rating = 5`, star scale animation
- [ ] `ReportsScreen.kt` — no `padding(bottom = 16.dp)` on outer Box, `AnimatedVisibility` for panel
- [ ] `ProfileScreen.kt` — 3× `HorizontalDivider`, `animateColorAsState` for dot
- [ ] `BottomNavigationBar.kt` — `items` is local val, `animateColorAsState` + `animateFloatAsState` in `NavItem`
- [ ] `ControlsOverlay.kt` — file deleted
