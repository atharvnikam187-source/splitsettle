import 'package:flutter/foundation.dart';

/// Where the Spring Boot backend runs.
///
/// Override with: flutter run --dart-define=API_URL=http://192.168.1.5:8080
class AppConfig {
  static const String _fromEnvironment = String.fromEnvironment('API_URL');

  static String get apiBaseUrl {
    if (_fromEnvironment.isNotEmpty) return _fromEnvironment;
    // The Android emulator reaches the host computer through 10.0.2.2.
    if (!kIsWeb && defaultTargetPlatform == TargetPlatform.android) {
      return 'http://10.0.2.2:8080';
    }
    return 'http://localhost:8080';
  }
}
