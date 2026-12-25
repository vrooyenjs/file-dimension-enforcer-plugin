// The limits, the variance and failOnViolation come from properties of the command line.
def log = new File(basedir, 'build.log').text
assert log.contains('[WARNING] wide.txt:1 is 90 characters wide; the soft limit is 80.')
assert log.contains('[WARNING] long.txt has 60 lines; the hard limit is 50.')
assert log.contains('Soft breaks: 1. Hard breaks: 1.')
assert log.contains('BUILD SUCCESS')
