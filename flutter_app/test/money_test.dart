import 'package:flutter_test/flutter_test.dart';
import 'package:splitsettle_app/money.dart';

void main() {
  test('formats paise as Indian rupees', () {
    expect(formatPaise(12505000), '₹1,25,050.00');
    expect(formatPaise(5), '₹0.05');
    expect(formatPaise(-55000), '-₹550.00');
  });

  test('converts amount text to paise without floating point', () {
    expect(amountTextToPaise('1250'), 125000);
    expect(amountTextToPaise('1250.5'), 125050);
    expect(amountTextToPaise('0.01'), 1);
    expect(amountTextToPaise('10.999'), isNull);
    expect(amountTextToPaise('abc'), isNull);
  });

  test('round-trips paise to API amount text', () {
    expect(paiseToAmountText(55000), '550.00');
    expect(paiseToAmountText(7), '0.07');
  });
}
