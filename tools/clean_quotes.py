#!/usr/bin/env python3
"""Remove material that does not belong in a Muslim daily-reflection app.

The quotation library is intentionally broad, but it must never surface
vulgarity, misogyny, racial framing, anti-religious polemic, political
campaigning or graphic violence. This pass is deterministic and safe to run
after build_quotes.py.
"""

from __future__ import annotations

import argparse
import json
import re
from pathlib import Path

VULGAR = re.compile(
    r"\b("
    r"sex|sexual|intercourse|orgasm|porn\w*|masturbat\w*|prostitut\w*|"
    r"whore|slut|bitch|cunt|penis|vagina|rape\w*|molest\w*|incest|"
    r"pedophil\w*|bestiality|sodomy|urine|feces|shit|fuck|crap|bastard|"
    r"bottoms|bosom|breasts?|naked|nude|damn\w*|hell"
    r")\b",
    re.IGNORECASE,
)

ANTI_RELIGION = re.compile(
    r"\b("
    r"atheis\w*|dogma\w*|priest\w*|clerg\w*|church\w*|bible|jesus|christ\w*|"
    r"christian\w*|jew\w*|muslim\w*|islam\w*|quran|qur'an|muhammad|prophet\w*|"
    r"messiah|missionar\w*|pagan\w*|idol\w*|blasphem\w*|heresy|heresies|"
    r"sinful|sinners?|theolog\w*|saint\w*|christmas"
    r")\b",
    re.IGNORECASE,
)

MISOGYNY = re.compile(
    r"\b("
    r"female is|female mind|mutilated male|catamenia|inferior to man|"
    r"women are (?:inferior|stupid|worthless|property|to be)|"
    r"woman's place|obey her husband|property of her husband"
    r")\b",
    re.IGNORECASE,
)

RACIAL = re.compile(
    r"\b("
    r"white man|the indian|negro\w*|nigger\w*|savage races?|"
    r"inferior races?|superior races?"
    r")\b",
    re.IGNORECASE,
)

VIOLENCE = re.compile(
    r"\b("
    r"massacre|behead\w*|torture\w*|slaughter\w*|bloodbath|genocide|"
    r"murder\w*|suicide|self-harm|hang yourself|cut yourself|breathing corpse"
    r")\b",
    re.IGNORECASE,
)

POLITICS = re.compile(
    r"\b("
    r"communis\w*|capitalis\w*|socialis\w*|fascis\w*|marxis\w*|nazi\w*|"
    r"hitler|stalin|mao|trump|biden|obama|clinton|putin|election\w*|"
    r"democrat\w*|republican\w*|politic\w*"
    r")\b",
    re.IGNORECASE,
)

EXPLICIT_AUTHORS = {
    "Buddha",
    "Martin Heidegger",
}

EXPLICIT_SNIPPETS = (
    "female bottoms",
    "Bastard Freedom",
    "scoured to their work by whips",
    "Gay people",
    "through hell",
    "one good schoolmaster",
    "build churches",
)


def should_remove(quote: dict) -> bool:
    text = str(quote.get("text", ""))
    author = str(quote.get("author", ""))
    if author in EXPLICIT_AUTHORS:
        return True
    lowered = text.lower()
    if any(snippet.lower() in lowered for snippet in EXPLICIT_SNIPPETS):
        return True
    return any(
        pattern.search(text)
        for pattern in (VULGAR, ANTI_RELIGION, MISOGYNY, RACIAL, VIOLENCE, POLITICS)
    )


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument(
        "--path",
        type=Path,
        default=Path("app/src/main/assets/quotes.json"),
    )
    args = parser.parse_args()
    payload = json.loads(args.path.read_text(encoding="utf-8"))
    quotes = payload["quotes"]
    kept = [quote for quote in quotes if not should_remove(quote)]
    removed = len(quotes) - len(kept)
    payload["quotes"] = kept
    payload["count"] = len(kept)
    payload["generated"] = "2026-12-13"
    args.path.write_text(
        json.dumps(payload, ensure_ascii=False, separators=(",", ":")),
        encoding="utf-8",
    )
    print(f"Removed {removed} quotes; {len(kept)} remain.")


if __name__ == "__main__":
    main()
