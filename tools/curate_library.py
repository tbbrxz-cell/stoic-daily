"""Deterministic curation pass for the Stoic Daily quote library.

The raw quote sources (Historical collection and Goodreads collection) mix
genuinely useful reflections with celebrity quips, anecdotes, show-business
and sports chatter, political speeches, technical prose and context-bound
fragments.  This script:

1. Scores every raw-collection quote with a transparent, deterministic
   heuristic (topic + virtue content, minus context, narrative, celebrity and
   length penalties).
2. Removes raw quotes at or below a fixed junk-score cutoff.  The cutoff is
   fixed in source (not computed from the current library size), so rerunning
   the script is idempotent and removes nothing further.
3. Protects every hand-curated, Stoic and premium entry.
4. Applies the deterministic plain-language rewrite pass in
   ``plain_language.py`` so every legacy quote is easy to read while keeping
   its meaning and attribution.
5. Appends the verified premium excerpts from ``premium_quotes.py`` (Frankl,
   Hadot, Laozi, Greene, Ruiz and eight classic works), skipping any text
   already present.

Run from the project root:

    python -X utf8 tools/curate_library.py
    python -X utf8 tools/curate_library.py --dry-run
"""

from __future__ import annotations

import argparse
import collections
import json
import re
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))

from plain_language import QUOTE_OVERRIDES, plain_rewrite  # noqa: E402
from premium_quotes import PREMIUM_QUOTES  # noqa: E402
from trusted_authors import (  # noqa: E402
    is_blocked_author,
    is_trusted_author,
    normalise_author,
)

ROOT = Path(__file__).resolve().parent.parent
DEFAULT_QUOTES = ROOT / "app" / "src" / "main" / "assets" / "quotes.json"

RAW_SOURCES = {"Historical collection", "Goodreads collection"}
PREMIUM_SOURCE = "Premium curated collection"
PREMIUM_SOURCES_LINE = (
    "Verified premium excerpts: Viktor E. Frankl, Pierre Hadot, Laozi "
    "(James Legge translation), Robert Greene and Don Miguel Ruiz; plus "
    "Marcus Aurelius (George Long translation), Niccolo Machiavelli "
    "(W. K. Marriott translation), Sun Tzu (Lionel Giles translation), "
    "Friedrich Nietzsche (Helen Zimmern and Thomas Common translations), "
    "Seneca (Richard Mott Gummere translation), Albert Camus (Matthew Ward "
    "translation) and Osamu Dazai (Donald Keene translation; short excerpts)"
)
LIBRARY_DATE = "2026-12-17"

# Fixed cutoff: raw quotes scoring at or below this value are removed.  It was
# chosen against the 2026-12-13 baseline to remove roughly 1,000 low-quality
# entries while keeping strong aphorisms above the line.  Rounding to two
# decimal places makes the boundary immune to floating-point drift.
JUNK_CUTOFF = 0.85

VALID_CATEGORIES = {
    "STOIC", "MOTIVATION", "FOCUS", "LEARN", "COURAGE", "SUCCESS",
    "HAPPINESS", "WISDOM", "SADNESS", "TAWAKKUL", "PATIENCE", "GRATITUDE",
    "HOPE", "FAITH", "KINDNESS",
}

