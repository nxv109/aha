# R8 rules for the release build (MVP release spec, R5).
#
# The libraries the app uses (Room, Hilt, WorkManager, Compose) ship their own rules, so this file starts empty.
# Add a rule only when the release build fails or crashes because of R8, keep it as narrow as possible, and write
# one line above it saying why. Never keep a whole package and never add -dontobfuscate.
