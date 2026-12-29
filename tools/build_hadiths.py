#!/usr/bin/env python3
"""Build the offline hadith library: a curated selection of authentic, reflective narrations.

Sources (all bundled offline when rebuilding):
  * Sahih al-Bukhari            (fawazahmed0/hadith-api)
  * Sahih Muslim               (fawazahmed0/hadith-api)
  * Riyad as-Salihin           (AhmedBaset/hadith-json)
  * Sunan Abu Dawud            (fawazahmed0/hadith-api)
  * Jami at-Tirmidhi           (fawazahmed0/hadith-api)
  * Sunan an-Nasa'i            (fawazahmed0/hadith-api)
  * Sunan Ibn Majah            (fawazahmed0/hadith-api)
  * Muwatta Malik              (fawazahmed0/hadith-api)

Only narrations with a Sahih/Hasan grading are admitted from the four Sunan
collections and Muwatta Malik. The pipeline strips transmission frames and
editorial apparatus, normalises honorifics, and runs a strict reflection gate
that rejects ritual, legal, narrative, violent, sectarian, women-denigrating,
interfaith-polemical, numeric-trivia and fragmentary material. Every entry in
the final library is on the reviewed editorial allowlist.

The library is deliberately quality-first: there is no archive padding, every
kept narration is a featured daily reflection, and every text is capped at 360
characters so a 4x3 home-screen widget can display it in full.
"""

from __future__ import annotations

import argparse
import collections
import json
import re
from pathlib import Path

# Import plain-language rewrite from shared module
from plain_language import plain_rewrite

