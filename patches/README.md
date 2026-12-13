# ELK 0.9.1 MrTree patch

For the Layered compound sizing, label order and #1159 port ordering fixes, see [LAYERED.md](LAYERED.md).

This directory contains a source-built Eclipse feature patch for ISD 6.1.
It aligns the final segment of ordinary adjacent-level tree edges with the
DOWN, UP, LEFT or RIGHT layout direction, shortening the segment when space
is insufficient. Node placement and special edge routes retain their existing
behavior.

## Provenance

- ELK base: tag `v0.9.1`, revision `62d5909f96fad541bc101ad52dabaece6b7eab7e`.
- Backport supplied for ISD: `1abcb4291492b06ef35e0d99d413a872dff56b23`
  (`MrTree: Align final edge segments with the layout direction (#1278)`).
- `plugins/org.eclipse.elk.alg.mrtree/src/`, images, execution environment and
  upstream notices come from that backport. The Java sources and `Tree.melk`
  are unchanged.
- The two `src-gen` classes are included so that builds do not need the ELK
  metadata generator. They match the ELK 0.9.1 generated classes, with the option
  description updated to match the backported `Tree.melk`.
  Reference source archive:
  [org.eclipse.elk.alg.mrtree-0.9.1-sources.jar](https://repo.maven.apache.org/maven2/org/eclipse/elk/org.eclipse.elk.alg.mrtree/0.9.1/org.eclipse.elk.alg.mrtree-0.9.1-sources.jar),
  SHA-256 `ccfb0eebdc948e0a85549c9e1b3edafe3da3efb2e936cc0223c12a8aa126c2ef`.

All required sources are stored in this repository. Building does not depend
on a sibling ELK checkout, an uncommitted workspace state or downloading the
backport commit.

## Eclipse patch scope

The feature `org.obeonetwork.is.designer.elk.mrtree.patch` uses
`<import feature="org.eclipse.elk.algorithms.feature" version="0.9.1" patch="true"/>`.
It replaces that feature's exact dependency on `org.eclipse.elk.alg.mrtree`
0.9.1 with **0.9.1.isd61mrtree1**. The other ELK bundles retain their original
versions. This is an Eclipse feature patch as defined in the
[Eclipse feature manifest reference](https://help.eclipse.org/latest/topic/org.eclipse.platform.doc.isv/reference/misc/feature_manifest.html).

The bundle retains the upstream `JavaSE-11` requirement and compiles with
`--release 11`. Its Maven version, OSGi version and patch feature reference
must remain identical. Increment `isd61mrtree1` when changing the bundled
sources. The feature version follows ISD's `6.1.0.qualifier` convention.

## Maven integration

Prerequisites: JDK 21, Maven and access to ISD's configured p2 repositories.
Set `JAVA_HOME` to a JDK 21. Commands below run from the `InformationSystem` repository root.

The existing model/design repository build compiles both new modules and
publishes the patch in the **Information System - Platform patches** category:

```powershell
mvn -B -ntp -f releng/org.obeonetwork.informationsystem.parent/pom.xml clean verify
```

To verify just the patch and its parent:

```powershell
mvn -B -ntp -f releng/org.obeonetwork.informationsystem.parent/pom.xml -pl ":org.eclipse.elk.alg.mrtree,:org.obeonetwork.is.designer.elk.mrtree.patch" -am clean verify
```

The product build also compiles both modules locally, and
`org.obeonetwork.is.designer.product.feature` includes the patch:

```powershell
mvn -B -ntp -f is-designer/releng/org.obeonetwork.is.designer.parent/pom.xml clean verify
```

No prior publication to the integration update site is required for this
product build. The plugin refers directly to the existing
`isrepository.target` file. The feature uses `isdesigner.target` to also resolve
the shared ISD license when its Maven parent is outside the product reactor.
The `.target` and `.tpd` files need no new
remote patch IU.

Do not rebuild the installation being used as the development IDE. Use a
separate checkout or a source snapshot for product verification while it is
running.

## Validation (12 December 2026)

With Maven 3.9.9, Tycho 5.0.2 and JDK 21:

- Targeted `clean verify` from the main ISD parent: **BUILD SUCCESS** for the
  parent, patched plugin and feature patch.
- Complete product reactor, `verify -DskipTests`: **BUILD SUCCESS**, 10 modules,
  with Windows x86_64, Linux x86_64, macOS x86_64 and macOS aarch64 archives.
  This ran in an isolated source snapshot to preserve the running IDE.
- All four materialized products register exactly one MrTree bundle, at
  `0.9.1.isd61mrtree1`, and contain the feature patch. The 13 other ELK bundles
  match the reference installation byte for byte.
- The 20 existing edge routing regression cases from ELK commit
  `169b1201fe956f8e8c4aa02b830c1e2552164e54` pass against the compiled patch and
  the generated Windows product. The original ELK 0.9.1 bundle reproduces the
  eight expected failures. The generated classes target Java 11 (major 55).
- The 49 retained upstream source/resource/settings files match commit
  `697658ee7c1826590bc5bb0004f53a0647c5aca7` by Git blob hash.

This validates packaging and the existing routing regression cases. The full
model/design reactor and interactive use of the newly assembled products
were not exercised in this check.
## Maintenance

Recheck the patched feature ID and its exact version when upgrading the ELK
base. Remove the patch modules from both Maven reactors, the product feature
and the repository category once the base contains the routing fix. If
`Tree.melk` changes, regenerate the two option classes with the matching ELK
metadata generator and retain the upstream license notices.

## Sirius ELK connector patch

See [SIRIUS-ELK.md](SIRIUS-ELK.md) for the second Eclipse feature patch, including
Sirius Desktop issue #782's self-loop containment fix and the Maven integration.
