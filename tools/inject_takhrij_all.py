# -*- coding: utf-8 -*-
import sys
import json
sys.path.append("tools")
from takhrij_part1 import part1_db
from takhrij_part2 import part2_db
from takhrij_part3 import part3_db
from takhrij_part4 import part4_db

all_db = {}
all_db.update(part1_db)
all_db.update(part2_db)
all_db.update(part3_db)
all_db.update(part4_db)

print(f"Total Takhrij DB entries: {len(all_db)}")

def update_file(filepath):
    with open(filepath, "r", encoding="utf-8") as f:
        data = json.load(f)

    updated_count = 0
    if isinstance(data, list):
        for cat in data:
            c_title = cat["title"]
            for z in cat["azkar"]:
                zid = z["Id"]
                meta = all_db.get((c_title, zid))
                if meta:
                    z["hadith_source"] = meta.get("hadith_source", "")
                    z["hadith_grading"] = meta.get("hadith_grading", "")
                    z["hadith_context"] = meta.get("hadith_context", "")
                    if meta.get("hadith_preamble"):
                        z["hadith_preamble"] = meta.get("hadith_preamble")
                    updated_count += 1
    elif isinstance(data, dict):
        for c_title, azkar in data.items():
            for z in azkar:
                zid = z.get("Id")
                meta = all_db.get((c_title, zid))
                if meta:
                    z["hadith_source"] = meta.get("hadith_source", "")
                    z["hadith_grading"] = meta.get("hadith_grading", "")
                    z["hadith_context"] = meta.get("hadith_context", "")
                    if meta.get("hadith_preamble"):
                        z["hadith_preamble"] = meta.get("hadith_preamble")
                    updated_count += 1

    with open(filepath, "w", encoding="utf-8") as f:
        json.dump(data, f, ensure_ascii=False, indent=2)

    print(f"Updated {filepath}: {updated_count} azkar updated with full Takhrij.")

update_file("app/src/main/assets/hisn.json")
update_file("app/src/main/assets/hisn_sorted.json")

