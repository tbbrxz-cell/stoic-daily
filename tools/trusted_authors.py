"""Author quality gate for the Stoic Daily quote library.

The Goodreads-derived dataset contains tens of thousands of quotes from
self-published authors, fictional characters and Internet aphorists.  The
lists below keep the library focused on well-known philosophers, leaders,
scientists, writers and teachers.  Quotes from authors outside the trusted
list are still allowed when they are genuinely popular in the source data.

Names are lower-case and punctuation-insensitive; see ``normalise_author``.
"""

from __future__ import annotations

import re

TRUSTED_AUTHORS = {
    # Stoic and classical
    "marcus aurelius", "seneca", "lucius annaeus seneca", "epictetus",
    "zeno of citium", "cleanthes", "chrysippus", "musonius rufus",
    "cato the younger", "marcus porcius cato", "cicero",
    "marcus tullius cicero", "plutarch", "socrates", "plato", "aristotle",
    "epicurus", "heraclitus", "pythagoras", "thales", "democritus",
    "solon", "diogenes", "confucius", "lao tzu", "laozi", "sun tzu",
    "sunzi", "buddha", "gautama buddha", "rumi", "jalal ad-din rumi",
    "miyamoto musashi", "niccolo machiavelli", "machiavelli",
    "michel de montaigne", "montaigne",

    # Philosophers and thinkers
    "rene descartes", "descartes", "baruch spinoza", "spinoza",
    "gottfried leibniz", "leibniz", "david hume", "hume",
    "immanuel kant", "kant", "georg wilhelm friedrich hegel", "hegel",
    "arthur schopenhauer", "schopenhauer", "friedrich nietzsche",
    "nietzsche", "soren kierkegaard", "kierkegaard",
    "ludwig wittgenstein", "wittgenstein", "bertrand russell",
    "william james", "john dewey", "george santayana", "santayana",
    "alfred north whitehead", "whitehead", "voltaire",
    "jean-jacques rousseau", "rousseau", "montesquieu", "francis bacon",
    "thomas hobbes", "hobbes", "john locke", "locke", "john stuart mill",
    "ralph waldo emerson", "emerson", "henry david thoreau", "thoreau",
    "simone de beauvoir", "hannah arendt", "viktor frankl",
    "viktor e. frankl", "joseph campbell", "alan watts", "kahlil gibran",
    "rabindranath tagore", "tagore", "ayn rand", "nassim nicholas taleb",
    "ryan holiday", "eckhart tolle", "thich nhat hanh", "pema chodron",
    "sharon salzberg", "jack kornfield", "sam harris", "naval ravikant",

    # Leaders and activists
    "mahatma gandhi", "gandhi", "nelson mandela", "mandela",
    "martin luther king jr.", "martin luther king", "malcolm x",
    "frederick douglass", "abraham lincoln", "theodore roosevelt",
    "franklin d. roosevelt", "franklin delano roosevelt",
    "eleanor roosevelt", "winston churchill", "winston s. churchill",
    "john f. kennedy", "robert f. kennedy", "ruth bader ginsburg",
    "rosa parks", "harriet tubman", "sojourner truth", "helen keller",
    "anne frank", "elie wiesel", "cesar chavez", "susan b. anthony",
    "elizabeth cady stanton", "thurgood marshall", "booker t. washington",
    "w.e.b. du bois", "marcus garvey", "desmond tutu", "mother teresa",
    "dalai lama", "vaclav havel",

    # Scientists and inventors
    "albert einstein", "einstein", "isaac newton", "newton",
    "galileo galilei", "galileo", "charles darwin", "darwin",
    "stephen hawking", "carl sagan", "richard feynman",
    "neil degrasse tyson", "jane goodall", "rachel carson",
    "marie curie", "louis pasteur", "thomas edison", "nikola tesla",
    "alexander graham bell", "leonardo da vinci", "michelangelo",
    "archimedes", "euclid", "copernicus", "johannes kepler",
    "michael faraday", "james clerk maxwell", "niels bohr",
    "werner heisenberg", "erwin schrodinger", "alan turing",
    "john von neumann", "e.o. wilson", "oliver sacks", "atul gawande",
    "siddhartha mukherjee", "carl jung", "sigmund freud",
    "daniel kahneman", "mihaly csikszentmihalyi", "angela duckworth",
    "carol dweck", "charles duhigg", "adam grant", "brene brown",
    "susan cain",

    # Writers and literary figures
    "william shakespeare", "shakespeare", "homer", "virgil", "horace",
    "ovid", "sophocles", "euripides", "aeschylus", "aristophanes",
    "dante alighieri", "dante", "johann wolfgang von goethe", "goethe",
    "leo tolstoy", "tolstoy", "fyodor dostoevsky", "dostoevsky",
    "franz kafka", "kafka", "albert camus", "camus", "jean-paul sartre",
    "sartre", "george orwell", "orwell", "aldous huxley", "huxley",
    "ernest hemingway", "hemingway", "f. scott fitzgerald",
    "fitzgerald", "william faulkner", "faulkner", "john steinbeck",
    "steinbeck", "mark twain", "twain", "oscar wilde", "wilde",
    "george bernard shaw", "bernard shaw", "charles dickens", "dickens",
    "jane austen", "austen", "charlotte bronte", "emily bronte",
    "victor hugo", "hugo", "honore de balzac", "balzac",
    "marcel proust", "proust", "james joyce", "joyce",
    "virginia woolf", "woolf", "jorge luis borges", "borges",
    "gabriel garcia marquez", "pablo neruda", "neruda",
    "rainer maria rilke", "rilke", "robert frost", "frost",
    "t.s. eliot", "w.b. yeats", "yeats", "emily dickinson", "dickinson",
    "walt whitman", "whitman", "edgar allan poe", "poe",
    "herman melville", "melville", "nathaniel hawthorne", "hawthorne",
    "james baldwin", "baldwin", "toni morrison", "morrison",
    "maya angelou", "angelou", "alice walker", "zora neale hurston",
    "langston hughes", "ralph ellison", "richard wright",
    "ursula k. le guin", "ray bradbury", "kurt vonnegut", "vonnegut",
    "douglas adams", "terry pratchett", "j.r.r. tolkien", "tolkien",
    "c.s. lewis", "paulo coelho", "coelho", "haruki murakami",
    "murakami", "hermann hesse", "hesse", "milan kundera", "kundera",
    "umberto eco", "italo calvino", "primo levi", "george eliot",
    "thomas hardy", "joseph conrad", "e.m. forster", "d.h. lawrence",
    "jonathan swift", "daniel defoe", "samuel johnson", "samuel butler",
    "robert louis stevenson", "rudyard kipling", "h.g. wells",
    "jules verne", "arthur conan doyle", "agatha christie",
    "isaac asimov", "arthur c. clarke", "robert heinlein",
    "philip k. dick", "william gibson", "neal stephenson",
    "harper lee", "j.d. salinger", "jack kerouac", "allen ginsberg",
    "edith wharton", "henry james", "sinclair lewis", "louisa may alcott",
    "lewis carroll", "j.m. barrie", "a.a. milne", "dr. seuss",
    "anton chekhov", "chekhov", "ivan turgenev", "turgenev",
    "nikolai gogol", "gogol", "alexander pushkin", "pushkin",
    "mikhail bulgakov", "boris pasternak", "pasternak",
    "aleksandr solzhenitsyn", "solzhenitsyn", "czeslaw milosz",
    "wislawa szymborska", "stanislaw lem", "joseph brodsky",
    "anna akhmatova", "marina tsvetaeva", "osip mandelstam",
    "thomas mann", "gunter grass", "heinrich boll", "robert musil",
    "stefan zweig", "arthur schnitzler", "hugo von hofmannsthal",
    "frederick douglass", "booker t. washington", "w.e.b. du bois",

    # Motivational teachers and self-help
    "james allen", "dale carnegie", "napoleon hill",
    "norman vincent peale", "earl nightingale", "jim rohn",
    "zig ziglar", "brian tracy", "tony robbins", "stephen covey",
    "stephen r. covey", "john c. maxwell", "simon sinek",
    "james clear", "mark manson", "cal newport", "robert greene",
    "david goggins", "jocko willink", "wayne dyer", "louise hay",
    "tim ferriss", "seth godin", "malcolm gladwell", "daniel pink",
    "shawn achor", "martin seligman", "sonja lyubomirsky",
    "rick hanson", "bj fogg", "greg mckeown", "brendon burchard",
    "robin sharma", "jay shetty", "bob proctor", "les brown",
    "eric thomas", "tony robbins", "bruce lee", "sun tzu",
    "miyamoto musashi",

    # Business and leadership
    "steve jobs", "bill gates", "warren buffett", "charlie munger",
    "peter drucker", "jack welch", "ray dalio", "howard schultz",
    "richard branson", "elon musk", "jeff bezos", "sam walton",
    "henry ford", "thomas watson", "andrew carnegie",
    "john d. rockefeller", "j.p. morgan", "walt disney",
    "oprah winfrey", "sheryl sandberg", "arianna huffington",
    "indra nooyi", "satya nadella", "sundar pichai", "tim cook",
    "larry page", "sergey brin", "mark zuckerberg", "reed hastings",
    "phil knight", "yvon chouinard", "ben horowitz",
    "marc andreessen", "paul graham", "sam altman", "peter thiel",
    "j. paul getty", "john templeton", "bernard baruch",
    "benjamin franklin", "thomas jefferson", "alexander hamilton",

    # Sports and performance
    "vince lombardi", "michael jordan", "kobe bryant", "muhammad ali",
    "serena williams", "roger federer", "usain bolt",
    "arnold schwarzenegger", "john wooden", "pat riley",
    "phil jackson", "mike krzyzewski", "bear bryant", "knute rockne",
    "lou holtz", "tony dungy", "peyton manning", "tom brady",
    "lebron james", "steve prefontaine", "jim ryun", "bill bowerman",
    "jack lalanne", "michael phelps", "simone biles", "katie ledecky",
    "wayne gretzky",

    # Artists, musicians and public figures
    "leonardo da vinci", "michelangelo", "beethoven", "mozart", "bach",
    "picasso", "van gogh", "monet", "rembrandt", "rodin",
    "georgia o'keeffe", "frida kahlo", "bob dylan", "john lennon",
    "jimi hendrix", "miles davis", "duke ellington", "louis armstrong",
    "frank sinatra", "johnny cash", "dolly parton", "fred rogers",
    "steve irwin", "david attenborough",
}

