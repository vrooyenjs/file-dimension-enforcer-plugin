// The root checks the files of its module, and the module does not check them again.
def log = new File(basedir, 'build.log').text
assert log.contains('[WARNING] child/wide.txt:1 is 125 characters wide; the soft limit is 120.')
assert log.count('Checked files:') == 1
assert log.contains('BUILD SUCCESS')
