#!/usr/bin/env python3
"""
Build the offline quote library for Stoic Daily.

Sources
-------
1. Kaggle "Quotes Dataset" by Amit Mittal (CC0) -- Goodreads quotes with
   popularity, categories and tags.
   https://www.kaggle.com/datasets/akmittal/quotes-dataset
2. David Wells' Awesome Stoicism quote collection (quotes with sources).
   https://github.com/DavidWells/awesome-stoicism
3. "English Historical Quotes" by Aymeric Roucher (MIT).
   https://huggingface.co/datasets/m-ric/english_historical_quotes
4. A small hand-checked set of additional well-known quotes.

The output is app/src/main/assets/quotes.json. Quotes are deduplicated by
normalised text. Every quote has one primary category (first item) and may
have secondary categories so a Stoic quote about discipline can appear in
both "Stoic" and "Focus & Discipline".
"""

from __future__ import annotations

import argparse
import collections
import html
import json
import random
import re
from functools import lru_cache
from pathlib import Path

from trusted_authors import is_blocked_author, is_trusted_author

# ---------------------------------------------------------------------------
# Categories
# ---------------------------------------------------------------------------

CATEGORY_ORDER = [
    "STOIC",
    "MOTIVATION",
    "FOCUS",
    "LEARN",
    "COURAGE",
    "SUCCESS",
    "HAPPINESS",
    "WISDOM",
]

QUOTAS = {
    "STOIC": 280,
    "MOTIVATION": 1050,
    "FOCUS": 350,
    "LEARN": 800,
    "COURAGE": 350,
    "SUCCESS": 550,
    "HAPPINESS": 500,
    "WISDOM": 900,
}

# ---------------------------------------------------------------------------
# Filters
# ---------------------------------------------------------------------------

STOIC_AUTHORS = {
    "marcus aurelius",
    "epictetus",
    "seneca",
    "lucius annaeus seneca",
    "zeno of citium",
    "cleanthes",
    "chrysippus",
    "musonius rufus",
    "cato the younger",
    "marcus porcius cato",
    "dionysius cato",
}

BAD_AUTHORS = {
    "unknown",
    "anonymous",
    "anon",
    "author unknown",
    "unknown author",
    "various",
    "proverb",
    "chinese proverb",
    "narcotics anonymous",
    "adolf hitler",
    "joseph stalin",
    "mao zedong",
    "benito mussolini",
    "pol pot",
    "kim jong il",
    "kim jong un",
    "joseph goebbels",
    "heinrich himmler",
    "vladimir lenin",
    "aleister crowley",
    "marquis de sade",
    "osama bin laden",
}

BANNED_WORDS = {
    "fuck", "shit", "bitch", "whore", "slut", "cunt", "nigger", "faggot",
    "rape", "porn", "sexy", "sexual", "suicide", "kill", "murder", "gun",
    "weapon", "blood", "revenge", "abuse", "violence", "ghetto", "stupid",
    "idiot", "moron", "dumb", "hate", "hates", "hatred", "drunk", "alcohol",
    "drug", "drugs", "cigarette", "smoking", "cancer", "disease", "hospital",
    "pregnan*", "abortion", "baby", "babies", "newborn", "infant", "womb",
    "uterus", "breast", "breastfeed", "naked", "nude", "virgin", "condom",
    "prostitute", "penis", "vagina", "orgasm", "erotic", "lust", "guilt",
    "shame", "cry", "crying", "tears",
    "lonely", "loneliness", "broken heart", "heartbreak", "breakup",
    "retarded",
}

# Relationship / romance content is deliberately excluded.
RELATIONSHIP_WORDS = [
    "girl", "girls", "woman", "women", "wife", "husband", "marriage",
    "married", "marry", "romance", "romantic", "dating", "date",
    "girlfriend", "boyfriend", "lover", "lovers", "sex", "wedding",
    "valentine", "love", "loved", "loves", "kiss", "relationship",
    "affair", "crush", "beloved", "soulmate", "friend", "friends",
    "friendship", "family", "families", "children", "child", "childhood",
    "kids", "kid", "parents", "parent", "mother", "father", "brother",
    "sister", "son", "daughter", "boy", "boys", "divorce", "spouse",
    "partner", "partners", "wedding", "anniversary",
]

GENDER_BAD = re.compile(
    r"\b(women|girls|females?)\b.{0,50}\b(inferior|stupid|worthless|waste|property|serve|obey|belong|kitchen|hysterical|emotional)\b",
    re.IGNORECASE,
)

RELIGION_HARD = [
    "jesus", "christ", "christian", "allah", "religion", "religious",
    "church", "bible", "quran", "koran", "priest", "pastor", "worship",
    "jew", "jews", "jewish", "muslim", "islam", "hindu", "buddhist",
    "christianity", "catholic", "protestant", "gospel",
]

RELIGION_SOFT = [
    "god", "gods", "lord", "pray", "prayer", "heaven", "hell", "angel",
    "devil", "satan", "sin", "sinner", "faith", "holy", "bless", "blessed",
    "blessing", "providence",
]

DARK_WORDS = [
    "death", "dead", "die", "dies", "dying", "grave", "funeral", "grief",
    "mourning", "tragedy", "tragic", "misery", "despair", "hopeless",
]

CONTEXT_WORDS = [
    "president", "government", "political", "politics", "politician",
    "nation", "national", "america", "american", "senate", "congress",
    "election", "vote", "war", "army", "soldier", "military", "tax",
    "taxes", "court", "constitution", "society", "communist", "capitalism",
    "capitalist", "republican", "democrat", "revolution", "protest",
    "racism", "racist", "slavery", "slave", "hitler", "stalin", "mao",
    "trump", "biden", "obama", "clinton", "bush", "putin", "policy",
    "prison", "crime", "criminal", "police", "nobel", "prize", "award",
    "country", "countries", "israel", "palestine", "racial", "racism",
    "black experience", "civic", "public school", "old age", "terrorist",
    "terrorism", "attack", "homeland", "9-11", "destruction", "revolution",
    "negro", "negroes", "race", "immigrant", "immigration", "border",
    "senator", "governor", "mayor", "parliament", "democracy", "dictator",
    "empire", "colony", "colonial", "communism", "socialism", "fascism",
    "monarchy", "peace corps", "americans", "israeli", "palestinian",
    "compromise", "heritage", "cosmetics", "skin", "hair", "remedies",
    "cabinet", "minister", "ministers", "land", "resettlement", "armaments",
    "armament", "disarmament", "security", "oppressed", "oppressor",
    "liberate", "liberation", "peoples", "israelis", "palestinians",
    "conflict", "settlement", "territory", "occupation", "militant",
    "extremist", "regime", "dictator", "tyranny", "tyrant", "oppression",
    "rebel", "rebellion", "coup", "sanction", "sanctions", "treaty",
    "diplomatic", "diplomacy", "embassy", "border", "immigration",
    "immigrant", "refugee", "race", "racial", "racism", "segregation",
    "apartheid", "slavery", "slave", "colonial", "colony", "empire",
    "nationalism", "patriotism", "patriot",
    # Plural forms and political/military context that the singular forms
    # above would otherwise miss because matching respects word boundaries.
    "presidents", "republicans", "democrats", "communists", "socialists",
    "terrorists", "soldiers", "politicians", "rifle", "rifles", "bomb",
    "bombs", "bombers", "proletariat", "napoleon", "executions",
    "murderous", "christians", "muslims", "hindus", "buddhists",
    "presidential", "scholastic learning",
]