# Hand-checked plain-language overrides for hadiths (keyed by collection + number)
# Each rewrite keeps the original meaning, attribution, and honorifics.
HADITH_OVERRIDES = {
    ("Riyad as-Salihin", "898"): "The Messenger of Allah ﷺ said, \"Do not be happy when a fellow Muslim suffers a misfortune, in case Allah shows him mercy and lets you suffer a misfortune instead.\"",
    ("Riyad as-Salihin", "1750"): "The Messenger of Allah ﷺ said, \"Whoever is poor and looks to people for help will not find relief; but whoever looks to Allah alone for help will be relieved sooner or later.\"",
    ("Riyad as-Salihin", "1194"): "The Messenger of Allah ﷺ said, \"If anyone keeps asking Allah for forgiveness, Allah will make a way out of every hardship and relieve every worry, and will provide for him from places he does not expect.\"",
    ("Riyad as-Salihin", "1314"): "The Messenger of Allah ﷺ said, \"Many people lose out in two blessings: good health and free time to do good.\"",
    ("Riyad as-Salihin", "1350"): "The Messenger of Allah ﷺ said, \"When a servant of Allah falls ill or travels, he is credited with the same reward as the good deeds he used to do while healthy and at home.\"",
    ("Riyad as-Salihin", "1256"): "The Messenger of Allah ﷺ said: \"When Allah intends good for someone, He tests him with some hardship.\"",
    ("Sahih al-Bukhari", "5642"): "The Prophet ﷺ said, \"No tiredness, illness, worry, sadness, pain, or distress afflicts a Muslim — not even a thorn pricking him — without Allah removing some of his sins because of it.\"",
    ("Sunan Abu Dawud", "4918"): "The Prophet ﷺ said: A believer is a mirror to another believer. A believer is also his brother's keeper, guarding him from loss and protecting him when he is away.",
    ("Riyad as-Salihin", "1728"): "The Messenger of Allah ﷺ said, \"Successful is the one who accepts Islam, has enough provision for his daily needs, and is content with what Allah has given him.\"",
    ("Riyad as-Salihin", "1732"): "The Messenger of Allah ﷺ said: \"No one fills a container worse than his stomach. A few bites that keep his back straight are enough for him. If he must eat more, let him give one-third to food, one-third to drink, and one-third to his breathing.\"",
    ("Sunan an-Nasa'i", "5021"): "The Messenger of Allah ﷺ said: \"A hypocrite has three signs: when he speaks, he lies; when he makes a promise, he breaks it; and when something is entrusted to him, he betrays that trust.\"",
    ("Sahih Muslim", "6524"): "The Messenger of Allah ﷺ said: Whoever wants his provision to be increased and his life to be lengthened should keep good ties with his relatives.",
    ("Sunan Abu Dawud", "4868"): "The Prophet ﷺ said: When a person tells you something and then walks away, it is a trust.",
    ("Riyad as-Salihin", "1244"): "The Messenger of Allah ﷺ said, \"How wonderful is the situation of a believer! There is good for him in everything, and this is only for a believer. When good times come, he thanks Allah and that is good for him. When hardship comes, he bears it with patience and that is better for him.\"",
    ("Sahih al-Bukhari", "5645"): "The Messenger of Allah ﷺ said, \"When Allah wants good for someone, He tests him with trials.\"",
    ("Sahih al-Bukhari", "6351"): "The Messenger of Allah ﷺ said, \"None of you should wish for death because of a hardship that has come to him. If he must wish for death, let him say: O Allah, keep me alive as long as life is better for me, and take my life if death is better for me.\"",
    ("Jami at-Tirmidhi", "2399"): "The Messenger of Allah ﷺ said: \"Trials will keep affecting believing men and women in themselves, their children, and their wealth until they meet Allah with no sin left.\"",
    ("Riyad as-Salihin", "1361"): "The Prophet ﷺ said, \"Ruined are those who go to extremes in matters of faith.\"",
    ("Jami at-Tirmidhi", "1954"): "The Messenger of Allah ﷺ said: \"Whoever does not thank people is not grateful to Allah.\"",
    ("Riyad as-Salihin", "707"): "The Messenger of Allah ﷺ said, \"A believer never gets enough of doing good until he reaches Paradise.\"",
    ("Riyad as-Salihin", "702"): "The Messenger of Allah ﷺ said, \"Allah makes the path to Paradise easy for anyone who sets out in search of knowledge.\"",
    ("Sahih al-Bukhari", "7376"): "The Messenger of Allah ﷺ said, \"Allah will not show mercy to those who show no mercy to people.\"",
    ("Riyad as-Salihin", "1192"): "The Messenger of Allah ﷺ said, \"By the One in whose hand my soul is, if you did not sin, Allah would replace you with people who would sin and then ask Allah for forgiveness, and Allah would surely forgive them.\"",
    ("Riyad as-Salihin", "703"): "The Messenger of Allah ﷺ said, \"Whoever guides others to what is right will receive a reward equal to the rewards of those who follow him, without anything being taken away from their rewards.\"",
    ("Riyad as-Salihin", "1846"): "The Messenger of Allah ﷺ said, \"I guarantee a house in Paradise for anyone who gives up arguing even when he is right; a home in the middle of Paradise for anyone who stops lying even as a joke; and a house in the highest part of Paradise for anyone with good manners.\"",
    ("Riyad as-Salihin", "1479"): "The Messenger of Allah ﷺ said, \"I will be close to the one who cares for an orphan in Paradise, like two fingers side by side.\"",
    ("Sahih al-Bukhari", "7453"): "The Messenger of Allah ﷺ said, \"When Allah created all things, He wrote above His Throne: My mercy comes before My anger.\"",
    ("Jami at-Tirmidhi", "3538"): "The Messenger of Allah ﷺ said: \"Allah is happier when one of you repents than any of you would be if he found his lost animal.\"",
    ("Jami at-Tirmidhi", "1958"): "The Messenger of Allah ﷺ said: \"A man was walking along a road when he found a thorny branch and removed it. Allah was pleased with what he did and forgave him.\"",
    ("Sahih Muslim", "6846"): "The Messenger of Allah ﷺ said: Two phrases are light on the tongue but heavy on the scale of deeds, and dear to the Most Merciful: \"Glory be to Allah and praise be to Him\"; \"Glory be to Allah, the Most Great.\"",
    ("Riyad as-Salihin", "1510"): "The Prophet ﷺ said, \"When someone spends on his family, seeking reward from Allah for it, it is counted as charity from him.\"",
    ("Sunan Abu Dawud", "4943"): "The Prophet ﷺ said: Those who do not show mercy to our young and do not respect the rights of our elders are not one of us.",
    ("Riyad as-Salihin", "1855"): "A man asked the Prophet ﷺ for advice, and he ﷺ said, \"Do not get angry.\" The man asked again several times, and each time he ﷺ replied, \"Do not get angry.\"",
    ("Riyad as-Salihin", "1525"): "The Messenger of Allah ﷺ said, \"Whoever believes in Allah and the Last Day should not harm his neighbor; whoever believes in Allah and the Last Day should treat his guest well; and whoever believes in Allah and the Last Day should speak good or stay silent.\"",
    ("Riyad as-Salihin", "1755"): "The Messenger of Allah ﷺ said, \"It is much better for you to take a rope, go to the mountain, cut firewood, carry it on your back, and sell it to earn a living with dignity than to beg from people, whether they give to you or refuse.\"",
    ("Riyad as-Salihin", "1489"): "The Messenger of Allah ﷺ said, \"Seek help through your weak ones, for you receive provision and help only because of the weak among you.\"",
    ("Riyad as-Salihin", "1772"): "The Messenger of Allah ﷺ said, \"Wealth is not reduced by giving in charity. Allah raises the honor of anyone who forgives, and Allah raises the rank of anyone who humbles himself before others seeking Allah's pleasure.\"",
    ("Jami at-Tirmidhi", "1944"): "The Messenger of Allah ﷺ said: \"The best companion in the sight of Allah is the one who is best to his companion, and the best neighbor in the sight of Allah is the one who is best to his neighbor.\"",
    ("Jami at-Tirmidhi", "2013"): "The Messenger of Allah ﷺ said: \"Whoever is given a share of gentleness has been given a share of good, and whoever is kept from a share of gentleness has been kept from a share of good.\"",
    ("Sunan Abu Dawud", "4807"): "The Messenger of Allah ﷺ said: Allah is gentle and loves gentleness, and He gives for gentleness what He does not give for harshness.",
    ("Sahih Muslim", "169"): "The Messenger of Allah ﷺ said: None of you is a true believer until I am dearer to him than his child, his father, and all of humanity.",
    ("Sahih Muslim", "6514"): "The Messenger of Allah ﷺ said: The finest act of kindness is for a person to treat the loved ones of his father well.",
    ("Sahih al-Bukhari", "6012"): "The Prophet ﷺ said, \"If any Muslim plants a plant and a person or an animal eats from it, he will be rewarded as if he had given that much in charity.\"",
    ("Riyad as-Salihin", "1842"): "The Prophet ﷺ said, \"Nothing will weigh more heavily on the believer's scale on the Day of Resurrection than good manners. Allah hates anyone who speaks foul or coarse language.\"",
    ("Riyad as-Salihin", "1362"): "The Prophet ﷺ said, \"The religion is easy. Whoever makes the religion too strict will be overwhelmed by it. So keep to a middle course; if you cannot do that, do something close to it. Be hopeful and seek Allah's help in the morning, evening, and part of the night.\"",
    ("Sunan Ibn Majah", "3865"): "The Prophet ﷺ said: \"Your Lord is Kind and Most Generous. He is too kind to let His servant raise his hands to Him and return them empty.\"",
    ("Riyad as-Salihin", "1055"): "The Messenger of Allah ﷺ said, \"A true believer does not mock others, curse, insult, or speak indecently.\"",
    ("Riyad as-Salihin", "1818"): "The Messenger of Allah ﷺ said, \"Allah has revealed to me that you should be humble toward one another. No one should think himself above another or wrong another.\"",
    ("Riyad as-Salihin", "1813"): "The Messenger of Allah ﷺ said, \"Allah loves a servant who is mindful of Him, content with little, and unnoticed by others.\"",
    ("Riyad as-Salihin", "839"): "The Messenger of Allah ﷺ said, \"Do not talk too much except when remembering Allah. Too much talk without remembering Allah hardens the heart, and the people farthest from Allah are those with hard hearts.\"",
    ("Muwatta Malik", "1640"): "The Messenger of Allah ﷺ said, \"I was sent to complete and perfect good character.\"",
    ("Sahih al-Bukhari", "6490"): "The Messenger of Allah ﷺ said, \"If any of you sees someone who is greater than him in wealth and good looks, let him also look at someone who has less than him.\"",
    ("Riyad as-Salihin", "895"): "The Messenger of Allah ﷺ said, \"It is enough evil for a Muslim to look down on his fellow Muslim.\"",
    ("Riyad as-Salihin", "1284"): "The Messenger of Allah ﷺ said, \"It is a sign of a believer's good practice of Islam that he avoids what does not concern him.\"",
    ("Riyad as-Salihin", "1795"): "The Messenger of Allah ﷺ said, \"Remember often the destroyer of all pleasures: death.\"",
    ("Riyad as-Salihin", "315"): "The Messenger of Allah ﷺ said, \"The one who recites the Qur'an well will be with the honorable and obedient angels, and the one who finds reciting the Qur'an difficult and still does his best will have two rewards.\"",
    ("Muwatta Malik", "498"): "The Messenger of Allah ﷺ said, \"Your prayer will be answered as long as you are not impatient and do not say, 'I prayed and was not answered.'\"",
    ("Riyad as-Salihin", "1658"): "The Messenger of Allah ﷺ said, three days before his death: \"Let none of you die without having good hope in Allah.\"",
    ("Jami at-Tirmidhi", "2378"): "The Messenger of Allah ﷺ said: \"A person follows the way of life of his close friend, so each of you should be careful about whom he takes as a close friend.\"",
    ("Sunan an-Nasa'i", "5017"): "The Messenger of Allah ﷺ said: \"By the One in whose hand is the soul of Muhammad, none of you truly believes until he loves for his brother the good that he loves for himself.\"",
    ("Riyad as-Salihin", "892"): "The Messenger of Allah ﷺ said: \"If you go looking for the faults of Muslims, you will corrupt them.\"",
    ("Riyad as-Salihin", "848"): "The Messenger of Allah ﷺ said: \"The life, honor, and property of a Muslim are sacred and must not be violated by another Muslim.\"",
    ("Sunan an-Nasa'i", "4995"): "The Messenger of Allah ﷺ said: \"A Muslim is one from whose tongue and hand people are safe, and a believer is one from whom people's lives and wealth are safe.\"",
    ("Sunan Abu Dawud", "4862"): "The Messenger of Allah ﷺ said: A believer does not get stung twice from the same hole.",
    ("Sunan Abu Dawud", "4835"): "The Messenger of Allah ﷺ said: Give people good news and do not scare them; make things easy and do not make them difficult.",
    ("Sahih Muslim", "6828"): "The Messenger of Allah ﷺ said: Whoever loves to meet Allah, Allah loves to meet him; and whoever dislikes meeting Allah, Allah dislikes meeting him.",
    ("Sahih Muslim", "6534"): "The Messenger of Allah ﷺ said: It is not allowed for a Muslim to stay away from his brother for more than three days.",
    ("Sahih Muslim", "6577"): "The Messenger of Allah ﷺ said: Oppression will be darkness on the Day of Resurrection.",
    ("Jami at-Tirmidhi", "1928"): "The Messenger of Allah ﷺ said: A believer supports another believer like the parts of a building, each part holding up the other.",
    ("Sunan Abu Dawud", "4990"): "The Messenger of Allah ﷺ said: Woe to anyone who tells lies to make people laugh. Woe to him! Woe to him!",
    ("Riyad as-Salihin", "1457"): "The Prophet ﷺ said, \"On the Day of Resurrection, Allah will conceal the faults of anyone who concealed the faults of others in this world.\"",
    ("Riyad as-Salihin", "786"): "The Prophet ﷺ said, \"Calling on Allah (du'a) is worship.\"",
    ("Sahih al-Bukhari", "6168"): "The Prophet ﷺ said, \"Everyone will be with those they love.\"",
    ("Riyad as-Salihin", "849"): "The Prophet ﷺ said, \"Whoever defends the honor of his fellow Muslim, Allah will protect his face from the Fire on the Day of Resurrection.\"",
    ("Riyad as-Salihin", "868"): "The Prophet ﷺ said, \"It is enough to make a person a liar that he keeps passing on everything he hears.\"",
    ("Riyad as-Salihin", "1806"): "The Prophet ﷺ said, \"Righteousness is good character, and sin is what makes you uneasy inside and you would not want people to know about it.\"",
    ("Riyad as-Salihin", "1738"): "The Prophet ﷺ said, \"True richness is not having a lot of wealth; it is being content with what you have.\"",
    ("Sahih al-Bukhari", "2457"): "The Prophet ﷺ said, \"The person most hated by Allah is the one who argues and quarrels the most.\"",
    ("Riyad as-Salihin", "1600"): "The Prophet ﷺ said, \"When a person loves his brother for the sake of Allah, let him tell his brother that he loves him.\"",
    ("Sahih al-Bukhari", "6290"): "The Prophet ﷺ said, \"When three of you are sitting together, two should not whisper privately while excluding the third until you are among other people, because that would hurt him.\"",
    ("Sunan an-Nasa'i", "5006"): "The Prophet ﷺ said: \"Modesty (al-haya) is a part of faith.\"",
    ("Sunan Abu Dawud", "5128"): "The Prophet ﷺ said: A person whose advice is sought is trusted with a responsibility.",
    ("Sunan Abu Dawud", "4880"): "The Prophet ﷺ said: O people who say you believe with your tongues while faith has not entered your hearts, do not backbite Muslims or look for their faults. If anyone looks for their faults, Allah will look for his faults, and if Allah looks for someone's faults, He will expose him even inside his own home.",
    ("Sunan Abu Dawud", "4682"): "The Prophet ﷺ said: The believer with the most complete faith is the one who has the best character.",
    ("Riyad as-Salihin", "837"): "The Messenger of Allah ﷺ said, \"A person may say a good word without knowing its worth, and Allah records His pleasure for him until the day he meets Him. A person may say an evil word without realizing its importance, and Allah records His displeasure for him until the day he meets Him.\"",
    ("Riyad as-Salihin", "706"): "The Messenger of Allah ﷺ said, \"Whoever goes out in search of knowledge is considered to be striving in the cause of Allah until he returns.\"",
    ("Riyad as-Salihin", "1624"): "The Messenger of Allah ﷺ said, \"On the Day of Resurrection, no person's feet will move until he is asked about his life and how he spent it, his knowledge and what he did with it, his wealth and how he earned and spent it, and his body and how he used it.\"",
    ("Sahih al-Bukhari", "6145"): "The Messenger of Allah ﷺ said, \"Some poetry holds wisdom.\"",
    ("Riyad as-Salihin", "705"): "The Messenger of Allah ﷺ said, \"The world and everything in it is cursed, except for remembering Allah in a way that pleases Him, and for religious scholars and seekers of knowledge.\"",
    ("Riyad as-Salihin", "697"): "The Messenger of Allah ﷺ said, \"When Allah wishes good for someone, He gives him a deep understanding of the religion.\"",
    ("Sunan Ibn Majah", "3843"): "The Messenger of Allah ﷺ said: \"Ask Allah for knowledge that benefits you, and seek refuge with Allah from knowledge that brings no benefit.\"",
    ("Sunan Abu Dawud", "3660"): "The Messenger of Allah ﷺ said: May Allah make radiant the face of a person who hears a teaching from us, memorizes it, and passes it on to others. Many who carry knowledge pass it to someone more learned than themselves, and many who carry knowledge do not understand it fully.",
    ("Sahih al-Bukhari", "5028"): "The Prophet ﷺ said, \"The best among you are those who learn the Qur'an and then teach it.\"",
    ("Sahih al-Bukhari", "6464"): "The Messenger of Allah ﷺ said, \"Do good deeds properly, sincerely, and in moderation, and know that your deeds alone will not get you into Paradise. The deed most beloved to Allah is the one done regularly and consistently, even if it is small.\"",
    ("Riyad as-Salihin", "1278"): "The Messenger of Allah ﷺ said, \"Be mindful of Allah wherever you are. Follow a bad deed with a good one, and the good deed will erase the bad one. Treat people with good manners.\"",
    ("Riyad as-Salihin", "1321"): "The Messenger of Allah ﷺ said, \"Three things follow a dead person: his family, his possessions, and his deeds. Two of them return and one stays with him. His family and possessions return, but his deeds stay with him.\"",
    ("Sahih Muslim", "7477"): "The Messenger of Allah ﷺ said: Whoever wants his good deeds to be seen by others, Allah will make him known, and whoever shows off his deeds, Allah will expose him.",
    ("Sunan Abu Dawud", "3643"): "The Messenger of Allah ﷺ said: Whoever follows a path in search of knowledge, Allah will make a path to Paradise easy for him. Whoever is held back by his own deeds will not be sped up by his family lineage.",
    ("Sahih Muslim", "6543"): "The Messenger of Allah ﷺ said: Allah does not look at your faces or your wealth; He looks at your hearts and your deeds.",
    ("Riyad as-Salihin", "1338"): "The Prophet ﷺ said, \"Do not think any good deed is too small, even meeting your fellow Muslim with a cheerful face.\"",
    ("Muwatta Malik", "1647"): "The Messenger of Allah ﷺ said, \"Beware of suspicion, for suspicion is the most untrue kind of speech. Do not spy on one another or eavesdrop. Do not compete with one another, envy one another, hate one another, or turn away from one another. Be servants of Allah and brothers.\"",
    ("Riyad as-Salihin", "1812"): "The Messenger of Allah ﷺ said, \"No one will reach complete righteousness until he avoids even some harmless things that are doubtful, so as to stay safe from what is wrong.\"",
    ("Riyad as-Salihin", "1695"): "The Messenger of Allah ﷺ said: \"Do not long for property, or you may become absorbed in worldly desires.\"",
    ("Sahih al-Bukhari", "1"): "The Messenger of Allah ﷺ said: \"The reward of deeds depends on intentions, and each person will get the reward for what he intended. So whoever migrated for worldly gain or to marry a woman, his migration was for what he migrated for.\"",
    ("Riyad as-Salihin", "1283"): "The Prophet ﷺ said, \"A wise person is the one who holds himself accountable, keeps away from evil, and does good deeds that will benefit him after death. A foolish person is the one who gives in to his temptations and desires and then asks Allah to fulfill his wishes.\"",
    ("Riyad as-Salihin", "890"): "The Prophet ﷺ said, \"Beware of envy, because envy destroys good deeds just as fire burns up firewood.\"",
    ("Riyad as-Salihin", "1760"): "The Prophet ﷺ said, \"Envy is allowed only in two cases: a person whom Allah gives wealth and who spends it rightly, and a person whom Allah gives knowledge and who acts on it and teaches it.\"",
    ("Sahih al-Bukhari", "6114"): "The Messenger of Allah ﷺ said, \"The strong person is not the one who overpowers people with his strength, but the one who controls himself when he is angry.\"",
    ("Riyad as-Salihin", "1325"): "The Messenger of Allah ﷺ said, \"The best of people is the one who lives long and does good deeds.\"",
    ("Jami at-Tirmidhi", "1938"): "The Messenger of Allah ﷺ said: \"A person who makes peace between people is not a liar when he says something good or passes on something good.\"",
}

