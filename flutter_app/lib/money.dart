import 'package:intl/intl.dart';

final NumberFormat _indianGrouping = NumberFormat.decimalPattern('en_IN');

/// Formats paise as Indian rupees, for example 12505000 becomes "₹1,25,050.00".
/// Uses integer maths only, so the displayed value is always exact.
String formatPaise(int paise) {
  final sign = paise < 0 ? '-' : '';
  final abs = paise.abs();
  final rupees = abs ~/ 100;
  final rest = (abs % 100).toString().padLeft(2, '0');
  return '$sign₹${_indianGrouping.format(rupees)}.$rest';
}

/// Turns paise into the plain rupee string the API accepts, for example 55000 becomes "550.00".
String paiseToAmountText(int paise) {
  final rupees = paise ~/ 100;
  final rest = (paise % 100).toString().padLeft(2, '0');
  return '$rupees.$rest';
}

/// A positive rupee amount with at most two decimals: "1250", "1250.5", "1250.50".
final RegExp amountPattern = RegExp(r'^\d{1,9}(\.\d{1,2})?$');

/// Converts valid rupee text into paise without using floating point.
int? amountTextToPaise(String text) {
  final value = text.trim();
  if (!amountPattern.hasMatch(value)) return null;
  final parts = value.split('.');
  final rupees = int.parse(parts[0]);
  final paise = parts.length > 1 ? int.parse(parts[1].padRight(2, '0')) : 0;
  return rupees * 100 + paise;
}
