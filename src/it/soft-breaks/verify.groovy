// With the default limits, a file between its soft and hard limits warns, and the build passes.
def log = new File(basedir, 'build.log').text
assert log.contains('[WARNING] notes.md:1 is 125 characters wide; the soft limit is 120.')
assert log.contains('[WARNING] notes.md has 410 lines; the soft limit is 400.')
assert log.contains('Soft breaks: 2. Hard breaks: 0.')
assert log.contains('BUILD SUCCESS')
