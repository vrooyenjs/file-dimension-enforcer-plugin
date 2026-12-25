// The limits by file type, the excludes and failOnViolation come from the POM.
def log = new File(basedir, 'build.log').text
assert log.contains('[WARNING] notes.md has 12 lines; the hard limit is 11.')
assert log.contains('Checked files: 4. Soft breaks: 0. Hard breaks: 1.')
assert log.contains('BUILD SUCCESS')