# Authors treated as canonical moralists/literary figures.  They receive a
# quality prior so short, dense aphorisms are not discarded for being brief.
CANON = {normalise_author(x) for x in [
    "Marcus Aurelius", "Epictetus", "Seneca", "Lucius Annaeus Seneca", "Cato The Younger", "Musonius Rufus",
    "Cicero", "Marcus Tullius Cicero", "Plato", "Aristotle", "Socrates", "Epicurus", "Heraclitus", "Pythagoras",
    "Democritus", "Diogenes", "Confucius", "Lao Tzu", "Laozi", "Sun Tzu", "Sunzi", "Rumi", "Jalal ad-Din Rumi",
    "The Buddha", "Gautama Buddha", "Miyamoto Musashi", "Michel de Montaigne", "Montaigne", "Rene Descartes",
    "Baruch Spinoza", "Gottfried Leibniz", "David Hume", "Immanuel Kant", "Georg Wilhelm Friedrich Hegel",
    "Arthur Schopenhauer", "Friedrich Nietzsche", "Soren Kierkegaard", "Ludwig Wittgenstein", "Bertrand Russell",
    "William James", "John Dewey", "George Santayana", "Alfred North Whitehead", "Voltaire", "Jean-Jacques Rousseau",
    "John Stuart Mill", "Ralph Waldo Emerson", "Henry David Thoreau", "Simone de Beauvoir", "Hannah Arendt",
    "Viktor Frankl", "Viktor E. Frankl", "Joseph Campbell", "Kahlil Gibran", "Rabindranath Tagore", "Thich Nhat Hanh",
    "William Shakespeare", "Shakespeare", "Homer", "Virgil", "Horace", "Ovid", "Sophocles", "Euripides", "Aeschylus",
    "Aristophanes", "Dante Alighieri", "Dante", "Johann Wolfgang von Goethe", "Goethe", "Leo Tolstoy", "Tolstoy",
    "Fyodor Dostoevsky", "Dostoevsky", "Franz Kafka", "Kafka", "Albert Camus", "Camus", "Jean-Paul Sartre", "Sartre",
    "George Orwell", "Orwell", "Aldous Huxley", "Huxley", "Ernest Hemingway", "Hemingway", "F. Scott Fitzgerald",
    "Fitzgerald", "William Faulkner", "Faulkner", "John Steinbeck", "Steinbeck", "Mark Twain", "Twain", "Oscar Wilde",
    "Wilde", "George Bernard Shaw", "Bernard Shaw", "Charles Dickens", "Dickens", "Jane Austen", "Austen", "Victor Hugo",
    "Hugo", "Honore de Balzac", "Balzac", "Marcel Proust", "Proust", "James Joyce", "Joyce", "Virginia Woolf", "Woolf",
    "Jorge Luis Borges", "Borges", "Gabriel Garcia Marquez", "Pablo Neruda", "Neruda", "Rainer Maria Rilke", "Rilke",
    "Robert Frost", "Frost", "T.S. Eliot", "W.B. Yeats", "Yeats", "Emily Dickinson", "Dickinson", "Walt Whitman",
    "Whitman", "Edgar Allan Poe", "Poe", "Herman Melville", "Melville", "Nathaniel Hawthorne", "Hawthorne",
    "James Baldwin", "Baldwin", "Toni Morrison", "Morrison", "Maya Angelou", "Angelou", "Alice Walker",
    "Zora Neale Hurston", "Langston Hughes", "Ralph Ellison", "Richard Wright", "Ursula K. Le Guin", "Ray Bradbury",
    "Kurt Vonnegut", "Vonnegut", "Douglas Adams", "Terry Pratchett", "J.R.R. Tolkien", "Tolkien", "C.S. Lewis",
    "Paulo Coelho", "Coelho", "Haruki Murakami", "Murakami", "Hermann Hesse", "Hesse", "Milan Kundera", "Kundera",
    "Umberto Eco", "Italo Calvino", "Primo Levi", "George Eliot", "Thomas Hardy", "Joseph Conrad", "E.M. Forster",
    "D.H. Lawrence", "Jonathan Swift", "Daniel Defoe", "Samuel Johnson", "Samuel Butler", "Robert Louis Stevenson",
    "Rudyard Kipling", "H.G. Wells", "Jules Verne", "Arthur Conan Doyle", "Agatha Christie", "Isaac Asimov",
    "Arthur C. Clarke", "Robert Heinlein", "Philip K. Dick", "William Gibson", "Neal Stephenson", "Harper Lee",
    "J.D. Salinger", "Jack Kerouac", "Allen Ginsberg", "Edith Wharton", "Henry James", "Sinclair Lewis",
    "Louisa May Alcott", "Lewis Carroll", "J.M. Barrie", "A.A. Milne", "Dr. Seuss", "Anton Chekhov", "Chekhov",
    "Ivan Turgenev", "Turgenev", "Nikolai Gogol", "Gogol", "Alexander Pushkin", "Pushkin", "Mikhail Bulgakov",
    "Boris Pasternak", "Pasternak", "Aleksandr Solzhenitsyn", "Solzhenitsyn", "Czeslaw Milosz", "Wislawa Szymborska",
    "Stanislaw Lem", "Joseph Brodsky", "Anna Akhmatova", "Marina Tsvetaeva", "Osip Mandelstam", "Thomas Mann",
    "Gunter Grass", "Heinrich Boll", "Robert Musil", "Stefan Zweig", "Arthur Schnitzler", "Hugo von Hofmannsthal",
    "Benjamin Franklin", "Thomas Jefferson", "Abraham Lincoln", "Mahatma Gandhi", "Nelson Mandela",
    "Martin Luther King Jr.", "Martin Luther King", "Malcolm X", "Frederick Douglass", "Eleanor Roosevelt",
    "Winston Churchill", "Winston S. Churchill", "Helen Keller", "Anne Frank", "Elie Wiesel", "Mother Teresa",
    "Desmond Tutu", "Dalai Lama", "Albert Einstein", "Isaac Newton", "Galileo Galilei", "Stephen Hawking",
    "Carl Sagan", "Richard Feynman", "Jane Goodall", "Marie Curie", "Louis Pasteur", "Thomas Edison", "Nikola Tesla",
    "Leonardo da Vinci", "Michelangelo", "Carl Jung", "Sigmund Freud", "Daniel Kahneman",
]}

