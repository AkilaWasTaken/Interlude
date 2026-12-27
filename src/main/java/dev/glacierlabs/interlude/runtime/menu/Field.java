package dev.glacierlabs.interlude.runtime.menu;

import io.papermc.paper.dialog.DialogResponseView;

import java.math.BigDecimal;
import java.util.Map;

public record Field(String id, Type type, String label, String initial, boolean required, boolean oneWord,
                    int maxLength, int lines, float min, float max, float step, Map<String, String> options,
                    String checked, String unchecked) {
    public enum Type { TEXT, CHOICE, SLIDER, TOGGLE }

    public record Answer(String value, String problem) {
        static Answer ok(String value) {
            return new Answer(value, null);
        }

        static Answer bad(String problem) {
            return new Answer("", problem);
        }
    }

    public String typed(DialogResponseView response) {
        Object raw = raw(response);
        return raw == null ? initial : raw.toString();
    }

    public Answer read(DialogResponseView response) {
        return check(raw(response));
    }

    private Object raw(DialogResponseView response) {
        if (response == null) {
            return null;
        }
        return switch (type) {
            case TEXT, CHOICE -> response.getText(id);
            case SLIDER -> response.getFloat(id);
            case TOGGLE -> response.getBoolean(id);
        };
    }

    Answer check(Object raw) {
        return switch (type) {
            case TEXT -> text(raw instanceof String typed ? typed : "");
            case CHOICE -> raw instanceof String picked && options.containsKey(picked)
                    ? Answer.ok(picked) : Answer.bad("form.invalid");
            case SLIDER -> raw instanceof Float number && number >= min && number <= max
                    ? Answer.ok(number(number)) : Answer.bad("form.invalid");
            case TOGGLE -> raw instanceof Boolean on
                    ? Answer.ok(on ? checked : unchecked) : Answer.bad("form.invalid");
        };
    }

    private Answer text(String typed) {
        if (typed.length() > maxLength) {
            return Answer.bad("form.invalid");
        }
        String clean = typed.replaceAll("[\\p{Cntrl}\\p{Zl}\\p{Zp}]+", " ").replace("\u00A7", "").trim();
        if (clean.isEmpty()) {
            return required ? Answer.bad("form.required") : Answer.ok("");
        }
        if (oneWord && !clean.matches("[^\\s\\p{Z}@]+")) {
            return Answer.bad("form.one-word");
        }
        return Answer.ok(clean);
    }

    static String number(float value) {
        return new BigDecimal(Float.toString(value)).stripTrailingZeros().toPlainString();
    }
}