ART_WORDS = [
    "art", "artist", "artists", "painting", "painter", "music", "musician",
    "song", "singer", "dance", "dancing", "movie", "film", "actor",
    "actress", "theater", "theatre", "poetry", "poem", "poet", "novel",
     "sculpture", "photography", "photograph", "fashion",
    "celebrity", "hollywood", "television", "grammy", "oscar",
]

BUSINESS_WORDS = [
    "business", "company", "companies", "corporation", "corporate", "market",
    "markets", "marketing", "stock", "stocks", "profit", "profits", "economy",
    "economic", "entrepreneur", "startup", "invest", "investment",
    "investor", "money", "wealth", "wealthy", "rich", "millionaire",
    "billionaire", "salary", "job", "career", "boss", "employee", "customer",
    "sales", "advertising", "advertisement", "brand", "product", "sell",
    "selling", "trade", "trading", "finance", "financial", "bank", "debt",
    "loan", "poverty",
]

HEALTH_WORDS = [
    "doctor", "medicine", "medical", "illness", "hospital", "pregnancy",
    "pregnant", "childbirth", "diet", "obesity", "surgery", "therapist",
    "depression", "anxiety", "disorder", "virus", "covid", "pandemic",
]

SPORTS_WORDS = [
    "football", "basketball", "baseball", "soccer", "tennis", "golf",
    "boxing", "wrestling", "olympic", "olympics", "coach", "athlete",
    "championship", "tournament", "league", "stadium",
]

FOOD_WORDS = [
    "food", "eating", "cook", "cooking", "recipe", "restaurant", "wine",
    "beer", "coffee", "drinking", "chocolate", "pizza", "cake",
]

TECH_WORDS = [
    "computer", "internet", "software", "technology", "app", "phone",
    "email", "facebook", "twitter", "instagram", "social media",
]

OFF_TOPIC_WORDS = (
    RELATIONSHIP_WORDS + RELIGION_HARD + CONTEXT_WORDS + ART_WORDS
    + BUSINESS_WORDS + HEALTH_WORDS + SPORTS_WORDS + FOOD_WORDS + TECH_WORDS
)

BANNED_TAGS = {
    "love", "relationships", "relationship", "romance", "romantic", "dating",
    "marriage", "wedding", "sex", "women", "men", "humor", "funny", "death",
    "suicide", "suicidal-thoughts", "god", "religion", "faith", "politics",
    "war", "violence", "abuse", "alcohol", "drugs", "porn", "erotica",
    "sad", "sadness", "heartbreak", "breakup", "poetry", "poem", "music",
    "movies", "art", "business", "money", "finance", "sports", "food",
    "health", "science-fiction", "fantasy", "young-adult", "childrens",
    "children",     
}

# Category-defining words. A trailing * means "match this stem".
DEFINING = {
    "FOCUS": [
        "focus", "discipline", "habit", "habits", "distraction",
        "procrastinat*", "temptation", "self-control", "self control",
        "attention", "priorit*", "productiv*", "consisten*", "willpower",
        "persever*", "dedicat*", "commitment", "commit*", "deliberate",
        "concentrate", "concentrating", "concentration", "simplif*", "simplicity", "routine", "hard work",
        "work hard", "deep work", "patience", "practice", "effort",
    ],
    "LEARN": [
        "learn*", "study", "read", "reading", "book",  "educat*",
        "curious", "curiosity", "knowledge", "teach*", "science",
        "philosoph*", "question", "understand*", "experience",
        "intelligence",
    ],
    "COURAGE": [
        "courage", "fear", "afraid", "brave", "bravery", "advers*",
        "struggle", "pain", "suffer*", "hardship", "failure", "fail",
        "fall", "rise", "endur*", "strength", "overcome", "difficult",
        "obstacle", "resilien*", "grit", "risk", "defeat", "triumph",
        "challenge", "weakness",
    ],
    "SUCCESS": [
        "success*", "achiev*", "ambition", "excellen*", "excel", "win",
        "winning", "leadership", "leader", "opportunity", "accomplish*",
        "greatness", "mastery", "skill", "craft",
    ],
    "HAPPINESS": [
        "happy", "happiness", "happily", "happier", "joy", "joyful", "peace", "peaceful", "calm", "grateful",
        "gratitude", "content", "contentment", "smile", "cheer", "delight",
        "bliss", "serene", "serenity", "mindful*", "thankful", "enjoy",
        "savor", "appreciat*", "friendship", "kindness", "compassion",
    ],
    "MOTIVATION": [
        "motivat*", "inspir*", "dream", "goal", "goals", "start", "begin",
        "try", "action", "change", "future", "believe", "possible",
        "potential", "purpose", "grow", "improve", "progress", "effort",
        "hope", "commit", "determin*",
    ],
    "WISDOM": [
        "wisdom", "wise", "truth", "life", "experience", "knowledge",
        "understand*", "reason", "virtue", "good", "evil", "freedom",
        "change", "time", "nature", "soul", "mind", "character",
        "perspective", "patience", "purpose", "meaning", "justice",
        "temperance", "happiness", "courage",
    ],
}

# Words that are strong enough to define a category on their own.
SOLO_DEFINING = {
    "FOCUS": {
        "focus", "discipline", "habit", "habits", "distraction",
        "procrastinat*", "temptation", "self-control", "self control",
        "attention", "priorit*", "productiv*", "consisten*", "willpower",
        "persever*", "dedicat*", "commitment", "concentrat*", "hard work",
        "work hard", "deep work", "patience", "practice",
    },
    "LEARN": {
        "learn*", "study", "read", "reading", "book",  "educat*",
        "curious", "curiosity", "knowledge", "teach*", "science",
        "philosoph*",
    },
    "COURAGE": {
        "courage", "fear", "afraid", "brave", "bravery", "advers*",
        "struggle", "resilien*", "grit", "overcome", "endur*",
    },
    "SUCCESS": {
        "success*", "achiev*", "ambition", "excellen*", "excel",
        "leadership", "accomplish*", "greatness",
    },
    "HAPPINESS": {
        "happy", "happiness", "happily", "happier", "joy", "joyful", "peace", "peaceful", "grateful",
        "gratitude", "contentment", "smile", "delight", "bliss", "serene",
        "serenity", "mindful*", "thankful",
    },
    "MOTIVATION": {
        "motivat*", "inspir*", "dream", "goal", "goals", "potential",
        "purpose", "believe", "possible", "change", "future", "action",
        "hope",
    },
    "WISDOM": {
        "wisdom", "truth", "virtue", "character", "perspective", "meaning",
        "philosoph*", "life", "time", "freedom", "nature", "soul", "mind",
        "reason", "good", "evil", "experience", "knowledge", "understand*",
    },
}