STRONG_VIRTUE = re.compile(
    r"\b(wisdom|wise|truth|honest|honesty|integrity|virtue|character|love|kindness|"
    r"compassion|mercy|forgiv\w*|patience|gratitude|grateful|courage|courageous|brave|"
    r"bravery|hope|faith|peace|humility|humble|temperance|justice|purpose|meaning|"
    r"meaningful|discipline|soul|spirit|spiritual|prayer|pray|god|repent\w*|duty|"
    r"responsibility|contentment|content|thankful|thankfulness|self-control|modesty|"
    r"modest|sincerity|sincere|piety|righteous|charity|generosity|generous|honor|"
    r"honour|noble|goodness|good|evil|vice|sin|understanding|reason|conscience|freedom)\b",
    re.IGNORECASE,
)
TOPIC = re.compile(
    r"\b(wisdom|wise|truth|true|lie|lies|honest|honesty|integrity|virtue|character|"
    r"love|kindness|kind|compassion|mercy|forgiv\w*|patience|patient|gratitude|"
    r"grateful|thank\w*|courage|courageous|brave|bravery|hope|faith|believe|belief|"
    r"peace|calm|joy|happy|happiness|soul|mind|heart|self|discipline|humble|humility|"
    r"temperance|justice|purpose|meaning|meaningful|growth|grow|learn\w*|knowledge|"
    r"know\w*|understand\w*|attention|present|now|time|life|lives|living|death|die|"
    r"dying|fate|destiny|suffer\w*|pain|fear|anger|envy|greed|desire|freedom|free|"
    r"duty|responsibility|good|evil|right|wrong|vice|sin|repent\w*|god|prayer|pray|"
    r"religion|spirit|spiritual|heaven|hell|eternal|friend|friendship|family|child|"
    r"children|age|youth|change|habit|action|deed|work|effort|strive|persever\w*|"
    r"failure|fail|success|succeed|goal|dream|imagination|create|art|beauty|"
    r"beautiful|nature|world|universe|human|humanity|people|man|men|woman|women|"
    r"brother|neighbor|enemy|war|battle|victory|defeat|power|wealth|rich|poor|money|"
    r"fame|honor|honour|glory|pride|vanity|ego|modest\w*|silence|speech|word|words|"
    r"speak|listen|think|thought|reason|rational|opinion|doubt|certainty|question|"
    r"answer|education|teach\w*|student|school|book|books|read\w*|write|writing|"
    r"poet|poetry|philosophy|philosopher|science|scientist|history|experience|memory|"
    r"remember|forget|past|future|moment|day|days|night|morning|evening|sun|moon|"
    r"star|stars|sky|earth|sea|water|fire|tree|flower|seed|fruit|bread|food|body|"
    r"health|sick|illness|heal|cure|medicine|sleep|rest|walk|journey|road|path|way|"
    r"door|house|home|city|country|king|queen|rule|leader|servant|slave|master|teacher)\b",
    re.IGNORECASE,
)
SHOWBIZ = re.compile(
    r"\b(film|films|movie|movies|cinema|hollywood|broadway|actor|actors|actress|"
    r"actresses|acting|stage|theatre|theater|script|scene|scenes|director|producer|"
    r"audience|audiences|camera|screen|screens|tv|television|radio|show|series|"
    r"episode|celebrity|celebrities|performance|performances|cast|rehearsal)\b",
    re.IGNORECASE,
)
MUSIC = re.compile(
    r"\b(song|songs|album|band|rock|music|musician|sing|singer|singing|guitar|"
    r"concert|piano|dance|dancing|jazz|blues|opera|orchestra|symphony)\b",
    re.IGNORECASE,
)
SPORTS = re.compile(
    r"\b(baseball|football|basketball|sport|sports|team|teams|player|players|coach|"
    r"coaches|game|games|championship|championships|olympic|olympics|boxing|golf|"
    r"tennis|cricket|soccer|hockey|wrestl\w*|athlete|athletes|athletic|race|racing|"
    r"tournament|score|scores|league|stadium|fan|fans|catcher|pitcher|batter|inning|"
    r"innings|home run|touchdown|quarterback|basket|goal|goals|referee|umpire|medal|"
    r"medals|match|matches|training|practice|practicing|workout|gym)\b",
    re.IGNORECASE,
)
POLITICS = re.compile(
    r"\b(president|presidents|senator|senators|congress|government|governments|"
    r"parliament|election|elections|vote|votes|voters|voting|politician|politicians|"
    r"political|politics|policy|democrat|democrats|republican|republicans|party|"
    r"parties|nation|nations|america|american|americans|britain|british|england|"
    r"english|france|french|paris|london|new york|washington|moscow|russia|russian|"
    r"china|chinese|germany|german|hitler|nazi|communis\w*|capitalis\w*|socialis\w*|"
    r"marxis\w*|revolution\w*|rebel\w*|army|navy|military|soldier|soldiers|weapon|"
    r"weapons|gun|guns|firearm|firearms|rifle|bomb|war|wars|battle|battles|enemy|"
    r"enemies|kill|kills|killed|killing|murder\w*|violence|violent|crime|criminal|"
    r"prison|execution|massacre|genocide|dictator|tyranny|oppress\w*|slave|slavery|"
    r"constitution|constitutional|congressional|senate|governor|mayor|white house|"
    r"republic|democracy|democratic|dictatorship|tyrant|terroris\w*|taliban|propaganda)\b",
    re.IGNORECASE,
)
BUSINESS = re.compile(
    r"\b(company|companies|business|businesses|boss|employee|employees|customer|"
    r"customers|marketing|sales|product|products|brand|corporation|industry|dollar|"
    r"dollars|profit|profits|market|markets|economy|economic|advertis\w*|stock|stocks|"
    r"invest\w*|entrepreneur|startup|start-up|manager|management|office|meeting|"
    r"career|job|jobs|salary|wage|retire\w*|wall street|bank|banker|banking|trade|"
    r"trading|tax|taxes)\b",
    re.IGNORECASE,
)
ANECDOTE = re.compile(
    r"\b(I was|I had|I remember|I once|when I was|when I|I went|I saw|I told|I asked|"
    r"I said|I met|I wrote|I made|I found|I learned|I learnt|I grew up|I came|I took|"
    r"I gave|I got|I became|I knew|I think|I believe|I feel|I want|I wish|I hope|"
    r"I love|I hate|I like|my mother|my father|my mom|my dad|my wife|my husband|"
    r"my son|my daughter|my grandmother|my grandfather|my friend|my life|my work|"
    r"my job|my heart)\b",
    re.IGNORECASE,
)
DIALOGUE = re.compile(
    r"\b(he said|she said|said to me|told me|asked me|replied|answered|he asked|"
    r"she asked|he told|she told|he replied|she replied|Mr\.|Mrs\.|Miss |Ms\.)\b"
)
TITLES = re.compile(
    r"\b(President|King|Queen|Prince|Princess|Saint|Pope|General|Colonel|Captain|"
    r"Admiral|Sir|Lady|Lord|Dalai Lama|Prime Minister|Senator|Governor|Mayor|"
    r"Doctor|Professor)\b"
)
NARRATIVE_START = re.compile(
    r"^(He|She|They)\s+(was|were|had|said|told|asked|went|came|took|gave|made|got|"
    r"became|knew|could|would)\b",
    re.IGNORECASE,
)
QUESTION_ONLY = re.compile(r"\?[\s\"'”’]*$")
PROPER = re.compile(r"(?<![.!?]\s)(?<!^)\b([A-Z][a-z]{2,})\b")
COMMON_CAPS = {
    "God", "Allah", "Lord", "Nature", "Truth", "Love", "Life", "Death", "Time",
    "Hope", "Faith", "Wisdom", "Virtue", "Justice", "Peace", "Joy", "Happiness",
    "Courage", "Patience", "Gratitude", "Kindness", "Mercy", "Man", "Men", "Woman",
    "Women", "Human", "Humanity", "People", "Heaven", "Hell", "Soul", "Mind",
    "Heart", "Spirit", "World", "Earth", "Sun", "Moon", "Stars", "Fate", "Destiny",
    "Providence", "Creator", "Almighty", "Christ", "Jesus", "Buddha", "Muhammad",
    "Moses", "Abraham", "Quran", "Bible", "God's", "Lord's", "Your", "My", "His",
    "Her", "Their", "Our", "This", "That", "These", "Those", "There", "Then",
    "When", "Where", "While", "If", "Though", "Although", "But", "And", "Or",
    "Nor", "For", "Yet", "So", "As", "Because", "Since", "Before", "After",
    "Until", "Unless", "Whether", "What", "Who", "Whom", "Whose", "Which", "Why",
    "How", "One", "Two", "Three", "Nothing", "Everything", "Something", "Anything",
    "Some", "Many", "Most", "All", "Every", "Each", "Either", "Neither", "No",
    "Not", "Only", "Also", "Just", "Even", "Still", "Now", "Here", "Today",
    "Tomorrow", "Yesterday", "Once", "Always", "Never", "Sometimes", "Often",
    "Perhaps", "Maybe", "Yes", "Do", "Does", "Did", "Have", "Has", "Had", "Is",
    "Are", "Was", "Were", "Will", "Would", "Can", "Could", "Should", "May",
    "Might", "Must", "Let", "Make", "Take", "Give", "Keep", "Know", "Seek", "Love",
    "Fear", "Live", "Learn", "Think", "Speak", "Listen", "Choose", "Trust", "Act",
    "Work", "Strive", "Remember", "Forget", "Accept", "Embrace", "Practice",
    "Cultivate", "Avoid", "Beware", "Study", "Read", "Write", "Ask", "Question",
    "Doubt", "Believe", "Hope", "Pray", "Forgive", "Thank", "Serve", "Help",
    "Teach", "Lead", "Follow", "Change", "Begin", "Start", "Stop", "Grow",
    "Become", "Stay", "Remain", "Find", "Look", "See", "Watch", "Wait", "Endure",
    "Rest", "Sleep", "Wake", "Arise", "Stand", "Sit", "Walk", "Run", "Say", "Tell",
    "Show", "Prove", "Try", "Fail", "Win", "Lose", "Succeed", "Create", "Build",
    "Protect", "Defend", "Fight", "Conquer", "Rule", "Obey", "Respect", "Honor",
    "Admire", "Desire", "Enjoy", "Celebrate", "Mourn", "Grieve", "Suffer", "Die",
    "Be", "Don't",
}
TRIVIAL = re.compile(
    r"\b(tea|coffee|chocolate|cake|cookie|cat|cats|dog|dogs|deodorant|loud|boring|"
    r"funny|joke|jokes|silly|awesome|cool|neat|weird|stuff|guys|okay|ok)\b",
    re.IGNORECASE,
)
TECH = re.compile(
    r"\b(science|scientific|scientist|scientists|physics|physical|biology|biological|"
    r"mathematics|mathematical|math|geometry|chemistry|chemical|anthropology|"
    r"anthropological|archaeology|economics|statistics|statistical|hypothesis|"
    r"hypotheses|experiment|experiments|experimental|research|data|methods?|theory|"
    r"theories|species|evolution|evolutionary|organisms?|microscope|telescope|atoms?|"
    r"molecules?|gravity|quantum|relativity|cells?|genes?|genetic|brains?|neurology|"
    r"psychology|psychological|sociology|sociological|institutions?|technology|"
    r"technical|techniques?|information|systems?|processes|structures?|functions?|"
    r"mechanisms?|phenomenon|phenomena|concepts?)\b",
    re.IGNORECASE,
)
CONTEXT = re.compile(
    r"\b(there is a saying|as the saying goes|used to say|once said|years ago|"
    r"at the age of|now that i am|in my (?:youth|life|experience|book|opinion|view)|"
    r"my (?:book|wife|husband|father|mother|son|daughter|friend|grandmother|"
    r"grandfather)|this (?:book|film|movie|play|poem|novel|essay|article|speech|"
    r"interview|letter|story)|in (?:hollywood|broadway|washington|america|england|"
    r"france|germany|russia|china|japan|new york|london|paris)|before (?:such )?"
    r"(?:a|an|this) (?:assembly|audience)|when (?:i|we) (?:was|were|went|came|saw|"
    r"met|heard|read|wrote|made|found|learned|realised|realized|arrived|started|"
    r"began))\b",
    re.IGNORECASE,
)
# Entertainers, pop stars, TV personalities and sports figures whose one-liners
# are overwhelmingly quips, anecdotes or context-bound remarks.
AUTHOR_QUIP = re.compile(
    r"\b(mae west|audrey hepburn|elizabeth taylor|donald trump|steven adler|"
    r"timothy leary|ivor novello|vivien leigh|omar sharif|conrad burns|mahesh babu|"
    r"sidney sheldon|yogi berra|bobby darin|groucho marx|w\.c\. fields|"
    r"rodney dangerfield|joan rivers|phyllis diller|oscar levant|dorothy parker|"
    r"alice cooper|frank zappa|jimi hendrix|janis joplin|kurt cobain|ozzy osbourne|"
    r"gene simmons|jerry lee lewis|mick jagger|keith richards|john lennon|"
    r"paul mccartney|ringo starr|george harrison|bob dylan|bruce springsteen|"
    r"lady gaga|madonna|britney spears|kanye west|taylor swift|eminem|tupac shakur|"
    r"snoop dogg|jay-z|drake|rihanna|beyonce|jennifer lopez|kim kardashian|"
    r"paris hilton|kate moss|naomi campbell|tyra banks|heidi klum|simon cowell|"
    r"willow smith|tom petty|bob marley|johnny carson|erma bombeck|robert duvall|"
    r"ann richards|morgan freeman|clint eastwood|woody allen|billy wilder|"
    r"john cleese|william shatner|ring lardner|pearl bailey|casey stengel|babe ruth|"
    r"mike ditka|tom landry|marilyn monroe|elvis presley|yoko ono|andy warhol|"
    r"gertrude stein|al capp|ogden nash|don marquis|shel silverstein|"
    r"charles m\. schulz|irving berlin|fred rogers|dolly parton|frank sinatra|"
    r"johnny cash|tony randall|bob feller)\b",
    re.IGNORECASE,
)
APPEAL_VERB = re.compile(
    r"\b(is|are|means|consists|lies in|depends|begins|ends|comes from|grows|"
    r"teaches|shows|reveals|requires|demands)\b",
    re.IGNORECASE,
)
IMPERATIVE_START = re.compile(
    r"^(Be|Do|Don't|Never|Always|Let|Know|Seek|Love|Fear|Live|Learn|Think|Speak|"
    r"Listen|Give|Take|Make|Keep|Choose|Trust|Act|Work|Strive|Remember|Forget|"
    r"Accept|Embrace|Practice|Cultivate|Guard|Avoid|Beware|Study|Read|Write|Ask|"
    r"Question|Doubt|Believe|Hope|Pray|Forgive|Thank|Serve|Help|Teach|Lead|Follow|"
    r"Change|Begin|Start|Stop|Grow|Become|Stay|Remain|Find|Look|See|Watch|Wait|"
    r"Endure|Persevere|Rest|Sleep|Wake|Arise|Stand|Sit|Walk|Run|Say|Tell|Show|"
    r"Prove|Try|Fail|Win|Lose|Succeed|Create|Build|Protect|Defend|Fight|Conquer|"
    r"Rule|Obey|Respect|Honor|Admire|Desire|Enjoy|Celebrate|Mourn|Grieve|Suffer|Die)\b"
)


