# ELK 0.9.1 Layered feature patch

This source-built Eclipse feature patch preserves compound node dimensions and
node label reading order in vertical layouts. `HierarchicalNodeResizingProcessor.resizeGraph()` compares
calculated sizes in internal LTR coordinates with minimum sizes in input
coordinates. The fix transposes a local copy of the minimum for UP and DOWN.
`LGraphAdapters` compensates for the final vertical mirror when stacking labels
in UP (and LEFT with rotational congruency). `GraphTransformer` copies placement
enum sets before mirroring so it preserves shared input options such as V_TOP.
The #1159 backport also skips parent port reordering when the initial model
order is already optimal and no best sweep has been recorded.

## Sources and scope

- Base: ELK tag `v0.9.1`, revision `62d5909f96fad541bc101ad52dabaece6b7eab7e`.
- Width fix: `e28be75ad64073def61f66d00d39cc49c5b8f462`.
- Label order fix: `962389e237c2981f9e953990fc645d2fb181910c`.
- Parent port ordering fix: `17d00bfc6f47aa8e1fb2572118071ecc0ba625ed`
  ([ELK #1159](https://github.com/eclipse-elk/elk/issues/1159)),
  matching the 0.9.1 backport `6a4be9071893a599c7d497ae16f7167287643fcb`.
- Full upstream Layered sources, resources and settings are stored under
  `plugins/org.eclipse.elk.alg.layered/`. Only the requested fixes and packaging
  metadata are changed. The previous width and label fixes are retained.
- The Eclipse project uses the same Java/PDE builders as the MrTree patch;
  Xtext and Checkstyle builders are unnecessary for these vendored sources.
- Generated `LayeredOptions` and `LayeredMetaDataProvider` are copied unchanged
  from the published 0.9.1 source archive:
  [org.eclipse.elk.alg.layered-0.9.1-sources.jar](https://repo.maven.apache.org/maven2/org/eclipse/elk/org.eclipse.elk.alg.layered/0.9.1/org.eclipse.elk.alg.layered-0.9.1-sources.jar),
  SHA-256 `a37b7bb1af79f4a66e8015b63d1a5448ce6734e64c54add2b20845dd45d8e893`.

The build needs neither a sibling ELK checkout nor MELK generation. The bundle
retains Java 11 as its execution environment and bytecode target.

## Feature patch and build

`org.obeonetwork.is.designer.elk.layered.patch` patches exactly
`org.eclipse.elk.algorithms.feature` **0.9.1** using `patch="true"` and replaces
its Layered dependency with **0.9.1.isd61layered3**. The existing MrTree feature
patch replaces a different bundle in the same base feature.

The successive ISD changes can be tested independently:

| Stage | Bundle version | Behavior |
| --- | --- | --- |
| First commit | 0.9.1.isd61layered1 | Compound width/minimum size fix only |
| Second commit | 0.9.1.isd61layered2 | Width fix plus label order and placement option preservation |
| Third commit | 0.9.1.isd61layered3 | Previous fixes plus the #1159 parent port ordering guard |

The plugin and feature are built in both ISD reactors. The product feature
includes the patch and the design repository publishes it in
**Information System - Platform patches**. The plugin uses `isrepository.target`;
the feature uses `isdesigner.target` to resolve the shared ISD license.

From the repository root, with JDK 21 and Maven 3.9.9:

```powershell
mvn -B -ntp -f releng/org.obeonetwork.informationsystem.parent/pom.xml '-Dtycho.localArtifacts=ignore' -pl ':org.eclipse.elk.alg.layered,:org.obeonetwork.is.designer.elk.layered.patch' -am clean verify
mvn -B -ntp -f is-designer/releng/org.obeonetwork.is.designer.parent/pom.xml '-Dtycho.localArtifacts=ignore' clean verify
```

Run the product build in an isolated source snapshot while the original product
serves as an IDE. Do not overwrite that active installation.

## Regression checks

The 123 tests are retained under `tests/layered/src/`. The 48 dimension cases cover all
four directions, both direction congruencies, INCLUDE_CHILDREN and
SEPARATE_CHILDREN, wide titles, root minimums and asymmetric compound minimums.
The 64 label cases cover order, shared options, five successive layouts and
edge direction. One additional test covers detached nodes. Eight external-port
checks cover four directions, with model ordering and with NONE, over five
layouts each. Two fixtures retain the full E-BookStore reproductions of #1159.
`-WidthOnly` selects the first 48 cases. Layout output fixes compound sizes,
so successive tests
restore the input sizing options while retaining previous geometry and labels.
Run against the source-built bundle or the bundle in an assembled product:

```powershell
& ./patches/tests/layered/Run-Tests.ps1 -BundlePath ./patches/plugins/org.eclipse.elk.alg.layered/target/org.eclipse.elk.alg.layered-0.9.1.isd61layered3.jar
```

`-PluginsDirectory` selects another assembled product's plugins directory.
The test sources are self-contained in ISD and are not shipped in the bundle.

Initial width-only validation: the targeted reactor builds its three modules
successfully with JDK 21, Maven 3.9.9 and Tycho 5.0.2. All 48 dimension tests
pass against the resulting `0.9.1.isd61layered1` bundle. Generated p2 metadata
contains the exact 0.9.1 patch scope and the replacement bundle dependency.

Final validation with both fixes (12 December 2026):

- Targeted plugin/feature build: **BUILD SUCCESS**, three modules; **113 tests**
  pass against the source-built `0.9.1.isd61layered2` bundle.
- Complete product build in an isolated source snapshot: **BUILD SUCCESS**,
  **14 modules**, in 4 min 34 s; Windows x86_64, Linux x86_64 and macOS Intel/ARM
  archives generated. JDK 21, Maven 3.9.9, Tycho 5.0.2 and
  `-Dtycho.localArtifacts=ignore` were used.
- All four products register one Layered bundle at `0.9.1.isd61layered2`, one
  MrTree bundle at `0.9.1.isd61mrtree1` and one Sirius ELK bundle at
  `7.5.0.isd61elk1`, with all three feature patches and their exact bases.
  Their binaries match the source-built artifacts. The 12 other ELK bundles
  match the reference installation byte for byte.
- The generated Windows product passes **113 Layered, 20 MrTree and 10 Sirius
  ELK regression tests**. The Layered bundle retains Java 11 bytecode (major 55).
- Provenance checks: 261 retained upstream files match the 0.9.1 archive;
  the three changed Java files match the two ELK fixes after Git line-ending
  normalization; the two generated files match the published source archive.

Local verification artifacts are under `.local/layered-patch-build/` in the
parent ISD project directory: `product-build.log`, `product-verification.json`,
`sources-order.json` and `product-*-tests.log`. The active IDE product was not
rebuilt or replaced. The complete model/design reactor and an interactive Sirius
layout session were not run during this packaging verification.

## Trying the diagrams locally

The parent project directory contains **`ISD-Layered.lnk`**, which launches the
isolated Windows product using Java 21 and the dedicated workspace
`workspaces/runtime-ISD-Layered/`. It does not share the IDE's workspace.

Import your test projects with **Copy projects into workspace** selected. The
repository sample `samples/plugins/org.obeonetwork.is.samples/contents/E-BookStore`
is another starting point. Open a diagram and use **Diagram > Layout > All**.
Check titles, the order of list items and successive layouts. The independent
CreateAccount case keeps UP, measures 119 x 104 and reads
email/password/name/validate/cancel after both fixes.

In **Help > About > Installation Details > Plug-ins**, check that
`org.eclipse.elk.alg.layered` is **0.9.1.isd61layered3** for the current bundle.
The existing shortcut still launches the earlier `0.9.1.isd61layered2` snapshot;
the #1159 verification uses a separate build, without replacing that installation.
The product uses the
business plugins from the configured integration target, as in the other
product patch builds; this feature replaces only the Layered engine.

## Parent port ordering (#1159)

With INCLUDE_CHILDREN, an edge from an external node to a nested node creates
external ports during Layered processing. NODES_AND_EDGES can accept an initial
order with zero crossings without recording a best sweep. Accessing that absent
sweep during parent port reordering caused a NullPointerException. The backport
adds exactly the upstream `getBestSweep() != null` guard to
`LayerSweepCrossingMinimizer`; it does not change model ordering options.

The portable fixtures under `tests/layered/models/` are EMF/XMI copies of the
two E-BookStore exports used for reproduction. Their README records provenance
and checksums. Only the root `noLayout` is set to false, because Sirius adds true
to freeze an export for visualization. The regression runner copies these models
to its test classpath and needs no ELKT parser or sibling source checkout.

Negative control: the previous `0.9.1.isd61layered2` bundle runs all 123 cases;
the four minimal NODES_AND_EDGES cases and both E-BookStore exports reproduce
the bestSweep NPE (six failures). The original 113 cases and four NONE controls
pass. The new bundle passes all 123 cases.

Validation of `0.9.1.isd61layered3` (13 December 2026):

- Targeted Maven reactor: **BUILD SUCCESS**, three modules, 1 min 27 s.
- Full product reactor in an isolated source snapshot: **BUILD SUCCESS**,
  **14 modules**, 7 min 21 s; four archives generated with JDK 21, Maven 3.9.9,
  Tycho 5.0.2 and `-Dtycho.localArtifacts=ignore`.
- All four materialized products register exactly one Layered bundle at
  `0.9.1.isd61layered3`. The MrTree and Sirius ELK patches remain installed,
  and the 12 other ELK bundles are byte-identical to the reference installation.
- **123 Layered + 20 MrTree + 10 Sirius ELK tests pass** against the generated
  Windows product. No interactive Sirius session was run.
- `LayerSweepCrossingMinimizer` matches the upstream 0.9.1 backport exactly.
  The three earlier corrected classes still match their fixes, 260 retained
  upstream files match v0.9.1, and both generated metadata classes are unchanged.
  The runtime bytecode remains Java 11 (major 55).

Builds, test logs and provenance reports are under
`.local/layersweep-patch-build/` in the parent ISD project directory. The earlier
isolated product and the IDE installation were not replaced. This validation
does not include the full model/design reactor.
## Maintenance

Keep the bundle qualifier identical in its manifest, POM and feature reference.
Increment it when adding a fix. Recheck the exact base feature when upgrading
ELK, and remove the patch when the base includes the fix. No existing diagram
layout options are changed by this patch.