CATEGORY_BANS = {
    "FOCUS": [
        "soul", "teacher", "science", "nature", "laws", "universe", "god",
        "politics", "business", "money", "friend", "family", "children",
        "old age", "art", "music", "writer", "book", "self respect",
        "violate", "weakness", "luck", "fortune", "misfortune", "beggar",
        "harbor", "passion", "feelings", "love", "heart", "shrews",
    ],
    "LEARN": [
        "fiction", "novel", "writer", "writing", "poet", "poetry", "stage",
        "actor", "actress", "movie", "film", "music", "art", "song",
        "celebrity", "fashion", "politics", "business", "money", "friend",
        "family", "children", "old age",
    ],
    "COURAGE": [
        "nature", "passion", "feelings", "politics", "business", "money",
        "art", "music", "writer", "fiction", "stage", "actor", "actress",
        "movie", "film", "friend", "family", "children", "racial", "racism",
        "black experience", "old age", "customers", "employment", "workman",
        "fraud", "task upon myself", "go back",
    ],
    "SUCCESS": [
        "honest dealing", "dealing", "customers", "employment",
        "fiction", "novel", "writer", "writing", "poet", "poetry", "stage",
        "actor", "actress", "movie", "film", "music", "art", "song",
        "celebrity", "fashion", "politics", "business", "money", "fortune",
        "old age", "liar", "lie", "lies", "despair", "coward", "ignorance",
        "miserable", "wicked", "destruction", "friend", "family", "children",
    ],
    "HAPPINESS": [
        "friend", "friends", "friendship", "family", "children", "politics",
        "pleasure", "creation", "personalities", "extend our hand",
        "peace corps", "heritage", "beauty remedies",
        "government", "president", "nation", "country", "war", "army",
        "troops", "israel", "palestine", "world peace", "destruction",
        "submarine", "stars", "stage", "city", "public school", "civic",
        "pride", "thorn", "obstacle", "despair", "coward", "ignorance",
        "miserable", "wicked", "liar", "hate", "anger", "revenge", "guilt",
        "shame", "cry", "tears", "lonely", "broken", "pain", "suffer",
        "death", "grief", "tragedy", "old age",
    ],
    "MOTIVATION": [
        "despair", "abandon", "coward", "ignorance", "frightful",
        "evolution", "culture", "organization", "manager", "management",
        "homosexual", "film", "movie", "poem", "poetry", "novel", "writer",
        "writing", "book", "song", "music", "art", "artist", "science",
        "scientist", "philosophy", "philosopher", "history", "historical",
        "century", "centuries", "language", "words", "meaning", "ant",
        "miserable", "uncertainty", "wicked", "destruction", "thorn", "liar",
        "hate", "anger", "revenge", "guilt", "shame", "cry", "tears",
        "lonely", "broken", "death", "dead", "die", "dying", "grief",
        "tragedy", "hopeless", "politics", "government", "president",
        "nation", "country", "war", "army", "troops", "israel", "palestine",
        "old age", "stage", "submarine", "city", "public school", "civic",
        "friend", "family", "children",
    ],
    "WISDOM": [
        "politics", "government", "president", "nation", "country", "war",
        "cabinet", "sacrifice", "ransom", "enemies", "enemy", "in history",
        "army", "troops", "israel", "palestine", "old age", "stage",
        "submarine", "stars", "city", "public school", "civic", "liar",
        "thorn", "friend", "family", "children", "writer", "writing",
        "fiction", "novel", "poet", "poetry", "movie", "film", "music",
        "art", "song", "celebrity", "fashion",
    ],
}

CATEGORY_TAGS = {
    "FOCUS": {
        "focus", "discipline", "habit", "habits", "time", "work", "patience",
        "productivity", "self-discipline", "consistency", "perseverance",
        "dedication", "commitment", "mastery", "attention", "distraction",
        "temptation", "desire", "procrastination", "priorities", "goals",
    },
    "LEARN": {
        "knowledge", "education", "learning",  "reading", "science",
        "philosophy", "wisdom", "truth", "mind", "curiosity", "thinking",
        "experience", "teacher", "teaching", "intelligence", "understanding",
        "study",
    },
    "COURAGE": {
        "courage", "fear", "failure", "strength", "hope", "adversity",
        "struggle", "pain", "resilience", "perseverance", "overcoming",
        "brave", "bravery", "endurance",
    },
    "SUCCESS": {
        "success", "money", "business", "wealth", "ambition", "leadership",
        "power", "work", "opportunity", "rich", "finance", "entrepreneur",
        "achievement", "goals", "excellence", "winning",
    },
    "HAPPINESS": {
        "happiness", "peace", "thankful", "gratitude", "smile", "friendship",
        "hope", "beauty", "joy", "contentment", "calm", "mindfulness",
        "positivity",
    },
    "MOTIVATION": {
        "inspirational", "inspirational-quotes", "motivation", "motivational",
        "positive-thinking", "positive-thoughts", "positive-attitude",
        "positive-motivation", "positive-quotes", "positive-mindset",
        "positive-outlook", "self-improvement", "personal-growth",
        "personal-development", "self-help", "purpose", "dreams", "action",
        "change", "attitude", "believe", "belief", "possibility", "potential",
        "greatness", "ambition", "hope",
    },
    "WISDOM": {
        "wisdom", "truth", "life", "experience", "knowledge", "change",
        "freedom", "good", "great", "best", "patience", "time", "soul",
        "mind", "meaning", "philosophy", "virtue", "character",
        "understanding", "perspective",
    },
}

CATEGORY_CATEGORIES = {
    "FOCUS": {"focus", "discipline", "productivity"},
    "LEARN": {"knowledge", "education",  "science", "philosophy"},
    "COURAGE": {"courage", "fear", "failure", "strength"},
    "SUCCESS": {"success", "leadership"},
    "HAPPINESS": {"happiness"},
    "MOTIVATION": {"inspiration", "positive", "purpose", "motivation", "hope"},
    "WISDOM": {"life", "philosophy", "wisdom", "truth", "soul", "mind", "purpose"},
}

# ---------------------------------------------------------------------------
# Hand-checked additions (only short, widely attributed quotes)
# ---------------------------------------------------------------------------

