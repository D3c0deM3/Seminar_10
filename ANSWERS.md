# Seminar 10 — Jetpack Compose Phases (FramePhases)

Project: `FramePhases`, package `uz.ttpu.framephases`, Kotlin + Compose + Material 3, minSdk 24.
Open the `Seminar 10` folder in Android Studio and run it.

**Switching demos:** change `CURRENT_DEMO` at the top of `MainActivity.kt` (one demo at a time), run,
then filter Logcat with the tag listed next to that demo (`tag:Phases`, `tag:Parallax`, `tag:Derived`,
`tag:Skip`, `tag:Cycle`, `tag:StackBelow`).

| Question | File | Demo(s) |
|---|---|---|
| Q4 | `PhaseLog.kt`, `LectureTree.kt` | `LectureTree` |
| Q5 | `PaddingDemo.kt` | `Padding` |
| Q6 | `OffsetDemo.kt` | `Offset`, `OffsetExperiment` |
| Q7 | `ColorDemo.kt` | `Color`, `ColorBackground` |
| Q9 | `Parallax.kt` | `ParallaxSlow`, `ParallaxFast` |
| Q10 | `ScrollToTop.kt` (TODO 3 done) | `ScrollToTopNaive`, `ScrollToTopDerived` |
| Q11 | `Skipping.kt` | `Parent`, `ParentLambda` |
| Q13 | `Cyclic.kt` | `Cyclic`, `CyclicFixed` |
| Q14 | `StackBelow.kt` (TODOs 1–3 done) | `StackBelow`, `StackBelowThree` |

> The hands-on answers below say what the log *should* show, based on how Compose works.
> Check each one against your own Logcat. Pixel values depend on the emulator's density.

---

## Part 1 — The frame

### Q1 — The three phases
**(a)**
1. **Composition** (*what* to show): runs the composable functions and outputs a **UI tree** of layout nodes.
2. **Layout** (*where* to place it): measures and places every node and outputs a **size and an (x, y) position** for each one.
3. **Drawing** (*how* it renders): each node draws itself onto a Canvas and outputs the **pixels** on screen.

**(b)** Two steps: **measurement** and **placement**.

**(c)** A `LazyColumn` composes only the items that fit on screen. It knows how many fit only once it
knows its own size, and it gets that size from its parent's constraints during layout. So the children are
composed *during* the LazyColumn's layout phase (subcomposition). Example: a contacts list or a chat screen
composes about 10 rows on a phone and more on a tablet, and composes new rows as you scroll.
`BoxWithConstraints` works the same way: its content depends on the constraints it receives.

**(d)** Compose does not redo work it doesn't need to. It **tracks which state each phase reads** and
re-runs only the scopes/phases that read a changed value. It **skips** composables whose inputs did not change
(smart recomposition), and it reuses measure and draw results for nodes that were not invalidated.