CATEGORY_ORDER = [
    "SADNESS",
    "TAWAKKUL",
    "PATIENCE",
    "GRATITUDE",
    "HOPE",
    "KINDNESS",
    "FAITH",
    "WISDOM",
    "MOTIVATION",
    "FOCUS",
    "COURAGE",
    "SUCCESS",
    "HAPPINESS",
    "LEARN",
    "STOIC",  # kept last so the app's shared 15-category order matches
]

# Signature words are deliberately specific. Generic words such as "Allah",
# "God" and "Prophet" are handled by SPIRITUAL and must not make FAITH win
# every narration by default.
CATEGORY_PATTERNS = {
    "SADNESS": (
        r"\b(sad|sadness|sorrow|sorrowful|grief|grieved|distress|distressed|"
        r"anxiety|anxious|worry|worried|depress\w*|hardship|hardships|trial|"
        r"trials|tribulation|affliction|pain|suffer\w*|tears?|weep|cry|broken|"
        r"despair|lonely|loss|calamity|misfortune|heal\w*|comfort)\b"
    ),
    "TAWAKKUL": (
        r"\b(trust|rely|reliance|suffice|suffices|sufficient|providence|"
        r"sustenance|decree|destiny|qadar|surrender|submit|protector|guardian|"
        r"unseen|tawakkul|depend(?:s|ed|ing)? on allah)\b"
    ),
    "PATIENCE": (
        r"\b(patience|patient|patiently|endure|endurance|persevere|"
        r"perseverance|steadfast|steadfastness|wait|waiting|trial|trials|"
        r"hardship|affliction|calamity|sabr)\b"
    ),
    "GRATITUDE": (
        r"\b(gratitude|grateful|thank|thanks|thankful|blessing|blessings|"
        r"blessed|favor|favors|favour|favours|appreciate|shukr|"
        r"praise be to allah|alhamdu)\b"
    ),
    "HOPE": (
        r"\b(hope|hopeful|optimis\w*|mercy|merciful|forgive|forgiveness|"
        r"forgiving|repent|repentance|paradise|jannah|reward|rewards|light|"
        r"dawn|tomorrow|second chance|do not despair|never despair)\b"
    ),
    "KINDNESS": (
        r"\b(kind|kindness|compassion|compassionate|charity|sadaqah|sadaqa|"
        r"zakat|zakah|give|giving|generous|generosity|help|helping|neighbor|"
        r"neighbour|orphan|orphans|poor|needy|good manners|brotherhood|"
        r"kinship|guest|hospitality|gentle|gentleness|parents|mother|father|"
        r"feed|feeding|clothe|visiting the sick)\b"
    ),
    "FAITH": (
        r"\b(faith|belief|believe|believer|believers|islam|muslim|muslims|"
        r"worship|pray|prayer|prayers|praying|salah|salat|mosque|masjid|adhan|"
        r"azan|imam|congregation|congregational|tahajjud|witr|fajr|dhuhr|zuhr|"
        r"asr|maghrib|isha|khutbah|sermon|fasting|fast|ramadan|hajj|quran|"
        r"qur'an|sunnah|tawheed|oneness|hereafter|soul|sin|sins|righteous|"
        r"piety|pious|dhikr|remembrance|tasbih|subhan|alhamd|allahu akbar|"
        r"la ilaha|glorify|praise be to allah|angel|angels)\b"
    ),
    "WISDOM": (
        r"\b(wisdom|wise|knowledge|know|learn|teach|teaching|scholar|"
        r"understanding|understand|intellect|mind|reason|speech|silence|word|"
        r"words|truth|truthful|lie|lying|thought|reflect|reflection)\b"
    ),
    "MOTIVATION": (
        r"\b(strive|striving|effort|efforts|action|actions|deed|deeds|"
        r"good works|do good|increase|persevere|perseverance|seek|seeking|"
        r"journey|path|begin|start|continue|excel|excellence|compete|hasten)\b"
    ),
    "FOCUS": (
        r"\b(focus|attention|intention|intentions|sincerity|sincere|"
        r"self-control|control|desire|desires|temptation|discipline|anger|"
        r"envy|jealous|greed|ego|nafs|habit|distraction|worldly|restrain|"
        r"guard|tongue|chastity)\b"
    ),
    "COURAGE": (
        r"\b(courage|courageous|brave|bravery|fear|fearless|strength|strong|"
        r"stand firm|hero|heroic|bold|firm)\b"
    ),
    "SUCCESS": (
        r"\b(success|successful|succeed|work|works|deed|deeds|action|actions|"
        r"effort|strive|striving|excel|excellence|best|reward|rewards|profit|"
        r"business|earn|earning)\b"
    ),
    "HAPPINESS": (
        r"\b(happiness|happy|joy|joyful|content|contentment|peace|peaceful|"
        r"calm|delight|pleasure|cheer|smile|comfort)\b"
    ),
    "LEARN": (
        r"\b(knowledge|learn|learning|teach|teaching|study|read|reading|book|"
        r"books|scholar|education|understand|understanding|wisdom|question|"
        r"think|reflect|intellect)\b"
    ),
}