CURATED = [
    # Focus / discipline
    ("Discipline equals freedom.", "Jocko Willink", "FOCUS"),
    ("The successful warrior is the average man, with laser-like focus.", "Bruce Lee", "FOCUS"),
    ("I fear not the man who has practiced 10,000 kicks once, but I fear the man who has practiced one kick 10,000 times.", "Bruce Lee", "FOCUS"),
    ("If you spend too much time thinking about a thing, you'll never get it done.", "Bruce Lee", "FOCUS"),
    ("Simplicity is the key to brilliance.", "Bruce Lee", "FOCUS"),
    ("A goal is not always meant to be reached, it often serves simply as something to aim at.", "Bruce Lee", "FOCUS"),
    ("Absorb what is useful, discard what is not, add what is uniquely your own.", "Bruce Lee", "FOCUS"),
    ("It is not the mountain we conquer, but ourselves.", "Edmund Hillary", "FOCUS"),
    ("He who conquers others is strong; he who conquers himself is mighty.", "Lao Tzu", "FOCUS"),
    ("The first and greatest victory is to conquer yourself.", "Plato", "FOCUS"),
    ("Motivation is what gets you started. Habit is what keeps you going.", "Jim Ryun", "FOCUS"),
    ("We are what we repeatedly do. Excellence, then, is not an act, but a habit.", "Will Durant", "FOCUS"),
    ("You do not rise to the level of your goals. You fall to the level of your systems.", "James Clear", "FOCUS"),
    ("Every action you take is a vote for the person you wish to become.", "James Clear", "FOCUS"),
    ("It is not enough to be busy. So are the ants. The question is: What are we busy about?", "Henry David Thoreau", "FOCUS"),
    ("Our life is frittered away by detail. Simplify, simplify.", "Henry David Thoreau", "FOCUS"),
    ("The cost of a thing is the amount of what I will call life which is required to be exchanged for it.", "Henry David Thoreau", "FOCUS"),
    ("The key is not to prioritize what's on your schedule, but to schedule your priorities.", "Stephen Covey", "FOCUS"),
    ("Most of us spend too much time on what is urgent and not enough time on what is important.", "Stephen Covey", "FOCUS"),
    ("The main thing is to keep the main thing the main thing.", "Stephen Covey", "FOCUS"),
    ("Focus and simplicity. Simple can be harder than complex.", "Steve Jobs", "FOCUS"),
    ("Your time is limited, so don't waste it living someone else's life.", "Steve Jobs", "FOCUS"),
    ("Quality is more important than quantity. One home run is much better than two doubles.", "Steve Jobs", "FOCUS"),
    ("Amateurs sit and wait for inspiration, the rest of us just get up and go to work.", "Stephen King", "FOCUS"),
    ("The scariest moment is always just before you start.", "Stephen King", "FOCUS"),
    ("You can, you should, and if you're brave enough to start, you will.", "Stephen King", "FOCUS"),
    ("Concentrate all your thoughts upon the work at hand. The sun's rays do not burn until brought to a focus.", "Alexander Graham Bell", "FOCUS"),
    ("He that can have patience can have what he will.", "Benjamin Franklin", "FOCUS"),
    ("The two most powerful warriors are patience and time.", "Leo Tolstoy", "FOCUS"),
    ("The man who moves a mountain begins by carrying away small stones.", "Confucius", "FOCUS"),
    ("When it is obvious that the goals cannot be reached, don't adjust the goals, adjust the action steps.", "Confucius", "FOCUS"),
    ("Patience is bitter, but its fruit is sweet.", "Aristotle", "FOCUS"),
    ("Discipline is the bridge between goals and accomplishment.", "Jim Rohn", "FOCUS"),
    ("Success is nothing more than a few simple disciplines, practiced every day.", "Jim Rohn", "FOCUS"),
    ("We must all suffer one of two things: the pain of discipline or the pain of regret.", "Jim Rohn", "FOCUS"),
    ("Small disciplines repeated with consistency every day lead to great achievements gained slowly over time.", "John C. Maxwell", "FOCUS"),
    ("You'll never change your life until you change something you do daily. The secret of your success is found in your daily routine.", "John C. Maxwell", "FOCUS"),
    ("Action is the foundational key to all success.", "Pablo Picasso", "FOCUS"),
    ("The way to get started is to quit talking and begin doing.", "Walt Disney", "FOCUS"),
    ("The best way to predict the future is to invent it.", "Alan Kay", "FOCUS"),
    ("The harder you work, the harder it is to surrender.", "Vince Lombardi", "FOCUS"),
    ("Focus on being productive instead of busy.", "Tim Ferriss", "FOCUS"),
    ("The future depends on what you do today.", "Mahatma Gandhi", "FOCUS"),
    ("Do the hard jobs first. The easy jobs will take care of themselves.", "Dale Carnegie", "FOCUS"),
    ("It is not that we have a short time to live, but that we waste a lot of it.", "Seneca", "FOCUS"),
    ("While we are postponing, life speeds by.", "Seneca", "FOCUS"),
    ("Begin at once to live, and count each separate day as a separate life.", "Seneca", "FOCUS"),
    ("If one does not know to which port one is sailing, no wind is favorable.", "Seneca", "FOCUS"),
    ("Difficulties strengthen the mind, as labor does the body.", "Seneca", "FOCUS"),
    ("We suffer more often in imagination than in reality.", "Seneca", "FOCUS"),
    ("No man is free who is not master of himself.", "Epictetus", "FOCUS"),
    ("First say to yourself what you would be; and then do what you have to do.", "Epictetus", "FOCUS"),
    ("If you want to improve, be content to be thought foolish and stupid.", "Epictetus", "FOCUS"),
    ("It is impossible for a man to learn what he thinks he already knows.", "Epictetus", "FOCUS"),
    ("Circumstances don't make the man, they reveal him.", "Epictetus", "FOCUS"),
    ("Waste no more time arguing about what a good man should be. Be one.", "Marcus Aurelius", "FOCUS"),
    ("Confine yourself to the present.", "Marcus Aurelius", "FOCUS"),
    ("The impediment to action advances action. What stands in the way becomes the way.", "Marcus Aurelius", "FOCUS"),
    ("How much time he gains who does not look to see what his neighbor says or does or thinks.", "Marcus Aurelius", "FOCUS"),
    ("The first rule is to keep an untroubled spirit. The second is to look things in the face and know them for what they are.", "Marcus Aurelius", "FOCUS"),
    ("Very little is needed to make a happy life; it is all within yourself, in your way of thinking.", "Marcus Aurelius", "FOCUS"),
    ("You have power over your mind ? not outside events. Realize this, and you will find strength.", "Marcus Aurelius", "FOCUS"),
    ("The happiness of your life depends upon the quality of your thoughts.", "Marcus Aurelius", "FOCUS"),
    ("You can do anything, but not everything.", "David Allen", "FOCUS"),
    ("Essentialism is not about how to get more things done; it's about how to get the right things done.", "Greg McKeown", "FOCUS"),
    ("If you don't prioritize your life, someone else will.", "Greg McKeown", "FOCUS"),
    ("The things that matter most must never be at the mercy of things that matter least.", "Johann Wolfgang von Goethe", "FOCUS"),
    ("The chains of habit are too weak to be felt until they are too strong to be broken.", "Samuel Johnson", "FOCUS"),
    ("Habit is a cable; we weave a thread of it each day, and at last we cannot break it.", "Horace Mann", "FOCUS"),
    ("We first make our habits, and then our habits make us.", "John Dryden", "FOCUS"),
    ("A nail is driven out by another nail; habit is overcome by habit.", "Erasmus", "FOCUS"),
    ("The art of being wise is the art of knowing what to overlook.", "William James", "FOCUS"),
    ("The greatest weapon against stress is our ability to choose one thought over another.", "William James", "FOCUS"),
    ("The ability to simplify means to eliminate the unnecessary so that the necessary may speak.", "Hans Hofmann", "FOCUS"),
    ("Less is more.", "Ludwig Mies van der Rohe", "FOCUS"),

    # Courage / resilience
    ("I learned that courage was not the absence of fear, but the triumph over it.", "Nelson Mandela", "COURAGE"),
    ("Courage is resistance to fear, mastery of fear—not absence of fear.", "Mark Twain", "COURAGE"),
    ("You gain strength, courage and confidence by every experience in which you really stop to look fear in the face.", "Eleanor Roosevelt", "COURAGE"),
    ("The only thing we have to fear is fear itself.", "Franklin D. Roosevelt", "COURAGE"),
    ("Courage is the most important of all the virtues, because without courage you can't practice any other virtue consistently.", "Maya Angelou", "COURAGE"),
    ("I can be changed by what happens to me. But I refuse to be reduced by it.", "Maya Angelou", "COURAGE"),
    ("Courage doesn't always roar. Sometimes courage is the quiet voice at the end of the day saying, 'I will try again tomorrow.'", "Mary Anne Radmacher", "COURAGE"),
    ("It takes courage to grow up and become who you really are.", "E.E. Cummings", "COURAGE"),
    ("You cannot swim for new horizons until you have courage to lose sight of the shore.", "William Faulkner", "COURAGE"),
    ("Only those who will risk going too far can possibly find out how far one can go.", "T.S. Eliot", "COURAGE"),
    ("The cave you fear to enter holds the treasure you seek.", "Joseph Campbell", "COURAGE"),
    ("Where there is no struggle, there is no strength.", "Oprah Winfrey", "COURAGE"),
    ("Success is not final, failure is not fatal: it is the courage to continue that counts.", "Winston Churchill", "COURAGE"),
    ("Never, never, never give up.", "Winston Churchill", "COURAGE"),
    ("If you're going through hell, keep going.", "Winston Churchill", "COURAGE"),
    ("In the middle of difficulty lies opportunity.", "Albert Einstein", "COURAGE"),
    ("Hardships often prepare ordinary people for an extraordinary destiny.", "C.S. Lewis", "COURAGE"),
    ("It is not the strength of the body that counts, but the strength of the spirit.", "J.R.R. Tolkien", "COURAGE"),
    ("Fire is the test of gold; adversity, of strong men.", "Seneca", "COURAGE"),
    ("The bravest are surely those who have the clearest vision of what is before them, glory and danger alike, and yet notwithstanding, go out to meet it.", "Thucydides", "COURAGE"),
    ("Courage is knowing what not to fear.", "Plato", "COURAGE"),
    ("Our greatest glory is not in never falling, but in rising every time we fall.", "Confucius", "COURAGE"),
    ("Failure is simply the opportunity to begin again, this time more intelligently.", "Henry Ford", "COURAGE"),
    ("Courage is grace under pressure.", "Ernest Hemingway", "COURAGE"),
    ("The world breaks everyone, and afterward, some are strong at the broken places.", "Ernest Hemingway", "COURAGE"),
    ("Strength does not come from physical capacity. It comes from an indomitable will.", "Mahatma Gandhi", "COURAGE"),
    ("The weak can never forgive. Forgiveness is the attribute of the strong.", "Mahatma Gandhi", "COURAGE"),
    ("Strength does not come from winning. Your struggles develop your strengths.", "Arnold Schwarzenegger", "COURAGE"),
    ("The last three or four reps is what makes the muscle grow. This area of pain divides the champion from someone else who is not a champion.", "Arnold Schwarzenegger", "COURAGE"),
    ("Do not pray for an easy life, pray for the strength to endure a difficult one.", "Bruce Lee", "COURAGE"),
    ("The greatest glory in living lies not in never falling, but in rising every time we fall.", "Nelson Mandela", "COURAGE"),
    ("You may encounter many defeats, but you must not be defeated.", "Maya Angelou", "COURAGE"),
    ("The best way out is always through.", "Robert Frost", "COURAGE"),
    ("It does not matter how slowly you go as long as you do not stop.", "Confucius", "COURAGE"),

    # Learn / curiosity
    ("Live as if you were to die tomorrow. Learn as if you were to live forever.", "Mahatma Gandhi", "LEARN"),
    ("The more that you read, the more things you will know. The more that you learn, the more places you'll go.", "Dr. Seuss", "LEARN"),
    ("An investment in knowledge pays the best interest.", "Benjamin Franklin", "LEARN"),
    ("The only true wisdom is in knowing you know nothing.", "Socrates", "LEARN"),
    ("Education is the most powerful weapon which you can use to change the world.", "Nelson Mandela", "LEARN"),
    ("The mind is not a vessel to be filled, but a fire to be kindled.", "Plutarch", "LEARN"),
    ("I am still learning.", "Michelangelo", "LEARN"),
    ("The beautiful thing about learning is that no one can take it away from you.", "B.B. King", "LEARN"),
    ("Study the past if you would define the future.", "Confucius", "LEARN"),
    ("Knowledge is power.", "Francis Bacon", "LEARN"),
    ("The more I read, the more I acquire, the more certain I am that I know nothing.", "Voltaire", "LEARN"),
    ("Reading is to the mind what exercise is to the body.", "Joseph Addison", "LEARN"),
    ("Books are a uniquely portable magic.", "Stephen King", "LEARN"),
    ("A reader lives a thousand lives before he dies.", "George R.R. Martin", "LEARN"),
    ("Education is not preparation for life; education is life itself.", "John Dewey", "LEARN"),
    ("The function of education is to teach one to think intensively and to think critically.", "Martin Luther King Jr.", "LEARN"),
    ("Develop a passion for learning. If you do, you will never cease to grow.", "Anthony J. D'Angelo", "LEARN"),
    ("I have no special talent. I am only passionately curious.", "Albert Einstein", "LEARN"),
    ("The important thing is not to stop questioning. Curiosity has its own reason for existing.", "Albert Einstein", "LEARN"),
    ("Anyone who has never made a mistake has never tried anything new.", "Albert Einstein", "LEARN"),
    ("It is the mark of an educated mind to be able to entertain a thought without accepting it.", "Aristotle", "LEARN"),
    ("The roots of education are bitter, but the fruit is sweet.", "Aristotle", "LEARN"),
    ("Educating the mind without educating the heart is no education at all.", "Aristotle", "LEARN"),
    ("The only source of knowledge is experience.", "Albert Einstein", "LEARN"),
    ("Wisdom begins in wonder.", "Socrates", "LEARN"),
    ("I cannot teach anybody anything. I can only make them think.", "Socrates", "LEARN"),
    ("Learning never exhausts the mind.", "Leonardo da Vinci", "LEARN"),
    ("The noblest pleasure is the joy of understanding.", "Leonardo da Vinci", "LEARN"),
    ("Study without desire spoils the memory, and it retains nothing that it takes in.", "Leonardo da Vinci", "LEARN"),
    ("Knowledge speaks, but wisdom listens.", "Jimi Hendrix", "LEARN"),
    ("Education is the passport to the future, for tomorrow belongs to those who prepare for it today.", "Malcolm X", "LEARN"),
]