### Q2 — Walking the layout algorithm
**(a)** Order of events (the lecture's style):
1. Row: measure children → measure **Image**
2. Image has no children → decides its size 48×48 → reports to Row
3. Row measures **Column** → Column measures its children
4. **Text A** measured → 100×20
5. **Text B** measured → 80×20
6. Column decides its size → places Text A, then Text B
7. Row decides its size → places Image, then Column

Measuring goes top-down (parent asks, children answer) and sizes come back bottom-up. In the real runtime,
placement also goes top-down: Row places Image and Column, then Column's placement runs and places
Text A and Text B. Q4 shows this.

**(b)**
- Column = max(100, 80) × (20 + 20) = **100×40**
- Row = (48 + 100) × max(48, 40) = **148×48**
- Positions relative to the Row: Row (0,0) · Image (0,0) · Column (48,0) · Text A (48,0) · Text B (48,20)

**(c)** Each node is visited **once** (measured once, placed once). Compose allows only **one measure pass**,
so layout time grows **linearly** with the number of nodes. If every level measured its children twice, the
visits would double at each level: a node at depth *d* would be measured 2^d times, so the cost would be
**exponential** in tree depth. That is why deeply nested layouts were slow in the old View system.

**(d)** The **composition** phase produced the tree. Each node is a **layout node**: its modifiers, its
measure policy (how it measures and places its children), its list of children, and later its measured size
and position.

### Q3 — State reads and restart scopes
**(a)** Yes, they are equivalent. The delegate `by` just calls `.value` for you. In both cases the read happens
**when the state is used** (when `paddingState.value` or `padding` is evaluated in the
`Modifier.padding(...)` call), not when it is created with `remember { mutableStateOf(...) }`.

**(b)**
- **Text("A")**: `offsetX` is read inside the `offset { }` lambda, so the read happens in the
  **layout phase (placement)**. When it changes, Compose re-runs only the placement of Text A, and then
  drawing. There is no recomposition.
- **Text("B")**: `offsetX` is read in the composable body (`with(LocalDensity.current) { ... }`), so the
  read happens in **composition**. When it changes, the enclosing scope **recomposes**, a new lambda
  captures the new `offsetPx`, and then layout and drawing run.

**(c)** A **restart scope** is a piece of code that Compose can re-execute by itself when a state it read
changes. Compose remembers which state reads happened inside it. For a read made directly in a composable's
body, the restart scope is **the nearest enclosing composable function that is not inline**, usually the
composable function itself. `Row`, `Column` and `Box` are inline, so they don't create their own scope.

---

## Part 2 — Seeing the phases

### Q4 — First frame (`LectureTree`, `tag:Phases`)
Expected first frame:
```
LectureTree: composition
Row: layout/measure
Image: layout/measure
Column: layout/measure
Text A: layout/measure
Text B: layout/measure
Row: layout/place
Image: layout/place
Column: layout/place
Text A: layout/place
Text B: layout/place
Row: draw
Image: draw
Column: draw
Text A: draw
Text B: draw
```
The measure order matches the lecture's trace (Row → Image → Column → Text A → Text B, depth-first).
A "layout/measure" line is printed when a node *starts* measuring, so a parent appears before its children,
even though the parent decides its own size only after its children report back.
**Rotation:** everything runs again (composition, layout and draw), because a configuration change
destroys and recreates the Activity. `setContent` builds a brand-new composition, and plain `remember`
state is lost too.

### Q5 — Composition read (`Padding`)
Prediction for one tap: `PaddingDemo: composition`, `padding demo: layout/measure`, `layout/place`, `draw`.
All four should appear. `padding` is read while the modifier chain is built, so the whole `PaddingDemo`
scope recomposes. The new padding changes the constraints and size, so layout and drawing follow.
(The `logPhases` lambdas are also re-created on every recomposition, so its measure always re-runs.)

### Q6 — Layout read (`Offset`)
One tap on **Move**: **no** composition line and **no** `layout/measure`. You should see only
`offset demo: layout/place` (and `draw` if the element is redrawn at its new position). The read is inside the
placement lambda, and measuring and placing have separate restart scopes, so only placement re-runs.
**Experiment (`OffsetExperiment`):** now `OffsetDemoExperiment: composition` appears, followed by
measure, place and draw. `offsetX` is now read in the composable body, so the change invalidates
composition, and the rebuilt modifier chain has to be laid out and drawn again.

### Q7 — Draw read (`Color`)
Canvas version: one tap prints only `color demo: draw`. There is no composition and no layout, because
`color` is read inside `onDraw`.
`background(color)` version (`ColorDemoBackground`): composition, measure, place and draw all appear, because
the value is read when the modifier is built.
**Lesson:** the state is *stored* in the same place in both versions (`remember` in the body). Only the
place where it is **read** changed, and that decides which phases re-run.

### Q8 — Which phase re-runs?
| | Read in | Composition | Layout | Drawing |
|---|---|---|---|---|
| (a) `padding(p)` | composition | runs | runs | runs |
| (b) `offset { IntOffset(p,0) }` | layout (placement) | skipped | runs (placement only) | only if size or position changed |
| (c) `offset(p)` (Dp) | composition | runs | runs | runs |
| (d) `Canvas { drawRect(c) }` | drawing | skipped | skipped | runs |
| (e) `Layout { m, cs -> s }` | layout (measure) | skipped | runs | only if size or position changed |
| (f) `drawWithContent { c }` | drawing | skipped | skipped | runs |

For a value that changes **every animation frame**, use a deferred read. For position, use **(b)**: it skips
composition and measurement and only re-places. For a color or another visual value, (d)/(f) are cheaper
still, since only drawing runs. Reading it in composition (a)/(c) would recompose the whole scope 60+ times
per second.

---

## Part 3 — Optimizing state reads

### Q9 — Parallax
`ParallaxSlow` logs a new `slow: composition #N` on almost every scroll event. After about 3 s of scrolling
it reaches tens to hundreds. `ParallaxFast` stays at `fast: composition #1`.
**Slow:** each scroll event triggers **composition, layout and drawing**. **Fast:** each scroll event
triggers only **layout (placement) and drawing**.

### Q10 — derivedStateOf
Naive: one recomposition each time `firstVisibleItemIndex` changes, so about 30 or more after scrolling 30
items. Derived: about 2 (the initial one, plus one when the Boolean flips to `true`).
The difference is large because the naive version subscribes to the *index*, which changes on every item.
`derivedStateOf` re-runs its calculation on each change but notifies readers only when the **result**
(`true`/`false`) changes.
TODO 3 is done: `onClick = { scope.launch { listState.animateScrollToItem(0) } }` with
`rememberCoroutineScope()`.

### Q11 — Skipping and deferred reads (`tag:Skip`)
1. **Value version (`Parent`)**, 3 taps: Parent ×3, Child ×3, Sibling ×0. Sibling has no changed inputs,
   so it is skipped.
2. **Lambda version (`ParentLambda`)**, 3 taps: Parent ×0, Child ×3, Sibling ×0.
3. In step 1, `count` was read in Parent's body, so Parent's **restart scope** was invalidated and Parent
   re-ran. Now Parent only passes the same (remembered) lambda, so its inputs and reads did not change.
   The read moved into `Child`, so only Child's restart scope is invalidated and re-executed.

---

## Part 4 — Cyclic phase dependency

### Q12 — Two frames for one layout (image = 360 px)
- **Frame 1:** composition reads `imageHeightPx = 0`, so the text gets top padding 0 dp. During layout the
  image measures 360 px, and `onSizeChanged` fires and writes 360. That write **schedules a recomposition**.
  The frame is drawn with the **text overlapping the top of the image** (wrong).
- **Frame 2:** composition reads `imageHeightPx = 360`, so the top padding is 360 px converted to dp.
  During layout the image is still 360 px, so `onSizeChanged` does **not** fire and no recomposition is
  scheduled. The text is drawn **below the image** (correct, but one frame late).

**(a)** `toDp()` converts a *layout result* (pixels) back into an *input for composition* (dp). That means
the code is doing layout by hand through state, in the wrong phase.
**(b)** The pattern: **read a layout result** (`onSizeChanged`/`onGloballyPositioned`) → **write it into
state** → **use that state in a layout modifier** (padding, size, offset) during composition.
**(c)** It breaks the **single source of truth** principle (and the unidirectional flow of the phases).
Layout information should flow down within one layout pass, not loop back into composition on the next frame.

### Q13 — Reproduce and fix (`tag:Cycle`)
`Cyclic`:
```
composition #1: imageHeightPx=0
onSizeChanged: height=<N>
composition #2: imageHeightPx=<N>
```
That is two compositions (N = 120 dp in px, e.g. 315 or 420 depending on density). `CyclicFixed` logs only
`fixed: composition #1`.
**Source of truth:** the **Column** (the parent layout node). In a single layout pass it measures the box,
learns its height, and places the text directly below it. No state is needed.

### Q14 — Custom layout (`tag:StackBelow`)
Two children: `measure child`, `measure child`, then one `place children`. Three children
(`StackBelowThree`): three `measure child` lines, then one `place children`.
Each child is measured **exactly once** per layout pass, and placement happens once after all measuring.
This is the "one pass" rule. Measuring a child twice in the same pass would throw an exception, and
the cost grows linearly with the number of children.
