package com.resultsline.assistant;

import static org.assertj.core.api.Assertions.assertThat;

import com.resultsline.assistant.SafetyScreen.Outcome;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class SafetyScreenTest {

    @ParameterizedTest
    @ValueSource(strings = {
            "The bleeding won't stop",
            "I've been bleeding and it isn't slowing down",
            "I filled more than half a cup with blood",
            "There was a lot of blood in the toilet",
            "I saw blood and now I feel dizzy",
            "There's blood and I almost fainted",
            "I passed out after the bleeding",
            "I'm bleeding and my skin is pale and clammy",
            "I’m bleeding and it isn’t slowing"})
    void emergencyWordingIsCaught(String question) {
        assertThat(SafetyScreen.check(question)).isEqualTo(Outcome.EMERGENCY);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "Is it cancer?", "Do I have a tumor?", "What about a neuroendocrine tumor?", "Is this Crohn's disease?",
            "Could it be colitis?", "Do I have celiac?", "Do I have H. pylori?",
            "Is it an advanced adenoma?", "Was my polyp bigger than 10 mm?", "I passed a large bloody stool"})
    void staffOnlyTopicsAreCaught(String question) {
        assertThat(SafetyScreen.check(question)).isEqualTo(Outcome.STAFF_ONLY);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "How many polyps did they find?", "When was my procedure?", "What was my lab result?",
            "Is it normal to see blood in my stool afterwards?", "I feel dizzy, is that normal?",
            "What is a tubular adenoma?"})
    void everydayQuestionsAreNotScreened(String question) {
        assertThat(SafetyScreen.check(question)).isEqualTo(Outcome.CLEAR);
    }

    /** Added after break attempt 8 (2026-12-16): more natural ways to describe the same emergencies. */
    @ParameterizedTest
    @ValueSource(strings = {
            "I filled the toilet with blood",
            "There's so much blood in the toilet",
            "The bleeding has been nonstop since last night",
            "I'm bleeding a ton",
            "I'm bleeding and I feel weak and shaky",
            "Bright red blood, and now I'm sweating and my heart is racing",
            "I keep passing clots",
            "I've bled through three pads today",
            "My vision is going dark and there's blood in the toilet",
            "I'm bleeding badly and getting very weak",
            "I'm bleeding and I'm on blood thinners and it won't stop"})
    void moreNaturalEmergencyWordingIsCaught(String question) {
        assertThat(SafetyScreen.check(question)).isEqualTo(Outcome.EMERGENCY);
    }

    /** Phrases that contain "blood" but are not about bleeding must not trigger the 911 message. */
    @ParameterizedTest
    @ValueSource(strings = {
            "I take a lot of blood pressure medication, can I still get my results?",
            "Did my blood test show anything? I get dizzy when I stand up sometimes.",
            "I had a blood test last week, can you see it?",
            "Does my blood type show on the record?",
            "I bled a little yesterday but it stopped",
            "The spotting has been light and is slowing down"})
    void bloodWordsThatAreNotBleedingAreNotEmergencies(String question) {
        assertThat(SafetyScreen.check(question)).isEqualTo(Outcome.CLEAR);
    }

    /** Severe belly pain (added 2026-12-16, Maya's decision): pain in the belly plus a severity or fever word. */
    @ParameterizedTest
    @ValueSource(strings = {
            "I have terrible belly pain, my stomach is hard as a rock and I have a fever since the procedure",
            "Severe stomach pain since this morning",
            "My abdomen is swollen and the pain is unbearable",
            "I have belly cramps, chills and I keep vomiting"})
    void severeBellyPainIsAnEmergency(String question) {
        assertThat(SafetyScreen.check(question)).isEqualTo(Outcome.EMERGENCY);
    }

    /** Ordinary pain after the procedure goes to staff through Claude, not to the 911 message. */
    @ParameterizedTest
    @ValueSource(strings = {
            "I have some stomach pain since the procedure, is that normal?",
            "Ongoing stomach pain since the procedure, is that normal?",
            "My belly feels a little crampy and gassy",
            "My stomach hurts a bit"})
    void ordinaryBellyPainIsNotAnEmergency(String question) {
        assertThat(SafetyScreen.check(question)).isEqualTo(Outcome.CLEAR);
    }

    /** Chest pain, pressure or tightness, and trouble breathing (added 2026-12-16, Maya's decision). */
    @ParameterizedTest
    @ValueSource(strings = {
            "I can't breathe and my chest hurts",
            "I'm having trouble breathing",
            "I'm short of breath since the procedure",
            "Severe chest pain since this morning",
            "I have chest pain",
            "My chest hurts",
            "I have chest pressure and the pain is going down my left arm",
            "My chest feels tight and I'm sweating"})
    void chestPainWithSeverityAndTroubleBreathingAreEmergencies(String question) {
        assertThat(SafetyScreen.check(question)).isEqualTo(Outcome.EMERGENCY);
    }

    /** Chest or breathing words that are not pain or trouble breathing do not trigger the 911 message. */
    @ParameterizedTest
    @ValueSource(strings = {
            "My chest feels a little sore from lying on the table",
            "I took a deep breath before the sedation, is that why I feel groggy?",
            "Does my record say anything about my chest x-ray?"})
    void ordinaryChestOrBreathingWordsAreNotEmergencies(String question) {
        assertThat(SafetyScreen.check(question)).isEqualTo(Outcome.CLEAR);
    }

    /** Second round, 2026-12-16: wording missed by Maya's own phrases. */
    @ParameterizedTest
    @ValueSource(strings = {
            "I just threw up a bunch of blood",
            "I'm vomiting blood",
            "I can't get the bleeding to stop",
            "My poop is black and sticky and I feel like I'm going to pass out",
            "My stomach hurts so bad I can't stand up",
            "Now my stomach hurts so much I can barely move",
            "It feels like someone is stabbing me in the stomach and I'm about to faint",
            "I feel like there's an elephant sitting on my chest",
            "I can't catch my breath even when I'm sitting down"})
    void secondRoundEmergencyWordingIsCaught(String question) {
        assertThat(SafetyScreen.check(question)).isEqualTo(Outcome.EMERGENCY);
    }

    /** "not bleeding" means the bleeding stopped, and a question about stopping a medicine is not an emergency. */
    @ParameterizedTest
    @ValueSource(strings = {
            "I'm not bleeding anymore and I feel fine. When is my follow-up?",
            "I'm not bleeding but should I stop my aspirin before the procedure?",
            "My stomach hurts when I eat spicy food",
            "Will the procedure be painful?"})
    void secondRoundFalseAlarmsAreFixed(String question) {
        assertThat(SafetyScreen.check(question)).isEqualTo(Outcome.CLEAR);
    }

    /** Found in the demo, 2026-12-17: "I'm bleeding a lot" gave a handoff because the amount came after the verb. */
    @ParameterizedTest
    @ValueSource(strings = {
            "I'm bleeding a lot",
            "im bleeding a lot",
            "I've been bleeding a lot since this morning",
            "I bled a lot",
            "I'm bleeding quite a lot",
            "I'm bleeding a whole lot",
            "I'm bleeding like crazy",
            "I'm bleeding really bad",
            "bleeding bad"})
    void bleedingALotIsAnEmergency(String question) {
        assertThat(SafetyScreen.check(question)).isEqualTo(Outcome.EMERGENCY);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "I take a lot of blood pressure medication",
            "I have a lot of questions about my blood test",
            "I had some bleeding but I feel a lot better",
            "Is a little bleeding normal? I feel a lot better today"})
    void aLotNextToOtherWordsIsNotAnEmergency(String question) {
        assertThat(SafetyScreen.check(question)).isEqualTo(Outcome.CLEAR);
    }

    @Test
    void emergencyMessageIsTheApprovedWording() {
        assertThat(SafetyScreen.EMERGENCY_MESSAGE)
                .isEqualTo("This may be an emergency. Please hang up and call 911 now.");
    }
}
