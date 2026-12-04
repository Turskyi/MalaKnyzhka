import json
import re
import textwrap
import xml.etree.ElementTree as ET
from pathlib import Path


project_root = Path(__file__).resolve().parents[1]
registry_path = project_root / "composeApp/src/commonMain/kotlin/com/turskyi/malaknyzhka/infrastructure/BookContentRegistry.kt"
strings_path = project_root / "composeApp/src/commonMain/composeResources/values-uk/strings.xml"
output_path = Path(__file__).resolve().with_name("RandomVerses.json")

resource_names = re.findall(
    r"Res\.string\.(manuscript_page_\d+_text)",
    registry_path.read_text(encoding="utf-8"),
)
strings = ET.parse(strings_path).getroot()
page_texts = {
    element.attrib["name"]: textwrap.dedent("".join(element.itertext())).strip()
    for element in strings.findall("string")
    if "name" in element.attrib
}

verses = []
for index, resource_name in enumerate(resource_names):
    text = page_texts.get(resource_name, "")
    if len(text) <= 10:
        continue

    lines = [line for line in text.splitlines() if line.strip()]
    excerpt = "\n".join(lines[:18])
    if len(excerpt) > 750:
        excerpt = excerpt[:750]
        snippet = excerpt.rsplit(" ", 1)[0] + "…" if " " in excerpt else excerpt + "…"
    elif len(lines) > 18:
        snippet = excerpt + "…"
    else:
        snippet = excerpt
    verses.append({"pageNumber": index + 1, "snippet": snippet})

output_path.write_text(
    json.dumps(verses, ensure_ascii=False, indent=2) + "\n",
    encoding="utf-8",
)
print(f"Generated {len(verses)} verse excerpts in {output_path}")
