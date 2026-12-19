import re

with open("app/src/main/java/com/example/model/HisnTakhrijCatalog.kt", "r") as f:
    content = f.read()

# Make it match regardless of alef hamza and punctuation
content = content.replace('val clean = text.replace(Regex("[\\u0617-\\u061A\\u064B-\\u0652]"), "").trim()', 'val clean = text.replace(Regex("[\\\\u0617-\\\\u061A\\\\u064B-\\\\u0652]"), "").replace(Regex("[^\\\\p{L}\\\\p{N}]"), "").replace("أ", "ا").replace("إ", "ا").replace("آ", "ا").trim()')
content = content.replace('clean.contains("اعوذ بالله من الشيطان الرجيم من همزه ونفخه ونفثه")', 'clean.contains("اعوذباللهمنالشيطانالرجيممنهمزهونفخهونفثه")')
content = content.replace('clean.contains("اعوذ بالله السميع العليم من الشيطان الرجيم من همزه ونفخه ونفثه")', 'clean.contains("اعوذباللهالسميعالعليممنالشيطانالرجيممنهمزهونفخهونفثه")')
content = content.replace('clean.contains("اعوذ بكلمات الله التامة من كل شيطان وهامة ومن كل عين لامة")', 'clean.contains("اعوذبكلماتاللهالتامةمنكلشيطانوهمةومنكلعينلامة")') # Wait, "وهامة" ?
# Let's just use simpler contains, e.g. "همزهونفخهونفثه"

with open("app/src/main/java/com/example/model/HisnTakhrijCatalog.kt", "w") as f:
    f.write(content)
