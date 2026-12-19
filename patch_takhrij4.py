import re

with open("app/src/main/java/com/example/model/HisnTakhrijCatalog.kt", "r") as f:
    content = f.read()

# Revert the previous bad replace
content = content.replace('val clean = text.replace(Regex("[\\\\u0617-\\\\u061A\\\\u064B-\\\\u0652]"), "").replace(Regex("[^\\\\p{L}\\\\p{N}]"), "").replace("أ", "ا").replace("إ", "ا").replace("آ", "ا").trim()', 'val clean = text.replace(Regex("[\\\\u0617-\\\\u061A\\\\u064B-\\\\u0652]"), "").replace(Regex("[^\\\\p{L}\\\\p{N} ]"), "").replace("أ", "ا").replace("إ", "ا").replace("آ", "ا").trim()')
content = content.replace('clean.contains("اعوذباللهمنالشيطانالرجيممنهمزهونفخهونفثه")', 'clean.contains("اعوذ بالله من الشيطان الرجيم منهمزه ونفخه ونفثه")') # Wait, "من همزه"
content = content.replace('clean.contains("اعوذباللهالسميعالعليممنالشيطانالرجيممنهمزهونفخهونفثه")', 'clean.contains("اعوذ بالله السميع العليم من الشيطان الرجيم من همزه ونفخه ونفثه")')
content = content.replace('clean.contains("اعوذبكلماتاللهالتامةمنكلشيطانوهمةومنكلعينلامة")', 'clean.contains("اعوذ بكلمات الله التامة من كل شيطان وهامة ومن كل عين لامة")')

with open("app/src/main/java/com/example/model/HisnTakhrijCatalog.kt", "w") as f:
    f.write(content)
