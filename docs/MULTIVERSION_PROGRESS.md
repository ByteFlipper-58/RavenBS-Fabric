# Multiversion implementation status

This file records the actual migration state. A successful build proves source,
test and remap compatibility. A target is release-supported only after the
runtime smoke suite and module behavior checks are also complete.

## Configured build matrix

| Minecraft | Java | Compile | Unit tests | Remap JAR | Clean aggregate build | Runtime smoke |
| --- | ---: | --- | --- | --- | --- | --- |
| 1.20.1 | 17 | pass | pass | pass | pass | pending |
| 1.21.11 | 21 | pass | pass | pass | pass | pending |

Verified on 2026-09-05 with Gradle 9.6.1, Stonecutter 0.9.7 and Fabric Loom
1.17.19. `gradlew build` completed successfully for both targets, including the
mixin annotation processor validating every registered target on both API
families.

Artifacts:

| File | SHA-256 |
| --- | --- |
| `raven-bs-fabric-1.1.0+mc1.20.1.jar` | `4a03fed66f666aaff1a0c55d0fcde92c916bdaa3424a869e744f4620e6739d05` |
| `raven-bs-fabric-1.1.0+mc1.21.11.jar` | `11f21458ae176dbe8e832f12ecbbd564264d5fec95418fd8fbe79d4ecb16373f` |

The embedded metadata restricts each JAR to its exact Minecraft family and
uses Java 17/21 respectively.

## Implemented compatibility boundaries

- Raven-owned `WorldRenderFrame` and Fabric world-render registration bridge.
- Modern 1.21.11 no-depth `RenderPipeline` for ESP, tracers and trajectories;
  the 1.20.1 Tessellator path is preserved.
- GUI matrices, borders, scissor, texture drawing and player skins.
- Keyboard/mouse callbacks and movement-vector access.
- Identifier, position, inventory-slot, item, armor, attribute, enchantment and
  status-effect bridges.
- Immutable 1.21.11 velocity, explosion and teleport packet component updates.
- Render-state player and block-entity Chams command passes for 1.21.11 plus
  the legacy provider pass for 1.20.1.
- Timer, Reach, TextRenderer and ClientConnection mixin targets for both API
  families. `MixinRenderTickCounter` targets `RenderTickCounter` on 1.20.1 and
  `RenderTickCounter.Dynamic` on 1.21.11, where the `tickTime` field moved.
- Version-scoped post-effect handling: 1.21.11 keys pipelines by the trimmed id
  (`minecraft:blur`) rather than a `post_effect/` path, the Shaders option list
  is restricted to the effects that still ship, and an unknown effect is
  rejected before it reaches the renderer.
- Stable module IDs with legacy config-name fallback and unit coverage.

## Statically verified injection points

`injectors.defaultRequire` is 1, so a hardcoded `@At` target that no longer
resolves is a startup crash rather than a silent no-op. Every hardcoded
descriptor in the mixin tree was checked against the 1.21.11 named jar with
`javap -p -c -v`:

| Mixin | Target method | Call sites |
| --- | --- | ---: |
| `MixinBedBlockEntityRenderer` | `renderPart` | 1 |
| `MixinChestBlockEntityRenderer` | `render(ChestBlockEntityRenderState, …)` | 3 |
| `MixinShulkerBoxBlockEntityRenderer` | `render(MatrixStack, OrderedRenderCommandQueue, …)` | 1 |
| `MixinLivingEntityRenderer` | `render` at `MatrixStack.pop()` | 1 |
| `MixinClientPlayerEntity` | `applyMovementSpeedFactors` | 1 |

All resolve, and every `submitModel` call site carries owner
`OrderedRenderCommandQueue` with the exact 10-argument descriptor the mixins
declare. Notes that follow from the disassembly:

- The Chest redirect intentionally covers all three call sites (single chest
  plus both halves of a double chest) and needs no world-render guard, because
  `ChestBlockEntityRenderer` implements only `BlockEntityRenderer`; item and GUI
  chests go through the separate `ChestModelRenderer`.
- Bed and Shulker do need their `ThreadLocal` guard. `BedBlockEntityRenderer`
  reaches `renderPart` from both `render` (once) and `renderAsItem` (twice), and
  the Shulker world pass delegates into the same item-facing `render` overload
  the redirect sits on.
- `LivingEntityRenderer` has two `render` methods, but the erased
  `EntityRenderState` overload is `ACC_BRIDGE, ACC_SYNTHETIC`, so the unqualified
  `method = "render"` selector is not ambiguous.

This does not close gate 1 below: it proves the targets exist, not that every
mixin applies cleanly in a running client.

## Known runtime gates

1. Launch both JARs and verify all mixins apply with zero injection errors.
2. Verify player Chams and the new BedESP/ChestESP/Shulker command-queue passes
   on 1.21.11, including the guard that excludes GUI/held-item rendering.
3. Exercise ESP, tracers, trajectories and Radar on both render backends.
4. Exercise Velocity, NoRotate, FakeLag, Timer and Reach against a test server.
5. Verify screen input, config migration and all 95 registered modules.
6. Optional parity work: bundle replacements for the ten post effects 1.21.11
   removed (Bits, Antialias, Desaturate, Flip, Notch, NTSC, Outline, Phosphor,
   Sobel, Wobble). Without them 1.21.11 exposes only Blur, Creeper, Invert and
   Spider. This is no longer a crash risk, only reduced parity. Note that
   vanilla's `post_effect/blur.json` bakes `Radius: 0.0`, so Blur applies
   without a visible change unless the uniform is overridden.

Until these gates pass, 1.21.11 is build-ready but not release-supported.

## Versions not implemented yet

The requested range is 1.16.5 through 1.21.11. At present only the two edge
architecture targets above are configured. The next target slices are:

1. 1.16.5 (Java 8) and its legacy rendering/input baseline.
2. 1.18.2 (Java 17 transition baseline).
3. 1.19.4, 1.20.6 and 1.21.1 as intermediate API-family checkpoints.
4. Additional patch targets only where one checkpoint JAR cannot be proven
   compatible across its intended patch family.