def score_quote(quote: dict) -> tuple[float, list[str]]:
    """Return a deterministic quality score and the reasons for deductions."""
    text = quote["text"].strip()
    author = quote["author"]
    low = text.lower()
    n = len(text)
    canon = normalise_author(author) in CANON
    score = 0.0
    reasons: list[str] = []

    strong = {m.group(0).lower() for m in STRONG_VIRTUE.finditer(text)}
    topics = {m.group(0).lower() for m in TOPIC.finditer(text)}
    sv = len(strong)
    v = len(topics)

    if n < 25:
        score -= 3.0 if sv else 5.0
        reasons.append("very_short")
    elif n < 35:
        score -= 1.2 if sv else 3.0
        reasons.append("short")
    elif n < 45:
        score -= 0.3 if sv else 1.2
        reasons.append("shortish")
    elif n <= 160:
        pass
    elif n <= 190:
        score -= 1.0
        reasons.append("long")
    else:
        score -= 2.5
        reasons.append("vlong")

    if v >= 2:
        score += min(v, 5) * 0.55
    elif v == 1:
        score += 0.35
    else:
        score -= 1.5
        reasons.append("no_topic")
    if sv >= 1:
        score += min(sv, 3) * 0.9
    if TECH.search(text) and sv == 0:
        score -= 1.0
        reasons.append("technical")

    for name, pattern, penalty in (
        ("showbiz", SHOWBIZ, -3.0),
        ("music", MUSIC, -2.6),
        ("sports", SPORTS, -2.5),
        ("politics", POLITICS, -2.4),
        ("business", BUSINESS, -2.4),
    ):
        if pattern.search(text):
            score += penalty
            reasons.append(name)

    if ANECDOTE.search(text):
        score -= 1.8
        reasons.append("anecdote")
    elif re.search(r"\bI\b", text):
        score -= 0.5
        reasons.append("firstperson")
    if len(re.findall(r"\b(I|my|me|mine)\b", text)) >= 2 and not ANECDOTE.search(text):
        score -= 0.5
    if DIALOGUE.search(text):
        score -= 2.0
        reasons.append("dialogue")
    if TITLES.search(text):
        score -= 1.8
        reasons.append("titles")
    if NARRATIVE_START.search(text):
        score -= 1.8
        reasons.append("narr_start")
    if QUESTION_ONLY.search(text):
        score -= 1.0
        reasons.append("question")

    props = [m.group(1) for m in PROPER.finditer(text) if m.group(1) not in COMMON_CAPS]
    if props:
        unique_props = sorted(set(props))
        score -= min(len(unique_props), 4) * 0.7
        reasons.append("proper:" + ",".join(unique_props[:4]))

    if is_blocked_author(author):
        score -= 6.0
        reasons.append("blocked_author")
    elif canon:
        score += 4.0
        reasons.append("canon")
    elif is_trusted_author(author):
        score += 0.8
        reasons.append("trusted")

    if quote.get("source") == "Goodreads collection":
        score += 0.3
    if TRIVIAL.search(text):
        score -= 1.0
        reasons.append("trivial")
    if CONTEXT.search(text):
        score -= 1.4
        reasons.append("context")
    if AUTHOR_QUIP.search(author):
        score -= 2.4
        reasons.append("quip_author")
    if re.search(r"\b(firearms?|guns?|rifles?|pistols?|ammunition|second amendment|nra)\b", text, re.IGNORECASE):
        score -= 2.0
        reasons.append("firearm")
    if canon:
        blocking = {
            "showbiz", "music", "sports", "politics", "business", "anecdote",
            "dialogue", "titles", "narr_start", "context", "quip_author",
            "technical", "firstperson", "question", "firearm",
        }
        if not any(r in blocking or r.startswith("proper:") for r in reasons):
            score += 2.0
            reasons.append("canon_clean")
    if APPEAL_VERB.search(text):
        score += 0.4
    if IMPERATIVE_START.match(text):
        score += 0.7
    return score, reasons