# ---------------------------------------------------------------------------
# Text helpers
# ---------------------------------------------------------------------------


def clean_text(value: object) -> str:
    if not isinstance(value, str):
        return ""
    text = html.unescape(value)
    text = text.replace("\ufffd", "'")
    text = text.replace("\u00a0", " ")
    text = re.sub(r"<[^>]+>", "", text)
    text = re.sub(r"https?://\S+", "", text)
    text = re.sub(r"[\x00-\x08\x0b\x0c\x0e-\x1f\x7f]", "", text)
    text = re.sub(r"\s+", " ", text).strip()
    # Remove a matching pair of quotes around the whole quote, but keep a
    # closing quote that belongs to dialogue inside the sentence.
    for opening, closing in (
        ('"', '"'),
        ("'", "'"),
        ("\u201c", "\u201d"),
        ("\u2018", "\u2019"),
    ):
        if len(text) >= 2 and text.startswith(opening) and text.endswith(closing):
            text = text[1:-1]
            break
    text = text.replace(" ,", ",").replace(" .", ".")
    text = re.sub(r"\s+([,.!?;:])", r"\1", text)
    # Some source rows were stripped of the space after punctuation.
    text = re.sub(r"([.!?])([A-Z])", r"\1 \2", text)
    text = re.sub(r"([,;:])([A-Za-z])", r"\1 \2", text)
    # A handful of translated fragments lost word spacing in the source.
    text = text.replace("howto", "how to")
    text = text.replace("actin ", "act in ")
    text = text.replace("foodso", "food so")
    text = text.replace("evenminded", "even-minded")
    # Normalise a closing quote that landed after the full stop.
    if text.endswith('".'):
        text = text[:-2] + '."'
    return text


def clean_author(value: object) -> str:
    if not isinstance(value, str):
        return ""
    author = clean_text(value)
    # Goodreads sometimes appends the source book after the author.
    author = re.split(r",\s+", author)[0]
    author = re.sub(r"\s+", " ", author).strip(" .,-")
    return author


def normalize_key(text: str) -> str:
    return re.sub(r"[^a-z0-9]+", " ", text.lower()).strip()


