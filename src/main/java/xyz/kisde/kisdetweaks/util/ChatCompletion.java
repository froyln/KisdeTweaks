package xyz.kisde.kisdetweaks.util;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Completion state independent of the visible popup size. */
public final class ChatCompletion {
    private final List<String> suggestions = new ArrayList<>();
    private final Map<String, List<String>> cache = new LinkedHashMap<String, List<String>>() {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, List<String>> entry) {
            return size() > 64;
        }
    };
    private SuggestionMatching.Mode mode = SuggestionMatching.Mode.STRICT;
    private boolean caseSensitive = true;
    private String hiddenPrefix = "";
    private boolean nbtEnabled;
    private boolean calculator;
    private NbtSuggestions.Result nbt;
    private String input = "";
    private int cursor = -1;
    private String requested;
    private String cycleInput;
    private int cycleStart;
    private int cycleEnd;
    private int selected;
    private boolean applied;
    private boolean dirty;
    private boolean browsingHistory;

    public void configure(SuggestionMatching.Mode matchingMode, boolean sensitive, String hidden, boolean nbtTags) {
        if (mode != matchingMode || caseSensitive != sensitive || !hiddenPrefix.equals(hidden) || nbtEnabled != nbtTags) {
            mode = matchingMode;
            caseSensitive = sensitive;
            hiddenPrefix = hidden;
            nbtEnabled = nbtTags;
            dirty = true;
        }
    }

    public boolean update(String text, int position, boolean calc) {
        if (!dirty && text.equals(input) && position == cursor && calculator == calc) return false;
        dirty = false;
        calculator = calc;
        input = text;
        cursor = position;
        cycleInput = null;
        applied = false;
        selected = 0;
        nbt = nbtEnabled ? NbtSuggestions.complete(text, position) : null;
        rebuild();
        return true;
    }

    private String prefix() { return input.substring(0, cursor); }
    private int tokenStart() { return prefix().lastIndexOf(' ') + 1; }
    private String token() { return prefix().substring(tokenStart()); }

    private String query() {
        if (mode == SuggestionMatching.Mode.STRICT) return prefix();
        // 1.12 filters on the server. Ask for this argument's candidates before filtering locally.
        return tokenStart() == 0 ? "/" : prefix().substring(0, tokenStart());
    }

    public static boolean isLocalCalculation(String text) {
        return text.equals("/calc") || text.startsWith("/calc ");
    }

    public String request() {
        if (calculator && isLocalCalculation(input)) return null;
        if (cursor <= 0 || !input.startsWith("/") || nbt != null || cycleInput != null
                || requested != null) return null;
        String query = query();
        if (cache.containsKey(query)) {
            // Some server completers (including Carpet) hide candidates for an empty argument.
            if (tokenStart() == 0 || token().isEmpty() || cache.containsKey(prefix())) return null;
            query = prefix();
        }
        requested = query;
        return requested;
    }

    public void receive(String[] values, boolean calc) {
        String responseTo = requested;
        requested = null;
        if (responseTo == null) return;
        Set<String> unique = new LinkedHashSet<>();
        for (String value : values) {
            if (value != null && !value.isEmpty()) unique.add(value);
        }
        cache.put(responseTo, new ArrayList<>(unique));
        calculator = calc;
        if (cycleInput == null) {
            String previous = suggestions.isEmpty() ? null : suggestions.get(selected);
            rebuild();
            selected = Math.max(0, suggestions.indexOf(previous));
        }
    }

    private void rebuild() {
        suggestions.clear();
        if (cursor <= 0 || !input.startsWith("/")) return;
        if (nbt != null) {
            suggestions.addAll(SuggestionMatching.filter(nbt.candidates.keySet(), nbt.token,
                    mode, caseSensitive, hiddenPrefix));
            return;
        }
        if (calculator && input.startsWith("/calc ") && cursor >= 6) {
            addLocal();
            List<String> local = SuggestionMatching.filter(suggestions, token(), mode, caseSensitive, hiddenPrefix);
            suggestions.clear();
            suggestions.addAll(local);
            return;
        }
        List<String> broad = cache.get(query());
        if (broad != null) suggestions.addAll(broad);
        // Keep typed-prefix matches visible while the next server response is pending.
        int start = tokenStart();
        for (int end = prefix().length(); end >= start; end--) {
            List<String> cached = cache.get(prefix().substring(0, end));
            if (cached != null) {
                for (String value : cached) add(value);
                break;
            }
        }
        addLocal();
        List<String> filtered = SuggestionMatching.filter(suggestions, token(), mode, caseSensitive, hiddenPrefix);
        suggestions.clear();
        suggestions.addAll(filtered);
    }

    private void addLocal() {
        if (!calculator) return;
        String prefix = prefix();
        if (prefix.startsWith("/") && prefix.indexOf(' ') < 0) {
            add("/calc");
        } else if (prefix.startsWith("/calc ") && prefix.indexOf(' ', 6) < 0) {
            for (String value : new String[] {"variables", "rates", "itemtosb", "sbtoitem",
                    "itemtostack", "stacktoitem", "nether", "overworld", "dist"}) add(value);
        }
    }

    private void add(String value) {
        if (!suggestions.contains(value)) suggestions.add(value);
    }

    public String apply(boolean backwards) {
        return apply(backwards, Integer.MAX_VALUE);
    }

    public String apply(boolean backwards, int maxLength) {
        if (suggestions.isEmpty()) return null;
        if (cycleInput == null) {
            cycleInput = input;
            cycleStart = nbt == null ? tokenStart() : nbt.start;
            if (nbt == null) {
                int nextSpace = input.indexOf(' ', cursor);
                cycleEnd = nextSpace >= 0 ? nextSpace : input.length();
            } else {
                cycleEnd = nbt.end;
            }
        }
        if (applied || backwards) selected = Math.floorMod(selected + (backwards ? -1 : 1), suggestions.size());
        applied = true;
        String value = suggestions.get(selected);
        if (value.length() > maxLength - (cycleInput.length() - (cycleEnd - cycleStart))) return null;
        input = cycleInput.substring(0, cycleStart) + value + cycleInput.substring(cycleEnd);
        cursor = cycleStart + value.length();
        if (nbt != null && value.equals("\"\"")) cursor--;
        return input;
    }

    public boolean useHistory(boolean arrowKey) {
        if (!arrowKey) {
            browsingHistory = false;
            return false;
        }
        if (input.isEmpty()) browsingHistory = true;
        return browsingHistory;
    }

    public void select(int index) { selected = index; applied = false; }
    public void move(int direction) {
        if (!suggestions.isEmpty()) selected = Math.floorMod(selected + direction, suggestions.size());
        applied = false;
    }

    public String label(int index) {
        String value = suggestions.get(index);
        return nbt != null && nbt.candidates.containsKey(value) ? value + "  (" + nbt.candidates.get(value) + ")" : value;
    }
    public boolean pending() { return requested != null; }
    public List<String> suggestions() { return suggestions; }
    public int selected() { return selected; }
    public int cursor() { return cursor; }
    public int firstVisible() { return selected / 8 * 8; }
}
