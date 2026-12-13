import xyz.kisde.kisdetweaks.util.Calculator;

public class CalculatorTest {
    public static void main(String[] args) {
        assert Calculator.command("rates 10^307 10^307").equals("3600 items/hour");
        assert Calculator.command("rates 64 60").equals("3840 items/hour");
        System.out.println("CalculatorTest passed");
    }
}