def polish_text(text: str) -> str:
    """Repair source-encoding artefacts in display text (idempotent)."""
    text = text.replace("\u201a", ",")
    text = text.replace("\u2032", "'")
    text = text.replace("\u2500", "\u2014")
    text = text.replace("\u2019", "'").replace("\u2018", "'")
    text = text.replace("\u201c", '"').replace("\u201d", '"')
    text = re.sub(r"\u2014{2,}", "\u2014", text)
    text = re.sub(r"\s*--\s*", " \u2014 ", text)
    text = re.sub(r"(?<=\S)\u2014\s+(?=\S)", "\u2014", text)
    text = re.sub(r"\u2026(?=[A-Za-z])", "\u2026 ", text)
    # Three verified transcription errors in the raw Stoic sources.
    text = text.replace(
        "You have power over your mind? not outside events.",
        "You have power over your mind \u2014 not outside events.",
    )
    text = text.replace("Three das of life", "Three days of life")
    broken_quote = (
        'I am unhappy, because this has happened to me." Not so: say, "I am happy, '
        'though this has happened to me, because I continue free from pain, neither '
        'crushed by the present nor fearing the future.'
    )
    fixed_quote = '"' + broken_quote + '"'
    if fixed_quote not in text:
        text = text.replace(broken_quote, fixed_quote)
    return re.sub(r"\s+", " ", text).strip()


