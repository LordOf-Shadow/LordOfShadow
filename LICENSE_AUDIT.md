# License Audit

**Audit scope:** project source dependencies and prospective content sources as recorded on 2026-12-28. This is an engineering intake checklist, not legal advice or a guarantee that every transitive dependency has been audited against a final distribution build.

## Runtime dependency notices

| Dependency | License / action |
|---|---|
| SceneView 4.83.0 | Apache-2.0; include required NOTICE text in distribution |
| Google Filament (through SceneView) | Apache-2.0; retain upstream notices |
| Kotlin / Kotlin Coroutines | Apache-2.0 |
| Jetpack Compose / AndroidX / Media3 / DataStore | Apache-2.0; include notices for shipped libraries |
| Gradle / Android Gradle Plugin | Build tools, not bundled game content; comply with their respective terms in developer environment |

## Asset sources with notable terms

- Poly Haven and ambientCG publish CC0 asset libraries; retain downloaded item page and verify the individual asset record.
- Quaternius assets use the Quaternius Asset License; read the exact pack terms and restrictions on standalone redistribution.
- Kenney commonly publishes CC0 packs, but retain each pack page/readme.
- Khronos glTF sample models have per-asset licensing/credit files; never treat the whole repo as one license.
- Freesound and OpenGameArt vary by individual submission.
- Fab, Sketchfab, TurboSquid and CGTrader assets use account/product/seller-specific licenses; retain the actual checkout/license record.
- Sonniss GDC bundles have an EULA; preserve it with the selected sound records and do not repackage the source library as a standalone collection.
- ZapSplat's basic terms may require attribution; the exact current account tier and file terms must be attached to the imported asset record.

## Release gate

Before shipping an APK, generate a complete software bill of materials/dependency notice set from the resolved Gradle graph; check transitive licenses; verify each binary asset against its own license; scan for accidental third-party files; include attribution/NOTICE files; confirm paid-marketplace asset redistribution rules; and have counsel review any uncertain obligations. `tools/validate_assets.py --strict-production` also blocks release while required production assets remain pending.
