# file-dimension-enforcer-maven-plugin

[![Build](https://github.com/vrooyenjs/file-dimension-enforcer-plugin/actions/workflows/build.yml/badge.svg)](https://github.com/vrooyenjs/file-dimension-enforcer-plugin/actions/workflows/build.yml)
[![Maven Central](https://img.shields.io/maven-central/v/io.github.vrooyenjs/file-dimension-enforcer-maven-plugin)](https://central.sonatype.com/artifact/io.github.vrooyenjs/file-dimension-enforcer-maven-plugin)

A Maven plugin that keeps files small. Its `check` goal runs in
`validate`, and measures two dimensions of each file:

- **x:** how wide the file is, in characters. This is its widest line.
- **y:** how many lines the file has.

Both are soft limits. The hard limit of each is the `variance` above it:

| | Soft limit | Hard limit, at the default variance of 10% |
|-|-----------:|-----------:|
| `x` | 120 | 132 |
| `y` | 400 | 440 |

A file over a soft limit logs a warning. A file over a hard limit fails
the build. A file exactly at a limit keeps to it.

## Use

The plugin is on
[Maven Central](https://central.sonatype.com/artifact/io.github.vrooyenjs/file-dimension-enforcer-maven-plugin).
It needs Java 21 and Maven 3.2.3, or newer. Add it to the `plugins` of
your POM:

```xml
<plugin>
  <groupId>io.github.vrooyenjs</groupId>
  <artifactId>file-dimension-enforcer-maven-plugin</artifactId>
  <version>1.0.0</version>
  <!-- In a project with modules, the root checks the files of each module too. -->
  <inherited>false</inherited>
  <executions>
    <execution>
      <goals>
        <goal>check</goal>
      </goals>
    </execution>
  </executions>
</plugin>
```

The goal lists every break before it fails the build:

```
[WARNING] docs/guide.md has 412 lines; the soft limit is 400.
[ERROR] src/main/java/Order.java:88 is 134 characters wide; the hard limit is 132.
```

The number after a file name is its widest line.

## Settings

Each setting is optional.

| Setting | Default | What it does |
|---------|---------|--------------|
| `x` | `120` | The soft limit on the width. `0` means no limit. |
| `y` | `400` | The soft limit on the count of lines. `0` means no limit. |
| `variance` | `10` | How many percent each hard limit is above its soft one, as a whole number. A hard limit is rounded down. `0` makes the two the same. |
| `fileTypes` | none | Limits of some file types, over `x` and `y`. The variance is the same for each. |
| `excludes` | none | More files to skip, as lines of a `.gitignore`. |
| `failOnViolation` | `true` | `false` logs a hard break as a warning. |
| `skip` | `false` | `true` skips the check. |
| `root` | `${project.basedir}` | The folder to check. |

```xml
<configuration>
  <x>100</x>
  <y>300</y>
  <variance>20</variance>
  <fileTypes>
    <fileType>
      <type>xml, html</type>
      <x>160</x>
      <y>800</y>
    </fileType>
    <fileType>
      <type>svg</type>
      <x>0</x>
    </fileType>
  </fileTypes>
  <excludes>
    <exclude>docs/api/</exclude>
    <exclude>CHANGELOG.md</exclude>
  </excludes>
</configuration>
```

A file's type is its name after the last dot, or its whole name if it has
no dot, such as `dockerfile`. Upper and lower case are the same.

The properties `file-dimension-enforcer.x`, `.y`, `.variance`,
`.failOnViolation` and `.skip` set those settings from the command line,
for example `-Dfile-dimension-enforcer.variance=25`. A value in the POM
wins over a property.

## Which files it checks

The goal reads each text file that the root `.gitignore` does not
ignore. It does not follow links, and it skips:

- **Binary files.** As in git, these have a zero byte near their start.
  This includes UTF-16 text.
- **Files that a tool writes.** These are `*.lock`,
  `.terraform.lock.hcl`, `package-lock.json`, `npm-shrinkwrap.json`,
  `pnpm-lock.yaml`, `go.sum`, `*.min.js`, `*.min.css`, `*.map`, `mvnw`,
  `mvnw.cmd`, `gradlew` and `gradlew.bat`. To check one, exclude it with
  a `!`, such as `<exclude>!mvnw</exclude>`.

## How it measures

- The width counts characters, not bytes. An emoji of one code point is
  one wide.
- A tab goes on to the next tab stop. The stops are 4 apart.
- A last line counts with or without a line end. Windows and Unix line
  ends give the same results.
- A file is read as UTF-8, or as ISO-8859-1 if it is not valid UTF-8. A
  byte order mark is not counted.

## Build from source

The build needs Java 21 or newer. The Maven Wrapper (`mvnw`, or
`mvnw.cmd` on Windows) downloads Maven.

```
./mvnw verify
```

This runs the unit tests, the sample projects in `src/it` and every
quality gate. Two gates need more than Maven:

- The OWASP dependency check needs two free keys in environment
  variables: `NVD_API_KEY`, from
  https://nvd.nist.gov/developers/request-an-api-key, and
  `OSS_INDEX_TOKEN`, a personal access token from
  https://guide.sonatype.com/register. To build without the check, pass
  `-Ddependency-check.skip`.
- The [gitleaks](https://github.com/gitleaks/gitleaks) secret scan needs
  `git` and a full clone. To build without it, pass `-Dgitleaks.skip`.

## Security

To report a vulnerability, see [SECURITY.md](SECURITY.md). Please don't
open a public issue for one.