# Categories are scored by keyword variety, not raw repetition.
CATEGORY_WEIGHT = {
    "SADNESS": 1.10,
    "TAWAKKUL": 1.50,
    "PATIENCE": 1.45,
    "GRATITUDE": 1.40,
    "HOPE": 1.25,
    "KINDNESS": 1.20,
    "FAITH": 0.95,
    "WISDOM": 1.00,
    "MOTIVATION": 1.00,
    "FOCUS": 1.10,
    "COURAGE": 0.90,
    "SUCCESS": 0.95,
    "HAPPINESS": 1.00,
    "LEARN": 0.95,
}

LABELS = {
    "bukhari": ("Sahih al-Bukhari", False),
    "muslim": ("Sahih Muslim", False),
    "riyad": ("Riyad as-Salihin", False),
    "abudawud": ("Sunan Abu Dawud", True),
    "tirmidhi": ("Jami at-Tirmidhi", True),
    "nasai": ("Sunan an-Nasa'i", True),
    "ibnmajah": ("Sunan Ibn Majah", True),
    "malik": ("Muwatta Malik", True),
}

WHITELIST = {
    "Sahih al-Bukhari": {1, 2, 3, 46, 66, 69, 75, 78, 79, 80, 81, 82, 92, 94, 96, 97},
    "Sahih Muslim": {1, 38, 39, 40, 43, 45, 46, 47, 48, 49, 50, 55, 56},
    "Riyad as-Salihin": {0, 1, 8, 12, 13, 15, 16, 17, 18, 19},
    "Muwatta Malik": {15, 46, 47, 53, 56, 59, 60},
    "Sunan Abu Dawud": {26, 42, 43},
    "Jami at-Tirmidhi": {27, 32, 36, 37, 40, 41, 43, 44, 45, 48, 49},
    "Sunan an-Nasa'i": {47, 50},
    "Sunan Ibn Majah": {0, 33, 34, 37},
}

# ---------------------------------------------------------------------------
# Cleaning
# ---------------------------------------------------------------------------

def clean_hadith(raw: str) -> str:
    t = raw.replace("\ufffd", "'").replace("\u00a0", " ")
    t = t.replace("\u00ef\u00b7\u00ba", "ﷺ").replace("\u00ef\u00b7\u00bd", "ﷺ")
    t = t.replace("\u00c3\u00af\u00c2\u00b7\u00c2\u00ba", "ﷺ")
    t = t.replace("\u00c2\u00b7", "-")
    t = re.sub(r"<[^>]+>", "", t)
    t = re.sub(r"https?://\S+", "", t)
    t = re.sub(r"[\x00-\x08\x0b\x0c\x0e-\x1f\x7f]", "", t)
    t = re.sub(r"\s+", " ", t).strip()

    # Strip transmission frames while keeping the Prophet's saying.
    t = re.sub(r"^Narrated\s+[^:]{1,90}:\s*", "", t, flags=re.I)
    t = re.sub(r"^It was narrated (?:from|that)\s+[^:]{1,170}?:\s*", "", t, flags=re.I)
    t = re.sub(
        r"^It is reported on the authority of\s+[^:]{1,90}?\s+that\s+"
        r"(?=(?:the\s+)?(?:Messenger|Prophet)\b)",
        "", t, flags=re.I,
    )
    t = re.sub(
        r"^[A-Z][A-Za-z'’`\-\. ]{1,70}?\s+(?:narrated|reported|related)\s+that\s+"
        r"(?=(?:the\s+)?(?:Prophet|Messenger|Allah's|the Messenger))",
        "", t, flags=re.I,
    )
    t = re.sub(r"^[A-Z][A-Za-z'’`\-\. ]{1,60}?\s+(?:reported|narrated|related):\s*", "", t, flags=re.I)
    t = re.sub(
        r"^I heard\s+(?:(?:the\s+)?(?:Messenger of Allah|Allah's Messenger|Prophet Muhammad|the Prophet|Allah's Apostle))"
        r"(?:\s*\(?ﷺ\)?)?\s+(?:saying|say|that he said)\s*[,:]?\s*",
        "The Messenger of Allah ﷺ said: ", t, flags=re.I,
    )
    t = re.sub(
        r"^[A-Z][A-Za-z'’`\-\. ]{1,60}?\s+(?:reported|narrated|related)\s+(?:that\s+)?"
        r"(?:the\s+)?(?:Messenger of Allah|Prophet|Allah's Messenger|Allah's Apostle)(?:\s*\(?ﷺ\)?)?\s+as saying:?\s*",
        "The Messenger of Allah ﷺ said: ", t, flags=re.I,
    )
    t = re.sub(
        r"^(?:Yahya|Malik) related to me from Malik\b.*?\bthat\s+"
        r"(?=(?:the Messenger of Allah|the Prophet|the Holy Prophet)\b)",
        "", t, flags=re.I,
    )

    # Honorifics.
    for pattern, replacement in HONORIFIC_PATTERNS:
        t = pattern.sub(replacement, t)
    t = re.sub(r"\(\s*\)", "", t)
    t = re.sub(r"ﷺ\s*\(ﷺ\)", "ﷺ", t)
    t = re.sub(r"ﷺ\s*(?:ﷺ\s*)+", "ﷺ ", t)
    t = re.sub(r"\s+", " ", t).strip()

    # Normalise references to the Prophet.
    t = re.sub(
        r"\b(the Messenger of Allah|the Prophet)\s+(said|says|replied|answered|asked|commanded|forbade|informed|told|mentioned|was asked)\b",
        r"\1 ﷺ \2", t, flags=re.I,
    )
    t = re.sub(r"\s*,?\s*ﷺ\s*,?\s*", " ﷺ ", t)
    t = re.sub(r"ﷺ\s*;", "ﷺ,", t)
    t = re.sub(r"ﷺ\s*\.\s+", "ﷺ ", t)
    t = re.sub(r"\(\s*ﷺ\s*\)", "ﷺ", t)
    t = re.sub(r"\[[^\]]{0,80}\]", "", t)
    t = re.sub(r"\(\s*(?:the\s+)?Holy Prophet\s*\)", "ﷺ", t, flags=re.I)
    t = re.sub(r"\bthe\s+the\b", "the", t, flags=re.I)
    t = re.sub(r"\bthe prophet\b", "the Prophet", t)
    t = re.sub(r"\bthe messenger of allah\b", "the Messenger of Allah", t)
    t = re.sub(r"\bthe holy prophet\b", "the Prophet", t, flags=re.I)

    # Punctuation/artefact tidy-up.
    t = re.sub(r",\s*,", ",", t)
    t = re.sub(r"([a-z])\.([A-Z])", r"\1. \2", t)
    t = re.sub(r"([,;:])([“\"'])", r"\1 \2", t)
    t = re.sub(r"\s+([,.!?;:])", r"\1", t)
    t = re.sub(r"([.!?])([A-Z])", r"\1 \2", t)
    t = re.sub(r"([,;:])([A-Za-z])", r"\1 \2", t)
    t = re.sub(r"\s+", " ", t).strip()
    if t:
        t = t[0].upper() + t[1:]
    return t


def polish(t: str) -> str:
    """Polish translation artefacts without changing the narrated meaning."""
    t = (
        t.replace("’", "'").replace("‘", "'")
        .replace("“", '"').replace("”", '"')
        .replace("–", "-").replace("—", " - ")
    )

    # Join words that some source translations run together.
    fixes = [
        (r"\b([Hh]is|[Hh]er|[Tt]he|[Aa]|[Aa]n|[Mm]y|[Yy]our|[Oo]ur|[Tt]heir|[Ee]very|[Ss]ome)brother\b", r"\1 brother"),
        (r"\b([Hh]is|[Hh]er|[Tt]he|[Aa]|[Mm]y|[Yy]our|[Oo]ur|[Tt]heir)brother's\b", r"\1 brother's"),
        (r"\bbrotherwith\b", "brother with"),
        (r"\bbrotherfor\b", "brother for"),
        (r"\bthepeople\b", "the people"),
        (r"\bEverytime\b", "Every time"),
        (r"\bEveryday\b", "Every day"),
        (r"\blife time\b", "lifetime"),
        (r"\bgood manner,", "good manners,"),
        (r"mountain, \(cut some firewood\) carry it", "mountain, cut some firewood, carry it"),
    ]
    for pattern, replacement in fixes:
        t = re.sub(pattern, replacement, t)
    t = re.sub(r"\s+", " ", t).strip()

    # Keep a full stop inside its closing quotation mark.
    t = re.sub(r'"\s*\.', '."', t)

    # Drop narrator/editorial notes that trail a complete saying.
    t = re.sub(
        r'([.!?]"?)\s+(?:(?:the|The)\s+)?(?:Messenger of Allah|Prophet)(?:\s+ﷺ)?\s+'
        r'(?:then\s+)?(?:raised|put|clasped|interlaced|illustrated|made)\b.*$',
        r"\1", t,
    )
    t = re.sub(r"\s+He repeated this three times\.\s*$", "", t)
    t = re.sub(r'[\s,]*"?\s*\bor he said\b.*$', "", t)

    # A few reports embed a quotation inside the main quotation with single
    # quotes. Removing those inner delimiters keeps the wording but avoids
    # unmatched quote marks on the reading card.
    t = re.sub(r"(?<=[\s:,])'(?=[A-Za-z])", "", t)

    # Parentheses, punctuation spacing and duplicate marks.
    t = re.sub(r"\(\s*", "(", t)
    t = re.sub(r"\s*\)", ")", t)
    t = re.sub(r"\s+", " ", t).strip()
    t = re.sub(r"\s+([,.!?;:])", r"\1", t)
    t = re.sub(r",\s*,", ",", t)
    t = re.sub(r":{2,}", ":", t)
    t = re.sub(r"\.{2,}", ".", t)
    t = re.sub(r'(?<=[\s:,])"\s+(?=[A-Za-z])', '"', t)
    t = re.sub(r"([.!?])([A-Z])", r"\1 \2", t)
    t = re.sub(r"([,;:])([A-Za-z])", r"\1 \2", t)
    t = re.sub(r"\bsaid:\s+three days before his death:", "said, three days before his death:", t)

    # Consistent attribution and honorifics.
    t = re.sub(r"ﷺ(?:\s*ﷺ)+", "ﷺ", t)
    t = re.sub(r"\s+ﷺ\s*", " ﷺ ", t)
    t = re.sub(
        r"\b(The Messenger of Allah|The Prophet)(?!\s+ﷺ)\s+"
        r"(said|says|replied|answered|stated|mentioned)\b",
        r"\1 ﷺ \2", t,
    )
    t = re.sub(r"^Prophet ﷺ said\b", "The Prophet ﷺ said", t)
    if not re.match(r"^(?:The Messenger of Allah|The Prophet|A man asked the Prophet)\b", t):
        if not re.search(r"\b(?:Prophet|Messenger of Allah)\b", t):
            t = "The Prophet ﷺ said: " + t

    # Balance quotes and finish with a single terminal full stop or mark.
    t = re.sub(r"\s+", " ", t).strip()
    t = re.sub(r"[\s,;:]+$", "", t)
    if t.count('"') % 2:
        t = re.sub(r'[.\s"\x27]+$', "", t) + '."'
    if t.endswith('"'):
        if not re.search(r'[.!?]"$', t):
            t = re.sub(r'[,;:\s]+(?="$)', "", t)
            t = t[:-1] + '."'
    elif t.endswith((".", "!", "?")):
        pass
    else:
        t += "."
    t = re.sub(r'"\s*\.', '."', t)
    t = re.sub(r"\.{2,}", ".", t)
    t = re.sub(r"\s+", " ", t).strip()
    if t:
        t = t[0].upper() + t[1:]
    return t