# Authors whose quotes are consistently off-topic, low quality or
# manipulative.  These are excluded even when their popularity is high.
BLOCKED_AUTHORS = {
    "beryl dov", "jarod kintz", "debasish mridha", "steve maraboli",
    "criss jami", "c. joybell c.", "shannon l. alder", "robert m. drake",
    "santosh kalwar", "amit ray", "lailah gifty akita",
    "jaachynma n.e. agu", "toba beta", "t.f. hodge", "suzy kassem",
    "amy leigh mercree", "jennifer elisabeth", "aberjhani",
    "dejan stojanovic", "mandy hale", "roman payne", "amit kalantri",
    "a.d. posey", "stephen richards", "steve backley", "rick aster",
    "amit abraham", "amitav chowdhury", "deborah day", "alyssa hubbard",
    "baltasar gracian", "kelly wearstler", "roger wicker",
    "sylvia plath", "jay asher", "kate chopin", "william morris",
    "patrick ness", "morgan rhodes", "audre lorde", "arthur lydiard",
    "andy grove", "lee trevino", "george crumb", "christopher morley",
    "saul bellow", "nora roberts", "charles baudelaire",
    "joyce carol oates", "jarod kintz", "a.p.j. abdul kalam",
    "baltasar gracian", "baltasar gracián", "milton friedman",
    "agatha christie", "boris pasternak", "gerard way",
    "sylvia plath", "kate chopin", "patrick ness", "william morris",
    "kim il-sung", "kim il sung", "robert mugabe", "ludwig quidde",
    "ariel sharon", "sargent shriver", "ezra stiles", "charles a. beard",
    "dean acheson", "kin hubbard", "kid rock", "loretta young",
    "marjory stoneman douglas", "luigi pirandello", "roger moore",
    "lily tomlin", "nelson rockefeller", "robert bloch", "jean anouilh",
    "philip massinger", "washington irving", "paul gleason",
    "roger nash baldwin", "claude chabrol", "herbert spencer",
    "mary douglas", "kiowa gordon", "harry golden", "laurence j. peter",
    "robert trout", "adam smith", "eli whitney", "alan greenspan",
    "maureen o'hara", "rashida jones", "anna freud",
}


def normalise_author(author: str) -> str:
    """Lower-case and strip punctuation so name variants compare cleanly."""
    return re.sub(r"[^a-z0-9]+", " ", author.lower()).strip()


_NORMALISED_TRUSTED = {normalise_author(name) for name in TRUSTED_AUTHORS}
_NORMALISED_BLOCKED = {normalise_author(name) for name in BLOCKED_AUTHORS}


def is_trusted_author(author: str) -> bool:
    return normalise_author(author) in _NORMALISED_TRUSTED


def is_blocked_author(author: str) -> bool:
    return normalise_author(author) in _NORMALISED_BLOCKED
