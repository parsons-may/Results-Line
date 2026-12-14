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

    @Test
    void emergencyMessageIsTheApprovedWording() {
        assertThat(SafetyScreen.EMERGENCY_MESSAGE)
                .isEqualTo("This may be an emergency. Please hang up and call 911 now.");
    }
}