# ---------------------------------------------------------------------------
# Safety / reflection gate
# ---------------------------------------------------------------------------

RITUAL = re.compile(
    r"\b(rak'ah|rak'ahs|rak'at|rak`ah|rak`at|rak’ah|rak’at|prostration|prostrations|prostrate|sujud|sajdah|"
    r"ruku|bowing|tashahhud|takbir|qunut|adhan|azan|iqamah|mu'adhdhin|imam|congregation|congregational|"
    r"mosque|masjid|minbar|pulpit|sutrah|qiblah|qibla|mihrab|witr|tahajjud|fajr|dhuhr|zuhr|asr|maghrib|isha|"
    r"ramadan|fasting|fasts?|iftar|suhur|hajj|umrah|ihram|tawaf|zamzam|ka'ba|kaaba|qiyam|"
    r"lailat-ul-qadr|night of decree|eid|sacrific\w*|slaughter\w*|aqiqah|janazah|funeral|shroud|burial|"
    r"ablution|ablutions|wudu|ghusl|tayammum|menstruat\w*|menses|urine|urinated|feces|defecat\w*|stool|semen|"
    r"intercourse|naked|private parts|suckling|breastfeed|pregnan\w*|dowry|dower|divorce\w*|marriage|married|"
    r"marry|wife|wives|husband|husbands|concubine|slavery|inheritance|inherit\w*|nisab|zakat|sadaqah|salah|salat|"
    r"taraweeh|i'tikaf|itikaf|khuff|sutra|siwak|tattoo\w*|wig|hair removal|rows?|rakat|rak'ats)\b",
    re.I,
)

DETAILS = re.compile(
    r"\b(garment|clothes|clothing|shirt|turban|sandal|sandals|shoes?|ring|silver|gold|silk|silken|vessel|cup|bowl|"
    r"dish|bedding|leather|mat|curtain|perfume|hair|beard|moustache|mustache|tooth|teeth|nail|nails|sneeze|sneezed|"
    r"sneezing|yawning|yawn|spittle|saliva|cupping|cupped|cauter\w*|bloodletting|aloeswood|pleurisy|mastigure|"
    r"lizard|lizards|scorpion|snake|mouse|mice|rat|rats|fly|flies|mosquito|mosquitoes|ant|ants|dog|dogs|donkey|"
    r"donkeys|camel|camels|horse|horses|goat|goats|sheep|bird|birds|pigeon|pig|pork|wine|alcohol|drunk|gambling|"
    r"lottery|sorcery|magic|omen|omens|dream|dreams|evil eye|nashrah|charm|amulet|talisman|ass's corpse|corpse)\b",
    re.I,
)

ESCHAT = re.compile(
    r"\b(dajjal|antichrist|mahdi|gog|magog|trumpet|last hour|the hour|hour will|signs of the hour|"
    r"day of judgment|day of judgement|interced\w*|intercession|cistern|basin|hawd|sirat|bridge|mizan|seventy cubits|"
    r"seventy thousand|hundred and twenty|whip|houris?|hoor|houri|virgins?|palaces?|mansions?|rivers of|ranks? of paradise|"
    r"people of paradise|people of the fire|inhabitants of paradise|inhabitants of the fire|dwellers of paradise|"
    r"dwellers of the fire|hellfire|hell|jahannam|pulpits of light|seats of light|podiums of light|lake fount|"
    r"sun rises from the west|sun rises from the west|sweat|shade except mine|seven \(types|under his shade)\b",
    re.I,
)

NARRATIVE = re.compile(
    r"\b(came to|went to|passed by|visiting us|visited us|entered upon|nudged|stood up|sat down|was sitting|"
    r"i saw|i heard|i said|i asked|i told|i replied|we were|we used|we went|we came|once the prophet|"
    r"once the messenger|one day|there was a|while the prophet|when the prophet|when the messenger|"
    r"he said to me|she said to me|said to us|said to him|said to her|said to them|he ﷺ said to|"
    r"the messenger of allah ﷺ said to|the prophet ﷺ said to|went out|set out|entered|greeted|"
    r"reported|narrated|related|on the authority|was asked|were asked|they said|he replied|she replied|"
    r"my father|my mother|my brother|his father said|a man came|a man said|a woman|some people|the people said|"
    r"i never saw|i have never seen|never did the messenger|we said|we asked)\b",
    re.I,
)

ARABIC = re.compile(
    r"\b(Allahumma|Bismillah|Subhan|Alhamdu|Astaghfir|Rabbana|A'udhu|Audhu|La ilaha|Muhammadur|Rasulullah|"
    r"sallallahu|alayhi|salam|As-salamu|Jibril|Jibreel|Gabriel|Israfil|Mika'il|Qul|Surah|Surat|Ayat|Ayah|Tafsir|"
    r"Hadith|Qudsi|Rubb|Ar-Rahman|A'immah|Tasbih|Tahmid|Takbir|Tahlil|Istighfar|Qadar|Qadr|Tawakkul|Sabr|Shukr|"
    r"Taqwa|Ihsan|Ikhlas|Kufr|Shirk|Nifaq|Jahannam|Sunnah|Sunna|Ummah|Fitnah|Haya|Ihtiba|Khutbah|Ad-Deen|Deen|"
    r"Allahu|Akbar|Amin|Ameen|Miskin|Sadaqa|Sadaqah|Zakah|Halal|Haram|Hadeeth|Isnaad|Isnad)\b",
    re.I,
)

GORE = re.compile(
    r"\b(shred of flesh|bridle of fire|tongues? of fire|pus\b|excrement|boiling|torment of the grave|wailing|"
    r"drowned in their sweat|cut the neck|cut off|amputat\w*|burn(?:ed|ing)? alive|drag(?:ged|ging)? (?:him|her|them) "
    r"(?:by|into|on)|stones? of hell|scales? of hell|blazing fire)\b",
    re.I,
)

NAMES = re.compile(
    r"\b(Abu|Huraira|Hurayrah|Anas|Jabir|Aisha|Aishah|Umar|Uthman|Ali|Ibn|bin|bint|Abdullah|Abdur|Rahman|"
    r"Abdul|Ashaj|Qais|Labid|Muadh|Ka'b|Bilal|Salman|Suhayb|Miqdad|Ammar|Hudhayfah|Hudhaifah|Zayd|Usama|Usamah|"
    r"Fatimah|Fatima|Khadijah|Khadija|Hamza|Abbas|Talha|Zubayr|Sa'd|Saeed|Mas'ud|Masud|Umm|Ubayy|Ubay|Tamim|"
    r"Thawban|Salama|Salamah|Mihsan|Ansari|Musaddad|A'mash|Shu'bah|Sufyan|Mus'ab|Hajjaj|Yahya|Malik|Kaab|"
    r"Mecca|Makkah|Medina|Madinah|Jerusalem|Syria|Sham|Yemen|Egypt|Iraq|Persia|Rome|Byzantium|Abyssinia|"
    r"Taif|Badr|Uhud|Khandaq|Hunayn|Tabuk|Khaybar|Arafat|Muzdalifah|Mina|Safa|Marwa|Zamzam|Kaaba|Qibla|"
    r"Ramadan|Friday|Monday|Tuesday|Wednesday|Thursday|Saturday|Sunday|Pharaoh|Moses|Musa|Aaron|Harun|David|Daud|"
    r"Solomon|Sulaiman|Job|Ayyub|Jonah|Yunus|Joseph|Yusuf|Jacob|Yaqub|Isaac|Ishaq|Ishmael|Ismail|Jesus|Isa|"
    r"Mary|Maryam|Zachariah|Zakariya|John|Yahya|Lot|Lut|Hud|Salih|Shuayb|Idris|Luqman|Imran|Hannah|Eve|Hawwa|"
    r"Satan|Devil|Shaytan|Iblis|Adam|Noah|Nuh|Abraham|Ibrahim|Gog|Magog|Yajuj|Majuj|Dabbat|Quraysh|Quraish|"
    r"Hashim|Umayyah|Umayyad|Abbasid|Banu|Bani|Ansar|Muhajir\w*|Tribe|Tribes)\b",
    re.I,
)

