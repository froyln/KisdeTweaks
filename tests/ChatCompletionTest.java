import xyz.kisde.kisdetweaks.util.ChatCompletion;

public class ChatCompletionTest {
    public static void main(String[] args) {
        ChatCompletion state = new ChatCompletion();
        state.update("/", 1, false);
        assert "/".equals(state.request());
        String[] commands = new String[20];
        for (int i = 0; i < commands.length; i++) commands[i] = "/command" + i;
        java.util.Arrays.sort(commands);
        state.receive(commands, false);
        assert state.suggestions().size() == 20;
        for (int i = 0; i < 20; i++) {
            assert commands[i].equals(state.apply(false));
            assert state.firstVisible() == i / 8 * 8;
        }
        assert commands[0].equals(state.apply(false));
        assert commands[19].equals(state.apply(true));
        assert state.request() == null;

        state.update("/", 1, false);
        assert !state.useHistory(true);
        state.move(1);
        assert state.selected() == 1;
        state.move(-1);
        assert state.selected() == 0;
        state.move(-1);
        assert state.selected() == 19;
        assert state.firstVisible() == 16;
        assert commands[19].equals(state.apply(false));

        state.update("", 0, false);
        assert state.suggestions().isEmpty();
        assert state.useHistory(true);
        state.update("/calc invalid", 13, true); // Vanilla recalled the last command.
        assert state.useHistory(true); // Keep browsing even though the recalled text is nonempty.
        assert !state.useHistory(false); // Typing, Tab, or moving the caret ends history browsing.
        state.update("/calc i", 7, true);
        assert !state.useHistory(true);
        state.update("ordinary chat", 13, true);
        assert !state.useHistory(true); // A nonempty draft must not be replaced by history.

        state.update("/command1", 9, false);
        assert state.suggestions().size() == 11; // Immediate prefix filtering, before a reply.

        state.update("/give player di suffix", 15, false);
        assert "/give player di".equals(state.request());
        state.receive(new String[] {"diamond", "dirt", "diamond", ""}, false);
        assert state.suggestions().size() == 2;
        assert "/give player diamond suffix".equals(state.apply(false));
        assert "/give player dirt suffix".equals(state.apply(false));
        assert state.cursor() == 17;

        state.update("/give player diZZ suffix", 15, false);
        assert "/give player diamond suffix".equals(state.apply(false));
        assert "/give player dirt suffix".equals(state.apply(false));

        state.update("/a", 2, false);
        assert "/a".equals(state.request());
        state.update("/ab", 3, false);
        assert state.request() == null; // Only one untagged 1.12 request in flight.
        state.receive(new String[] {"/a"}, false);
        assert state.suggestions().isEmpty();
        assert "/ab".equals(state.request());
        state.receive(new String[] {"/abc"}, false);
        assert "/abc".equals(state.apply(false));
        state.update("/a", 2, false);
        assert state.request() == null; // Cached response is immediate.
        assert "/a".equals(state.apply(false));

        state.update("/c", 2, true);
        assert state.suggestions().contains("/calc");
        state.request();
        state.receive(new String[0], true);
        assert state.suggestions().contains("/calc");
        state.update("/calc it", 8, true);
        assert state.suggestions().contains("itemtosb");
        assert state.suggestions().contains("itemtostack");
        state.update("/cal", 4, false);
        assert state.suggestions().isEmpty();
        state.update("hello", 5, true);
        assert state.request() == null;
        assert state.suggestions().isEmpty();
        state = new ChatCompletion();
        state.update("/calc 123", 9, true);
        assert state.request() == null;
        state.update("/calc 123", 9, false);
        assert "/calc 123".equals(state.request());
        state = new ChatCompletion();
        state.update("/calc it suffix", 8, true);
        assert state.apply(false, 15) == null;
        assert state.cursor() == 8;
        assert state.apply(false, 100).endsWith(" suffix");
        state.update("/calc", 0, true);
        assert state.request() == null && state.apply(false) == null;
        state = new ChatCompletion();
        state.update("/", 1, false);
        state.request();
        state.receive(new String[]{"/a1", "/a2"}, false);
        state.update("/a", 2, false);
        state.request();
        state.move(1);
        state.receive(new String[]{"/a0", "/a1", "/a2"}, false);
        assert "/a2".equals(state.apply(false));
        state = new ChatCompletion();
        state.update("/", 1, false);
        state.request();
        state.receive(new String[]{"/apple"}, false);
        state.update("/a", 2, false);
        assert "/a".equals(state.request());
        assert state.apply(false, 2) == null;
        state.receive(new String[]{"/a"}, false);
        assert "/a".equals(state.apply(false, 2));
        state = new ChatCompletion();
        state.update("/he suffix", 3, false);
        state.request();
        state.receive(new String[]{"help"}, false);
        assert state.apply(false, 11) == null;
        assert "/help suffix".equals(state.apply(false, 12));
        assert state.cursor() == 5;
        System.out.println("ChatCompletionTest passed");
    }
}
