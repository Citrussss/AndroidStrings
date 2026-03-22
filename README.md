# Android Strings Tools

Android Studio plugin for `strings.xml` maintenance.

## Highlights

- Sort `strings.xml` content from the file context menu
- Import and export single-file string resources as CSV
- Import and export multilingual translations from `res/values*` folders
- Build installable plugin ZIPs locally or with GitHub Actions

## Features

- Sort Android string resources in XML by resource type and `name`
- Export `strings.xml` content to CSV
- Import CSV back into Android `strings.xml`
- Export all locale translations from `values*` folders into one CSV
- Import one translation CSV back into multiple `values*` folders

## Supported resource tags

- `string`
- `plurals`
- `string-array`

## CSV format

```csv
type,name,key,value,translatable
string,app_name,,Demo,false
plurals,days,one,%d day,
plurals,days,other,%d days,
string_array,planets,0,Mercury,
string_array,planets,1,Venus,
```

## Multilingual CSV format

When you select the `res` directory, the translation actions ask for a resource file name such as `strings.xml`, then scan sibling folders like `values-en` and `values-zh-rCN` for that same file name.

```csv
type,name,key,translatable,default,en,zh-rCN
string,app_name,,,演示,Demo,演示 中文
string,welcome,,,欢迎,Welcome,欢迎你
plurals,days,one,,%d 天,%d day,
plurals,days,other,,%d 天,%d days,
```

## Development

```bash
./gradlew test
./gradlew runIde
```

## Build Artifact

To build an installable plugin ZIP locally:

```bash
./gradlew buildPlugin
```

The generated ZIP will be placed in `build/distributions/`.

## CI

GitHub Actions automatically:

- runs tests
- builds the plugin ZIP
- uploads the ZIP as a workflow artifact
