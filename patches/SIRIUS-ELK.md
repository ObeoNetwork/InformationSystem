# Sirius ELK self-loop patch

This Eclipse feature patch includes Sirius Desktop fix
`95f6968a2e43b1a9f38366f455b167ff53f5f802` for
[sirius-desktop#782](https://github.com/eclipse-sirius/sirius-desktop/issues/782).
When an edge starts and ends on the same ELK node, the connector must use
that node's parent as the edge container.

## Sources and versions

- Source-built plugin: `plugins/org.eclipse.sirius.diagram.elk/`.
- Binary version: **7.5.0.isd61elk1**, compiled with **Java 17** as upstream.
- Feature patch: `org.obeonetwork.is.designer.sirius.elk.patch`, version
  `6.1.0.qualifier`, using the shared `org.obeonetwork.is.license` feature and
  the same provider/copyright properties as the MrTree patch.
- Exact feature being patched: **org.eclipse.sirius.diagram.elk.feature
  7.5.0.202601281512**. The `patch="true"` import replaces its exact dependency
  on the original connector bundle with `7.5.0.isd61elk1`.

All 26 retained upstream files (Java sources, resources, project and settings)
match the supplied Sirius commit by Git blob hash. Only the Maven integration,
bundle version and inclusion of the upstream `about.html` in the binary archive
are adapted. No sibling Sirius checkout is needed during the ISD build.

Comparison with the published sources of the installed Sirius
`7.5.0.202601281512` bundle confirms that the only Java difference is the supplied
commit: two parent lookups and the connector copyright year.

## Maven integration

The main ISD reactor builds the plugin and feature, and the design repository
publishes the patch in **Information System - Platform patches**. The product
reactor also builds the two modules locally, and the product feature includes
the patch alongside the existing MrTree, HiDPI and JPEG patches.

Set `JAVA_HOME` to JDK 21. From the `InformationSystem` repository root:

```powershell
mvn -B -ntp -f releng/org.obeonetwork.informationsystem.parent/pom.xml -pl ":org.eclipse.sirius.diagram.elk,:org.obeonetwork.is.designer.sirius.elk.patch,:org.eclipse.elk.alg.mrtree,:org.obeonetwork.is.designer.elk.mrtree.patch" -am clean verify
mvn -B -ntp -f is-designer/releng/org.obeonetwork.is.designer.parent/pom.xml clean verify
```

List both plugins and features when selecting a partial reactor with `-pl`;
`-am` alone does not add the patched binary modules from p2 requirements.

Plugins use `isrepository.target` to compile against the existing runtime.
The two patch features use `isdesigner.target`, which also provides the shared
ISD license. Their direct target-file references work when the main Maven
parent is outside the product reactor. No new remote IU is added to the targets.

The existing MrTree feature POM also has its XML declaration moved before its
copyright comment, as required for Maven to parse it.

Do not rebuild the installation being used as the development IDE. Verification
can use an isolated source snapshot instead.

## Validation (12 December 2026)

With Maven 3.9.9, Tycho 5.0.2 and JDK 21:

- Main reactor restricted to the two plugins, their patch features and parent:
  **BUILD SUCCESS**, five modules.
- Complete product reactor in an isolated source snapshot:
  **BUILD SUCCESS**, 12 modules, with all four target-platform archives.
- All four materialized products register exactly one Sirius ELK bundle at
  `7.5.0.isd61elk1` and one MrTree bundle at `0.9.1.isd61mrtree1`. Both feature
  patches and their exact base features are present. The 13 other ELK bundles
  match the reference installation byte for byte.
- The 10 containment regression tests pass against the compiled patch and the
  generated Windows product. The original bundle reproduces the three expected
  self-loop failures. The 20 existing MrTree routing tests also pass with that
  Windows product.
- Generated p2 metadata confirms the exact patch scope and replacement version;
  the bundle retains Java 17 bytecode and all required extension resources.

The full model/design reactor and interactive use of the newly assembled product
were not exercised. The running IDE installation was preserved.
## Maintenance

Increment the bundle qualifier in the manifest, plugin POM and feature plugin
reference whenever its sources change. Recheck the exact patched feature version
when updating Sirius. Remove the two modules, repository entry and product include
when the Sirius base contains issue #782's fix.
