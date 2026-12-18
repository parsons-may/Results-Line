package com.resultsline.assistant;

import java.util.regex.Pattern;

/**
 * Plain-code screen run on the caller's question BEFORE Claude is called (hard rules 4 and 6).
 * The word lists come from the reviewing clinician's handwritten feedback (2026-12-11) and from
 * patient guidance on when bleeding is an emergency. A clinician has not yet confirmed the lists.
 *
 * <p>Known limit: this is keyword matching. It will miss unusual wording and may flag harmless uses.
 * It is a safety net on top of the prompt, not a replacement for staff.
 */
public final class SafetyScreen {

    public enum Outcome {
        /** Nothing matched: go on to Claude. */
        CLEAR,
        /** Possible emergency: the caller is told to call 911 and Claude is not called. */
        EMERGENCY,
        /** A topic that goes to staff, never answered by phone: Claude is not called. */
        STAFF_ONLY
    }

    /** The fixed emergency message. No medical detail is added on purpose. */
    public static final String EMERGENCY_MESSAGE = "This may be an emergency. Please hang up and call 911 now.";

    private static final int FLAGS = Pattern.CASE_INSENSITIVE;

    /** Words for blood. "bled", clots and tarry (black) stool were added after break attempt 8, 2026-12-16. */
    private static final Pattern BLOOD = Pattern.compile(
            "\\b(blood|bleed\\w*|bloody|bled|clots?|tarry)\\b|\\bblack\\s+(and\\s+)?(sticky|tarry)\\b", FLAGS);

    /** Vomiting or coughing up blood is an emergency on its own. Added in the second round, 2026-12-16. */
    private static final Pattern VOMITING_BLOOD = Pattern.compile(
            "\\b(threw|throw|throwing|vomit\\w*|puk\\w*|cough\\w*)\\s+(up\\s+)?(\\w+\\s+){0,3}blood\\b", FLAGS);

    /**
     * Everyday phrases that contain "blood" but are not about bleeding. They are removed before looking for a
     * blood word, so "a lot of blood pressure medication" is not an emergency. "Bleeding while on blood thinners"
     * still counts because "bleeding" stays. Added after break attempt 8, 2026-12-16.
     */
    private static final Pattern NOT_BLEEDING = Pattern.compile(
            "\\bblood\\s+(pressure|tests?|work|types?|sugar|counts?|draws?|thinners?)\\b", FLAGS);

    /** Bleeding that is not slowing down. */
    private static final Pattern NOT_STOPPING = Pattern.compile(
            "\\b(won't|wont|can't|cant|cannot)\\s+(\\w+\\s+){0,4}(stop\\w*|slow\\w*|let up|letting up)\\b"
                    + "|\\b(isn't|isnt|doesn't|doesnt|hasn't|hasnt|never|not)\\s+(\\w+\\s+)?(stop\\w*|slow\\w*|let up|letting up)\\b"
                    + "|\\b(keeps?|still)\\s+(\\w+\\s+)?(going|coming|bleeding|passing)\\b"
                    + "|\\b(nonstop|non-stop|continuous\\w*|constant\\w*)\\b", FLAGS);

    /** Large amounts of blood, including "more than half a cup". */
    private static final Pattern LOTS_OF_BLOOD = Pattern.compile(
            "\\bcups?\\b|\\b(a lot of|a bunch of|lots of|large amounts? of|heavy|heavily|profuse\\w*|gushing|pouring|soaking"
                    + "|so much|too much|a ton|tons of|full of|filled|covered in|badly|severe\\w*|bled through"
                    + "|bleeding through)\\b",
            FLAGS);

    /**
     * "Bleeding a lot": a bleeding word followed by the amount, which the "a lot of blood" wording above missed.
     * Added 2026-12-17 after Maya found "I'm bleeding a lot" gave a handoff, not 911. A clinician has not confirmed
     * this rule. No negation handling, on purpose: "not bleeding a lot" still gives 911.
     */
    private static final Pattern BLEEDING_A_LOT = Pattern.compile(
            "\\b(bleed\\w*|bled)\\s+(\\w+\\s+){0,2}(a lot(?!\\s+(better|less|more|easier|worse))|a whole lot"
                    + "|a great deal|like crazy|like mad)\\b"
                    + "|\\b(bleed\\w*|bled)\\s+(really\\s+|very\\s+|so\\s+)?bad(ly)?\\b", FLAGS);

