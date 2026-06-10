# Jetpack Compose Animation — Lesson 3: Easing

Animations are not just about **moving from A to B**.  
They are about *how* that movement happens over time.

Two animations can:
- last the same duration, and
- cover the same distance,  

yet feel completely different depending on their **easing function**.

## What is Easing?

An **easing** function defines how a timeline fraction `t ∈ [0,1]` progresses.  
Instead of passing `t` directly to `lerp`, we remap it:
`t -> easing.transform(t) -> lerp(...)` 

This means the distance or property being animated is not updated at a constant rate — it speeds up, slows down, or even overshoots depending on the easing.

## Pattern
1. Animate a base fraction with `Animatable(0f..1f)`.
2. For each property, compute `local = easing.transform(base)`.
3. Interpolate values with `lerp(start, end, local)`.

```kotlin
val base = t.value                // 0..1 from Animatable
val local = easing.transform(base) // warp time
val x = lerp(startX, endX, local)  // apply to property
```

## Demo [link here](https://gist.github.com/Kyriakos-Georgiopoulos/a39f34373542c65ed4af6a7ef13e47a8)

We move four circles across the screen, all with the same:
- duration
- distance

But each uses a different easing:
- **Linear** → robotic, constant speed  
- **FastOutSlowIn** → quick start, smooth finish (Material Design default)  
- **LinearOutSlowIn** → steady start, then slows down (good for exits)  
- **Bounce / Overshoot** → playful, expressive  

Even though the numbers are identical, the perception is drastically different.

## Takeaways

- Easing is about perception of time, not duration.
- Different easings communicate different emotions and affordances.
- Swap easings to experiment without rewriting logic.
- Use FastOutSlowIn for most UI motion, LinearOutSlowIn for natural exits, and playful easings (bounce, overshoot) for micro-interactions.