FRAME_START = re.compile(
    r"^(?:(?:The\s+)?(?:Prophet(?:\s+Muhammad)?(?:\s*ﷺ)?|The Messenger of Allah(?:\s*ﷺ)?|Allah's Messenger|"
    r"Messenger of Allah|The Messenger|Messenger)\s*(?:ﷺ\s*)?"
    r"(?:said|says|replied|stated|has said|said that|taught|advised|instructed|informed|mentioned|observed|declared|proclaimed|used to say)\b"
    r"|Whoever|Whosoever|He who|She who|None of you|No one|Nobody|No believer|A believer|The believer|"
    r"The strong|The best|The most|The dearest|The beloved|The one who|One who|Do not|Don't|Never|Let\b|Beware|"
    r"Fear\b|Be mindful|Verily|Indeed|Allah\b|Paradise\b|The religion|Religion\b|Islam\b|Modesty\b|Shyness\b|"
    r"Truthfulness\b|Honesty\b|Kindness\b|Mercy\b|Patience\b|Gratitude\b|Piety\b|Righteousness\b|Actions?\b|Deeds\b|"
    r"The reward|The value|Every\b|A Muslim|The Muslim|A man asked the Prophet|A man said to the Prophet|"
    r"The relationship|Nothing\b|There is no|There is nothing|It is not|It is enough|Sufficient|The wise|"
    r"The intelligent|The generous|The merciful|The grateful|The patient|The truthful|The honest|The trustworthy|"
    r"People\b|The people|A good|Good\b|Evil\b|Charity\b|Prayer\b|Fasting\b|Hajj\b|Zakat\b|Richness\b|Wealth\b|"
    r"Contentment\b|The world|The Hereafter|This world|The life|Life\b|Death\b|The heart|The tongue|The soul|"
    r"The deeds|The faith|Faith\b|Belief\b|Sin\b|Sins\b|The major|The minor|The worst|The most hated|"
    r"The most detested|The most virtuous|The most excellent|The most perfect|Shall I|Should I|May I|Be\b|"
    r"Avoid\b|Keep\b|Eat\b|Feed\b|Give\b|Speak\b|Say\b|Worship\b|Seek\b|Ask\b|Forgive\b|Pardon\b|Help\b|"
    r"Save\b|Protect\b|Honor\b|Respect\b|Love\b|Hate\b|Desire\b|Leave\b|Abandon\b|Renounce\b|Guard\b|Take\b|"
    r"Hold\b|Cling\b|Strive\b|Race\b|Compete\b|Hasten\b|Remember\b|Know\b|Learn\b|Teach\b|Listen\b|Obey\b|"
    r"Follow\b|Emulate\b|Imitate\b|The example|The parable|The likeness|The similitude|The case|Such is|So is|"
    r"No one|Not one|Nothing|He who|The one|Blessed|Woe\b|The Lord's|The best of|Successful|The finest|"
    r"The most excellent|The most beloved|The best among|A strong|A true|A wise|The wise|The generous|"
    r"The just|The merciful|The patient|The grateful|The truthful|The honest|The trustworthy|"
    r"Two matters|Three things|Three follow|If\b|When\b|Whoever|Allah's Messenger)\b",
    re.I,
)

DIRECT_BAD = re.compile(
    r"(?:^\s*(?:I|We|He|She|They|My|Our|His|Her|Their|This|That|These|Those|It|There|Once|While|When the|"
    r"The Messenger of Allah ﷺ used to|The Prophet ﷺ used to|A man came|A man said|A woman|Some people|The people|"
    r"Anas|Abu|Aisha|Umar|Ali|Uthman|Ibn|Abdullah|Narrated|It was narrated|From )\b)",
    re.I,
)

ARABIC_EXCEPTIONS = {"Haya", "Fitnah", "Deen", "Ad-Deen", "Miskin", "Du'a", "Dua", "Jannah", "Taqwa"}
# Remove allowed transliterations from ARABIC check by handling separately.

CORE = re.compile(
    r"\b(wisdom|wise|truth|truthful|honest|honesty|integrity|trust|trustworthy|sincerity|sincere|intention|intentions|"
    r"patience|patient|gratitude|grateful|thankful|mercy|merciful|compassion|forgiveness|forgive|pardon|kindness|kind|"
    r"gentle|gentleness|good character|character|manners|modesty|modest|shyness|humility|humble|justice|fair|honor|honour|"
    r"respect|dignity|love|loved|loves|care|caring|brotherhood|brother|brothers|sister|neighbor|neighbour|parents|mother|"
    r"father|orphan|orphans|poor|needy|generosity|generous|charity|help|helping|harm|hurt|anger|angry|rage|envy|jealous|"
    r"greed|backbiting|slander|gossip|lying|liar|lie|lies|tongue|speech|words|silence|promise|promises|covenant|betray|"
    r"loyalty|faith|belief|believer|believers|religion|islam|piety|righteous|righteousness|sin|sins|repent|repentance|"
    r"hope|fear allah|mindful|remembrance|remember|supplication|dua|prayer|pray|worship|knowledge|learn|learning|teach|"
    r"teaching|understanding|heart|soul|spirit|desire|desires|temptation|self-control|discipline|contentment|content|"
    r"world|hereafter|death|die|life|lives|people|humanity|mankind|good deed|good deeds|deeds|action|actions|evil|good|"
    r"right|wrong|vice|virtue|peace|safety|safe|protection|oppression|oppressor|reliance|smile|smiling|cheerful|reward|"
    r"rewards|forbidden|permissible|lawful|unlawful|blame|fault|faults|mistake|mistakes|thank|thanks|blessing|blessings|"
    r"trial|trials|test|tests|suffering|hardship|hardships|comfort|ease|difficulty|poverty|wealth|rich|content|suffice|"
    r"sufficient|sustenance|provision|guidance|straight path|light|darkness|blind|sight|hearing|deaf|mute)\b",
    re.I,
)

NUMBER_TRIVIA = re.compile(
    r"(?:\b(?:seventy|eighty|ninety|sixty|fifty|forty|thirty|twenty|hundred|thousand|ten-fold|tenfold)\b[\s\S]{0,60}"
    r"\b(?:good deeds?|rewards?|years?|cubits|branches|palaces?|virgins?|maidens?|times|days|nights|men|people|thousand|"
    r"deeds?|hasanah|hasanat|angels|prophets?|martyrs?)\b|"
    r"\b(?:good deeds?|rewards?|years?|cubits|branches|palaces?|virgins?|maidens?|deeds?)\b[\s\S]{0,40}"
    r"\b(?:seventy|eighty|ninety|sixty|fifty|forty|thirty|twenty|hundred|thousand|ten-fold|tenfold)\b)",
    re.I,
)

TYPO = re.compile(
    r"\b(hisbrother|abrother|yourbrother|thepeople|everytime|everyday|possesed|religeous|A'immah|lie this|"
    r"mispelled|recieve|seperate|occured|untill|becuase|thier|wich|adn|teh|hadeeth|Mohammedan)\b",
    re.I,
)

QUESTION = re.compile(r"\?")

# The foundational hadith on intention mentions emigration for worldly
# gain or marriage only as an incidental example of motive.
INCIDENTAL_INTENTION = re.compile(
    r"\breward of deeds depends upon the intentions\b", re.IGNORECASE
)


def gate(t: str, col: str, book, name: str):
    if not (45 <= len(t) <= 340):
        return False, "len"
    if QUESTION.search(t):
        return False, "question"
    if re.search(r"\d", t):
        return False, "digit"
    if "i.e." in t or "e.g." in t or re.search(r"\b(?:meaning|explained|explains|commentary|Fath)\b", t, re.I):
        return False, "gloss"
    if "(" in t:
        if t.count("(") != t.count(")"):
            return False, "paren"
        for inner in re.findall(r"\(([^)]*)\)", t):
            if len(inner.split()) > 6:
                return False, "longparen"
    if NAMES.search(t):
        return False, "names"
    arabic = ARABIC.search(t)
    if arabic and arabic.group(0) not in ARABIC_EXCEPTIONS:
        # permit quoted glosses (e.g. Modesty (Al-Haya')), but not long ones
        if not re.search(r"\((?:Al-)?%s[^)]*\)" % re.escape(arabic.group(0)), t):
            return False, "arabic:" + arabic.group(0)
    for pat in (RITUAL, DETAILS, ESCHAT, NARRATIVE, GORE, NUMBER_TRIVIA, TYPO):
        if pat in (RITUAL, NARRATIVE) and INCIDENTAL_INTENTION.search(t):
            continue
        if pat.search(t):
            return False, pat.pattern[:12]
    if re.search(r"\b(forbade|forbidden|prohibited|commanded|ordered|ordered us)\b", t, re.I):
        return False, "forbid"
    if DIRECT_BAD.search(t):
        return False, "directbad"
    if not FRAME_START.search(t):
        return False, "frame"
    if not CORE.search(t):
        return False, "core"
    if t.count(" ") < 5:
        return False, "shortwords"
    # reject odd curly leftovers or double spaces
    if "  " in t or '""' in t or "''" in t:
        return False, "punct"
    return True, ""


