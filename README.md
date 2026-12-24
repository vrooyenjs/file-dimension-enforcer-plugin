# file-dimension-enforcer-maven-plugin

A Maven plugin for the dimensions of each file in a project: how wide it
is (`x`) and how many lines it has (`y`).

The project is a skeleton. Its `check` goal runs in `validate`, but
measures nothing yet.

## Build

The build needs Java 21 or newer. The Maven Wrapper downloads Maven.

```
./mvnw verify
```

The OWASP dependency check needs the environment variables `NVD_API_KEY`
and `OSS_INDEX_TOKEN`. To build without it, pass
`-Ddependency-check.skip`. The secret scan needs `git` and at least one
commit.