def normalise_text(text: str) -> str:
    text = text.replace("\u2019", "'").replace("\u2018", "'")
    text = text.replace("\u201c", '"').replace("\u201d", '"')
    return re.sub(r"\s+", " ", text).strip().lower()


def curate(
    quotes_path: Path = DEFAULT_QUOTES,
    dry_run: bool = False,
) -> dict:
    payload = json.loads(quotes_path.read_text(encoding="utf-8"))
    original: list[dict] = payload["quotes"]

    # Premium entries already imported on an earlier run are protected just
    # like hand-curated entries.
    existing_premium = [q for q in original if q.get("source") == PREMIUM_SOURCE]
    premium_existing_texts = {normalise_text(q["text"]) for q in existing_premium}

    kept: list[dict] = []
    removed: list[tuple[float, dict]] = []
    for original_quote in original:
        quote = dict(original_quote)
        quote["text"] = polish_text(quote["text"])
        source = quote.get("source", "")
        # Legacy rows get the full plain-language pass.  Premium excerpts are
        # already written in plain English (and must stay verbatim where the
        # source is a modern translation); only hand-checked overrides migrate
        # the handful of older premium rows that used archaic wording.
        if source != PREMIUM_SOURCE or quote.get("id") in QUOTE_OVERRIDES:
            quote["text"] = plain_rewrite(quote["text"], quote.get("id"))
        if source in RAW_SOURCES and source != PREMIUM_SOURCE:
            score, _ = score_quote(quote)
            if round(score, 2) <= JUNK_CUTOFF:
                removed.append((score, quote))
                continue
        kept.append(quote)

    # Drop duplicate texts or ids left behind by an older run (first wins).
    deduped: list[dict] = []
    seen_ids: set[str] = set()
    all_texts: set[str] = set()
    for quote in kept:
        key = normalise_text(quote["text"])
        if key in all_texts or quote.get("id") in seen_ids:
            continue
        seen_ids.add(quote["id"])
        all_texts.add(key)
        deduped.append(quote)
    kept = deduped
    max_numeric = 0
    for quote in kept:
        match = re.fullmatch(r"q(\d+)", str(quote.get("id", "")))
        if match:
            max_numeric = max(max_numeric, int(match.group(1)))

    added: list[dict] = []
    for entry in PREMIUM_QUOTES:
        key = normalise_text(entry["text"])
        if key in all_texts:
            continue
        categories = list(entry["categories"])
        assert categories and all(c in VALID_CATEGORIES for c in categories), entry
        max_numeric += 1
        new_quote = {
            "text": entry["text"],
            "author": entry["author"],
            "categories": categories,
            "source": PREMIUM_SOURCE,
            "id": f"q{max_numeric:05d}",
        }
        added.append(new_quote)
        all_texts.add(key)

    final_quotes = kept + added

    sources: list[str] = []
    for line in payload.get("sources", []):
        if line not in sources:
            sources.append(line)
    if PREMIUM_SOURCES_LINE not in sources:
        sources.append(PREMIUM_SOURCES_LINE)

    payload["version"] = 4
    payload["generated"] = LIBRARY_DATE
    payload["count"] = len(final_quotes)
    payload["sources"] = sources
    payload["quotes"] = final_quotes

    stats = {
        "before": len(original),
        "removed": len(removed),
        "removed_by_source": collections.Counter(
            q.get("source", "") for _, q in removed
        ),
        "added": len(added),
        "after": len(final_quotes),
        "premium_total": sum(1 for q in final_quotes if q.get("source") == PREMIUM_SOURCE),
        "removed_samples": [
            (round(sc, 1), q["id"], q["author"], q["text"])
            for sc, q in sorted(removed, key=lambda pair: (pair[0], pair[1]["id"]))[:20]
        ],
    }

    if not dry_run:
        quotes_path.write_text(
            json.dumps(payload, ensure_ascii=False, separators=(",", ":")),
            encoding="utf-8",
        )
    return stats


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--quotes", type=Path, default=DEFAULT_QUOTES)
    parser.add_argument("--dry-run", action="store_true")
    args = parser.parse_args()

    stats = curate(args.quotes, dry_run=args.dry_run)
    print("Before:", stats["before"])
    print("Removed:", stats["removed"], "by source:", dict(stats["removed_by_source"]))
    print("Premium added:", stats["added"], "(total premium rows:", stats["premium_total"], ")")
    print("After:", stats["after"])
    print("Lowest-scoring removals:")
    for sc, qid, author, text in stats["removed_samples"][:10]:
        print(f"  {sc:5.1f} {qid} {author[:24]:24} | {text[:90]}")
    if args.dry_run:
        print("Dry run: no changes written.")


if __name__ == "__main__":
    main()
