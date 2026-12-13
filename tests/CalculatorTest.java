import xyz.kisde.kisdetweaks.util.Calculator;

public class CalculatorTest {
    public static void main(String[] args) {
        assert Calculator.command("rates 10^307 10^307").equals("3600 items/hour");
        assert Calculator.command("rates 64 60").equals("3840 items/hour");
        for (String key : new String[]{"stack1", "sb1", "dub1", "stack64", "sb64", "dub64", "pi", "e"}) {
            assert Calculator.command("variables").contains(key + "=");
        }
        assert Calculator.command("variables extra") == null;
        System.out.println("CalculatorTest passed");
    }
}
