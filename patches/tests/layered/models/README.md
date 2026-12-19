# E-BookStore #1159 reproduction models

These EMF/XMI fixtures retain the two ELKT exports from the E-BookStore
Cinematic Package Diagram used to reproduce the LayerSweep bestSweep NPE.
The original exports and analysis are under `repro/cinematic/layersweep-npe/`
in the parent ISD project directory.

| Fixture | Source export | Source SHA-256 |
| --- | --- | --- |
| `ebookstore-package-input.elkg` | `input.elkt` | `07f28863139c65fb3d2413901bc2bb883726371066f36959855a136f5d7e4e16` |
| `ebookstore-package-input-latest.elkg` | `input-latest.elkt` | `55e3f7e7d8426556d84f475d58fcfa32c08213b9a7c22b5bf9acf157896fa90b` |

Conversion used the ELK 0.9.1 ELKT parser and `ElkGraphResourceFactory`.
The root `CoreOptions.NO_LAYOUT` is set to false; Sirius's exported true
would skip computation. All other model options, element order, labels,
geometry and graph connections come from the original exports.

The serialized models require only the existing ELK/EMF runtime to load.
They do not require the ELKT parser, Docker, the parent project's reproduction
files or a sibling ELK checkout when running the regression suite.