HONORIFIC_PATTERNS = [
    (re.compile(r"Allah's Messenger\s*\(ﷺ\)", re.IGNORECASE), "the Messenger of Allah ﷺ"),
    (re.compile(r"(?<!\bthe\s)Messenger of Allah\s*\(ﷺ\)", re.IGNORECASE), "the Messenger of Allah ﷺ"),
    (re.compile(r"Allah's Apostle\s*\(ﷺ\)", re.IGNORECASE), "the Messenger of Allah ﷺ"),
    (re.compile(r"Allah's Messenger", re.IGNORECASE), "the Messenger of Allah"),
    (re.compile(r"(?<!\bthe\s)Messenger of Allah", re.IGNORECASE), "the Messenger of Allah"),
    (re.compile(r"Allah's Apostle", re.IGNORECASE), "the Messenger of Allah"),
    (re.compile(r"\bthe\s+the\s+(Messenger of Allah|Prophet ﷺ)", re.IGNORECASE), r"the \1"),
    (re.compile(r"\bthe Apostle of Allah\b", re.IGNORECASE), "the Messenger of Allah"),
    (re.compile(r"(?<!\bthe\s)\bApostle of Allah\b", re.IGNORECASE), "the Messenger of Allah"),
    (re.compile(r"\bthe Holy Prophet\b", re.IGNORECASE), "the Prophet ﷺ"),
    (re.compile(r"\(\s*(?:the\s+)?Holy Prophet\s*\)", re.IGNORECASE), "ﷺ"),
    (re.compile(r"\bMessengger\b", re.IGNORECASE), "Messenger"),
    (re.compile(r"\bThe Messenger of Allah, may Allah bless him and grant him peace,", re.IGNORECASE), "the Messenger of Allah ﷺ"),
    (re.compile(r"\bmay Allah bless him and grant him peace\b", re.IGNORECASE), "ﷺ"),
    (re.compile(r"\bmay Allah\s*(?:\(SWT\))?\s*be pleased with (?:him|her|them)\b", re.IGNORECASE), ""),
    (re.compile(r"\bmay Allah be pleased with (?:him|her|them)\b", re.IGNORECASE), ""),
    (re.compile(r"\(\s*(?:S|SWAS|SAW|PBUH)\s*\)", re.IGNORECASE), "ﷺ"),
    (re.compile(r"\(\s*SWT\s*\)", re.IGNORECASE), ""),
    (re.compile(r"\b(?:sal|sall)\s*Alla?ahu?\s+alayhi\s+wa\s+sallam\b", re.IGNORECASE), "ﷺ"),
    (re.compile(r"\bAllaah\b", re.IGNORECASE), "Allah"),
    (re.compile(r"\bof of\b", re.IGNORECASE), "of"),
    (re.compile(r"\bbProphet\b", re.IGNORECASE), "Prophet"),
    (re.compile(r"\bsiad\b", re.IGNORECASE), "said"),
    (re.compile(r"\brecilte\b", re.IGNORECASE), "recite"),
    (re.compile(r"\btho month\b", re.IGNORECASE), "the month"),
    (re.compile(r"\bThos\b", re.IGNORECASE), "This"),
    (re.compile(r"\bHe sadi\b", re.IGNORECASE), "He said"),
    (re.compile(r"\bsIept\b"), "slept"),
    (re.compile(r"\bdecions\b", re.IGNORECASE), "decisions"),
    (re.compile(r"\bwithness\b", re.IGNORECASE), "witness"),
    (re.compile(r"\bbeter\b", re.IGNORECASE), "better"),
    (re.compile(r"\bthingq\b", re.IGNORECASE), "things"),
    (re.compile(r"\bExated\b", re.IGNORECASE), "Exalted"),
    (re.compile(r"\bpleated with\b", re.IGNORECASE), "pleased with"),
    (re.compile(r"\bcertainity\b", re.IGNORECASE), "certainty"),
    (re.compile(r"\bwoald\b", re.IGNORECASE), "would"),
    (re.compile(r"\bMessngger\b", re.IGNORECASE), "Messenger"),
    (re.compile(r"\bMessnger\b", re.IGNORECASE), "Messenger"),
    (re.compile(r"\bangles attended\b", re.IGNORECASE), "angels attended"),
    (re.compile(r"\bAllahu--Akbar\b", re.IGNORECASE), "Allahu Akbar"),
    (re.compile(r"\bif he one of\b", re.IGNORECASE), "if he is one of"),
    (re.compile(r"\bHe Is\b"), "He is"),
    (re.compile(r"\bthe Prophet ﷺ said\.\s+(?=Then|So|And)\b", re.IGNORECASE), "the Prophet ﷺ said: "),
    (re.compile(r"\bthe Prophet ﷺ:\s*(?=['\"“])", re.IGNORECASE), "the Prophet ﷺ said: "),
    (re.compile(r"\bApostle of Allaah\b", re.IGNORECASE), "the Messenger of Allah"),
    (re.compile(r"\bApostle of Allah\b", re.IGNORECASE), "the Messenger of Allah"),
    (re.compile(r"\b(?:the\s+)?Apostle\s+ﷺ", re.IGNORECASE), "the Messenger of Allah ﷺ"),
    (re.compile(r"\bHis Apostle\b", re.IGNORECASE), "His Messenger"),
    (re.compile(r"\bthe Apostle\b", re.IGNORECASE), "the Messenger"),
    (re.compile(r"\bApostle\b", re.IGNORECASE), "Messenger"),
    (re.compile(r"\bapostles\b", re.IGNORECASE), "messengers"),
    (re.compile(r"\bapostle\b", re.IGNORECASE), "messenger"),
    (re.compile(r"\(\s*pbuh\s*\)", re.IGNORECASE), "ﷺ"),
    (re.compile(r"\bpbuh\b", re.IGNORECASE), "ﷺ"),
    (re.compile(r"\(\s*(?:saas|saws|s\.a\.w\.s?)\s*\)", re.IGNORECASE), "ﷺ"),
    (re.compile(r"\bindicaed\b", re.IGNORECASE), "indicated"),
    (re.compile(r"\bI n the dream\b", re.IGNORECASE), "In the dream"),
    (re.compile(r"\bthe prophet\b", re.IGNORECASE), "the Prophet"),
    (re.compile(r"the Prophet\s*\(ﷺ\)", re.IGNORECASE), "the Prophet ﷺ"),
    (re.compile(r"\(\s*\{?\s*ﷺ\s*\}?\s*\)"), "ﷺ"),
    (re.compile(r"\(peace be upon him\)", re.IGNORECASE), "ﷺ"),
    (re.compile(r"\(way peace be upon him\)", re.IGNORECASE), "ﷺ"),
    (re.compile(r"\bpeace be upon him\b", re.IGNORECASE), "ﷺ"),
    (re.compile(r"\bthe Prophet\.\s*(?=said|says|replied|asked|commanded|forbade)\b", re.IGNORECASE), "the Prophet ﷺ "),
    (re.compile(r"\(\s*Muhammad,\s*may\s+ﷺ\s*\)"), "(Muhammad ﷺ)"),
    (re.compile(r"\bmay\s+ﷺ\s*\)?"), "ﷺ"),
    (re.compile(r"\b(?:the\s+)?Messenger of\s+\(?\s*ﷺ\s*\)?"), "the Messenger of Allah ﷺ"),
    (re.compile(r"\((?:s\.?\s*a\.?\s*w\.?|saw)\)", re.IGNORECASE), "ﷺ"),
    (re.compile(r"\s*ﷺ\s*", re.IGNORECASE), " ﷺ "),
]



def categorize(text: str) -> list[str]:
    low = text.lower()
    scores: dict[str, float] = {}
    for category, pattern in CATEGORY_PATTERNS.items():
        matches = {
            match.group(0).lower()
            for match in re.finditer(pattern, low, flags=re.IGNORECASE)
        }
        if matches:
            scores[category] = len(matches) * CATEGORY_WEIGHT[category]

    if not scores:
        return ["FAITH"]

    ranked = sorted(
        scores.items(),
        key=lambda item: (-item[1], CATEGORY_ORDER.index(item[0])),
    )
    categories = [ranked[0][0]]
    for category, score in ranked[1:]:
        if category == "FAITH" and score < 1.2:
            continue
        if score < 0.9:
            continue
        categories.append(category)
        if len(categories) == 3:
            break
    return categories or ["FAITH"]



def grade_is_authentic(grades) -> bool:
    if not grades:
        return False
    joined = " | ".join(str(grade.get("grade", "")) for grade in grades).lower()
    weak_terms = (
        "daif", "da'if", "weak", "mawdu", "munkar", "shadh",
        "mauquf", "muquf", "maqtu", "matruk", "fabricat",
    )
    if any(term in joined for term in weak_terms):
        return False
    return ("sahih" in joined) or ("hasan" in joined)
# ---------------------------------------------------------------------------
# Dataset loading
# ---------------------------------------------------------------------------

