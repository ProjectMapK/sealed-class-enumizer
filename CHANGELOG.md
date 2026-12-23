# Changelog

Notable changes to this project are documented here.
The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), with an additional
`Internal` section for changes that leave the published API and behavior untouched.

Artifacts are versioned as `<KotlinVersion>-<PluginVersion>`, and all artifacts are released together
under the same version. See [Versioning and support policy](README.md#versioning-and-support-policy)
for what each part means.

## [Unreleased]

### Fixed

- #125: The compiler no longer crashes with "Unexpected status" when a subtype of a leaf declares
  a member named `asEnumish` (for example, an implementation of an interface leaf that overrides
  it) and that leaf has an explicitly declared companion object.
- #125: Leaves are now recognized when their file imports a function or property that has the same
  name as the hierarchy type from another package (such as a composable function `Icon` next to a
  `sealed interface Icon`). Previously they received no generated API and failed with an "abstract
  member not implemented" error.
- #125: `entries` is now read-only. Previously the shared list could be modified through a cast to
  `MutableList` or from Java (`Collections.sort`, `List.set`), which changed `entries` and
  `valueOf` for every caller.
- #125: Compiling with a Kotlin compiler that lacks the compiler-internal API this plugin relies on
  now fails with a message that names the cause and the Kotlin version in use. Previously it
  failed with an unrelated `NullPointerException` from the compiler.
- #127: Leaves are now recognized when a declaration that cannot be used from their file shares the
  name of the hierarchy type and comes earlier in name resolution: a `private` or otherwise
  inaccessible class, or a class that lacks the nested type a qualified name refers to. Previously
  such leaves failed with an "abstract member not implemented" error.
- #127: A class is no longer treated as a leaf when the simple name of its supertype resolves to a
  Kotlin built-in type (such as `Comparable` or `List`) instead of a same-named hierarchy type that
  is only star-imported, or when the hierarchy type is imported under an alias and the original
  name resolves elsewhere. Previously such a class silently received a generated companion object
  and `asEnumish()`.

### Internal

- #125: Refactored the compiler plugin and removed redundant work from its per-class checks.

## [2.5.0-0.1.5]

### Fixed

- #117: Using a typealias for `Enumized<Base.Enumish>` as a supertype of an `@Enumize` base no
  longer crashes the compiler when the alias is in the same file or resolved later. Calls to a
  protected sealed class constructor through a typealias also compile correctly.
- #117: The plugin now recognizes leaves that inherit through a typealias nested in a class in
  another package.
- #117: When a base inherits `Enumized<K>` through generic interfaces, the plugin checks the
  actual type argument and reports it in mismatch diagnostics.
- #117: The plugin now detects conflicts with default interface implementations inherited from
  other modules. It also avoids false conflicts with inherited overloads, member extensions and
  private declarations, and no longer warns that a member extension shadows `label`.
- #117: Private leaves in the same enclosing class now have distinct accessors. Previously,
  `entries` could contain duplicate values or throw `NoSuchMethodError` on the JVM.
- #119: A `typealias Enumish` declared directly inside an `@Enumize` base now triggers
  `ENUMIZE_RESERVED_NAME_CLASH` at the alias declaration. The plugin no longer generates a
  conflicting type or reports a misleading supertype mismatch.

### Internal

- #119: Refactored the compiler, Gradle and Maven plugins.

## [2.5.0-0.1.4]

### Added

- #110: `@Enumize` can be applied through an import alias. `ENUMIZE_ALIASED_ANNOTATION` is now
  reported only for typealiases.

### Deprecated

- #110: The runtime API artifacts for the `androidNative*` (Arm32 / Arm64 / X64 / X86) targets,
  following their deprecation in Kotlin 2.5. They will be removed once Kotlin stops compiling
  them.

### Removed

- #110: The runtime API artifact for the `macosX64` target, which Kotlin 2.5 no longer compiles.

### Internal

- #110: Internal refactoring of the compiler plugin (migration off a deprecated compiler API); no
  behavioral change.

## [2.4.21-0.1.3]

## [2.4.20-0.1.3]

## [2.4.10-0.1.3]

### Fixed

- #63: `@Enumize(labelCase = ...)` naming the `LabelCase` entry through an import alias is now
  converted consistently. The compile-time uniqueness check previously fell back to the project
  default in that form, so labels that collide after conversion could pass compilation.
- #63: Leaves whose supertype is written as a simple name resolved through an enclosing class's
  companion object or superclass are now recognized as hierarchy members. Previously they received
  no generated API, failing with an "abstract member not implemented" error, or with an internal
  compiler error for abstract leaves.
- #63: `ENUMIZE_EXTENSION_SHADOWED` is no longer reported for a member function named `label`,
  which does not shadow the `label` extension property.

### Internal

- #64: Internal refactoring of the compiler plugin and the build-tool plugins; no behavioral change.

## [2.4.10-0.1.2]

### Fixed

- #56: A blank `@EnumishLabel` value now falls back to the label derived from the leaf name, instead
  of being used as the label. It is reachable only by suppressing the `ENUMIZE_INVALID_LABEL` error
  that a blank value triggers; the generated label then disagreed with the compile-time uniqueness
  check.

### Internal

- #56: Hierarchy lookups in the compiler plugin are cached, lowering the compilation overhead the
  plugin adds to modules with large class graphs.
- #56: Building `entries` now fails with a diagnostic message if a leaf is missing its kind, rather
  than omitting it. The invariant holds for every accepted hierarchy, so this only guards against a
  defect in the plugin itself.

## [2.4.10-0.1.1]

### Added

- #43: Runtime API artifacts for the `linuxArm64` and `androidNative*` (Arm32 / Arm64 / X64 / X86)
  targets.

## [2.4.10-0.1.0]

Initial release.
