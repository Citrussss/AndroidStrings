# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project follows [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

### Added
- Project scaffolding for an Android Studio plugin built with Gradle and Kotlin.
- Context menu support for sorting `strings.xml` files directly from the project view.
- CSV import and export for single Android string resource files.
- Multilingual translation CSV import and export across `values*` resource directories.
- Automated GitHub Actions workflow to build and upload plugin ZIP artifacts.

### Fixed
- Sorting now rebuilds the `resources` document cleanly to avoid malformed output and excessive blank lines.

## [0.1.0] - 2026-03-22

### Added
- First public version of Android Strings Tools.
- Sorting support for `string`, `plurals`, and `string-array` resources.
- CSV-based import and export for Android strings resources.
- Translation table import and export across multiple locales.
- Plugin ZIP packaging with Gradle wrapper support.