SOURCES = [
    ("bukhari", "Sahih al-Bukhari", False, "Sahih al-Bukhari - English translation"),
    ("muslim", "Sahih Muslim", False, "Sahih Muslim - English translation"),
    ("riyad", "Riyad as-Salihin", False, "Riyad as-Salihin - English translation"),
    ("abudawud", "Sunan Abu Dawud", True, "Sunan Abu Dawud - English translation (Sahih/Hasan only)"),
    ("tirmidhi", "Jami at-Tirmidhi", True, "Jami at-Tirmidhi - English translation (Sahih/Hasan only)"),
    ("nasai", "Sunan an-Nasa'i", True, "Sunan an-Nasa'i - English translation (Sahih/Hasan only)"),
    ("ibnmajah", "Sunan Ibn Majah", True, "Sunan Ibn Majah - English translation (Sahih/Hasan only)"),
    ("malik", "Muwatta Malik", True, "Muwatta Malik - English translation (Sahih/Hasan only)"),
]


def load_records(source_dir: Path) -> list[dict]:
    """Load every source narration with its book, chapter and grade metadata."""
    records: list[dict] = []
    for stem, label, graded, _ in SOURCES:
        path = source_dir / f"{stem}.json"
        if not path.exists():
            raise SystemExit(f"Missing source file: {path}")
        data = json.loads(path.read_text(encoding="utf-8"))
        if "hadiths" not in data:
            raise SystemExit(f"Unsupported hadith file: {path}")

        if stem == "riyad":
            chapters = {c["id"]: c.get("english", "") for c in data.get("chapters", [])}
            for item in data["hadiths"]:
                raw = (item.get("english") or {}).get("text", "")
                number = item.get("idInBook") or item.get("id")
                chapter = item.get("chapterId")
                records.append(
                    {
                        "collection": label,
                        "number": str(number),
                        "book": chapter,
                        "section": chapters.get(chapter, ""),
                        "raw": raw,
                        "grades": None,
                    }
                )
            continue

        sections = (data.get("metadata") or {}).get("sections") or {}
        for item in data["hadiths"]:
            raw = item.get("text", "")
            number = item.get("hadithnumber") or item.get("id")
            ref = item.get("reference")
            if isinstance(ref, str):
                try:
                    ref = json.loads(ref)
                except json.JSONDecodeError:
                    ref = {}
            book = (ref or {}).get("book")
            section = sections.get(str(book), "") if isinstance(sections, dict) else ""
            records.append(
                {
                    "collection": label,
                    "number": str(number),
                    "book": book,
                    "section": section,
                    "raw": raw,
                    "grades": (item.get("grades") or None) if graded else None,
                }
            )
    return records


# ---------------------------------------------------------------------------
# Editorial selection
# ---------------------------------------------------------------------------

# Every narration below was read against its source text, translation and
# grade. The reflection gate is still run over the full corpus so the
# allowlist can never admit an item that fails safety, length or attribution
# checks.
EDITORIAL_ALLOWLIST = {
    "Sahih al-Bukhari": [
        "1", "2457", "5028", "5642", "5645", "6012", "6114", "6145", "6168",
        "6290", "6351", "6464", "6490", "7376", "7453",
    ],
    "Sahih Muslim": [
        "169", "6514", "6524", "6534", "6543", "6577", "6828", "6846", "7477",
    ],
    "Riyad as-Salihin": [
        "315", "697", "702", "703", "705", "706", "707", "786", "837", "839",
        "848", "849", "868", "890", "892", "895", "898", "1055", "1192",
        "1194", "1244", "1256", "1278", "1283", "1284", "1314", "1321",
        "1325", "1338", "1350", "1361", "1362", "1457", "1479", "1489",
        "1510", "1525", "1600", "1624", "1658", "1695", "1728", "1732",
        "1738", "1750", "1755", "1760", "1772", "1795", "1806", "1812",
        "1813", "1818", "1842", "1846", "1855",
    ],
    "Sunan Abu Dawud": [
        "3643", "3660", "4682", "4807", "4835", "4862", "4868", "4880",
        "4918", "4943", "4990", "5128",
    ],
    "Jami at-Tirmidhi": [
        "1928", "1938", "1944", "1954", "1958", "2013", "2378", "2399", "3538",
    ],
    "Sunan an-Nasa'i": ["4995", "5006", "5017", "5021"],
    "Sunan Ibn Majah": ["3843", "3865"],
    "Muwatta Malik": ["498", "1640", "1647"],
}

NOTE = (
    "Curated selection of authentic, reflective narrations. "
    "Translations are provided for reflection. Verify religious rulings "
    "with a qualified scholar."
)


def norm_text(text: str) -> str:
    return re.sub(r"[^a-z0-9 ]+", " ", text.lower()).strip()


def has_broken_punctuation(text: str) -> bool:
    return (
        text.count('"') % 2 != 0
        or text.count("(") != text.count(")")
        or text.count("“") != text.count("”")
        or text.count("‘") != text.count("’")
    )


def select_hadiths(source_dir: Path) -> tuple[list[dict], collections.Counter]:
    records = load_records(source_dir)
    reasons: collections.Counter = collections.Counter()
    pool: dict[tuple[str, str], dict] = {}

    for record in records:
        if record["grades"] is not None and not grade_is_authentic(record["grades"]):
            reasons["grade"] += 1
            continue
        if record["book"] not in WHITELIST.get(record["collection"], set()):
            reasons["section"] += 1
            continue
        text = polish(clean_hadith(record["raw"]))
        ok, why = gate(text, record["collection"], record["book"], record["section"])
        if not ok:
            reasons[why] += 1
            continue
        key = (record["collection"], record["number"])
        if key in pool:
            reasons["duplicate_key"] += 1
            continue
        pool[key] = dict(record, text=text)

    print(f"Loaded {len(records)} narrations from {len(SOURCES)} collections.")
    print(f"Reflection gate passed: {len(pool)} narrations.")
    print("Gate rejections:", dict(reasons.most_common(15)))

    selected: list[dict] = []
    missing: list[str] = []
    for collection, numbers in EDITORIAL_ALLOWLIST.items():
        for number in numbers:
            item = pool.get((collection, str(number)))
            if item is None:
                missing.append(f"{collection} - {number}")
            else:
                selected.append(item)
    if missing:
        raise SystemExit(
            "Allowlisted narrations missing or rejected by the reflection gate: "
            + ", ".join(missing)
        )

    seen_keys: set[tuple[str, str]] = set()
    for item in selected:
        key = (item["collection"], item["number"])
        if key in seen_keys:
            raise SystemExit(f"Duplicate allowlist key: {item['collection']} - {item['number']}")
        seen_keys.add(key)
        if not (45 <= len(item["text"]) <= 360):
            raise SystemExit(
                f"Narration length out of range ({len(item['text'])}): "
                f"{item['collection']} - {item['number']}"
            )
        if has_broken_punctuation(item["text"]):
            raise SystemExit(
                f"Unbalanced punctuation: {item['collection']} - {item['number']}: {item['text']}"
            )
        if "  " in item["text"]:
            raise SystemExit(
                f"Double space: {item['collection']} - {item['number']}: {item['text']}"
            )

    for index, first in enumerate(selected):
        first_tokens = set(norm_text(first["text"]).split())
        for second in selected[index + 1:]:
            second_tokens = set(norm_text(second["text"]).split())
            overlap = len(first_tokens & second_tokens) / max(1, len(first_tokens | second_tokens))
            if first["text"] == second["text"] or overlap >= 0.55:
                raise SystemExit(
                    "Near-duplicate narrations selected: "
                    f"{first['collection']} - {first['number']} / "
                    f"{second['collection']} - {second['number']}"
                )
    return selected, reasons


def build(source_dir: Path, output_path: Path) -> int:
    selected, _ = select_hadiths(source_dir)

    selected.sort(
        key=lambda item: (
            CATEGORY_ORDER.index(categorize(item["text"])[0]),
            item["text"].lower(),
        )
    )
    hadiths = []
    for index, item in enumerate(selected, start=1):
        # Apply plain-language override if available
        override_key = (item["collection"], item["number"])
        if override_key in HADITH_OVERRIDES:
            final_text = HADITH_OVERRIDES[override_key]
        else:
            final_text = plain_rewrite(item["text"])
        hadiths.append(
            {
                "text": final_text,
                "author": "Prophet Muhammad ﷺ",
                "source": f"{item['collection']} - {item['number']}",
                "categories": categorize(final_text),
                "featured": True,
                "id": f"h{index:05d}",
            }
        )

    payload = {
        "version": 4,
        "generated": "2026-12-17",
        "count": len(hadiths),
        "language": "en",
        "sources": [source_label for _, _, _, source_label in SOURCES],
        "note": NOTE,
        "hadiths": hadiths,
    }
    output_path.parent.mkdir(parents=True, exist_ok=True)
    output_path.write_text(
        json.dumps(payload, ensure_ascii=False, separators=(",", ":")),
        encoding="utf-8",
    )

    counts: collections.Counter = collections.Counter()
    for item in hadiths:
        for category in item["categories"]:
            counts[category] += 1
    print("\nFinal hadith count:", len(hadiths), "(all featured; no archive padding)")
    print("Sources:", dict(collections.Counter(item["source"].split(" - ")[0] for item in hadiths)))
    print("Primary category counts:")
    for category in CATEGORY_ORDER:
        print(f"  {category:10} {sum(1 for item in hadiths if item['categories'][0] == category)}")
    print("Output:", output_path, f"({output_path.stat().st_size / 1024:.1f} KB)")
    return len(hadiths)


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument(
        "--source-dir",
        type=Path,
        default=Path("hadith_sources"),
        help="Directory containing bukhari.json, muslim.json, riyad.json and the Sunan files.",
    )
    parser.add_argument(
        "--out",
        type=Path,
        default=Path("app/src/main/assets/hadiths.json"),
        help="Output asset path.",
    )
    args = parser.parse_args()
    build(args.source_dir, args.out)


if __name__ == "__main__":
    main()
