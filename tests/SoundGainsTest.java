import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import xyz.kisde.kisdetweaks.util.SoundGains;

public class SoundGainsTest {
    public static void main(String[] args) {
        String id = "minecraft:block.note.harp";
        String other = "minecraft:block.note.bass=0.75";
        List<String> entries = Arrays.asList(" " + id + " = 0.25 ", other, id + "=0.5");
        assert SoundGains.get(entries, id) == 0.25F;
        assert SoundGains.get(Collections.singletonList(id + "=NaN"), id) == 1F;
        assert SoundGains.get(Collections.singletonList(id + "=2"), id) == 1F;
        assert SoundGains.replace(entries, id, 1F).equals(Collections.singletonList(other));
        assert SoundGains.get(SoundGains.replace(entries, id, 0.5F), id) == 0.5F;
    }
}
