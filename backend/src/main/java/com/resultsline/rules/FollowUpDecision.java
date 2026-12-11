package com.resultsline.rules;

/** What the rule engine decided: an interval (possibly a range) with its guideline row, or no interval. */
public sealed interface FollowUpDecision {

    /** A follow-up interval from one guideline row. */
    record Interval(int minMonths, int maxMonths, String ruleId, String strength) implements FollowUpDecision {

        /** Plain wording, for example "7 to 10 years", "3 years", "1 year" or "6 months". */
        public String text() {
            if (minMonths == maxMonths) {
                return format(minMonths);
            }
            boolean wholeYears = minMonths % 12 == 0 && maxMonths % 12 == 0;
            String low = wholeYears ? String.valueOf(minMonths / 12) : String.valueOf(minMonths);
            return low + " to " + format(maxMonths);
        }

        private static String format(int months) {
            if (months % 12 == 0) {
                int years = months / 12;
                return years == 1 ? "1 year" : years + " years";
            }
            return months + " months";
        }
    }

    /** The rules give no interval. The assistant must not state one; the call goes to staff. */
    record NoInterval(String reason) implements FollowUpDecision {
    }
}
