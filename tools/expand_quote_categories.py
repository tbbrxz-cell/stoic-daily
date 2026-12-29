#!/usr/bin/env python3
"""Add the seven reflection categories to the existing quote library.

The main quote builder keeps its original curation quotas. This pass tags
quotes that clearly belong in the newer themes and promotes the strongest ones
so every one of the fifteen categories has a fair share of primary entries.
"""

from __future__ import annotations

import collections
import json
import re
from pathlib import Path

CATEGORY_ORDER = [
    "STOIC",
    "MOTIVATION",
    "FOCUS",
    "LEARN",
    "COURAGE",
    "SUCCESS",
    "HAPPINESS",
    "WISDOM",
    "SADNESS",
    "TAWAKKUL",
    "PATIENCE",
    "GRATITUDE",
    "HOPE",
    "FAITH",
    "KINDNESS",
]

NEW_CATEGORIES = [
    "SADNESS",
    "TAWAKKUL",
    "PATIENCE",
    "GRATITUDE",
    "HOPE",
    "FAITH",
    "KINDNESS",
]

PATTERNS = {
    "SADNESS": r"\b(sad|sadness|sorrow|grief|grieve|grieving|loss|lost|pain|painful|hurt|hurtful|tears?|cry|crying|broken|break|despair|desperate|lonely|alone|heal|healing|comfort|suffer|suffering|hardship|trial|trials|affliction|misfortune|calamity|wound|wounded|scar|scars)\b",
    "TAWAKKUL": r"\b(trust|rely|reliance|surrender|submit|providence|destiny|fate|god's will|will of god)\b",
    "PATIENCE": r"\b(patience|patient|patiently|endure|endurance|enduring|persevere|perseverance|steadfast|steadfastness|wait|waiting|bear|bearing|fortitude|long-suffering)\b",
    "GRATITUDE": r"\b(gratitude|grateful|thankful|thank|thanks|blessing|blessings|blessed|appreciate|appreciation|count your blessings|gift|gifts)\b",
    "HOPE": r"\b(hope|hopeful|hopeless|mercy|merciful|forgive|forgiveness|forgiven|repent|repentance|tomorrow|second chance|dawn|light|optimis|optimism|despair|despairing)\b",
    "FAITH": r"\b(god|faith|faithful|prayer|pray|praying|soul|spirit|spiritual|heaven|divine|religion|religious|believe|belief|believer|worship|sacred|holy|sin|sins|grace|blessed)\b",
    "KINDNESS": r"\b(kind|kindness|kindly|compassion|compassionate|charity|charitable|generous|generosity|help|helping|forgive|forgiveness|friend|friendship|neighbor|neighbour|love|loving|care|caring|mercy|gentle|gentleness|goodness)\b",
}

STRONG = {
    "SADNESS": 2,
    "TAWAKKUL": 1,
    "PATIENCE": 2,
    "GRATITUDE": 2,
    "HOPE": 2,
    "FAITH": 2,
    "KINDNESS": 2,
}

CAPS = {
    "SADNESS": 150,
    "TAWAKKUL": 60,
    "PATIENCE": 150,
    "GRATITUDE": 150,
    "HOPE": 170,
    "FAITH": 120,
    "KINDNESS": 170,
}

MOVABLE_PRIMARY = {"MOTIVATION", "COURAGE", "SUCCESS", "HAPPINESS", "WISDOM"}


def score_text(text: str) -> dict[str, int]:
    low = text.lower()
    return {
        category: len({
            match.group(0).lower()
            for match in re.finditer(PATTERNS[category], low, flags=re.IGNORECASE)
        })
        for category in NEW_CATEGORIES
    }


def main() -> None:
    path = Path(__file__).resolve().parents[1] / "app" / "src" / "main" / "assets" / "quotes.json"
    payload = json.loads(path.read_text(encoding="utf-8"))
    quotes = payload["quotes"]

    for quote in quotes:
        scores = score_text(quote["text"])
        quote["_scores"] = scores
        categories = list(quote["categories"])
        for category in NEW_CATEGORIES:
            if scores[category] > 0 and category not in categories:
                categories.append(category)
        quote["categories"] = categories[:4]

    for category in NEW_CATEGORIES:
        candidates = []
        for quote in quotes:
            if quote["categories"][0] not in MOVABLE_PRIMARY:
                continue
            if category not in quote["categories"]:
                continue
            score = quote["_scores"][category]
            if score < STRONG[category]:
                continue
            candidates.append((score, abs(len(quote["text"]) - 110), quote))
        candidates.sort(key=lambda item: (-item[0], item[1], item[2]["text"].lower()))
        promoted = 0
        for _, _, quote in candidates:
            if promoted >= CAPS[category]:
                break
            if quote["categories"][0] == category:
                continue
            quote["categories"].remove(category)
            quote["categories"].insert(0, category)
            promoted += 1
        print(category, "promoted", promoted)

    # Second pass: top up each new category from the remaining tagged quotes.
    # The caps keep the original Stoic core intact while giving every new
    # category a real presence in quotes-only mode.
    already_promoted: set[int] = set()
    for category in NEW_CATEGORIES:
        candidates = []
        for quote in quotes:
            if quote["categories"][0] == category:
                continue
            if quote["categories"][0] in NEW_CATEGORIES:
                continue
            if category not in quote["categories"]:
                continue
            candidates.append((abs(len(quote["text"]) - 115), quote["text"].lower(), quote))
        candidates.sort(key=lambda item: (item[0], item[1]))
        promoted = 0
        for _, _, quote in candidates:
            if promoted >= CAPS[category]:
                break
            marker = id(quote)
            if marker in already_promoted:
                continue
            quote["categories"].remove(category)
            quote["categories"].insert(0, category)
            already_promoted.add(marker)
            promoted += 1
        print(category, "topped up", promoted)

    for quote in quotes:
        quote.pop("_scores", None)

    quotes.sort(
        key=lambda quote: (
            CATEGORY_ORDER.index(quote["categories"][0]),
            quote["author"].lower(),
            quote["text"].lower(),
        )
    )
    for index, quote in enumerate(quotes, start=1):
        quote["id"] = f"q{index:05d}"

    payload["version"] = 3
    payload["generated"] = "2026-12-12"
    payload["count"] = len(quotes)
    payload["sources"].append(
        "Category expansion for sadness, tawakkul, patience, gratitude, hope, faith and kindness",
    )
    path.write_text(
        json.dumps(payload, ensure_ascii=False, separators=(",", ":")),
        encoding="utf-8",
    )

    primary = collections.Counter(quote["categories"][0] for quote in quotes)
    total = collections.Counter()
    for quote in quotes:
        for category in quote["categories"]:
            total[category] += 1
    print("\nTotal:", len(quotes))
    for category in CATEGORY_ORDER:
        print(f"  {category:10} primary {primary[category]:4}  total {total[category]:4}")


if __name__ == "__main__":
    main()
