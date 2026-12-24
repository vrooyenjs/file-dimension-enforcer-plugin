// A clean project passes, with no warning. The PNG file is binary, so it is not counted.
def log = new File(basedir, 'build.log').text
assert log.contains('Checked files: 3. Soft breaks: 0. Hard breaks: 0.')
assert log.contains('BUILD SUCCESS')