def has_broken_punctuation(text: str) -> bool:
    """Reject source rows with unmatched quotes or brackets."""
    if text.count('"') % 2:
        return True
    if text.count("\u201c") != text.count("\u201d"):
        return True
    if text.count("\u2018") != text.count("\u2019"):
        return True
    if text.count("(") != text.count(")"):
        return True
    single_open = re.search(r"(?:^|[\s(])'[A-Z]", text)
    if single_open and "'" not in text[single_open.end():]:
        return True
    return False


def contains_word(text: str, word: str) -> bool:
    """Match a complete word, so 'art' does not match 'start'."""
    return re.search(
        rf"(?<![A-Za-z]){re.escape(word)}(?![A-Za-z])",
        text,
        flags=re.IGNORECASE,
    ) is not None


def contains_any_word(text: str, words: list[str] | set[str]) -> bool:
    return any(contains_word(text, word) for word in words)


def has_any(text: str, words: list[str] | set[str]) -> bool:
    """Substring match for keyword stems such as 'persever'."""
    low = text.lower()
    return any(word in low for word in words)


def count_any(text: str, words: list[str] | set[str]) -> int:
    low = text.lower()
    return sum(1 for word in words if word in low)


CLASSIFY_PRIORITY = [
    "FOCUS",
    "LEARN",
    "COURAGE",
    "SUCCESS",
    "HAPPINESS",
    "MOTIVATION",
    "WISDOM",
]


def is_valid_quote(
    text: str,
    author: str,
    allow_dark: bool = False,
    allow_religion: bool = False,
) -> bool:
    if not text or not author:
        return False
    if not (20 <= len(text) <= 220):
        return False
    if text[0].islower():
        return False
    if "[" in text or "]" in text:
        return False
    # Long passages that begin mid-thought are usually excerpt fragments.
    if len(text) > 100 and re.match(
        r"^(And|But|So|For|Yet|Now|Thus|Which|That|Those|These|This|Such|Hence|Therefore)\b",
        text,
    ):
        return False
    if text[-1] not in ".!?\"'\u201d\u2019":
        return False
    if has_broken_punctuation(text):
        return False

    low = text.lower()
    if has_any_keyword(low, BANNED_WORDS):
        return False
    if has_any_keyword(low, RELATIONSHIP_WORDS):
        return False
    if GENDER_BAD.search(text):
        return False
    if has_any_keyword(low, RELIGION_HARD):
        return False
    if not allow_religion and has_any_keyword(low, RELIGION_SOFT):
        return False
    if not allow_dark and has_any_keyword(low, DARK_WORDS):
        return False
    if has_any_keyword(low, CONTEXT_WORDS):
        return False
    if has_any_keyword(low, ART_WORDS):
        return False
    if has_any_keyword(low, BUSINESS_WORDS):
        return False
    if has_any_keyword(low, HEALTH_WORDS):
        return False
    if has_any_keyword(low, SPORTS_WORDS):
        return False
    if has_any_keyword(low, FOOD_WORDS):
        return False
    if has_any_keyword(low, TECH_WORDS):
        return False

    # Personal first-person excerpts are usually memoir fragments rather
    # than portable maxims.  The Stoic collection is exempt because its
    # authors wrote in the first person deliberately.
    if author.lower() not in STOIC_AUTHORS and re.match(r"^(I|My)\b", text):
        return False

    # Memoir-style anecdotes, interviews and personal stories.
    if re.match(r"^(I|My|We|Our)\b", text) and re.search(
        r"\b(was|were|had|went|got|met|saw|told|said|remember|grew up|born|lived|worked|studied|felt|knew|thought|believed|hoped|wished|wanted|loved|hated|needed)\b",
        low,
    ):
        return False
    if re.search(
        r"\b(my (dad|mom|mother|father|wife|husband|son|daughter|brother|sister|friend|family|boss|teacher|grandmother|grandfather|child|kids?|life|job|career|ex|partner|academic|education|profession|knowledge))\b",
        low,
    ):
        return False
    if author.lower() not in STOIC_AUTHORS and re.search(
        r"\bI (yearn|believe|think|feel|hope|wish|want|need|know|see|find|found|learned|discovered|remember|met|saw|told|said|went|got|grew|worked|studied|felt|thought|believed|hoped|wished|wanted)\b",
        low,
    ):
        return False
    if re.search(
        r"\b(when i was|as a child|growing up|in my life|in my experience|i (hope|wish|think|believe|feel|want|need|love|hate|remember))\b",
        low,
    ):
        return False
    if re.search(r"\b(he|she|they) (told|said|asked) me\b", low):
        return False
    if re.search(r"\b(told|asked) me\b", low):
        return False
    if " said " in f" {low} " or " says " in f" {low} ":
        return False
    if re.search(r"\b(according to|interview|in an interview|my book|my speech|my tweet|my post)\b", low):
        return False

    # Formatting and typo checks.
    if text.count('"') > 2 or text.count("'") > 6:
        return False
    if re.search(r"[{}<>\\]", text):
        return False
    if len(re.findall(r"\b[A-Z]{3,}\b", text)) >= 3:
        return False
    if re.search(r"[,;:][A-Z]", text):
        return False
    if re.search(r"[.!?]{3,}", text):
        return False
    if text.count("!") > 2 or text.count("?") > 1:
        return False
    if len(re.findall(r"[.!?]", text)) > 3:
        return False
    if re.search(r"\b(\w+)\s+\1\b", low):
        return False
    if len(set(low.split())) < 4:
        return False
    return True


MONONYMS = {
    "plato", "aristotle", "socrates", "epictetus", "seneca", "confucius",
    "buddha", "rumi", "voltaire", "cicero", "plutarch", "heraclitus",
    "diogenes", "pythagoras", "zeno", "cleanthes", "chrysippus", "epicurus",
    "lucretius", "horace", "virgil", "ovid", "sophocles", "euripides",
    "aeschylus", "homer", "machiavelli", "montaigne", "nietzsche",
    "schopenhauer", "kierkegaard", "emerson", "thoreau", "whitman", "twain",
    "wilde", "shaw", "tolstoy", "dostoevsky", "kafka", "camus", "sartre",
    "aurelius", "aristophanes", "democritus", "thales", "solon",
}


def is_valid_author(author: str) -> bool:
    low = author.lower().strip()
    if not low or low in BAD_AUTHORS:
        return False
    if len(author) > 55 or re.search(r"\d|https?://", author):
        return False
    if re.search(r"[()\[\]{}<>@#$%^&*_=+|~`]", author):
        return False
    if low.startswith("by "):
        return False
    if any(
        bad in low
        for bad in (
            "unknown", "anonymous", "proverb", "traditional", "various",
            "goodreads", "quotable", "editor", "staff", "admin",
        )
    ):
        return False
    if len(author.split()) > 5:
        return False
    if len(author.split()) == 1 and low not in MONONYMS:
        return False
    return True


@lru_cache(maxsize=None)
def _keyword_pattern(keyword: str) -> re.Pattern[str]:
    if keyword.endswith("*"):
        body = re.escape(keyword[:-1]) + r"[A-Za-z]*"
    else:
        body = re.escape(keyword)
    return re.compile(
        rf"(?<![A-Za-z]){body}(?![A-Za-z])",
        flags=re.IGNORECASE,
    )


def has_keyword(text: str, keyword: str) -> bool:
    return _keyword_pattern(keyword).search(text) is not None


