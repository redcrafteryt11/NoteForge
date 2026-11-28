from cleanup import cleanup
from midi_out import Note

loud = Note(0.0, 1.0, 60, 100)
ghost = Note(0.1, 0.6, 61, 40)
far = Note(0.1, 0.6, 64, 40)
late = Note(0.9, 1.5, 61, 40)

assert cleanup([loud, ghost, far, late], overlap=True) == [loud, far, late]
assert cleanup([loud, ghost], overlap=False) == [loud, ghost]
assert cleanup([Note(0.0, 0.05, 60, 100), Note(0.0, 1.0, 62, 10)]) == []
assert cleanup([Note(0.0, 1.0, 60, 80), Note(0.0, 1.0, 61, 80)], overlap=True) == [Note(0.0, 1.0, 60, 80), Note(0.0, 1.0, 61, 80)]
print("ok")
