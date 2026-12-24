// The goal is bound to validate, runs, and passes.
def log = new File(basedir, 'build.log').text
assert log.contains('The file dimension check measures nothing yet.')
assert log.contains('BUILD SUCCESS')