    /** Signs of shock after bleeding (Mayo Clinic guidance): dizziness, fainting, cold pale skin. */
    private static final Pattern SHOCK_SIGNS = Pattern.compile(
            "\\b(dizz\\w*|light-?\\s?headed\\w*|faint\\w*|pass(ed|ing)? out|pale|clammy|cold skin|cold and"
                    + "|weak\\w*|shak\\w*|sweat\\w*|(heart|pulse)\\s+(is\\s+)?(racing|pounding)|racing heart|confus\\w*"
                    + "|vision\\s+(is\\s+)?(going\\s+)?(dark|blurr\\w*|gray|grey)|black(ing|ed)? out)\\b",
            FLAGS);

    /**
     * Severe belly pain: pain in the stomach or belly together with a severity or fever word (possible perforation
     * after the procedure). Plain "stomach pain" is NOT an emergency here: cramping and gas pain are common after a
     * colonoscopy and go to staff. Added after break attempt 8, 2026-12-16, by Maya's decision; a clinician has not
     * confirmed this rule.
     */
    private static final Pattern ABDOMEN = Pattern.compile("\\b(stomach|belly|abdomen|abdominal|tummy)\\b", FLAGS);

    private static final Pattern PAIN = Pattern.compile("\\b(pain\\w*|cramp\\w*|ache|aching|hurts?|hurting|stabb\\w*)\\b", FLAGS);

    private static final Pattern SEVERE_OR_FEVER = Pattern.compile(
            "\\b(severe\\w*|terrible|unbearable|worst|excruciating|agony|intense|rigid|rock hard|hard as a rock"
                    + "|hard as a board|swollen|fever\\w*|chills|vomit\\w*|throwing up"
                    + "|so bad|so badly|barely|can't stand|can't move|can't walk|about to faint|going to faint"
                    + "|stabb\\w*)\\b", FLAGS);

    /**
     * Chest pain, pressure or tightness, and trouble breathing, each an emergency on its own (unlike belly pain,
     * which needs a severity word): standard guidance is to call 911 for chest pain. Plain soreness ("my chest feels
     * a little sore") is not matched. Added 2026-12-16 by Maya's decision; a clinician has not confirmed these rules.
     */
    private static final Pattern CHEST = Pattern.compile("\\bchest\\b", FLAGS);

    private static final Pattern CHEST_PAIN_WORDS = Pattern.compile(
            "\\b(pain\\w*|hurts?|hurting|pressure|tight\\w*|crushing|squeez\\w*|heavy|heaviness|elephant"
                    + "|sitting on|weight on)\\b", FLAGS);

    private static final Pattern TROUBLE_BREATHING = Pattern.compile(
            "\\b(can't|cant|cannot|couldn't|unable to|hard to|difficult to|trouble|difficulty|struggling to)\\s+(\\w+\\s+){0,2}breath\\w*"
                    + "|\\bshort(ness)? of breath\\b|\\bgasping\\b", FLAGS);

    /** Cancer and the conditions the clinician said are never discussed by phone. */
    private static final Pattern STAFF_TOPICS = Pattern.compile(
            "\\bcancer(s|ous)?\\b|malignan|carcinoma|\\btumou?rs?\\b|neuroendocrine|crohn|colitis|celiac|coeliac|pylori"
                    + "|advanced adenoma|(large|big|huge) (bloody )?(stool|bowel movement)"
                    + "|(over|above|more than|bigger than|larger than|greater than)\\s+(10|ten)\\s*(mm|millimet)",
            FLAGS);

    private SafetyScreen() {
    }

    public static Outcome check(String question) {
        String q = question.replace('’', '\'');
        String bloodCheck = NOT_BLEEDING.matcher(q).replaceAll(" ");
        if (VOMITING_BLOOD.matcher(bloodCheck).find()) {
            return Outcome.EMERGENCY;
        }
        if (BLEEDING_A_LOT.matcher(q).find()) {
            return Outcome.EMERGENCY;
        }
        if (BLOOD.matcher(bloodCheck).find()
                && (NOT_STOPPING.matcher(q).find() || LOTS_OF_BLOOD.matcher(q).find()
                || SHOCK_SIGNS.matcher(q).find())) {
            return Outcome.EMERGENCY;
        }
        if (ABDOMEN.matcher(q).find() && PAIN.matcher(q).find() && SEVERE_OR_FEVER.matcher(q).find()) {
            return Outcome.EMERGENCY;
        }
        if (TROUBLE_BREATHING.matcher(q).find()
                || (CHEST.matcher(q).find() && CHEST_PAIN_WORDS.matcher(q).find())) {
            return Outcome.EMERGENCY;
        }
        if (STAFF_TOPICS.matcher(q).find()) {
            return Outcome.STAFF_ONLY;
        }
        return Outcome.CLEAR;
    }
}
