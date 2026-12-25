// The skip property turns the check off, so a hard break does not fail the build.
def log = new File(basedir, 'build.log').text
assert log.contains('File dimension check skipped.')
assert !log.contains('Checked files:')
assert log.contains('BUILD SUCCESS')