@lru_cache(maxsize=None)
def _keyword_list_pattern(keywords: tuple[str, ...]) -> re.Pattern[str]:
    parts = []
    for keyword in keywords:
        if keyword.endswith("*"):
            parts.append(re.escape(keyword[:-1]) + r"[A-Za-z]*")
        else:
            parts.append(re.escape(keyword))
    # Longest first so multi-word phrases win over their component words.
    parts.sort(key=len, reverse=True)
    return re.compile(
        r"(?<![A-Za-z])(" + "|".join(parts) + r")(?![A-Za-z])",
        flags=re.IGNORECASE,
    )


def has_any_keyword(text: str, keywords: list[str] | set[str]) -> bool:
    return _keyword_list_pattern(tuple(keywords)).search(text) is not None


def keyword_count(text: str, keywords: list[str]) -> int:
    matches = _keyword_list_pattern(tuple(keywords)).findall(text)
    return len({match.lower() for match in matches})


def classify_quote(
    text: str,
    raw_category: str,
    tags: set[str],
    author: str,
) -> list[str] | None:
    low = text.lower()
    author_low = author.lower()
    raw_category = (raw_category or "").strip().lower()

    if author_low in STOIC_AUTHORS:
        secondary: list[str] = []
        for category in CLASSIFY_PRIORITY:
            if has_any_keyword(low, SOLO_DEFINING[category]):
                secondary.append(category)
        return ["STOIC"] + secondary[:2]

    qualified: list[tuple[str, bool]] = []
    for category in CLASSIFY_PRIORITY:
        if has_any_keyword(low, CATEGORY_BANS[category]):
            continue
        solo_signal = has_any_keyword(low, SOLO_DEFINING[category])
        count = keyword_count(low, DEFINING[category])
        tag_signal = (
            bool(tags & CATEGORY_TAGS[category])
            or raw_category in CATEGORY_CATEGORIES[category]
        )
        if count >= 2 or (solo_signal and tag_signal):
            qualified.append((category, solo_signal))

    if not qualified:
        return None

    primary = qualified[0][0]
    secondary = []
    for category, solo in qualified[1:]:
        if category == "WISDOM" and not solo:
            continue
        if category == "MOTIVATION" and not solo:
            continue
        secondary.append(category)
        if len(secondary) >= 2:
            break
    return [primary] + secondary


def quality_score(text: str, tags: set[str], author: str) -> float:
    score = 0.0
    if 60 <= len(text) <= 180:
        score += 2
    elif 40 <= len(text) <= 220:
        score += 1
    if len(tags) >= 2:
        score += 1
    if text.endswith((".", "!", "?")):
        score += 1
    if author.lower() in STOIC_AUTHORS:
        score += 3
    low = text.lower()
    if any(word in low for word in ("always", "never", "must", "can", "will", "the only", "the greatest", "the best")):
        score += 1
    if re.match(r"^(I|My|We|Our) ", text):
        score -= 1
    if any(phrase in low for phrase in ("i was", "i had", "my mother", "my father")):
        score -= 1
    return score


# ---------------------------------------------------------------------------
# Loading
# ---------------------------------------------------------------------------


def load_json(path: Path):
    raw = path.read_bytes()
    for encoding in ("utf-8-sig", "cp1252", "latin-1"):
        try:
            return json.loads(raw.decode(encoding))
        except Exception:
            continue
    raise RuntimeError(f"Could not decode {path}")


def load_historical(path: Path) -> list[dict]:
    try:
        import pyarrow.parquet as pq  # type: ignore
    except ImportError as exc:
        raise SystemExit("pyarrow is required: python -m pip install pyarrow") from exc
    return pq.read_table(path).to_pylist()


# ---------------------------------------------------------------------------
# Build
# ---------------------------------------------------------------------------


