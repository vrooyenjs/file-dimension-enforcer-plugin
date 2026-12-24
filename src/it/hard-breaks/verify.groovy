// The limits and the variance come from the POM. Every hard break is listed, then the build fails.
def log = new File(basedir, 'build.log').text
assert log.contains('[ERROR] wide.txt:3 is 97 characters wide; the hard limit is 96.')
assert log.contains('[ERROR] long.txt has 37 lines; the hard limit is 36.')
assert log.contains('File breaks over a hard limit: 2. Each is listed above.')
assert log.contains('BUILD FAILURE')
