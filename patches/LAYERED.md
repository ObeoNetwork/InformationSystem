# ELK 0.9.1 Layered feature patch

This source-built Eclipse feature patch preserves compound node dimensions in
vertical layouts. `HierarchicalNodeResizingProcessor.resizeGraph()` compares
calculated sizes in internal LTR coordinates with minimum sizes in input
coordinates. The fix transposes a local copy of the minimum for UP and DOWN.

## Sources and scope

- Base: ELK tag `v0.9.1`, revision `62d5909f96fad541bc101ad52dabaece6b7eab7e`.
- Width fix: `e28be75ad64073def61f66d00d39cc49c5b8f462`.
- Full upstream Layered sources, resources and settings are stored under
  `plugins/org.eclipse.elk.alg.layered/`. Only the requested fix and packaging
  metadata are changed. Other backports on the sibling ELK branch, including
  the separate bestSweep fix, are not part of this patch.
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
its Layered dependency with **0.9.1.isd61layered1**. The existing MrTree feature
patch replaces a different bundle in the same base feature.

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

The 48 dimension tests are retained under `tests/layered/src/`. They cover all
four directions, both direction congruencies, INCLUDE_CHILDREN and
SEPARATE_CHILDREN, wide titles, root minimums and asymmetric compound minimums.
Run against the source-built bundle or the bundle in an assembled product:

```powershell
& ./patches/tests/layered/Run-Tests.ps1 -BundlePath ./patches/plugins/org.eclipse.elk.alg.layered/target/org.eclipse.elk.alg.layered-0.9.1.isd61layered1.jar
```

`-PluginsDirectory` selects another assembled product's plugins directory.
The test sources are self-contained in ISD and are not shipped in the bundle.

Initial width-only validation: the targeted reactor builds its three modules
successfully with JDK 21, Maven 3.9.9 and Tycho 5.0.2. All 48 dimension tests
pass against the resulting `0.9.1.isd61layered1` bundle. Generated p2 metadata
contains the exact 0.9.1 patch scope and the replacement bundle dependency.

## Maintenance

Keep the bundle qualifier identical in its manifest, POM and feature reference.
Increment it when adding a fix. Recheck the exact base feature when upgrading
ELK, and remove the patch when the base includes the fix. No existing diagram
layout options are changed by this patch.