def build(
    kaggle_path: Path,
    historical_path: Path,
    stoic_path: Path,
    output_path: Path,
    quotable_path: Path | None = None,
    dwyl_path: Path | None = None,
    zachatoo_path: Path | None = None,
) -> int:
    rng = random.Random(20261204)
    seen: set[str] = set()
    target_total = 5300

    candidates: dict[str, list[dict]] = collections.defaultdict(list)
    all_candidates: list[dict] = []

    def add_candidate(
        text: str,
        author: str,
        source: str,
        popularity: float = 0.0,
        raw_category: str = "",
        tags: set[str] | None = None,
        curated_category: str | None = None,
        curated_order: int = 0,
    ) -> str | None:
        text = clean_text(text)
        author = clean_author(author)
        tags = tags or set()

        if not is_valid_author(author):
            return None

        if curated_category:
            low = text.lower()
            if not (10 <= len(text) <= 240):
                return None
            if has_broken_punctuation(text):
                return None
            if has_any_keyword(low, BANNED_WORDS):
                return None
            if has_any_keyword(low, RELATIONSHIP_WORDS):
                return None
            if GENDER_BAD.search(text):
                return None
            categories = [curated_category]
            classified = classify_quote(text, raw_category, tags, author)
            if classified:
                for category in classified:
                    if category not in categories:
                        categories.append(category)
                    if len(categories) >= 3:
                        break
        else:
            allow_dark = author.lower() in STOIC_AUTHORS
            allow_religion = author.lower() in STOIC_AUTHORS
            if not is_valid_quote(text, author, allow_dark=allow_dark, allow_religion=allow_religion):
                return None
            categories = classify_quote(text, raw_category, tags, author)
            if not categories:
                return None

        key = normalize_key(text)
        if not key or key in seen:
            return None
        seen.add(key)

        primary = categories[0]
        item = {
            "text": text,
            "author": author,
            "categories": categories,
            "source": source,
            "popularity": popularity,
            "score": quality_score(text, tags, author),
            "curated_order": curated_order,
            "trusted": is_trusted_author(author),
        }
        candidates[primary].append(item)
        all_candidates.append(item)
        return primary

    # 1. Hand-checked additions.
    curated_added = 0
    for order, (text, author, category) in enumerate(CURATED):
        if add_candidate(
            text,
            author,
            "Curated",
            curated_category=category,
            curated_order=order,
        ):
            curated_added += 1
    print(f"Curated quotes accepted: {curated_added}")

    # 2. Curated quote collections.  These are editor-curated lists, so they
    # rank above the large Goodreads and historical dumps.
    extra_added = 0
    extra_sources = [
        (quotable_path, "content", "tags"),
        (dwyl_path, "text", None),
        (zachatoo_path, "quote", None),
    ]
    extra_banned_tags = {
        "friendship", "love", "politics", "religion", "sports", "business",
        "technology", "film", "movies", "history", "competition", "humorous",
        "war", "death", "sad", "poetry", "music", "art", "health", "food",
        "sex", "relationships", "romance",
    }
    for path, text_field, tag_field in extra_sources:
        if path is None or not path.exists():
            continue
        for row in load_json(path):
            text = clean_text(row.get(text_field, ""))
            author = clean_author(row.get("author", ""))
            tags = {
                str(tag).strip().lower()
                for tag in (row.get(tag_field, []) if tag_field else [])
            }
            if tags & (BANNED_TAGS | extra_banned_tags):
                continue
            if not is_valid_author(author) or is_blocked_author(author):
                continue
            if add_candidate(text, author, "Curated collection", tags=tags):
                extra_added += 1
    print(f"Curated collection quotes accepted: {extra_added}")

    # 3. Stoic collection.
    stoic = load_json(stoic_path)
    if isinstance(stoic, dict):
        stoic = stoic.get("quotes", [])
    stoic_added = 0
    for item in stoic:
        author = clean_author(item.get("author", ""))
        if author.lower() not in STOIC_AUTHORS:
            continue
        if add_candidate(
            item.get("quote", ""),
            author,
            "Stoic collection",
            raw_category="stoic",
        ):
            stoic_added += 1
    print(f"Stoic collection quotes accepted: {stoic_added}")

    # 4. Historical quotes.
    historical = load_historical(historical_path)
    historical_added = collections.Counter()
    for row in historical:
        text = clean_text(row.get("quote", ""))
        author = clean_author(row.get("author", ""))
        tags = {str(tag).strip().lower() for tag in row.get("category", [])}
        if not is_valid_author(author) or is_blocked_author(author):
            continue
        if author.lower() not in STOIC_AUTHORS and (tags & BANNED_TAGS):
            continue
        primary = add_candidate(
            text,
            author,
            "Historical collection",
            tags=tags,
        )
        if primary:
            historical_added[primary] += 1
    print("Historical quotes accepted:", dict(historical_added))

    # 5. Goodreads popular quotes.
    goodreads = load_json(kaggle_path)
    goodreads.sort(key=lambda row: -float(row.get("Popularity") or 0))
    goodreads_added = collections.Counter()
    for row in goodreads:
        text = clean_text(row.get("Quote", ""))
        author = clean_author(row.get("Author", ""))
        raw_category = str(row.get("Category") or "").strip().lower()
        tags = {str(tag).strip().lower() for tag in row.get("Tags", [])}
        if not is_valid_author(author) or is_blocked_author(author):
            continue
        popularity = float(row.get("Popularity") or 0)
        if author.lower() not in STOIC_AUTHORS and not is_trusted_author(author):
            if popularity < 0.005:
                continue
        if author.lower() not in STOIC_AUTHORS and (
            tags & BANNED_TAGS or raw_category in BANNED_TAGS
        ):
            continue
        primary = add_candidate(
            text,
            author,
            "Goodreads collection",
            popularity=popularity,
            raw_category=raw_category,
            tags=tags,
        )
        if primary:
            goodreads_added[primary] += 1
    print("Goodreads quotes accepted:", dict(goodreads_added))

    # 6. Selection.
    source_rank = {
        "STOIC": {"Curated": 0, "Curated collection": 0, "Stoic collection": 0, "Goodreads collection": 1, "Historical collection": 2},
    }

    def sort_key(item: dict, category: str):
        rank_map = source_rank.get(
            category,
            {"Curated": 0, "Curated collection": 0, "Goodreads collection": 1, "Historical collection": 2},
        )
        rank = rank_map.get(item["source"], 3)
        if item["source"] == "Curated":
            return (rank, item["curated_order"])
        if item["source"] == "Goodreads collection":
            return (rank, -int(item["trusted"]), -item["popularity"], -item["score"], rng.random())
        return (rank, -int(item["trusted"]), -item["score"], -item["popularity"], rng.random())

    selected: list[dict] = []
    selected_keys: set[str] = set()
    selected_counts = collections.Counter()

    def try_select(item: dict, category: str, author_limit: int) -> bool:
        key = normalize_key(item["text"])
        if key in selected_keys:
            return False
        author = item["author"].lower()
        if selected_counts[(category, author)] >= author_limit:
            return False
        selected.append(item)
        selected_keys.add(key)
        selected_counts[(category, author)] += 1
        return True

    for category in CATEGORY_ORDER:
        pool = candidates.get(category, [])
        pool.sort(key=lambda item: sort_key(item, category))
        quota = QUOTAS[category]
        chosen = 0
        author_limit = 120 if category == "STOIC" else 20
        for item in pool:
            if chosen >= quota:
                break
            if try_select(item, category, author_limit):
                chosen += 1
        print(f"{category}: selected {chosen} / {len(pool)} candidates")

    # 7. Top up round-robin so no single category dominates the tail.
    if len(selected) < target_total:
        remaining: dict[str, list[dict]] = {}
        for category in CATEGORY_ORDER:
            pool = [
                item for item in candidates.get(category, [])
                if normalize_key(item["text"]) not in selected_keys
            ]
            pool.sort(key=lambda item: sort_key(item, category))
            remaining[category] = pool
        while len(selected) < target_total and any(remaining.values()):
            progressed = False
            for category in CATEGORY_ORDER:
                if len(selected) >= target_total:
                    break
                pool = remaining[category]
                author_limit = 140 if category == "STOIC" else 28
                while pool:
                    item = pool.pop(0)
                    if try_select(item, category, author_limit):
                        progressed = True
                        break
            if not progressed:
                break
        print(f"Topped up to {len(selected)} quotes")

    # 8. Final cleanup, assign ids, and sort by primary category.
    selected.sort(
        key=lambda item: (
            CATEGORY_ORDER.index(item["categories"][0]),
            item["author"].lower(),
            item["text"].lower(),
        )
    )
    for index, item in enumerate(selected, start=1):
        item["id"] = f"q{index:05d}"
        item.pop("popularity", None)
        item.pop("score", None)
        item.pop("curated_order", None)
        item.pop("trusted", None)

    payload = {
        "version": 2,
        "generated": "2026-12-04",
        "count": len(selected),
        "sources": [
            "Kaggle Quotes Dataset (CC0) - Goodreads quotes with popularity",
            "David Wells' Awesome Stoicism collection",
            "English Historical Quotes (MIT) by Aymeric Roucher",
            "Hand-checked additions",
        ],
        "quotes": selected,
    }
    output_path.parent.mkdir(parents=True, exist_ok=True)
    output_path.write_text(
        json.dumps(payload, ensure_ascii=False, separators=(",", ":")),
        encoding="utf-8",
    )

    counts = collections.Counter()
    for item in selected:
        for category in item["categories"]:
            counts[category] += 1
    print("\nFinal quote count:", len(selected))
    print("Category counts (including secondary tags):")
    for category in CATEGORY_ORDER:
        print(f"  {category:10} {counts[category]}")
    print("Primary category counts:")
    for category in CATEGORY_ORDER:
        print(f"  {category:10} {sum(1 for item in selected if item['categories'][0] == category)}")
    print("Output:", output_path, f"({output_path.stat().st_size / 1024:.0f} KB)")
    return len(selected)


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument(
        "--kaggle",
        type=Path,
        default=Path("quotes.json"),
        help="Path to the Kaggle quotes.json",
    )
    parser.add_argument(
        "--historical",
        type=Path,
        default=Path("historical.parquet"),
        help="Path to the English Historical Quotes parquet file",
    )
    parser.add_argument(
        "--stoic",
        type=Path,
        default=Path("awesome_stoicism.json"),
        help="Path to awesome-stoicism quotes.json",
    )
    parser.add_argument(
        "--quotable",
        type=Path,
        default=None,
        help="Path to the quotable.io JSON collection",
    )
    parser.add_argument(
        "--dwyl",
        type=Path,
        default=None,
        help="Path to the dwyl quotes JSON collection",
    )
    parser.add_argument(
        "--zachatoo",
        type=Path,
        default=None,
        help="Path to the Zachatoo quotes JSON collection",
    )
    parser.add_argument(
        "--out",
        type=Path,
        default=Path("app/src/main/assets/quotes.json"),
        help="Output asset path",
    )
    args = parser.parse_args()
    build(
        args.kaggle,
        args.historical,
        args.stoic,
        args.out,
        quotable_path=args.quotable,
        dwyl_path=args.dwyl,
        zachatoo_path=args.zachatoo,
    )


if __name__ == "__main__":
    main()
